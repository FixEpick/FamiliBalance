package com.example.familibalance.viewmodel.actions

import android.app.Application
import androidx.lifecycle.viewModelScope
import com.example.familibalance.MainViewModel
import com.example.familibalance.*
import com.example.familibalance.data.model.*
import com.example.familibalance.data.push.PushNotifier
import com.example.familibalance.data.storage.*
import com.example.familibalance.data.supabase.SupabaseManager
import com.example.familibalance.util.*
import kotlinx.coroutines.launch

/** Админ одобряет квест (шкаф/комната/дневник): статус READY_TO_CLAIM. */
fun MainViewModel.adminApproveQuest(userId: String, questType: String) {
    if (!tryStartProcessingAction()) return
    try {
    val profile = familyRepository.getChild(userId) ?: return
    // Дневник одобряется только через applyDiaryGrades — он сохраняет
    // разбивку оценок (diaryCount*). Generic-approve без оценок дал бы
    // READY_TO_CLAIM с diaryApprovedReward=100 и пустой историей — блокируем.
    if (questType.lowercase() in listOf("diary", "дневник", "итоги") &&
        profile.diaryCount5 + profile.diaryCount4 +
        profile.diaryCount3 + profile.diaryCount2 == 0
    ) return
    val photoUrlToDelete = when (questType.lowercase()) {
        "closet", "шкаф" -> profile.closetPhotoUrl
        "room", "комната" -> profile.roomPhotoUrl
        "diary", "дневник", "итоги" -> profile.diaryPhotoUrl
        else -> null
    }
    val (approvedTitle, approvedReward) = when (questType.lowercase()) {
        "closet", "шкаф" -> profile.wardrobeTitle to profile.wardrobeReward
        "room", "комната" -> profile.roomTitle to profile.roomReward
        "diary", "дневник", "итоги" -> profile.diaryTitle to profile.diaryApprovedReward
        else -> null to 0
    }
    val updated = when (questType.lowercase()) {
        "closet", "шкаф" -> profile.copy(
            closetStatus = QuestStatus.READY_TO_CLAIM,
            closetComment = "",
            closetPhotoUrl = null,
            closetRejectReason = null
        )
        "room", "комната" -> profile.copy(
            roomStatus = QuestStatus.READY_TO_CLAIM,
            roomComment = "",
            roomPhotoUrl = null,
            roomRejectReason = null
        )
        "diary", "дневник", "итоги" -> profile.copy(
            diaryStatus = QuestStatus.READY_TO_CLAIM,
            diaryComment = "",
            diaryPhotoUrl = null,
            diaryRejectReason = null
        )
        else -> profile
    }
    updateChildProfile(updated)
    if (approvedTitle != null) {
        PushNotifier.questApproved(userId, approvedTitle, approvedReward, RewardCurrency.symbolOf(profile.rewardCurrency))
    }
    if (!photoUrlToDelete.isNullOrBlank()) {
        PhotoStorage.deleteLocalFileIfPresent(getApplication(), photoUrlToDelete)
        viewModelScope.launch { SupabaseManager.deleteQuestPhoto(photoUrlToDelete) }
    }
    } finally {
        endProcessingAction()
    }
}

/** Сумма штрафа за обман при отклонении задания родителем. */
private const val CHEAT_FINE_AMOUNT = 100

/**
 * Причина отклонения со штрафом за обман: если родитель не ввёл
 * свой текст — подставляется понятная для ребёнка дефолтная причина.
 */
private fun MainViewModel.cheatRejectReason(reason: String): String =
    reason.ifBlank {
        getApplication<Application>().getString(R.string.admin_reject_reason_cheat)
    }

/** Админ отклоняет квест (шкаф/комната/дневник): статус AVAILABLE + удаление фото. Запись в историю не добавляется — отклонение не является операцией со средствами. При [withCheatPenalty] дополнительно списывается штраф за обман (сбрасывает серию без штрафов). */
fun MainViewModel.adminRejectQuest(userId: String, questType: String, reason: String, withCheatPenalty: Boolean = false) {
    val profile = familyRepository.getChild(userId) ?: return
    val effectiveReason = if (withCheatPenalty) cheatRejectReason(reason) else reason
    val photoUrlToDelete = when (questType.lowercase()) {
        "closet", "шкаф" -> profile.closetPhotoUrl
        "room", "комната" -> profile.roomPhotoUrl
        "diary", "дневник", "итоги" -> profile.diaryPhotoUrl
        else -> null
    }
    val (rejectedTitle, _) = when (questType.lowercase()) {
        "closet", "шкаф" -> profile.wardrobeTitle to profile.wardrobeReward
        "room", "комната" -> profile.roomTitle to profile.roomReward
        "diary", "дневник", "итоги" -> profile.diaryTitle to profile.diaryApprovedReward
        else -> null to 0
    }
    val updated = when (questType.lowercase()) {
        "closet", "шкаф" -> profile.copy(
            closetStatus = QuestStatus.AVAILABLE,
            closetComment = "",
            closetPhotoUrl = null,
            closetRejectReason = effectiveReason
        )
        "room", "комната" -> profile.copy(
            roomStatus = QuestStatus.AVAILABLE,
            roomComment = "",
            roomPhotoUrl = null,
            roomRejectReason = effectiveReason
        )
        "diary", "дневник", "итоги" -> profile.copy(
            diaryStatus = QuestStatus.AVAILABLE,
            diaryComment = "",
            diaryPhotoUrl = null,
            diaryRejectReason = effectiveReason,
            diaryCount5 = 0,
            diaryCount4 = 0,
            diaryCount3 = 0,
            diaryCount2 = 0
        )
        else -> profile
    }
    updateChildProfile(updated)
    if (rejectedTitle != null) {
        PushNotifier.questRejected(userId, rejectedTitle, effectiveReason)
    }
    if (!photoUrlToDelete.isNullOrBlank()) {
        PhotoStorage.deleteLocalFileIfPresent(getApplication(), photoUrlToDelete)
        viewModelScope.launch { SupabaseManager.deleteQuestPhoto(photoUrlToDelete) }
    }
    // Штраф за обман: -100 ₽ в историю + сброс серии без штрафов
    // (applyFineInternal обнуляет streakDays/lastStreakDate).
    if (withCheatPenalty) {
        applyFineInternal(userId, CHEAT_FINE_AMOUNT, effectiveReason)
    }
}

/**
 * Админ утверждает оценки дневника: статус READY_TO_CLAIM, оценки
 * сохраняются в профиле (diaryCount5/4/3/2). Баланс, история, fivesCount
 * и штрафы применяются только когда ребёнок нажмёт «Забрать»
 * (claimQuestReward → diary-ветка) — как у шкафа и комнаты.
 */
fun MainViewModel.applyDiaryGrades(childId: String, count5: Int, count4: Int, count3: Int, count2: Int) {
    if (!tryStartProcessingAction()) return
    try {
    val profile = familyRepository.getChild(childId) ?: return
    val c5 = count5.coerceAtLeast(0)
    val c4 = count4.coerceAtLeast(0)
    val c3 = count3.coerceAtLeast(0)
    val c2 = count2.coerceAtLeast(0)
    // Положительные оценки (5→baseDiaryFiveReward, 4→30) — в diaryApprovedReward;
    // штрафные (3, 2) применятся штрафами при получении награды.
    val netReward = profile.baseDiaryFiveReward * c5 + 30 * c4

    val photoUrlToDelete = profile.diaryPhotoUrl
    updateChildProfile(
        profile.copy(
            diaryStatus = QuestStatus.READY_TO_CLAIM,
            diaryComment = "",
            diaryPhotoUrl = null,
            diaryRejectReason = null,
            diaryApprovedReward = netReward,
            diaryCount5 = c5,
            diaryCount4 = c4,
            diaryCount3 = c3,
            diaryCount2 = c2
        )
    )
    PushNotifier.questApproved(childId, profile.diaryTitle, netReward, RewardCurrency.symbolOf(profile.rewardCurrency))
    if (!photoUrlToDelete.isNullOrBlank()) {
        PhotoStorage.deleteLocalFileIfPresent(getApplication(), photoUrlToDelete)
        viewModelScope.launch { SupabaseManager.deleteQuestPhoto(photoUrlToDelete) }
    }
    } finally {
        endProcessingAction()
    }
}

/** Админ одобряет бонус-квест: READY_TO_CLAIM. История и баланс — при получении награды ребёнком. */
fun MainViewModel.adminApproveBonusQuest(userId: String, questId: String) {
    if (!tryStartProcessingAction()) return
    try {
    val profile = familyRepository.getChild(userId) ?: return
    val target = profile.bonusQuests.firstOrNull { it.id == questId } ?: return
    val photoUrlToDelete = target.photoUrl
    val updatedQuests = profile.bonusQuests.map { q ->
        if (q.id == questId) q.copy(status = QuestStatus.READY_TO_CLAIM, rejectReason = null, photoUrl = null) else q
    }
    updateChildProfile(profile.copy(bonusQuests = updatedQuests))
    PushNotifier.questApproved(userId, target.title, target.reward, RewardCurrency.symbolOf(profile.rewardCurrency))
    if (!photoUrlToDelete.isNullOrBlank()) {
        PhotoStorage.deleteLocalFileIfPresent(getApplication(), photoUrlToDelete)
        viewModelScope.launch { SupabaseManager.deleteQuestPhoto(photoUrlToDelete) }
    }
    } finally {
        endProcessingAction()
    }
}

/** Админ отклоняет бонус-квест: AVAILABLE + причина + удаление фото (без записи в историю). При [withCheatPenalty] — штраф за обман со сбросом серии. */
fun MainViewModel.adminRejectBonusQuest(userId: String, questId: String, reason: String, withCheatPenalty: Boolean = false) {
    val profile = familyRepository.getChild(userId) ?: return
    val target = profile.bonusQuests.firstOrNull { it.id == questId } ?: return
    val effectiveReason = if (withCheatPenalty) cheatRejectReason(reason) else reason
    val photoUrlToDelete = target.photoUrl
    val updatedQuests = profile.bonusQuests.map { q ->
        if (q.id == questId) q.copy(status = QuestStatus.AVAILABLE, rejectReason = effectiveReason, photoUrl = null) else q
    }
    updateChildProfile(profile.copy(bonusQuests = updatedQuests))
    PushNotifier.questRejected(userId, target.title, effectiveReason)
    if (!photoUrlToDelete.isNullOrBlank()) {
        PhotoStorage.deleteLocalFileIfPresent(getApplication(), photoUrlToDelete)
        viewModelScope.launch { SupabaseManager.deleteQuestPhoto(photoUrlToDelete) }
    }
    if (withCheatPenalty) {
        applyFineInternal(userId, CHEAT_FINE_AMOUNT, effectiveReason)
    }
}

/** Админ одобряет кастомный квест: READY_TO_CLAIM. История и баланс — при получении награды ребёнком. */
fun MainViewModel.adminApproveCustomQuest(userId: String, questId: String) {
    if (!tryStartProcessingAction()) return
    try {
    val profile = familyRepository.getChild(userId) ?: return
    val target = profile.customQuests.firstOrNull { it.id == questId } ?: return
    val photoUrlToDelete = target.photoUrl
    val updatedQuests = profile.customQuests.map { q ->
        if (q.id == questId) q.copy(status = QuestStatus.READY_TO_CLAIM, rejectReason = null, photoUrl = null) else q
    }
    updateChildProfile(profile.copy(customQuests = updatedQuests))
    PushNotifier.questApproved(userId, target.title, target.reward, RewardCurrency.symbolOf(profile.rewardCurrency))
    if (!photoUrlToDelete.isNullOrBlank()) {
        PhotoStorage.deleteLocalFileIfPresent(getApplication(), photoUrlToDelete)
        viewModelScope.launch {
            SupabaseManager.deleteQuestPhoto(photoUrlToDelete)
        }
    }
    } finally {
        endProcessingAction()
    }
}

/** Админ отклоняет кастомный квест: AVAILABLE + причина + удаление фото (без записи в историю). При [withCheatPenalty] — штраф за обман со сбросом серии. */
fun MainViewModel.adminRejectCustomQuest(userId: String, questId: String, reason: String, withCheatPenalty: Boolean = false) {
    val profile = familyRepository.getChild(userId) ?: return
    val target = profile.customQuests.firstOrNull { it.id == questId } ?: return
    val effectiveReason = if (withCheatPenalty) cheatRejectReason(reason) else reason
    val photoUrlToDelete = target.photoUrl
    val updatedQuests = profile.customQuests.map { q ->
        if (q.id == questId) q.copy(status = QuestStatus.AVAILABLE, rejectReason = effectiveReason, photoUrl = null) else q
    }
    updateChildProfile(profile.copy(customQuests = updatedQuests))
    PushNotifier.questRejected(userId, target.title, effectiveReason)
    if (!photoUrlToDelete.isNullOrBlank()) {
        PhotoStorage.deleteLocalFileIfPresent(getApplication(), photoUrlToDelete)
        viewModelScope.launch {
            SupabaseManager.deleteQuestPhoto(photoUrlToDelete)
        }
    }
    if (withCheatPenalty) {
        applyFineInternal(userId, CHEAT_FINE_AMOUNT, effectiveReason)
    }
}

/** Админ одобряет честное признание. */
fun MainViewModel.adminApproveHonestAdmission(userId: String) {
    if (!tryStartProcessingAction()) return
    try {
        val profile = familyRepository.getChild(userId) ?: return
        val rawTokens = profile.honestyTokens + 1
        val addedShields = rawTokens / 3
        val newTokens = rawTokens % 3
        val newShields = profile.honestyShields + addedShields

        val shieldNotice = if (addedShields > 0) " (+1 🛡 Щит честности!)" else ""
        updateChildProfile(
            profile.copy(
                honestAdmissionStatus = QuestStatus.APPROVED,
                honestyTokens = newTokens,
                honestyShields = newShields,
                historyItems = listOf(
                    HistoryData(
                        title = "Честное признание одобрено$shieldNotice",
                        time = getCurrentTimeString(),
                        date = getCurrentDateString(),
                        amount = "Скидка 50%",
                        isIncome = true,
                        category = "Достижения",
                        type = HistoryType.HONEST_APPROVED,
                        amountValue = null
                    )
                ) + profile.historyItems
            )
        )
    } finally {
        endProcessingAction()
    }
}

/** Админ отклоняет честное признание (без записи в историю — отклонение не операция со средствами). */
fun MainViewModel.adminRejectHonestAdmission(userId: String) {
    val profile = familyRepository.getChild(userId) ?: return
    updateChildProfile(
        profile.copy(honestAdmissionStatus = QuestStatus.AVAILABLE)
    )
    PushNotifier.honestAdmissionRejected(userId)
}

/** Админ удаляет встроенный квест (шкаф/комната/дневник). */
fun MainViewModel.deleteBuiltInQuest(userId: String, kind: String) {
    val profile = familyRepository.getChild(userId) ?: return
    val updated = when (kind) {
        "wardrobe", "closet", "шкаф" -> profile.copy(isWardrobeDeleted = true)
        "room", "комната" -> profile.copy(isRoomDeleted = true)
        "diary", "дневник" -> profile.copy(isDiaryDeleted = true)
        else -> profile
    }
    updateChildProfile(updated)
}

/** Админ редактирует встроенный квест (название/описание/награда). */
fun MainViewModel.updateBuiltInQuest(userId: String, kind: String, title: String, description: String, reward: Int) {
    val profile = familyRepository.getChild(userId) ?: return
    val updated = when (kind) {
        "wardrobe", "closet", "шкаф" -> profile.copy(
            wardrobeTitle = title,
            wardrobeDesc = description,
            wardrobeReward = reward,
            baseClosetReward = reward
        )
        "room", "комната" -> profile.copy(
            roomTitle = title,
            roomDesc = description,
            roomReward = reward,
            baseRoomReward = reward
        )
        "diary", "дневник" -> profile.copy(
            diaryTitle = title,
            diaryDesc = description
        )
        else -> profile
    }
    updateChildProfile(updated)
}

/** Админ меняет частоту встроенного квеста (шкаф/комната/дневник): DAILY / WEEKLY. */
fun MainViewModel.updateBuiltInQuestFrequency(userId: String, kind: String, frequency: QuestFrequency) {
    val profile = familyRepository.getChild(userId) ?: return
    val updated = when (kind) {
        "wardrobe", "closet", "шкаф" -> profile.copy(wardrobeFrequency = frequency)
        "room", "комната" -> profile.copy(roomFrequency = frequency)
        "diary", "дневник" -> profile.copy(diaryFrequency = frequency)
        else -> profile
    }
    updateChildProfile(updated)
}

/** Админ включает/выключает обязательный фотоотчёт для встроенного квеста. */
fun MainViewModel.updateBuiltInQuestPhotoRequirement(userId: String, kind: String, requiresPhoto: Boolean) {
    val profile = familyRepository.getChild(userId) ?: return
    val updated = when (kind) {
        "wardrobe", "closet", "шкаф" -> profile.copy(wardrobeRequiresPhoto = requiresPhoto)
        "room", "комната" -> profile.copy(roomRequiresPhoto = requiresPhoto)
        "diary", "дневник" -> profile.copy(diaryRequiresPhoto = requiresPhoto)
        else -> profile
    }
    updateChildProfile(updated)
}
