package com.example.familibalance.feature.child

import androidx.compose.runtime.Composable
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.util.currencyString
import com.example.familibalance.util.rewardCurrencySymbol
import com.example.familibalance.util.systemTitle

/** Цель доставки фото квеста: отображаемое имя, награда и стабильный ключ. */
internal data class QuestDeliveryTarget(
    val displayName: String,
    val rewardText: String,
    val key: String,
    /** true — фото обязательно; false — квест отправляется на проверку без фото. */
    val requiresPhoto: Boolean = true,
    val initialPhotoUrl: String? = null,
    val initialComment: String = "",
    val questDescription: String? = null
)

/**
 * Резолвит ключ квеста ("closet"/"room"/"diary"/"bonus:<id>"/"custom:<id>")
 * в [QuestDeliveryTarget] по актуальному состоянию ребёнка.
 * Используется TasksScreen и HistoryScreen: в rememberSaveable хранится
 * только String-ключ — он гарантированно переживает process death,
 * в отличие от Serializable-объекта в Bundle.
 */
@Composable
internal fun rememberQuestDeliveryTarget(
    child: ChildProfileState,
    key: String?
): QuestDeliveryTarget? {
    if (key == null) return null
    return when {
        key == "closet" -> QuestDeliveryTarget(
            displayName = systemTitle(child.wardrobeTitle),
            rewardText = "+${child.wardrobeReward} ${rewardCurrencySymbol()}",
            key = key,
            requiresPhoto = child.wardrobeRequiresPhoto,
            initialPhotoUrl = child.closetPhotoUrl,
            initialComment = child.closetComment,
            questDescription = child.wardrobeDesc
        )
        key == "room" -> QuestDeliveryTarget(
            displayName = systemTitle(child.roomTitle),
            rewardText = "+${child.roomReward} ${rewardCurrencySymbol()}",
            key = key,
            requiresPhoto = child.roomRequiresPhoto,
            initialPhotoUrl = child.roomPhotoUrl,
            initialComment = child.roomComment,
            questDescription = child.roomDesc
        )
        key == "diary" -> QuestDeliveryTarget(
            displayName = systemTitle(child.diaryTitle),
            rewardText = currencyString(R.string.tasks_diary_reward),
            key = key,
            requiresPhoto = child.diaryRequiresPhoto,
            initialPhotoUrl = child.diaryPhotoUrl,
            initialComment = child.diaryComment,
            questDescription = child.diaryDesc
        )
        key.startsWith("bonus:") -> child.bonusQuests
            .firstOrNull { "bonus:${it.id}" == key }
            ?.let {
                QuestDeliveryTarget(
                    displayName = it.title,
                    rewardText = "+${it.reward} ${rewardCurrencySymbol()}",
                    key = key,
                    requiresPhoto = it.requiresPhoto,
                    initialPhotoUrl = it.photoUrl,
                    initialComment = it.comment,
                    questDescription = it.description
                )
            }
        key.startsWith("custom:") -> child.customQuests
            .firstOrNull { "custom:${it.id}" == key }
            ?.let {
                QuestDeliveryTarget(
                    displayName = it.title,
                    rewardText = "+${it.reward} ${rewardCurrencySymbol()}",
                    key = key,
                    requiresPhoto = it.requiresPhoto,
                    initialPhotoUrl = it.photoUrl,
                    initialComment = it.comment,
                    questDescription = it.description
                )
            }
        else -> null
    }
}
