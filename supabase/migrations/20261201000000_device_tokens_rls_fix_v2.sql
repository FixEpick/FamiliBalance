-- Улучшенная RLS-миграция для device_tokens v2
-- Гарантирует отсутствие IDOR и защиту от утечки токенов.
-- Разрешает INSERT/UPDATE/DELETE только для:
-- 1) Родителя (user_id = auth.uid() при role='parent')
-- 2) Ребёнка (user_id принадлежит family_profiles с auth_user_id = auth.uid())

drop policy if exists "device_tokens_insert_own" on public.device_tokens;
drop policy if exists "device_tokens_update_own" on public.device_tokens;
drop policy if exists "device_tokens_delete_own" on public.device_tokens;

create policy "device_tokens_insert_own"
    on public.device_tokens for insert
    to authenticated
    with check (
        (role = 'parent' and user_id = auth.uid()::text)
        or
        (role = 'child' and user_id in (
            select user_id from public.family_profiles
            where auth_user_id = auth.uid()::text
        ))
    );

create policy "device_tokens_update_own"
    on public.device_tokens for update
    to authenticated
    using (
        (role = 'parent' and user_id = auth.uid()::text)
        or
        (role = 'child' and user_id in (
            select user_id from public.family_profiles
            where auth_user_id = auth.uid()::text
        ))
    )
    with check (
        (role = 'parent' and user_id = auth.uid()::text)
        or
        (role = 'child' and user_id in (
            select user_id from public.family_profiles
            where auth_user_id = auth.uid()::text
        ))
    );

create policy "device_tokens_delete_own"
    on public.device_tokens for delete
    to authenticated
    using (
        (role = 'parent' and user_id = auth.uid()::text)
        or
        (role = 'child' and user_id in (
            select user_id from public.family_profiles
            where auth_user_id = auth.uid()::text
        ))
    );
