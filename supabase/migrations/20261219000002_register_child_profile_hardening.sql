-- ============================================================
-- FamiliBalance: закрытие перепривязки чужой АКТИВНОЙ строки
-- в register_child_profile (SEC)
--
-- ПРОБЛЕМА:
--   register_child_profile (security definer) в ветке ON CONFLICT делал
--   auth_user_id = excluded.auth_user_id безусловно. Любой, кто знает
--   user_id профиля ребёнка и email родителя (оба лежат в state_json),
--   мог «перепривязать» чужую активную строку к своей анонимной сессии —
--   и читать/писать профиль ребёнка (баланс, история, отчёты).
--
-- РЕШЕНИЕ:
--   auth_user_id обновляем ТОЛЬКО если
--     * строка ещё pending (заявка не одобрена), ИЛИ
--     * прежний auth_user_id пуст, ИЛИ
--     * прежний auth_user_id совпадает с текущей сессией.
--   Для status = 'active' с чужим auth_user_id — оставляем как есть.
--
-- Что НЕ ломается:
--   * первичная регистрация ребёнка — ветка INSERT (без изменений);
--   * retryPendingRegistration — строка status = 'pending' (разрешено);
--   * повторный вход ребёнка с другого устройства — по PIN через
--     claim_child_profile (отдельный RPC, не эта функция);
--   * перепривязка после сброса сессии — rebind_child_session по
--     device secret (миграция 20261219000001).
--
-- Идемпотентно: можно прогонять повторно.
-- ============================================================

-- Тип возврата не меняется, но в живой БД функция уже пересоздавалась
-- через drop — делаем то же самое, чтобы не зависеть от истории.
drop function if exists public.register_child_profile(text, text, text, text);

create function public.register_child_profile(
    p_user_id       text,
    p_name          text,
    p_parent_email  text,
    p_state_json    text
) returns boolean
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid     text := auth.uid()::text;
    v_parent  uuid;
    v_version bigint;
    v_pin     text;
    v_state   text := p_state_json;
begin
    if v_uid is null or p_user_id is null or p_user_id = '' then
        return false;
    end if;

    -- PIN — только в child_pins, из состояния вырезаем.
    begin
        v_pin := p_state_json::jsonb ->> 'pinCode';
        if v_pin is not null and v_pin <> '' then
            v_state := (p_state_json::jsonb - 'pinCode')::text;
        end if;
    exception when others then
        v_state := p_state_json;
    end;

    -- Ищем родителя по email (регистронезависимо). Если не нашли —
    -- вставляем с parent_user_id = null: родитель всё равно увидит
    -- заявку через select-политику по parent_email.
    select u.id into v_parent
      from auth.users u
     where lower(u.email) = lower(trim(p_parent_email))
     limit 1;

    -- Версия из state_json для триггера enforce_family_profiles_version.
    begin
        v_version := coalesce((v_state::jsonb ->> 'stateVersion')::bigint, 0);
    exception when others then
        v_version := 0;
    end;

    insert into public.family_profiles
        (user_id, name, state_json, parent_user_id, parent_email,
         auth_user_id, status, state_version, updated_at)
    values
        (p_user_id, p_name, v_state, v_parent,
         lower(trim(p_parent_email)), v_uid, 'pending', v_version, now())
    on conflict (user_id) do update set
        name           = excluded.name,
        state_json     = excluded.state_json,
        parent_user_id = coalesce(excluded.parent_user_id, family_profiles.parent_user_id),
        parent_email   = excluded.parent_email,
        -- Перепривязка чужой активной строки запрещена (см. заголовок).
        auth_user_id   = case
            when coalesce(family_profiles.auth_user_id, '') = ''
              or family_profiles.auth_user_id = excluded.auth_user_id
              or family_profiles.status = 'pending'
            then excluded.auth_user_id
            else family_profiles.auth_user_id
        end,
        -- Не понижаем уже подтверждённый профиль обратно в pending.
        status         = case when family_profiles.status = 'active'
                              then 'active' else 'pending' end,
        state_version  = excluded.state_version,
        updated_at     = now();

    if v_pin is not null and v_pin <> '' then
        insert into public.child_pins (user_id, pin_hash)
        values (p_user_id, v_pin)
        on conflict (user_id) do update
           set pin_hash = excluded.pin_hash, updated_at = now();
    end if;

    return true;
end;
$$;

revoke all on function public.register_child_profile(text, text, text, text) from public;
grant execute on function public.register_child_profile(text, text, text, text) to authenticated;

notify pgrst, 'reload schema';
