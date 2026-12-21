-- ============================================================================
-- FamiliBalance: синхронизация репозитория с живой БД (объекты, которых не
-- было ни в одной миграции, но которые уже работают в проекте)
--
-- Сверка со живой БД (project ref cbrmbwrnrmksyequxlwh) показала, что вне
-- репозитория оставались:
--   1. protect_family_profile_fields() + триггер trg_protect_profile
--      — ребёнок не может подменить status / parent_user_id / parent_email;
--   2. auto_link_parent_by_email() + триггер trg_auto_link_parent
--      — при вставке/обновлении строки сам находит родителя по email;
--   3. таблица child_invites + RLS + политика parent_invites;
--   4. RPC validate_invite(text) и redeem_invite(text) (используются
--      мёртвым ныне клиентским путём инвайтов);
--   5. политика device_tokens_select_own (SELECT на device_tokens).
--
-- Функции приведены в аккуратном виде (в живой БД комментарии побились
-- при заливке через cp1251). Логика 1:1, кроме protect_family_profile_fields:
-- добавлен флаг транзакции app.approving для approve_child_profile.
--
-- Идемпотентно.
-- ============================================================================

-- ── 1. Защита служебных полей профиля ──────────────────────────────────────
create or replace function public.protect_family_profile_fields()
returns trigger
language plpgsql
as $$
begin
  -- Служебное одобрение заявки (approve_child_profile) выставляет
  -- app.approving = 'on' в пределах своей транзакции: родитель имеет
  -- право сменить status / parent_user_id / parent_email (в т.ч. у
  -- pending-строки, где parent_user_id ещё NULL).
  if current_setting('app.approving', true) = 'on' then
    return new;
  end if;

  -- Обновление делает НЕ владелец строки (то есть ребёнок) — не даём
  -- подменить статус, родителя или его email.
  if auth.uid() is distinct from old.parent_user_id then
    new.status := old.status;
    new.parent_user_id := old.parent_user_id;
    new.parent_email := old.parent_email;
  end if;
  return new;
end;
$$;

drop trigger if exists trg_protect_profile on public.family_profiles;
create trigger trg_protect_profile
before update on public.family_profiles
for each row execute function public.protect_family_profile_fields();

-- ── 2. Автопривязка родителя по email ──────────────────────────────────────
create or replace function public.auto_link_parent_by_email()
returns trigger
language plpgsql
security definer
set search_path = public, auth
as $$
begin
  if new.parent_user_id is null
     and new.parent_email is not null
     and trim(new.parent_email) <> '' then
    select u.id into new.parent_user_id
      from auth.users u
     where lower(trim(u.email)) = lower(trim(new.parent_email))
     limit 1;
  end if;
  return new;
end;
$$;

drop trigger if exists trg_auto_link_parent on public.family_profiles;
create trigger trg_auto_link_parent
before insert or update on public.family_profiles
for each row execute function public.auto_link_parent_by_email();

-- ── 3. Таблица инвайтов ────────────────────────────────────────────────────
create table if not exists public.child_invites (
    id               uuid        primary key default gen_random_uuid(),
    parent_user_id   uuid        not null,
    child_profile_id text        not null,
    child_email      text        not null,
    token            text        not null,
    expires_at       timestamptz not null,
    used_at          timestamptz,
    used_by          uuid,
    created_at       timestamptz not null default now()
);

create unique index if not exists child_invites_token_key
    on public.child_invites (token);

alter table public.child_invites enable row level security;

drop policy if exists parent_invites on public.child_invites;
create policy parent_invites
    on public.child_invites for all
    to authenticated
    using (parent_user_id = auth.uid())
    with check (parent_user_id = auth.uid());

-- ── 4. RPC инвайтов ────────────────────────────────────────────────────────
-- ВНИМАНИЕ: клиентский путь инвайтов (AuthRepository.createInvite/
-- validateInvite/redeemInvite) сейчас не используется в UI и не совпадает
-- с этим контрактом (клиент ждёт child_id / expires_at / token).
-- Функции сохранены как есть — они работали в живой БД.
create or replace function public.validate_invite(invite_token text)
returns table(child_profile_id text, child_email text)
language sql
security definer
set search_path = public
as $$
  select ci.child_profile_id, ci.child_email
    from public.child_invites ci
   where ci.token = invite_token
     and ci.used_at is null
     and ci.expires_at > now()
$$;

create or replace function public.redeem_invite(invite_token text)
returns void
language plpgsql
security definer
set search_path = public
as $$
begin
  update public.child_invites
     set used_at = now(), used_by = auth.uid()
   where token = invite_token
     and used_at is null
     and expires_at > now();

  if not found then
    raise exception 'Invite invalid or expired';
  end if;
end $$;

revoke all on function public.validate_invite(text) from public;
revoke all on function public.redeem_invite(text) from public;
grant execute on function public.validate_invite(text) to authenticated;
grant execute on function public.redeem_invite(text) to authenticated;

-- ── 5. Политика SELECT на device_tokens ────────────────────────────────────
-- Была только в живой БД: без неё владелец не мог прочитать свои токены.
drop policy if exists device_tokens_select_own on public.device_tokens;
create policy device_tokens_select_own
    on public.device_tokens for select
    to authenticated
    using (
        user_id = auth.uid()::text
        or user_id in (
            select fp.user_id from public.family_profiles fp
             where fp.auth_user_id = auth.uid()::text
                or fp.parent_user_id::text = auth.uid()::text
        )
    );

notify pgrst, 'reload schema';

-- Контроль после применения:
--   select tgname from pg_trigger
--    where tgrelid = 'public.family_profiles'::regclass and not tgisinternal;
--   select policyname from pg_policies
--    where schemaname = 'public' and tablename = 'device_tokens' order by 1;
