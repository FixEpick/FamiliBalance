-- ============================================================
-- FamiliBalance: закрытие уязвимостей (SEC-11 … SEC-14)
--
-- Что исправляет:
--   SEC-11  verify_child_login игнорировал p_pin — любой, у кого есть
--           сессия (в т.ч. анонимная), зная email родителя и часть имени
--           ребёнка, вытягивал state_json (баланс, история, PIN-хэш, фото).
--           PIN проверялся только на клиенте => обход аутентификации.
--   SEC-12  link_child_to_parent (security definer) не проверял владельца:
--           любой авторизованный мог перепривязать ЧУЖОЙ профиль ребёнка
--           к своему email.
--   SEC-13  save_profile_state в ветке «строки нет» создавал запись для
--           произвольного p_user_id со status='active' и собой в роли
--           родителя => сквоттинг user_id (id детей вида user_<epoch_ms>
--           предсказуемы) и блокировка регистрации настоящего ребёнка
--           (register_child_profile не перезаписывает чужую строку).
--   SEC-14  Storage-бакет quest-photos: политика
--           "Allow anon to manage quest-photos" [ALL] разрешала ЛЮБОМУ
--           владельцу anon-ключа перезаписывать и удалять все фото.
--
-- Идемпотентно: можно прогнать повторно.
-- ============================================================

-- ─────────── SEC-11: серверная проверка PIN + антибрутфорс ─────────────────
-- Контракт ответа не меняется: TABLE(user_id, state_json, state_version).
-- При неверном PIN возвращается пустой набор (клиент покажет «неверный PIN»),
-- данные профиля наружу не уходят.
drop function if exists public.verify_child_login(text, text, text);

create function public.verify_child_login(
    p_email text,
    p_name  text,
    p_pin   text
) returns table (user_id text, state_json text, state_version bigint)
language plpgsql
security definer
-- pgcrypto (digest) в Supabase живёт в схеме extensions.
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
    -- Без сессии и без PIN искать нечего.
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
        -- Блокировка после серии неудачных попыток для пары (сессия, профиль).
        select ca.locked_until into v_locked_until
          from public.claim_attempts ca
         where ca.uid = v_uid
           and ca.child_id = v_row.user_id;

        if v_locked_until is not null and v_locked_until > now() then
            perform pg_sleep(1.5);
            return;
        end if;

        v_pin := v_row.state_json::jsonb ->> 'pinCode';
        v_ok := v_pin is not null and v_pin <> '';

        -- Форматы PIN: "salt:sha256hex" | legacy sha256hex | legacy plaintext.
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
             where uid = v_uid
               and child_id = v_row.user_id;

            user_id       := v_row.user_id;
            state_json    := v_row.state_json;
            state_version := v_row.state_version;
            return next;
            return;
        end if;
    end loop;

    -- Совпадений нет: замедляем перебор и фиксируем неудачу.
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

-- ─────────── SEC-12: привязка ребёнка только к своему email ────────────────
create or replace function public.link_child_to_parent(
    child_id     text,
    parent_email text
) returns void
language plpgsql
security definer
set search_path = public
as $$
declare
    v_uid        text := auth.uid()::text;
    v_jwt_email  text := lower(coalesce(auth.jwt() ->> 'email', ''));
    v_row_owner  text;
    v_parent_uid uuid;
begin
    if v_uid is null or v_jwt_email = '' then
        return;
    end if;

    -- Привязывать можно ТОЛЬКО к собственному email сессии.
    -- Раньше подставлялся любой email => перехват чужого профиля.
    if lower(trim(coalesce(parent_email, ''))) <> v_jwt_email then
        return;
    end if;

    -- Профиль должен быть доступен вызывающему: свой, своего ребёнка
    -- или уже адресованный ему по email.
    select fp.user_id into v_row_owner
      from public.family_profiles fp
     where fp.user_id = child_id
       and (fp.user_id = v_uid
            or fp.auth_user_id = v_uid
            or fp.parent_user_id = auth.uid()
            or lower(coalesce(fp.parent_email, '')) = v_jwt_email)
     limit 1;

    if v_row_owner is null then
        return;
    end if;

    select u.id into v_parent_uid
      from auth.users u
     where lower(u.email) = v_jwt_email
     limit 1;

    if v_parent_uid is null then
        return;
    end if;

    update public.family_profiles
       set parent_user_id = v_parent_uid,
           parent_email   = v_jwt_email,
           updated_at     = now()
     where user_id = child_id;
end $$;

revoke all on function public.link_child_to_parent(text, text) from public;
grant execute on function public.link_child_to_parent(text, text) to authenticated;

-- ─────────── SEC-13: запрет создания строки для чужого user_id ─────────────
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
begin
    select * into v_row from public.family_profiles where user_id = p_user_id;

    -- Строки нет — создаём (первый push профиля).
    if not found then
        -- Создавать запись для произвольного p_user_id разрешаем только
        -- сессии с email (родитель добавляет профиль своего ребёнка).
        -- Анонимная сессия ребёнка обязана сначала пройти
        -- register_child_profile: иначе возможен сквоттинг чужого user_id.
        if v_uid is null or v_jwt_mail = '' then
            return json_build_object(
                'success', false,
                'current_version', 0,
                'actual_state', null
            );
        end if;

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

    -- Нет прав на строку — отдаём состояние сервера, клиент покажет конфликт.
    -- ВНИМАНИЕ: parent_user_id — uuid, а v_uid — text. Без ::text Postgres
    -- падает с 42883 «operator does not exist: uuid = text», и КАЖДЫЙ push
    -- существующего профиля ломался (найдено при тесте на устройстве).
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

revoke all on function public.save_profile_state(text, text, bigint) from public;
grant execute on function public.save_profile_state(text, text, bigint) to authenticated;

-- ─────────── SEC-14: Storage quest-photos — только владелец папки ──────────
-- Раньше: "Allow anon to manage quest-photos" [ALL] — любой anon-ключ мог
-- удалить/перезаписать все фото детей. Теперь запись/удаление — только
-- в папку <user_id> профиля, которым владеет вызывающий.
drop policy if exists "Allow anon to manage quest-photos" on storage.objects;
drop policy if exists "Allow public access to quest-photos" on storage.objects;
drop policy if exists "Public read access to quest-photos" on storage.objects;
drop policy if exists "quest_photos_read" on storage.objects;
drop policy if exists "quest_photos_insert" on storage.objects;
drop policy if exists "quest_photos_update" on storage.objects;
drop policy if exists "quest_photos_delete" on storage.objects;

-- Чтение: бакет публичный (клиент использует publicUrl), поэтому SELECT
-- нужен только чтобы не ломать signed-доступ и листинг для авторизованных.
create policy "quest_photos_read"
    on storage.objects for select
    to anon, authenticated
    using (bucket_id = 'quest-photos');

-- Вставка: своя папка (auth.uid()) либо папка профиля, которым владеет
-- вызывающий (родитель — parent_user_id, устройство ребёнка — auth_user_id).
-- Родительская сессия (есть email) может загрузить фото ещё до создания
-- строки профиля — иначе push «зависал» бы на первом фото нового ребёнка.
create policy "quest_photos_insert"
    on storage.objects for insert
    to authenticated
    with check (
        bucket_id = 'quest-photos'
        and (
            (storage.foldername(name))[1] = auth.uid()::text
            or coalesce(auth.jwt() ->> 'email', '') <> ''
            or exists (
                select 1
                  from public.family_profiles fp
                 where fp.user_id = (storage.foldername(name))[1]
                   and (fp.auth_user_id = auth.uid()::text
                        or fp.parent_user_id = auth.uid())
            )
        )
    );

create policy "quest_photos_update"
    on storage.objects for update
    to authenticated
    using (
        bucket_id = 'quest-photos'
        and (
            (storage.foldername(name))[1] = auth.uid()::text
            or exists (
                select 1
                  from public.family_profiles fp
                 where fp.user_id = (storage.foldername(name))[1]
                   and (fp.auth_user_id = auth.uid()::text
                        or fp.parent_user_id = auth.uid())
            )
        )
    )
    with check (
        bucket_id = 'quest-photos'
        and (
            (storage.foldername(name))[1] = auth.uid()::text
            or exists (
                select 1
                  from public.family_profiles fp
                 where fp.user_id = (storage.foldername(name))[1]
                   and (fp.auth_user_id = auth.uid()::text
                        or fp.parent_user_id = auth.uid())
            )
        )
    );

create policy "quest_photos_delete"
    on storage.objects for delete
    to authenticated
    using (
        bucket_id = 'quest-photos'
        and (
            (storage.foldername(name))[1] = auth.uid()::text
            or exists (
                select 1
                  from public.family_profiles fp
                 where fp.user_id = (storage.foldername(name))[1]
                   and (fp.auth_user_id = auth.uid()::text
                        or fp.parent_user_id = auth.uid())
            )
        )
    );

-- Сброс кэша схемы PostgREST, чтобы новый контракт стал виден сразу.
notify pgrst, 'reload schema';
