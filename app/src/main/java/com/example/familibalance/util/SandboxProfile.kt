package com.example.familibalance.util

import com.example.familibalance.data.model.ChildProfileState

/**
 * Встроенный тестовый профиль («песочница», имя «Fix»): локальный
 * ребёнок с максимальным балансом. Никогда не синхронизируется
 * с Supabase (isSandbox → push пропускается в FamilyRepositoryImpl),
 * на главном экране показывает панель отладки «Пульт тестирования».
 *
 * Магазин стиля — как у нового профиля 1-го уровня: темы/аватары/рамки
 * открываются честно — покупкой за баланс или повышением уровня
 * через пульт (+1 ур., +10 ур.).
 */
object SandboxProfile {

    const val SANDBOX_CHILD_ID = "sandbox_child"
    const val SANDBOX_BALANCE = 999_999

    /**
     * Создаёт или сбрасывает песочный профиль до стартового состояния.
     * Если профиль уже существует — сохраняются только учётные поля
     * (parentUserId/authUserId/pinCode/parentEmail/deviceId/status),
     * всё остальное сбрасывается: баланс, уровень, история, квесты.
     */
    fun createOrReset(existing: ChildProfileState?): ChildProfileState = ChildProfileState(
        id = SANDBOX_CHILD_ID,
        name = "Fix",
        avatar = "CAT",
        balance = SANDBOX_BALANCE,
        isSandbox = true,
        parentUserId = existing?.parentUserId ?: "",
        authUserId = existing?.authUserId ?: "",
        pinCode = existing?.pinCode ?: "",
        parentEmail = existing?.parentEmail ?: "",
        deviceId = existing?.deviceId ?: "",
        status = existing?.status ?: "active"
    )
}
