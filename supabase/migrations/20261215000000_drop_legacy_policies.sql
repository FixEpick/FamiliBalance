-- ============================================================
-- FamiliBalance: удаление дубликатов RLS-политик family_profiles
--
-- ПРОБЛЕМА:
--   Устаревший supabase/schema.sql создавал политики с именами
--   family_profiles_select / _insert / _update. Актуальные политики из
--   20261127000000_family_profiles_rls.sql называются *_own.
--   В PostgreSQL политики объединяются по ИЛИ, поэтому «широкие» версии
--   ослабляли актуальные: например, family_profiles_insert разрешала
--   вставку строки с любым user_id, если parent_email совпадал с email
--   в JWT (предсказуемые id вида user_<epoch_ms> → сквоттинг профиля).
--
-- ЧТО ДЕЛАЕМ:
--   Оставляем только *_own (select/insert/update/delete). Проверено, что
--   все легальные пути клиента покрываются:
--     * родитель создаёт ребёнка      → parent_user_id = его uid  (insert_own)
--     * регистрация ребёнка по email  → RPC register_child_profile
--                                       (security definer, RLS не нужен)
--     * запись состояния ребёнка      → auth_user_id = его uid    (update_own)
--
-- ОТКАТ (если понадобится вернуть прежнее поведение):
--   create policy family_profiles_select on public.family_profiles
--       for select to authenticated using (true);   -- ВРЕМЕННО, небезопасно
--   ... и так далее точечно по необходимости.
--
-- Идемпотентно.
-- ============================================================

drop policy if exists family_profiles_select on public.family_profiles;
drop policy if exists family_profiles_insert on public.family_profiles;
drop policy if exists family_profiles_update on public.family_profiles;

-- Сброс кэша схемы PostgREST
notify pgrst, 'reload schema';

-- Контроль: должны остаться ровно четыре политики *_own.
--   select / insert / update / delete
select policyname, cmd
  from pg_policies
 where schemaname = 'public'
   and tablename = 'family_profiles'
 order by policyname;
