-- ============================================================
-- FamiliBalance: приватный бакет quest-photos (SEC-15)
--
-- ПРОБЛЕМА:
--   Бакет был public=true, а клиент хранил в профиле ПОЛНЫЙ публичный URL
--   (closetPhotoUrl / roomPhotoUrl / diaryPhotoUrl / bonusQuests[].photoUrl /
--   customQuests[].photoUrl). Любой, получивший ссылку, видел фото ребёнка
--   бессрочно; перебор/утечка логов = утечка фотографий.
--
-- ЧТО ДЕЛАЕМ:
--   1. Переводим уже сохранённые значения из публичного URL в ПУТЬ
--      (<childId>/quest_*.jpg) — новый клиент подписывает ссылку при показе.
--   2. Закрываем бакет (public = false).
--   3. Чтение — только владельцу папки (родитель / устройство ребёнка),
--      иначе авторизованный пользователь мог бы листить чужие фото.
--
-- ВАЖНО: клиент умеет работать с ОБОИМИ форматами
--   (PhotoStorage.toStoragePath/resolvePhotoUrl), поэтому шаг безопасен
--   для профилей, где остались старые URL.
--
-- Идемпотентно.
-- ============================================================

-- ── 1. state_json: публичный URL → путь внутри бакета ──────────────────────
-- Триггер trg_family_profiles_version отвергает UPDATE, если версия внутри
-- state_json не выросла, поэтому вместе с заменой URL увеличиваем stateVersion.
-- Такой UPDATE проходит штатной проверкой и одновременно сообщает клиентам,
-- что состояние на сервере новее (они подтянут пути при следующем pull).
-- set_config('session_replication_role') здесь нельзя: нужен superuser.
update public.family_profiles
   set state_json = (
           regexp_replace(
               state_json,
               'https?://[^"]*/storage/v1/object/public/quest-photos/',
               '',
               'g'
           )::jsonb
           || jsonb_build_object(
                  'stateVersion',
                  coalesce((state_json::jsonb ->> 'stateVersion')::bigint, 0) + 1
              )
       )::text,
       updated_at = now()
 where state_json like '%/storage/v1/object/public/quest-photos/%';

-- ── 2. Бакет закрываем ─────────────────────────────────────────────────────
update storage.buckets
   set public = false
 where id = 'quest-photos';

-- ── 3. Чтение — только своё (как insert/update/delete) ─────────────────────
drop policy if exists quest_photos_read on storage.objects;

create policy quest_photos_read
    on storage.objects for select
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

notify pgrst, 'reload schema';

-- Контроль:
--   select id, public from storage.buckets where id = 'quest-photos';  -- f
--   select policyname, cmd from pg_policies
--    where schemaname = 'storage' and tablename = 'objects'
--      and policyname like 'quest_photos%';
select id, public from storage.buckets where id = 'quest-photos';
