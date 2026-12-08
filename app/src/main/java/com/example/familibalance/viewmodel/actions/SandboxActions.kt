package com.example.familibalance.viewmodel.actions

import com.example.familibalance.MainViewModel
import com.example.familibalance.data.model.HistoryData
import com.example.familibalance.data.model.HistoryType
import com.example.familibalance.data.storage.AppSharedState
import com.example.familibalance.util.GamificationEngine
import com.example.familibalance.util.SandboxProfile
import com.example.familibalance.util.getCurrentDateString
import com.example.familibalance.util.getCurrentTimeString

/**
 * Действия «Пульта тестирования» — работают ТОЛЬКО с профилем
 * isSandbox == true и никогда не уходят в Supabase
 * (pushChildProfile пропускает sandbox в FamilyRepositoryImpl).
 */

/** Создаёт или сбрасывает встроенный тестовый профиль и выбирает его. */
fun MainViewModel.createOrResetSandboxChild() {
    val existing = familyRepository.getChild(SandboxProfile.SANDBOX_CHILD_ID)
    val sandbox = SandboxProfile.createOrReset(existing)
    updateChildProfile(sandbox)
    selectChild(sandbox.id)
}

/** +N XP с корректным пересчётом уровня и ранга (GamificationEngine.applyXp). */
fun MainViewModel.sandboxAddXp(userId: String, xpAmount: Int) {
    if (xpAmount <= 0) return
    val profile = familyRepository.getChild(userId) ?: return
    if (!profile.isSandbox) return
    val outcome = GamificationEngine.applyXp(profile.xp, profile.level, xpAmount)
    updateChildProfile(profile.copy(xp = outcome.newXp, level = outcome.newLevel))
}

/** +N уровней напрямую (XP внутри уровня не трогаем). */
fun MainViewModel.sandboxAddLevels(userId: String, levels: Int) {
    if (levels <= 0) return
    val profile = familyRepository.getChild(userId) ?: return
    if (!profile.isSandbox) return
    updateChildProfile(
        profile.copy(level = (profile.level + levels).coerceIn(1, 999))
    )
}

/** Сброс уровня и XP на стартовые (1 ур., 0 XP). */
fun MainViewModel.sandboxResetLevel(userId: String) {
    val profile = familyRepository.getChild(userId) ?: return
    if (!profile.isSandbox) return
    updateChildProfile(profile.copy(level = 1, xp = 0L))
}

/**
 * +N монет на баланс. Деньги идут через денежную запись истории
 * (amountValue), поэтому derivedBalance = balanceBase + Σ amountValue
 * корректно учитывает начисление без ручной правки balanceBase.
 */
fun MainViewModel.sandboxAddMoney(userId: String, amount: Int) {
    if (amount <= 0) return
    val profile = familyRepository.getChild(userId) ?: return
    if (!profile.isSandbox) return
    val entry = HistoryData(
        title = "Тестовое пополнение",
        time = getCurrentTimeString(),
        date = getCurrentDateString(),
        amount = "+$amount ₽",
        isIncome = true,
        category = "Бонусы",
        type = HistoryType.ADMIN_REWARD,
        amountValue = amount,
        arg = "sandbox"
    )
    updateChildProfile(
        profile.copy(historyItems = listOf(entry) + profile.historyItems)
    )
}

/**
 * Удаляет тестовый профиль: только локально (в облаке его нет),
 * выбранный ребёнок переключается на первого оставшегося.
 */
fun MainViewModel.deleteSandboxChild(childId: String) {
    val child = familyRepository.getChild(childId) ?: return
    if (!child.isSandbox) return
    AppSharedState.write {
        AppSharedState.removeChild(childId)
        if (AppSharedState.selectedChildId == childId) {
            AppSharedState.selectedChildId =
                AppSharedState.children.keys.firstOrNull() ?: ""
        }
    }
    familyRepository.saveLocal()
    emitFamilyState()
}
