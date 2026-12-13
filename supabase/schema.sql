-- ============================================================================
-- FamiliBalance — схема Supabase (таблица family_profiles + RLS + RPC)
--
-- Выполнить целиком в Supabase → SQL Editor → Run.
-- Скрипт идемпотентный: можно прогонять повторно.
--
-- Зачем: после очистки проекта прямая запись в family_profiles падала с
--   PostgrestRestException: new row violates row-level security policy
--   for table "family_profiles" (code 42501)
-- т.к. политики RLS и RPC-функции восстанавливаются отдельно от данных.
-- ============================================================================

-- ─────────────────────────────── Таблица ────────────────────────────────────
create table if not exists public.family_profiles (
    user_id        text primary key,
    state_json     text        not null default '{}',
    parent_user_id text,
    parent_email   text,
    -- auth.uid() анонимной сессии ребёнка: нужен для Realtime/RLS на его устройстве
    auth_user_id   text,
    status         text        not null default 'active',  -- 'active' | 'pending'
    state_version  bigint      not null default 0,
    updated_at     timestamptz not null default now()
);

create index if not exists family_profiles_parent_user_id_idx
    on public.family_profiles (parent_user_id);
create index if not exists family_profiles_auth_user_id_idx
    on public.family_profiles (auth_user_id);
create index if not exists family_profiles_parent_email_idx
    on public.family_profiles (lower(parent_email));

-- updated_at обновляется сервером (клиент это поле не присылает)
create or replace function public.touch_family_profiles()
returns trigger
language plpgsql
as $$
begin
    new.updated_at := now();
    return new;
end $$;

drop trigger if exists touch_family_profiles_trg on public.family_profiles;
create trigger touch_family_profiles_trg
    before insert or update on public.family_profiles
    for each row execute function public.touch_family_profiles();

-- ───────────────────────────── Политики RLS ─────────────────────────────────
alter table public.family_profiles enable row level security;

-- Видимость: своя строка / строка ребёнка / строка, адресованная моему email.
-- Пишем через auth.jwt() ->> 'email', потому что у анонимной сессии нет email.
drop policy if exists family_profiles_select on public.family_profiles;
create policy family_profiles_select on public.family_profiles
    for select to authenticated
    using (
        user_id = auth.uid()::text
        or parent_user_id = auth.uid()::text
        or auth_user_id = auth.uid()::text
        or (
            parent_email is not null
            and lower(parent_email) = lower(coalesce(auth.jwt() ->> 'email', ''))
        )
    );

drop policy if exists family_profiles_insert on public.family_profiles;
create policy family_profiles_insert on public.family_profiles
    for insert to authenticated
    with check (
        user_id = auth.uid()::text
        or parent_user_id = auth.uid()::text
        or auth_user_id = auth.uid()::text
        or (
            parent_email is not null
            and lower(parent_email) = lower(coalesce(auth.jwt() ->> 'email', ''))
        )
    );

drop policy if exists family_profiles_update on public.family_profiles;
create policy family_profiles_update on public.family_profiles
    for update to authenticated
    using (
        user_id = auth.uid()::text
        or parent_user_id = auth.uid()::text
        or auth_user_id = auth.uid()::text
        or (
            parent_email is not null
            and lower(parent_email) = lower(coalesce(auth.jwt() ->> 'email', ''))
        )
    )
    with check (
        user_id = auth.uid()::text
        or parent_user_id = auth.uid()::text
        or auth_user_id = auth.uid()::text
        or (
            parent_email is not null
            and lower(parent_email) = lower(coalesce(auth.jwt() ->> 'email', ''))
        )
    );

-- ───────────────────────── RPC: регистрация ребёнка ─────────────────────────
-- Клиент: ProfileSync.registerPendingProfile → rpc("register_child_profile")
-- security definer: INSERT выполняется от владельца функции и обходит RLS,
-- поэтому заявка создаётся даже с анонимной сессии ребёнка.
create or replace function public.register_child_profile(
    p_user_id      text,
    p_name         text,
    p_parent_email text,
    p_state_json   text
) returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid        text := auth.uid()::text;
    v_parent_uid text;
begin
    if v_uid is null then
        raise exception 'register_child_profile: нет auth.uid() — включите Anonymous Sign-Ins в Authentication → Providers'
            using errcode = '28000';
    end if;

    -- Ищем родителя по email среди зарегистрированных пользователей
    if coalesce(trim(p_parent_email), '') <> '' then
        select u.id::text into v_parent_uid
        from auth.users u
        where lower(u.email) = lower(trim(p_parent_email))
        limit 1;
    end if;

    insert into public.family_profiles
        (user_id, state_json, parent_user_id, parent_email, auth_user_id, status, state_version)
    values
        (p_user_id, p_state_json, v_parent_uid, nullif(lower(trim(p_parent_email)), ''), v_uid, 'pending', 0)
    on conflict (user_id) do update
        set state_json     = excluded.state_json,
            parent_user_id = coalesce(excluded.parent_user_id, public.family_profiles.parent_user_id),
            parent_email   = coalesce(excluded.parent_email,   public.family_profiles.parent_email),
            auth_user_id   = excluded.auth_user_id,
            updated_at     = now()
        where public.family_profiles.auth_user_id is null
           or public.family_profiles.auth_user_id = v_uid;
end $$;

-- ─────────────────── RPC: сохранение состояния с версией ────────────────────
-- Клиент: ProfileSync.pushChildProfile → rpc("save_profile_state"),
-- ожидает объект { success, current_version, actual_state }.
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
    v_row public.family_profiles;
    v_uid text := auth.uid()::text;
begin
    select * into v_row from public.family_profiles where user_id = p_user_id;

    -- Строки нет — создаём (первый push профиля)
    if not found then
        insert into public.family_profiles
            (user_id, state_json, parent_user_id, auth_user_id, status, state_version)
        values
            (p_user_id, p_new_state, v_uid, v_uid, 'active', 1)
        returning * into v_row;
        return json_build_object(
            'success', true,
            'current_version', v_row.state_version,
            'actual_state', v_row.state_json
        );
    end if;

    -- Нет прав на строку — отдаём состояние сервера, клиент покажет конфликт
    if not (
        v_row.user_id = v_uid
        or v_row.parent_user_id = v_uid
        or v_row.auth_user_id = v_uid
    ) then
        return json_build_object(
            'success', false,
            'current_version', v_row.state_version,
            'actual_state', v_row.state_json
        );
    end if;

    -- Оптимистичная блокировка по state_version
    if p_expected_version = v_row.state_version then
        update public.family_profiles
           set state_json    = p_new_state,
               state_version = state_version + 1,
               updated_at    = now()
         where user_id = p_user_id
        returning * into v_row;

        return json_build_object(
            'success', true,
            'current_version', v_row.state_version,
            'actual_state', v_row.state_json
        );
    end if;

    return json_build_object(
        'success', false,
        'current_version', v_row.state_version,
        'actual_state', v_row.state_json
    );
end $$;

-- ────────────────── RPC: одобрение заявки родителем ─────────────────────────
-- Клиент: AdminViewModel.approveRequest → rpc("approve_child_profile") → boolean
create or replace function public.approve_child_profile(p_target_user_id text)
returns boolean
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid   text := auth.uid()::text;
    v_email text := lower(coalesce(auth.jwt() ->> 'email', ''));
    v_ok    boolean := false;
begin
    if v_uid is null then
        return false;
    end if;

    update public.family_profiles
       set status         = 'active',
           parent_user_id = v_uid,
           updated_at     = now()
     where user_id = p_target_user_id
       -- заявка должна быть адресована именно этому родителю
       and (parent_email is null or lower(parent_email) = v_email)
    returning true into v_ok;

    return coalesce(v_ok, false);
end $$;

-- ───────────────────── RPC: вход ребёнка по PIN ─────────────────────────────
-- Клиент: AuthRepository.findChildProfile → rpc("verify_child_login")
-- ожидает массив строк { user_id, state_json }.
-- PIN дополнительно сверяется на клиенте (PinHasher.matches).
create or replace function public.verify_child_login(
    p_email text,
    p_name  text,
    p_pin   text
) returns table (user_id text, state_json text)
language sql
security definer
set search_path = public
as $$
    select fp.user_id, fp.state_json
    from public.family_profiles fp
    where fp.status = 'active'
      and lower(coalesce(fp.parent_email, '')) = lower(trim(p_email))
      -- имя ищем в state_json: структура профиля описана в ChildProfileDto
      and fp.state_json ilike '%' || trim(p_name) || '%'
    limit 5;
$$;

-- ─────────────────── RPC: привязка ребёнка к родителю ───────────────────────
-- Клиент: AuthRepository.linkChildToParent → rpc("link_child_to_parent")
create or replace function public.link_child_to_parent(
    child_id     text,
    parent_email text
) returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_parent_uid text;
begin
    select u.id::text into v_parent_uid
    from auth.users u
    where lower(u.email) = lower(trim(parent_email))
    limit 1;

    if v_parent_uid is null then
        return;
    end if;

    update public.family_profiles
       set parent_user_id = v_parent_uid,
           parent_email   = lower(trim(parent_email)),
           updated_at     = now()
     where user_id = child_id;
end $$;

-- ──────────────────────────── Права на RPC ─────────────────────────────────
revoke all on function public.register_child_profile(text, text, text, text) from public;
revoke all on function public.save_profile_state(text, text, bigint)           from public;
revoke all on function public.approve_child_profile(text)                       from public;
revoke all on function public.verify_child_login(text, text, text)              from public;
revoke all on function public.link_child_to_parent(text, text)                  from public;

grant execute on function public.register_child_profile(text, text, text, text) to authenticated;
grant execute on function public.save_profile_state(text, text, bigint)           to authenticated;
grant execute on function public.approve_child_profile(text)                      to authenticated;
grant execute on function public.verify_child_login(text, text, text)             to authenticated;
grant execute on function public.link_child_to_parent(text, text)                 to authenticated;

-- Сброс кэша схемы PostgREST, чтобы новые функции стали видны сразу
notify pgrst, 'reload schema';

-- ============================================================================
-- ВАЖНО: в Authentication → Providers должен быть включён Anonymous Sign-Ins,
-- иначе register_child_profile упадёт с «нет auth.uid()» (errcode 28000).
-- ============================================================================
