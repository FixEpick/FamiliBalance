-- ============================================================
-- FamiliBalance: RPC регистрации pending-профиля ребёнка
--
-- Проблема: ребёнок регистрируется из анонимной Supabase-сессии.
-- Прямой INSERT/upsert в family_profiles упирается в RLS
-- (insert-политика требует user_id/parent_user_id/auth_user_id =
-- auth.uid(), а parent_user_id на момент регистрации ещё неизвестен),
-- поэтому строка не создавалась и родитель не видел заявку.
--
-- register_child_profile — security definer: сервер сам находит
-- parent_user_id по lower(parent_email) в auth.users и вставляет
-- строку со status='pending', auth_user_id = auth.uid(),
-- name и updated_at = now().
--
-- Один скрипт: выполнить целиком.
-- ============================================================

create or replace function public.register_child_profile(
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
begin
    if v_uid is null or p_user_id is null or p_user_id = '' then
        return false;
    end if;

    -- Ищем родителя по email (регистронезависимо). Если не нашли —
    -- вставляем с parent_user_id = null: родитель всё равно увидит
    -- заявку через select-политику по parent_email.
    select u.id into v_parent
      from auth.users u
     where lower(u.email) = lower(trim(p_parent_email))
     limit 1;

    -- Версия из state_json для триггера enforce_family_profiles_version.
    begin
        v_version := coalesce((p_state_json::jsonb ->> 'stateVersion')::bigint, 0);
    exception when others then
        v_version := 0;
    end;

    insert into public.family_profiles
        (user_id, name, state_json, parent_user_id, parent_email,
         auth_user_id, status, state_version, updated_at)
    values
        (p_user_id, p_name, p_state_json, v_parent,
         lower(trim(p_parent_email)), v_uid, 'pending', v_version, now())
    on conflict (user_id) do update set
        name           = excluded.name,
        state_json     = excluded.state_json,
        parent_user_id = coalesce(excluded.parent_user_id, family_profiles.parent_user_id),
        parent_email   = excluded.parent_email,
        auth_user_id   = excluded.auth_user_id,
        -- Не понижаем уже подтверждённый профиль обратно в pending.
        status         = case when family_profiles.status = 'active'
                              then 'active' else 'pending' end,
        state_version  = excluded.state_version,
        updated_at     = now();

    return true;
end;
$$;

revoke all on function public.register_child_profile(text, text, text, text) from public;
grant execute on function public.register_child_profile(text, text, text, text) to authenticated;
