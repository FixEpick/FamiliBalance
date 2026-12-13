-- ============================================================
-- FamiliBalance: PIN-хэш вынесен из state_json в отдельную таблицу (SEC-16)
--
-- ПРОБЛЕМА:
--   pinCode (salt:sha256) лежал внутри state_json. Его получал любой клиент,
--   читающий профиль (RLS строчная, а не поколоночная), и он синкался в
--   облако вместе с остальным состоянием. 4-значный PIN + одиночный SHA-256
--   перебираются офлайн за 10 000 хэшей, а PIN — это ключ к
--   claim_child_profile (привязка устройства).
--
-- РЕШЕНИЕ:
--   Отдельная таблица child_pins с RLS БЕЗ политик и без грантов клиентам
--   (тот же приём, что у claim_attempts): читают и пишут только
--   security-definer функции. Клиент по-прежнему присылает новый PIN в
--   состоянии профиля — сервер сам переносит хэш в child_pins и вырезает
--   его из state_json, поэтому контракт клиента не меняется.
--
-- Идемпотентно.
-- ============================================================

-- ── 1. Таблица ─────────────────────────────────────────────────────────────
create table if not exists public.child_pins (
    user_id    text primary key
        references public.family_profiles (user_id) on delete cascade,
    pin_hash   text not null,
    updated_at timestamptz not null default now()
);

alter table public.child_pins enable row level security;
-- Политик нет → клиенты не видят таблицу. Дополнительно отзываем гранты,
-- которые Supabase по умолчанию выдаёт на новые таблицы в public.
revoke all on public.child_pins from anon;
revoke all on public.child_pins from authenticated;

-- ── 2. Бэкфилл: существующие PIN-хэши переносим из state_json ───────────────
insert into public.child_pins (user_id, pin_hash)
select fp.user_id, fp.state_json::jsonb ->> 'pinCode'
  from public.family_profiles fp
 where coalesce(fp.state_json::jsonb ->> 'pinCode', '') <> ''
on conflict (user_id) do update
   set pin_hash = excluded.pin_hash,
       updated_at = now();

-- ── 3. Убираем pinCode из state_json ───────────────────────────────────────
-- Вместе с удалением ключа поднимаем stateVersion: иначе версионный триггер
-- (trg_family_profiles_version) отклонит UPDATE.
update public.family_profiles
   set state_json = (
           (state_json::jsonb - 'pinCode')
           || jsonb_build_object(
                  'stateVersion',
                  coalesce((state_json::jsonb ->> 'stateVersion')::bigint, 0) + 1
              )
       )::text,
       updated_at = now()
 where state_json::jsonb ? 'pinCode';

-- ── 4. verify_child_login: PIN сверяется по child_pins ─────────────────────
drop function if exists public.verify_child_login(text, text, text);

create function public.verify_child_login(
    p_email text,
    p_name  text,
    p_pin   text
) returns table (user_id text, state_json text, state_version bigint)
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_uid          text := auth.uid()::text;
    v_row          public.family_profiles;
    v_pin          text;
    v_salt         text;
    v_hash         text;
    v_ok           boolean;
    v_locked_until timestamptz;
begin
    if v_uid is null or coalesce(trim(p_pin), '') = '' then
        return;
    end if;

    for v_row in
        select fp.*
          from public.family_profiles fp
         where fp.status = 'active'
           and lower(coalesce(fp.parent_email, '')) = lower(trim(p_email))
           and fp.state_json ilike '%' || trim(p_name) || '%'
         limit 5
    loop
        select ca.locked_until into v_locked_until
          from public.claim_attempts ca
         where ca.uid = v_uid
           and ca.child_id = v_row.user_id;

        if v_locked_until is not null and v_locked_until > now() then
            perform pg_sleep(1.5);
            return;
        end if;

        -- PIN берём из child_pins; fallback на legacy state_json.
        select cp.pin_hash into v_pin
          from public.child_pins cp
         where cp.user_id = v_row.user_id;
        if v_pin is null then
            v_pin := v_row.state_json::jsonb ->> 'pinCode';
        end if;

        v_ok := v_pin is not null and v_pin <> '';

        if v_ok then
            if position(':' in v_pin) > 0 then
                v_salt := split_part(v_pin, ':', 1);
                v_hash := split_part(v_pin, ':', 2);
                v_ok := encode(digest(v_salt || ':' || p_pin, 'sha256'), 'hex') = v_hash;
            else
                v_ok := encode(digest(p_pin, 'sha256'), 'hex') = v_pin
                    or p_pin = v_pin;
            end if;
        end if;

        if v_ok then
            delete from public.claim_attempts
             where uid = v_uid and child_id = v_row.user_id;

            user_id       := v_row.user_id;
            state_json    := v_row.state_json;
            state_version := v_row.state_version;
            return next;
            return;
        end if;
    end loop;

    perform pg_sleep(1.5);

    insert into public.claim_attempts (uid, child_id, attempts)
    select v_uid, fp.user_id, 1
      from public.family_profiles fp
     where fp.status = 'active'
       and lower(coalesce(fp.parent_email, '')) = lower(trim(p_email))
       and fp.state_json ilike '%' || trim(p_name) || '%'
    on conflict (uid, child_id) do update
       set attempts = claim_attempts.attempts + 1,
           locked_until = case
               when claim_attempts.attempts + 1 >= 5
               then now() + interval '15 minutes'
               else claim_attempts.locked_until
           end;

    return;
end $$;

revoke all on function public.verify_child_login(text, text, text) from public;
grant execute on function public.verify_child_login(text, text, text) to authenticated;

-- ── 5. claim_child_profile: PIN тоже из child_pins ─────────────────────────
create or replace function public.claim_child_profile(
    p_child_id     text,
    p_parent_email text,
    p_pin          text
) returns boolean
language plpgsql
security definer
set search_path = public, extensions
as $$
declare
    v_uid          text := auth.uid()::text;
    v_pin          text;
    v_parent_email text;
    v_salt         text;
    v_hash         text;
    v_ok           boolean;
    v_claimed      int;
    v_locked_until timestamptz;
begin
    if v_uid is null or p_pin is null or p_pin = '' then
        return false;
    end if;

    select locked_until into v_locked_until
      from public.claim_attempts
     where uid = v_uid and child_id = p_child_id;

    if v_locked_until is not null and v_locked_until > now() then
        perform pg_sleep(1.5);
        return false;
    end if;

    select cp.pin_hash into v_pin
      from public.child_pins cp
     where cp.user_id = p_child_id;

    select lower(coalesce(parent_email, state_json::jsonb ->> 'parentEmail', ''))
      into v_parent_email
      from public.family_profiles
     where user_id = p_child_id;

    if v_pin is null then
        select state_json::jsonb ->> 'pinCode' into v_pin
          from public.family_profiles
         where user_id = p_child_id;
    end if;

    v_ok := v_pin is not null and v_pin <> ''
        and (p_parent_email is null or p_parent_email = ''
             or v_parent_email = lower(trim(p_parent_email)));

    if v_ok then
        if position(':' in v_pin) > 0 then
            v_salt := split_part(v_pin, ':', 1);
            v_hash := split_part(v_pin, ':', 2);
            v_ok := encode(digest(v_salt || ':' || p_pin, 'sha256'), 'hex') = v_hash;
        else
            v_ok := encode(digest(p_pin, 'sha256'), 'hex') = v_pin
                or p_pin = v_pin;
        end if;
    end if;

    if not v_ok then
        perform pg_sleep(1.5);
        insert into public.claim_attempts (uid, child_id, attempts)
        values (v_uid, p_child_id, 1)
        on conflict (uid, child_id) do update
          set attempts = claim_attempts.attempts + 1,
              locked_until = case
                  when claim_attempts.attempts + 1 >= 5
                  then now() + interval '15 minutes'
                  else claim_attempts.locked_until
              end;
        return false;
    end if;

    update public.family_profiles
       set auth_user_id = v_uid
     where user_id = p_child_id;

    get diagnostics v_claimed = row_count;
    if v_claimed > 0 then
        delete from public.claim_attempts
         where uid = v_uid and child_id = p_child_id;
    end if;
    return v_claimed > 0;
end $$;

revoke all on function public.claim_child_profile(text, text, text) from public;
grant execute on function public.claim_child_profile(text, text, text) to authenticated;

-- ── 6. save_profile_state: PIN переносим в child_pins и вырезаем из JSON ────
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
                'success', false, 'current_version', 0, 'actual_state', null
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
            'current_version', v_row.state_version,
            'actual_state', v_row.state_json
        );
    end if;

    -- Нет прав на строку — отдаём состояние сервера, клиент покажет конфликт.
    -- parent_user_id — uuid, v_uid — text: без ::text Postgres падает с 42883.
    if not (
        v_row.user_id = v_uid
        or v_row.parent_user_id::text = v_uid
        or v_row.auth_user_id = v_uid
    ) then
        return json_build_object(
            'success', false,
            'current_version', v_row.state_version,
            'actual_state', v_row.state_json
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

revoke all on function public.save_profile_state(text, text, bigint) from public;
grant execute on function public.save_profile_state(text, text, bigint) to authenticated;

-- ── 7. register_child_profile: то же (PIN в child_pins, не в JSON) ──────────
-- В живой БД функция осталась с прежним типом возврата (void) от старого
-- schema.sql, поэтому create or replace невозможен — сначала drop.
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

    select u.id into v_parent
      from auth.users u
     where lower(u.email) = lower(trim(p_parent_email))
     limit 1;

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
        auth_user_id   = excluded.auth_user_id,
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
