-- ============================================================
-- FamiliBalance: «секрет устройства» ребёнка для самовосстановления
-- привязки сессии (auth_user_id)
--
-- ПРОБЛЕМА (инцидент 2026-12-21 07:44 UTC):
--   После сброса сессии ensureSession() выполнил signInAnonymously() и
--   выдал НОВЫЙ auth.uid(). В строке family_profiles.auth_user_id остался
--   uid прежней сессии, поэтому save_profile_state отклонял запись
--   (reason = 'auth_mismatch'), dirty-метка не снималась, isSynced = false.
--   Перепривязать сессию умеет только claim_child_profile — он требует
--   ОТКРЫТЫЙ PIN, которого у клиента нет (в state_json pinCode пуст,
--   хэш PIN хранится в child_pins и клиенту недоступен).
--
-- РЕШЕНИЕ:
--   * child_devices — sha256 «секрета устройства» (клиентам недоступна);
--   * bind_child_device  — привязать секрет (только для строки, которой
--     сессия уже владеет: после claim_child_profile по PIN);
--   * rebind_child_session — перепривязать auth_user_id по секрету.
--
-- Безопасность: секрет 256 бит, на сервере только sha256, RLS без политик
-- + revoke у anon/authenticated, гранты execute только authenticated.
-- Проверка владельца в save_profile_state и RLS НЕ ослабляются.
--
-- Идемпотентно: можно прогонять повторно.
-- ============================================================

create extension if not exists pgcrypto;

-- ── 1. Таблица секретов устройств ──────────────────────────────────────────
create table if not exists public.child_devices (
    child_id     text        primary key,
    secret_hash  text        not null,
    created_at   timestamptz not null default now(),
    last_seen_at timestamptz
);

alter table public.child_devices enable row level security;
-- Политик нет: читает/пишет только SECURITY DEFINER RPC ниже.
revoke all on table public.child_devices from anon, authenticated;
revoke all on table public.child_devices from public;

-- ── 2. Привязка секрета устройства ─────────────────────────────────────────
create or replace function public.bind_child_device(
    p_child_id text,
    p_secret   text
) returns boolean
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid text := auth.uid()::text;
begin
    if v_uid is null or coalesce(length(p_secret), 0) < 32 then
        return false;
    end if;

    -- Секрет можно привязать только к строке, которой сессия уже владеет:
    -- auth_user_id проставлен claim_child_profile (вход по PIN) либо это
    -- родитель / собственная строка.
    if not exists (
        select 1
          from public.family_profiles fp
         where fp.user_id = p_child_id
           and (fp.auth_user_id = v_uid
                or fp.parent_user_id::text = v_uid
                or fp.user_id = v_uid)
    ) then
        return false;
    end if;

    insert into public.child_devices (child_id, secret_hash, last_seen_at)
    values (p_child_id, encode(digest(p_secret, 'sha256'), 'hex'), now())
    on conflict (child_id) do update
       set secret_hash  = excluded.secret_hash,
           last_seen_at = now();

    return true;
end $$;

-- Supabase по умолчанию выдаёт EXECUTE роли anon (default privileges) —
-- отзываем явно: оба RPC рассчитаны только на JWT-сессию (authenticated).
revoke all on function public.bind_child_device(text, text) from public;
revoke execute on function public.bind_child_device(text, text) from anon;
grant execute on function public.bind_child_device(text, text) to authenticated;

-- ── 3. Перепривязка сессии по секрету устройства ───────────────────────────
create or replace function public.rebind_child_session(
    p_child_id text,
    p_secret   text
) returns boolean
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid  text := auth.uid()::text;
    v_hash text;
    v_hit  int;
begin
    if v_uid is null or coalesce(p_secret, '') = '' then
        return false;
    end if;

    select cd.secret_hash into v_hash
      from public.child_devices cd
     where cd.child_id = p_child_id;

    if v_hash is null
       or encode(digest(p_secret, 'sha256'), 'hex') <> v_hash then
        -- Тормоз против перебора (секрет 256-битный, но лишним не будет).
        perform pg_sleep(0.5);
        return false;
    end if;

    -- Служебный UPDATE: state_json не меняется, поэтому
    -- trg_family_profiles_version его пропускает (state_version не растёт).
    update public.family_profiles
       set auth_user_id = v_uid
     where user_id = p_child_id;

    get diagnostics v_hit = row_count;

    if v_hit > 0 then
        update public.child_devices
           set last_seen_at = now()
         where child_id = p_child_id;
    end if;

    return v_hit > 0;
end $$;

revoke all on function public.rebind_child_session(text, text) from public;
revoke execute on function public.rebind_child_session(text, text) from anon;
grant execute on function public.rebind_child_session(text, text) to authenticated;

notify pgrst, 'reload schema';
