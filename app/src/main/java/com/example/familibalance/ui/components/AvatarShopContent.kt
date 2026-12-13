package com.example.familibalance.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.theme.CloudAvatarType
import com.example.familibalance.ui.theme.avatar.unlockHint
import com.example.familibalance.ui.theme.cloudAvatarTypeOf
import com.example.familibalance.ui.theme.isAvatarUnlocked
import com.example.familibalance.util.FeedbackManager

/**
 * Вкладка «Аватары»: сетка 3×3.
 *
 * Экран отвечает только за раскладку и обработку нажатий: состояние
 * каждой карточки считает чистая функция [resolveAvatarCardState],
 * а рисует её [AvatarShopCard]. Раньше вся разметка карточки и правила
 * «замок/цена/галочка» жили прямо здесь, из-за чего файл распухал,
 * а логику нельзя было покрыть тестами.
 */
@Composable
internal fun AvatarShopContent(
    currentAvatar: String?,
    currentFrameId: String,
    unlockedAvatars: List<String>,
    claimedAchievementTitles: Set<String>,
    balance: Int,
    onAvatarSelected: (String) -> Unit,
    onPurchaseRequest: (CloudAvatarType) -> Unit,
    onCelebrate: () -> Unit,
    @Suppress("UNUSED_PARAMETER") onDone: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current

    // «Готово» рисует сама шторка внизу (закреплённая кнопка),
    // поэтому здесь её больше нет.
    // 3 колонки — как у рамок: 9 аватаров дают ровно 3 ряда по 3,
    // а иллюстрации в карточках стали заметно крупнее.
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .padding(top = 10.dp)
            .heightIn(max = 420.dp)
    ) {
        items(CloudAvatarType.entries, key = { it.name }) { type ->
            val unlocked = type.isAvatarUnlocked(unlockedAvatars, claimedAchievementTitles)
            val isSelected = cloudAvatarTypeOf(currentAvatar) == type
            val state = resolveAvatarCardState(
                rule = type.unlockRule,
                isUnlocked = unlocked,
                isSelected = isSelected,
                balance = balance
            )
            AvatarShopCard(
                type = type,
                frameId = currentFrameId,
                state = state,
                balance = balance,
                onClick = {
                    if (state.isLocked) {
                        // Подсказка уже учитывает баланс: «не хватает 50 ₽»
                        // или «откроется за достижение».
                        showUnlockHint(
                            context = context,
                            hint = unlockHint(type.unlockRule, balance),
                            onCanBuy = { onPurchaseRequest(type) }
                        )
                    } else {
                        FeedbackManager.playLaser(context, haptic)
                        onAvatarSelected(type.name)
                        onCelebrate()
                    }
                }
            )
        }
    }
}
