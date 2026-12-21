-- ============================================================
-- FamiliBalance: причина отказа в save_profile_state (reason)
--
-- ПРОБЛЕМА:
--   RPC save_profile_state возвращал одинаковый JSON для двух разных
--   ситуаций: «конфликт версий» (права есть, версия не совпала) и
--   «нет прав на строку» (auth.uid() не совпадает ни с user_id, ни с
--   parent_user_id, ни с auth_user_id). Клиент (ProfilePush.kt) трактовал
--   отказ по правам как конфликт версий: делал mergeConflictState,
--   повторял RPC, снова получал отказ — и dirty-метка никогда не снималась
--   (isSynced = false навсегда).
--   Дополнительно: в ветке «нет прав» возвращался actual_state, то есть
--   чужой state_json отдавался любой сессии, знающей p_user_id.
--
-- РЕШЕНИЕ:
--   * добавляем поле reason: 'ok' | 'conflict' | 'auth_mismatch' | 'signup_required';
--   * в ветке «нет прав» actual_state больше НЕ возвращаем (null);
--   * проверка владельца не меняется (1:1 с развёрнутой версией).
--
-- Идемпотентно: можно прогонять повторно.
-- ============================================================

create or replace function public.save_profile_state(
    p_user_id          text,
    p_new_state        text,
    p_expected_version bigint
) returns json
language plpgsql
security definer
set search_path = public
as $$
declare
    v_row      public.family_profiles;
    v_uid      text := auth.uid()::text;
    v_jwt_mail text := lower(coalesce(auth.jwt() ->> 'email', ''));
    v_pin      text;
    v_state    text := p_new_state;
begin
    -- PIN никогда не должен лежать в state_json (его читает клиент).
    begin
        v_pin := p_new_state::jsonb ->> 'pinCode';
        if v_pin is not null and v_pin <> '' then
            v_state := (p_new_state::jsonb - 'pinCode')::text;
        end if;
    exception when others then
        v_state := p_new_state;
    end;

    select * into v_row from public.family_profiles where user_id = p_user_id;

    if not found then
        -- Создавать строку для произвольного p_user_id разрешено только
        -- сессии с email (родитель добавляет профиль ребёнка).
        if v_uid is null or v_jwt_mail = '' then
            return json_build_object(
                'success', false,
                'reason', 'signup_required',
                'current_version', 0,
                'actual_state', null
            );
        end if;

        insert into public.family_profiles
            (user_id, state_json, parent_user_id, auth_user_id, status, state_version)
        values
            (p_user_id, v_state, v_uid, v_uid, 'active', 1)
        returning * into v_row;

        if v_pin is not null and v_pin <> '' then
            insert into public.child_pins (user_id, pin_hash)
            values (p_user_id, v_pin)
            on conflict (user_id) do update
               set pin_hash = excluded.pin_hash, updated_at = now();
        end if;

        return json_build_object(
            'success', true,
            'reason', 'ok',
            'current_version', v_row.state_version,
            'actual_state', v_row.state_json
        );
    end if;

    -- НЕТ ПРАВ на строку: причину отделяем от конфликта версий,
    -- чужой state_json наружу не отдаём.
    -- parent_user_id — uuid, v_uid — text: без ::text Postgres падает с 42883.
    if not (
        v_row.user_id = v_uid
        or v_row.parent_user_id::text = v_uid
        or v_row.auth_user_id = v_uid
    ) then
        return json_build_object(
            'success', false,
            'reason', 'auth_mismatch',
            'current_version', v_row.state_version,
            'actual_state', null
        );
    end if;

    if p_expected_version = v_row.state_version then
        update public.family_profiles
           set state_json    = v_state,
               state_version = state_version + 1,
               updated_at    = now()
         where user_id = p_user_id
        returning * into v_row;

        if v_pin is not null and v_pin <> '' then
            insert into public.child_pins (user_id, pin_hash)
            values (p_user_id, v_pin)
            on conflict (user_id) do update
               set pin_hash = excluded.pin_hash, updated_at = now();
        end if;

        return json_build_object(
            'success', true,
            'reason', 'ok',
            'current_version', v_row.state_version,
            'actual_state', v_row.state_json
        );
    end if;

    return json_build_object(
        'success', false,
        'reason', 'conflict',
        'current_version', v_row.state_version,
        'actual_state', v_row.state_json
    );
end $$;

revoke all on function public.save_profile_state(text, text, bigint) from public;
grant execute on function public.save_profile_state(text, text, bigint) to authenticated;

notify pgrst, 'reload schema';
