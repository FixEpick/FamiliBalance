package com.example.familibalance.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.theme.CloudAvatarType
import com.example.familibalance.ui.theme.cloudAvatarTypeOf
import com.example.familibalance.ui.theme.isAvatarUnlocked

/**
 * Вкладка «Аватары»: сетка 3×3.
 *
 * Тап по карточке — только выбор (подсветка). Применение и покупка живут
 * на нижней панели шторки. Предпросмотра у аватаров нет — только покупка.
 */
@Composable
internal fun AvatarShopContent(
    currentAvatar: String?,
    /** Какой аватар сейчас выбран в шторке (может быть не куплен). */
    selectedAvatarId: String?,
    unlockedAvatars: List<String>,
    claimedAchievementTitles: Set<String>,
    balance: Int,
    onSelectAvatar: (String) -> Unit
) {
    // 3 колонки — как у рамок: 9 аватаров дают ровно 3 ряда по 3.
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .padding(top = 10.dp)
            .heightIn(max = 420.dp)
    ) {
        items(
            CloudAvatarType.entries,
            key = { it.name },
            contentType = { "avatar" }
        ) { type ->
            val unlocked = type.isAvatarUnlocked(unlockedAvatars, claimedAchievementTitles)
            val isActive = cloudAvatarTypeOf(currentAvatar) == type
            val state = resolveAvatarCardState(
                rule = type.unlockRule,
                isUnlocked = unlocked,
                isSelected = isActive,
                balance = balance
            )
            AvatarShopCard(
                type = type,
                state = state,
                balance = balance,
                // Подсветка выбранной в шторке карточки (активный аватар
                // уже подсвечен состоянием Selected).
                isPicked = type.name == selectedAvatarId && !isActive,
                onClick = { onSelectAvatar(type.name) }
            )
        }
    }
}
