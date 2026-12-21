-- ============================================================================
-- FamiliBalance: базовая схема family_profiles + approve_child_profile
--
-- СВЕРХУ С ЖИВОЙ БД (проект cbrmbwrnrmksyequxlwh):
--   * В supabase/migrations не было CREATE TABLE family_profiles — только
--     ALTER'ы. Базу нельзя было поднять с нуля.
--   * RPC approve_child_profile вызывается клиентом (AdminViewModel), но
--     ни в одной миграции не описан.
--   * В ЖИВОЙ БД отсутствовала колонка `name`, которую вставляет
--     register_child_profile → RPC регистрации ребёнка падал с
--     «column "name" of relation "family_profiles" does not exist».
--     Миграция добавляет колонку (add column if not exists) — чинит RPC
--     без переписывания функции.
--
-- Идемпотентно: повторный прогон не меняет существующую таблицу и данные.
-- ============================================================================

-- ── 1. Таблица профилей (структура 1:1 с живой БД) ─────────────────────────
create table if not exists public.family_profiles (
    user_id        text        primary key,
    name           text,
    state_json     text        not null default '{}'::text,
    parent_user_id uuid,
    parent_email   text,
    auth_user_id   text,
    status         text        not null default 'active',
    state_version  bigint      not null default 0,
    updated_at     timestamptz not null default now()
);

-- На существующих БД, созданных до этой миграции, колонки name ещё нет,
-- а register_child_profile её пишет. create table if not exists её не добавит.
alter table public.family_profiles add column if not exists name text;

alter table public.family_profiles enable row level security;

-- Индексы с РЕАЛЬНЫМИ именами живой БД (не плодим дубликаты) + новый
-- по updated_at под инкрементальный pull (`updated_at > last_pull_at`).
create index if not exists family_profiles_auth_user_id_idx
    on public.family_profiles (auth_user_id);

create index if not exists idx_family_profiles_parent_email
    on public.family_profiles (parent_email);

create index if not exists idx_family_profiles_parent_status
    on public.family_profiles (parent_user_id, status);

create index if not exists idx_family_profiles_parent_user_id
    on public.family_profiles (parent_user_id);

create index if not exists idx_family_profiles_status
    on public.family_profiles (status);

create index if not exists idx_family_profiles_user_id
    on public.family_profiles (user_id);

create index if not exists idx_family_profiles_updated_at
    on public.family_profiles (updated_at);

-- ── 2. Одобрение pending-заявки ────────────────────────────────────────────
-- ИСПРАВЛЕНО (SEC-16): в живой версии условие было
--   `and (parent_email is null or lower(parent_email) = v_email)`
-- то есть любую заявку с parent_email IS NULL мог одобрить ЛЮБОЙ
-- авторизованный (включая анонимную сессию ребёнка) — он становился
-- parent_user_id строки. Теперь одобрить может только адресат:
--   • email из JWT совпадает с parent_email строки, ИЛИ
--   • строка уже привязана к его uid (parent_user_id = auth.uid()).
--
-- Триггер trg_protect_profile (см. 20261218000001) перезаписывает
-- status/parent_user_id/parent_email, если auth.uid() <> OLD.parent_user_id.
-- Для одобрения pending-строки с пустым parent_user_id он выставляется
-- флагом транзакции app.approving = 'on'.
-- Служебный UPDATE не меняет state_json — триггер версии его пропускает.
create or replace function public.approve_child_profile(p_target_user_id text)
returns boolean
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid   text := auth.uid()::text;
    v_email text := lower(coalesce(auth.jwt() ->> 'email', ''));
    v_row   public.family_profiles;
    v_ok    boolean := false;
begin
    if v_uid is null or p_target_user_id is null or p_target_user_id = '' then
        return false;
    end if;

    select * into v_row
      from public.family_profiles
     where user_id = p_target_user_id;

    if not found then
        return false;
    end if;

    if not (
        v_row.parent_user_id::text = v_uid
        or (v_email <> '' and lower(coalesce(v_row.parent_email, '')) = v_email)
    ) then
        return false;
    end if;

    -- Повторное одобрение уже активной заявки — идемпотентно.
    if v_row.status = 'active' then
        return true;
    end if;

    perform set_config('app.approving', 'on', true);

    update public.family_profiles
       set status         = 'active',
           parent_user_id = coalesce(parent_user_id, auth.uid()),
           updated_at     = now()
     where user_id = p_target_user_id
    returning true into v_ok;

    perform set_config('app.approving', 'off', true);

    return coalesce(v_ok, false);
end $$;

revoke all on function public.approve_child_profile(text) from public;
grant execute on function public.approve_child_profile(text) to authenticated;

notify pgrst, 'reload schema';

-- Контроль после применения:
--   select relrowsecurity from pg_class where relname = 'family_profiles'; -- t
--   select column_name from information_schema.columns
--    where table_name = 'family_profiles' and column_name = 'name';       -- 1 строка
--   select pg_get_functiondef(p.oid) from pg_proc p
--    where p.pronamespace = 'public'::regnamespace
--      and p.proname = 'approve_child_profile';
