-- ============================================================
-- FamiliBalance: перепривязка сессии ребёнка при входе по PIN
--
-- ПРОБЛЕМА (регресс синхронизации):
--   family_profiles.auth_user_id хранит uid анонимной сессии, созданной
--   при РЕГИСТРАЦИИ ребёнка. При каждом новом входе (после выхода,
--   переустановки, смены устройства) Supabase создаёт НОВУЮ анонимную
--   сессию с другим uid. После этого:
--     * save_profile_state() отклоняет запись (auth.uid() не совпадает
--       с auth_user_id) и возвращает success=false;
--     * RLS не даёт ни читать, ни обновлять строку;
--     * Realtime-подписка ребёнка не видит своих изменений.
--   Клиент видит это как «конфликт версий», хотя реальная причина —
--   потеря прав. Все изменения ребёнка остаются только на устройстве.
--
-- РЕШЕНИЕ:
--   1. claim_child_profile() уже проверяет PIN на сервере и обновляет
--      auth_user_id, но раньше сам отказывался трогать строку, занятую
--      другим uid. Условие убрано: доступ к профилю определяется ТОЛЬКО
--      корректным PIN (проверка sha256 + лимит попыток сохранены).
--   2. verify_child_login() теперь возвращает и state_version, чтобы
--      клиент сразу получал актуальную версию и не устраивал ложных
--      «конфликтов версий» после входа.
--
-- Скрипт идемпотентный: можно прогонять повторно.
-- ============================================================

-- ─────────────────── Перепривязка сессии по PIN ────────────────────────────
create or replace function public.claim_child_profile(
    p_child_id     text,
    p_parent_email text,
    p_pin          text
) returns boolean
language plpgsql
security definer
-- pgcrypto (digest) в Supabase живёт в схеме extensions, а не в public:
-- с search_path = public вызов падал с «function digest(text, unknown) does not exist».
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

    -- Защита от перебора: блокировка после серии неверных PIN.
    select locked_until into v_locked_until
      from public.claim_attempts
     where uid = v_uid and child_id = p_child_id;

    if v_locked_until is not null and v_locked_until > now() then
        perform pg_sleep(1.5);
        return false;
    end if;

    -- Берём pinCode и parentEmail из state_json профиля.
    -- Ограничение по auth_user_id снято намеренно: ребёнок мог войти
    -- с нового устройства/после выхода, и его сессия имеет другой uid.
    -- Единственный «ключ доступа» здесь — корректный PIN.
    select state_json::jsonb ->> 'pinCode',
           lower(coalesce(parent_email, state_json::jsonb ->> 'parentEmail', ''))
      into v_pin, v_parent_email
      from public.family_profiles
     where user_id = p_child_id;

    -- PIN обязателен; email сверяем, только если он передан.
    v_ok := v_pin is not null and v_pin <> ''
        and (p_parent_email is null or p_parent_email = ''
             or v_parent_email = lower(trim(p_parent_email)));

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

    -- Привязываем профиль к текущей сессии (state_json не меняется,
    -- поэтому триггер версии не срабатывает — это служебный UPDATE).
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

-- ───────────────── Вход ребёнка: + state_version в ответе ───────────────────
-- Меняется тип возвращаемой таблицы, поэтому сначала удаляем функцию.
drop function if exists public.verify_child_login(text, text, text);

create function public.verify_child_login(
    p_email text,
    p_name  text,
    p_pin   text
) returns table (user_id text, state_json text, state_version bigint)
language sql
security definer
set search_path = public
as $$
    select fp.user_id, fp.state_json, fp.state_version
    from public.family_profiles fp
    where fp.status = 'active'
      and lower(coalesce(fp.parent_email, '')) = lower(trim(p_email))
      and fp.state_json ilike '%' || trim(p_name) || '%'
    limit 5;
$$;

-- ───────────────────────────── Права на RPC ────────────────────────────────
revoke all on function public.claim_child_profile(text, text, text)  from public;
revoke all on function public.verify_child_login(text, text, text)   from public;

grant execute on function public.claim_child_profile(text, text, text) to authenticated;
grant execute on function public.verify_child_login(text, text, text)  to authenticated;

-- ─────────────── Удаление аккаунта: убрать свою строку ──────────────────
-- ПРОБЛЕМА: delete_my_account удалял только строки, где пользователь
-- РОДИТЕЛЬ (parent_user_id = uid), а собственная строка профиля (ребёнок
-- удаляет свой аккаунт) оставалась в облаке — «сиротский» профиль с данными.
create or replace function public.delete_my_account()
returns void
language plpgsql
security definer
set search_path = public, auth
as $$
declare
  v_uid uuid := auth.uid();
begin
  if v_uid is null then
    raise exception 'Not authenticated';
  end if;

  -- 1. Своя строка: профиль ребёнка (user_id = uid) или привязанный
  --    к этой сессии (auth_user_id = uid).
  delete from public.family_profiles
   where user_id = v_uid::text
      or auth_user_id = v_uid::text;

  -- 2. Если пользователь — родитель: удаляем профили его детей.
  delete from public.family_profiles
  where parent_user_id = v_uid;

  -- 3. Счётчики попыток подбора PIN этой сессии.
  delete from public.claim_attempts where uid = v_uid::text;

  -- 4. Удаление auth.users (Supabase поддерживает каскады).
  delete from auth.users where id = v_uid;
end $$;

revoke all on function public.delete_my_account() from public;
grant execute on function public.delete_my_account() to authenticated;

-- Сброс кэша схемы PostgREST, чтобы новый контракт стал виден сразу.
notify pgrst, 'reload schema';

-- ============================================================
-- КЛИЕНТ: после успешного verify_child_login и локальной сверки PIN
-- обязан вызвать claim_child_profile(user_id, parentEmail, pin).
-- Без этого запись ребёнка в облако будет отклоняться сервером.
-- ============================================================
