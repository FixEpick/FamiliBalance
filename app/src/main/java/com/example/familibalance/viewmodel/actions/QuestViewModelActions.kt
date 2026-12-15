package com.example.familibalance.viewmodel.actions

import android.net.Uri
import android.util.Log
import androidx.lifecycle.viewModelScope
import com.example.familibalance.MainViewModel
import com.example.familibalance.*
import com.example.familibalance.data.model.*
import com.example.familibalance.data.push.PushNotifier
import com.example.familibalance.data.storage.*
import com.example.familibalance.data.supabase.SupabaseManager
import com.example.familibalance.feature.child.planDiaryFines
import com.example.familibalance.util.*
import com.example.familibalance.util.PhotoStorage
import kotlinx.coroutines.launch

private fun MainViewModel.clearQuestPhotoIfNeeded(profile: ChildProfileState, questType: String, photoUrl: String?) {
    if (photoUrl.isNullOrBlank()) {
        return
    }

    val childId = profile.id
    val photoUrlToDelete = photoUrl

    viewModelScope.launch {
        try {
            val deleted = SupabaseManager.deleteQuestPhoto(photoUrlToDelete)
            if (!deleted) {
                Log.w("MainViewModel", "Не удалось удалить фото квеста $questType для ребёнка $childId")
            }
        } catch (e: Exception) {
            Log.e("MainViewModel", "Ошибка при удалении фото квеста $questType: ${e.message}")
        }
    }
}

/** Ребёнок отправляет фото квеста (шкаф/комната/дневник) на проверку папе. */
fun MainViewModel.submitQuestForReview(userId: String, questType: String, photoUrl: String?, comment: String = "") {
    val profile = familyRepository.getChild(userId) ?: return
    // Отправить на проверку можно только доступный квест или обновить
    // фото уже отправленного (PENDING — пересъёмка из шторки ожидания).
    // READY_TO_CLAIM/CLAIMED блокируем: повторная отправка затирала бы
    // статус (в т.ч. одобрение админа) и фото.
    val currentStatus = when (questType.lowercase()) {
        "closet", "шкаф" -> profile.closetStatus
        "room", "комната" -> profile.roomStatus
        "diary", "дневник", "итоги" -> profile.diaryStatus
        else -> return
    }
    if (currentStatus != QuestStatus.AVAILABLE && currentStatus != QuestStatus.PENDING) return
    val persistedPhotoUrl = PhotoStorage.persistIfNeeded(getApplication(), photoUrl)
    val submittedDate = getCurrentDateString()
    val updated = when (questType.lowercase()) {
        "closet", "шкаф" -> profile.copy(
            closetStatus = QuestStatus.PENDING,
            closetRejectReason = null,
            closetPhotoUrl = persistedPhotoUrl,
            closetComment = comment.trim(),
            closetSubmittedDate = submittedDate
        )
        "room", "комната" -> profile.copy(
            roomStatus = QuestStatus.PENDING,
            roomRejectReason = null,
            roomPhotoUrl = persistedPhotoUrl,
            roomComment = comment.trim(),
            roomSubmittedDate = submittedDate
        )
        "diary", "дневник", "итоги" -> profile.copy(
            diaryStatus = QuestStatus.PENDING,
            diaryRejectReason = null,
            diaryPhotoUrl = persistedPhotoUrl,
            diaryComment = comment.trim(),
            diarySubmittedDate = submittedDate
        )
        else -> profile
    }
    updateChildProfile(updated)
    // Пуш родителю о новом фотоотчёте (только для валидных типов квестов).
    if (updated != profile) {
        val (reportTitle, reportReward) = when (questType.lowercase()) {
            "closet", "шкаф" -> profile.wardrobeTitle to profile.wardrobeReward
            "room", "комната" -> profile.roomTitle to profile.roomReward
            else -> profile.diaryTitle to profile.diaryApprovedReward
        }
        PushNotifier.photoReportSubmitted(profile.parentUserId, profile.name, reportTitle, reportReward, RewardCurrency.symbolOf(profile.rewardCurrency))
    }
}

/**
 * Ребёнок отменяет отправку квеста на проверку (из BottomSheet в истории).
 * questKey: "closet" | "room" | "diary" | "bonus:<id>" | "custom:<id>".
 * Статус возвращается в AVAILABLE, фото и причина отклонения очищаются.
 */
fun MainViewModel.cancelPendingQuest(userId: String, questKey: String) {
    val profile = familyRepository.getChild(userId) ?: return
    val key = questKey.lowercase()

    when {
        key.startsWith("bonus:") -> {
            val questId = key.removePrefix("bonus:")
            val photoUrlToDelete = profile.bonusQuests.firstOrNull { it.id == questId }?.photoUrl
            val updatedQuests = profile.bonusQuests.map { q ->
                if (q.id == questId && q.status == QuestStatus.PENDING) {
                    q.copy(status = QuestStatus.AVAILABLE, photoUrl = null, rejectReason = null)
                } else q
            }
            if (updatedQuests != profile.bonusQuests) {
                updateChildProfile(profile.copy(bonusQuests = updatedQuests))
                if (!photoUrlToDelete.isNullOrBlank()) {
                    PhotoStorage.deleteLocalFileIfPresent(getApplication(), photoUrlToDelete)
                    viewModelScope.launch { SupabaseManager.deleteQuestPhoto(photoUrlToDelete) }
                }
            }
        }
        key.startsWith("custom:") -> {
            val questId = key.removePrefix("custom:")
            val photoUrlToDelete = profile.customQuests.firstOrNull { it.id == questId }?.photoUrl
            val updatedQuests = profile.customQuests.map { q ->
                if (q.id == questId && q.status == QuestStatus.PENDING) {
                    q.copy(status = QuestStatus.AVAILABLE, photoUrl = null, rejectReason = null)
                } else q
            }
            if (updatedQuests != profile.customQuests) {
                updateChildProfile(profile.copy(customQuests = updatedQuests))
                if (!photoUrlToDelete.isNullOrBlank()) {
                    PhotoStorage.deleteLocalFileIfPresent(getApplication(), photoUrlToDelete)
                    viewModelScope.launch { SupabaseManager.deleteQuestPhoto(photoUrlToDelete) }
                }
            }
        }
        else -> {
            val photoUrlToDelete = when (key) {
                "closet", "шкаф" -> profile.closetPhotoUrl.takeIf { profile.closetStatus == QuestStatus.PENDING }
                "room", "комната" -> profile.roomPhotoUrl.takeIf { profile.roomStatus == QuestStatus.PENDING }
                "diary", "дневник", "итоги" -> profile.diaryPhotoUrl.takeIf { profile.diaryStatus == QuestStatus.PENDING }
                else -> null
            }
            val updated = when (key) {
                "closet", "шкаф" -> profile.copy(
                    closetStatus = QuestStatus.AVAILABLE,
                    closetPhotoUrl = null,
                    closetComment = "",
                    closetRejectReason = null
                )
                "room", "комната" -> profile.copy(
                    roomStatus = QuestStatus.AVAILABLE,
                    roomPhotoUrl = null,
                    roomComment = "",
                    roomRejectReason = null
                )
                "diary", "дневник", "итоги" -> profile.copy(
                    diaryStatus = QuestStatus.AVAILABLE,
                    diaryPhotoUrl = null,
                    diaryComment = "",
                    diaryRejectReason = null
                )
                else -> profile
            }
            if (updated != profile) {
                PhotoStorage.deleteLocalFileIfPresent(getApplication(), photoUrlToDelete)
                clearQuestPhotoIfNeeded(updated, key, photoUrlToDelete)
                updateChildProfile(updated)
            }
        }
    }
}

fun MainViewModel.claimQuestReward(userId: String, questType: String) {
    if (!tryStartProcessingAction()) return
    try {
    val profile = familyRepository.getChild(userId) ?: return
    var updated = profile
    var rewardAmount = 50
    var questTitle = ""
    // Для дневника записи в историю уже добавлены по каждой оценке
    // (gradeEntries) — сводная запись «Награда получена» не нужна,
    // иначе в истории появляется лишний дубль суммы.
    var addRewardHistoryEntry = true
    // Геймификация: тип квеста для базового XP (Шкаф/Комната/Дневник).
    var rewardKind: GamificationEngine.QuestKind? = null
    // Дневник: XP считается по оценкам (5 → +70, 4 → +45, 3/2 → 0),
    // а не плоским baseXp(DIARY). null — использовать базовый XP квеста.
    var rewardXpOverride: Int? = null
    when (questType.lowercase()) {
        "closet", "шкаф" -> {
            if (profile.closetStatus == QuestStatus.READY_TO_CLAIM) {
                updated = updated.copy(
                    closetStatus = QuestStatus.CLAIMED,
                    wardrobeCount = updated.wardrobeCount + 1
                )
                questTitle = "Фото шкафа"
                rewardAmount = profile.wardrobeReward
                rewardKind = GamificationEngine.QuestKind.CLOSET
            }
        }
        "room", "комната" -> {
            if (profile.roomStatus == QuestStatus.READY_TO_CLAIM) {
                updated = updated.copy(
                    roomStatus = QuestStatus.CLAIMED,
                    roomCount = updated.roomCount + 1
                )
                questTitle = "Фото комнаты"
                rewardAmount = profile.roomReward
                rewardKind = GamificationEngine.QuestKind.ROOM
            }
        }
        "diary", "дневник", "итоги" -> {
            if (profile.diaryStatus == QuestStatus.READY_TO_CLAIM) {
                updated = updated.copy(
                    diaryStatus = QuestStatus.CLAIMED,
                    diaryCount5 = 0,
                    diaryCount4 = 0,
                    diaryCount3 = 0,
                    diaryCount2 = 0,
                    fivesCount = updated.fivesCount + profile.diaryCount5
                )
                questTitle = "Итоги недели (Дневник)"
                rewardAmount = profile.diaryApprovedReward
                rewardKind = GamificationEngine.QuestKind.DIARY
                rewardXpOverride = profile.diaryCount5 * GamificationEngine.DIARY_GRADE5_XP +
                    profile.diaryCount4 * GamificationEngine.DIARY_GRADE4_XP
                addRewardHistoryEntry = false
            }
        }
    }
    // Финальный статус по frequency + дате отправки: если период уже
    // прошёл (забрали вчерашнее сегодня) — квест сразу снова AVAILABLE
    // («Выполнить» на новый цикл), иначе CLAIMED до ближайшего сброса.
    if (questTitle.isNotEmpty()) {
        val (freq, submitted) = when (questType.lowercase()) {
            "closet", "шкаф" -> profile.wardrobeFrequency to profile.closetSubmittedDate
            "room", "комната" -> profile.roomFrequency to profile.roomSubmittedDate
            else -> profile.diaryFrequency to profile.diarySubmittedDate
        }
        if (postClaimStatus(freq, submitted) == QuestStatus.AVAILABLE) {
            updated = when (questType.lowercase()) {
                "closet", "шкаф" -> updated.copy(
                    closetStatus = QuestStatus.AVAILABLE,
                    closetSubmittedDate = "",
                    closetPhotoUrl = null,
                    closetComment = "",
                    closetRejectReason = null
                )
                "room", "комната" -> updated.copy(
                    roomStatus = QuestStatus.AVAILABLE,
                    roomSubmittedDate = "",
                    roomPhotoUrl = null,
                    roomComment = "",
                    roomRejectReason = null
                )
                else -> updated.copy(
                    diaryStatus = QuestStatus.AVAILABLE,
                    diarySubmittedDate = "",
                    diaryPhotoUrl = null,
                    diaryComment = "",
                    diaryRejectReason = null
                )
            }
        }
    }
    if (questTitle.isNotEmpty() && rewardKind != null) {
        // Геймификация: множитель от уровня/серии, XP, возможный level-up.
        // Инвариант: balance += coins + coinBonus; история получает
        // QUEST_REWARD/DONE (coins) + REWARD_MULTIPLIER (дельта/инфо)
        // + LEVEL_UP (coinBonus) — сумма записей равна дельте баланса.
        val outcome = computeQuestReward(profile, rewardAmount, rewardKind, rewardXpOverride)
        // Недельный лимит заработка: монеты ограничиваются остатком лимита,
        // XP и level-up начисляются как обычно. Инвариант сохраняется —
        // в историю идёт фактически начисленная сумма (grantedCoins).
        val weeklyCap = applyWeeklyEarnLimit(profile, outcome.coins)
        val grantedCoins = weeklyCap.coins
        val time = getCurrentTimeString()
        val date = getCurrentDateString()
        val isDiary = rewardKind == GamificationEngine.QuestKind.DIARY
        // Дневник: одна сводная запись с итогом и расшифровкой (оценки,
        // штрафы, множитель). Множитель уходит в details, поэтому отдельная
        // запись REWARD_MULTIPLIER для дневника не нужна.
        val diaryPlan = if (isDiary) planDiaryFines(profile) else null
        val diaryEntry = if (isDiary) {
            buildDiaryHistoryEntry(
                profile = profile,
                grantedCoins = grantedCoins,
                baseReward = rewardAmount,
                multiplier = outcome.multiplier,
                time = time,
                date = date
            )
        } else null
        // Для одиночных квестов сумма уже в основной записи → дельта 0.
        val gamificationEntries = gamificationHistoryEntries(outcome, time, date, coinDelta = 0)
            .filterNot { isDiary && it.type == HistoryType.REWARD_MULTIPLIER }
        // Понятная пометка в истории, если лимит обрезал награду.
        val limitEntries = if (weeklyCap.capped) {
            listOf(
                HistoryData(
                    title = "Недельный лимит заработка",
                    time = time,
                    date = date,
                    amount = "",
                    isIncome = false,
                    category = "Бонусы",
                    type = HistoryType.WEEKLY_LIMIT,
                    arg = profile.weeklyEarnLimit.toString()
                )
            )
        } else emptyList()
        updated = updated.withGamification(outcome)
        // Дневник: штрафы за 3/2 уже сидят в diaryEntry одной суммой,
        // поэтому списываем их здесь же и гасим побочные эффекты штрафа
        // (щиты, скидка честного признания, сброс серии).
        if (diaryPlan != null) {
            updated = updated.copy(
                honestyShields = diaryPlan.shieldsLeft,
                honestAdmissionStatus = if (diaryPlan.discountUsed) {
                    QuestStatus.CLAIMED
                } else {
                    updated.honestAdmissionStatus
                },
                streakDays = if (diaryPlan.resetsStreak) 0 else updated.streakDays,
                lastStreakDate = if (diaryPlan.resetsStreak) "" else updated.lastStreakDate
            )
        }
        updated = updated.copy(
            balance = updated.balance + grantedCoins + outcome.levelUp.coinBonus -
                (diaryPlan?.total ?: 0)
        )
        if (addRewardHistoryEntry) {
            updated = updated.copy(
                historyItems = limitEntries + listOf(
                    HistoryData(
                        title = "Награда получена: $questTitle",
                        time = time,
                        date = date,
                        amount = "+$grantedCoins ₽",
                        isIncome = true,
                        category = "Квесты",
                        type = HistoryType.QUEST_REWARD,
                        amountValue = grantedCoins,
                        arg = questTitle
                    )
                ) + gamificationEntries + updated.historyItems
            )
        } else {
            updated = updated.copy(
                historyItems = limitEntries + listOfNotNull(diaryEntry) +
                    gamificationEntries + updated.historyItems
            )
        }
        // Бонусный сундук: шанс из настроек экономики (0% — не выпадает).
        // Монеты — отдельной записью BONUS_CHEST, XP — через applyXp
        // (с возможным level-up и его coinBonus) — инвариант
        // «дельта баланса = сумма истории» сохраняется.
        val chest = rollChest(profile)?.let { applyBonusChest(updated, it, time, date) }
        if (chest != null) {
            updated = updated.copy(
                balance = updated.balance + chest.balanceDelta,
                xp = chest.xp,
                level = chest.level,
                historyItems = chest.historyEntries + updated.historyItems
            )
        }
        updateChildProfile(updated)
        notifyLevelUp(outcome)
        if (chest != null) notifyBonusChest(chest)
        // Идеальный день: оба ежедневных квеста (шкаф + комната) заклеймлены сегодня.
        if (rewardKind == GamificationEngine.QuestKind.CLOSET ||
            rewardKind == GamificationEngine.QuestKind.ROOM
        ) {
            maybeAwardPerfectDay(userId)
        }
        // Штрафные оценки дневника уже учтены в сводной записи (diaryEntry)
        // и в балансе выше — отдельных FINE-записей больше не создаём.
    }
    } finally {
        endProcessingAction()
    }
}

fun MainViewModel.addBonusQuest(userId: String, title: String, reward: Int, description: String = "", requiresPhoto: Boolean = true) {
    val profile = familyRepository.getChild(userId) ?: return
    val newQuest = BonusQuest(
        title = title,
        reward = reward,
        description = description,
        status = QuestStatus.AVAILABLE,
        createdDate = getCurrentDateString(),
        requiresPhoto = requiresPhoto
    )
    updateChildProfile(profile.copy(bonusQuests = profile.bonusQuests + newQuest))
    PushNotifier.bonusQuestAdded(userId, title.trim(), reward, RewardCurrency.symbolOf(profile.rewardCurrency))
}

fun MainViewModel.submitBonusQuestByChild(userId: String, questId: String, photoUri: Uri?, comment: String) {
    val profile = familyRepository.getChild(userId) ?: return
    val persistedPhotoUrl = PhotoStorage.persistIfNeeded(getApplication(), photoUri?.toString())
    val updatedQuests = profile.bonusQuests.map { q ->
        if (q.id == questId && q.status == QuestStatus.AVAILABLE) {
            q.copy(
                status = QuestStatus.PENDING,
                rejectReason = null,
                photoUrl = persistedPhotoUrl ?: q.photoUrl,
                comment = comment
            )
        } else q
    }
    if (updatedQuests != profile.bonusQuests) {
        updateChildProfile(profile.copy(bonusQuests = updatedQuests))
        val bq = profile.bonusQuests.firstOrNull { it.id == questId }
        PushNotifier.photoReportSubmitted(
            profile.parentUserId, profile.name,
            bq?.title ?: "", bq?.reward ?: 0,
            RewardCurrency.symbolOf(profile.rewardCurrency)
        )
    }
}

fun MainViewModel.approveBonusQuest(userId: String, questId: String, customReward: Int? = null) {
    val profile = familyRepository.getChild(userId) ?: return
    val target = profile.bonusQuests.firstOrNull { it.id == questId } ?: return
    val finalReward = customReward ?: target.reward
    val photoUrlToDelete = target.photoUrl
    val updatedQuests = profile.bonusQuests.map { q ->
        if (q.id == questId) {
            q.copy(status = QuestStatus.READY_TO_CLAIM, rejectReason = null, reward = finalReward, photoUrl = null)
        } else q
    }
    updateChildProfile(profile.copy(bonusQuests = updatedQuests))
    if (!photoUrlToDelete.isNullOrBlank()) {
        viewModelScope.launch {
            SupabaseManager.deleteQuestPhoto(photoUrlToDelete)
        }
    }
}

fun MainViewModel.rejectBonusQuest(userId: String, questId: String, reason: String) {
    val profile = familyRepository.getChild(userId) ?: return
    val target = profile.bonusQuests.firstOrNull { it.id == questId } ?: return
    val photoUrlToDelete = target.photoUrl
    val updatedQuests = profile.bonusQuests.map { q ->
        if (q.id == questId) {
            q.copy(status = QuestStatus.AVAILABLE, rejectReason = reason, photoUrl = null)
        } else q
    }
    updateChildProfile(profile.copy(bonusQuests = updatedQuests))
    if (!photoUrlToDelete.isNullOrBlank()) {
        viewModelScope.launch {
            SupabaseManager.deleteQuestPhoto(photoUrlToDelete)
        }
    }
}

fun MainViewModel.claimBonusQuestReward(userId: String, questId: String) {
    if (!tryStartProcessingAction()) return
    try {
    val profile = familyRepository.getChild(userId) ?: return
    val target = profile.bonusQuests.firstOrNull { it.id == questId } ?: return
    if (target.status == QuestStatus.READY_TO_CLAIM) {
        val outcome = computeQuestReward(profile, target.reward, GamificationEngine.QuestKind.BONUS_OR_CUSTOM)
        // Недельный лимит заработка: монеты ограничиваются остатком лимита,
        // XP и level-up начисляются как обычно.
        val weeklyCap = applyWeeklyEarnLimit(profile, outcome.coins)
        val grantedCoins = weeklyCap.coins
        val time = getCurrentTimeString()
        val date = getCurrentDateString()
        val updatedQuests = profile.bonusQuests.map { q ->
            if (q.id == questId) q.copy(status = QuestStatus.CLAIMED) else q
        }
        val limitEntries = if (weeklyCap.capped) {
            listOf(
                HistoryData(
                    title = "Недельный лимит заработка",
                    time = time,
                    date = date,
                    amount = "",
                    isIncome = false,
                    category = "Бонусы",
                    type = HistoryType.WEEKLY_LIMIT,
                    arg = profile.weeklyEarnLimit.toString()
                )
            )
        } else emptyList()
        var updated = profile.copy(
            bonusQuests = updatedQuests,
            balance = profile.balance + grantedCoins + outcome.levelUp.coinBonus,
            xp = outcome.levelUp.newXp,
            level = outcome.levelUp.newLevel,
            historyItems = limitEntries + listOf(
                HistoryData(
                    title = "Бонус-квест выполнен: ${target.title}",
                    time = time,
                    date = date,
                    amount = "+$grantedCoins ₽",
                    isIncome = true,
                    category = "Бонус-квесты",
                    type = HistoryType.BONUS_QUEST_DONE,
                    amountValue = grantedCoins,
                    arg = target.title
                )
            ) + gamificationHistoryEntries(outcome, time, date, 0) + profile.historyItems
        )
        // Бонусный сундук: шанс из настроек экономики (0% — не выпадает).
        val chest = rollChest(profile)?.let { applyBonusChest(updated, it, time, date) }
        if (chest != null) {
            updated = updated.copy(
                balance = updated.balance + chest.balanceDelta,
                xp = chest.xp,
                level = chest.level,
                historyItems = chest.historyEntries + updated.historyItems
            )
        }
        updateChildProfile(updated)
        notifyLevelUp(outcome)
        if (chest != null) notifyBonusChest(chest)
    }
    } finally {
        endProcessingAction()
    }
}

fun MainViewModel.deleteBonusQuest(userId: String, questId: String) {
    val profile = familyRepository.getChild(userId) ?: return
    val photoUrlToDelete = profile.bonusQuests.firstOrNull { it.id == questId }?.photoUrl
    updateChildProfile(profile.copy(bonusQuests = profile.bonusQuests.filterNot { it.id == questId }))
    if (!photoUrlToDelete.isNullOrBlank()) {
        PhotoStorage.deleteLocalFileIfPresent(getApplication(), photoUrlToDelete)
        viewModelScope.launch {
            SupabaseManager.deleteQuestPhoto(photoUrlToDelete)
        }
    }
}
