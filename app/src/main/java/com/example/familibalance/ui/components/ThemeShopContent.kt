package com.example.familibalance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AllAppThemes
import com.example.familibalance.ui.theme.DEFAULT_THEME_ID
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.getThemeById
import com.example.familibalance.ui.theme.isThemeUnlocked

/**
 * Вкладка «Темы»: крупное превью ВЫБРАННОЙ темы, быстрый выбор
 * стандартной/своей темы и сетка тёмных и светлых тем.
 *
 * Тап по карточке — только выбор (подсветка). Активация темы и покупка
 * живут на нижней панели шторки, а 30-секундный предпросмотр — только
 * по кнопке-глазку (он закрывает шторку и запускает предпросмотр).
 */
@Composable
internal fun ThemeShopContent(
    currentThemeId: String,
    /** Какая карточка сейчас выбрана в шторке (может быть не куплена). */
    selectedThemeId: String,
    unlockedThemes: List<String>,
    claimedAchievementTitles: Set<String>,
    balance: Int,
    onSelectTheme: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val darkThemes = AllAppThemes.filter { it.isDark }
    val lightThemes = AllAppThemes.filter { !it.isDark }
    // Большое превью показывает ВЫБРАННУЮ тему, но не активирует
    // 30-секундный предпросмотр (тот запускается только глазком).
    val displayedTheme = getThemeById(selectedThemeId)
    val darkLabel = stringResource(R.string.theme_kind_dark)
    val lightLabel = stringResource(R.string.theme_kind_light)
    val lockedLabel = stringResource(R.string.theme_locked)

    Column(modifier = modifier.fillMaxWidth()) {
        // Закреплённая область превью над прокручиваемой сеткой тем
        ThemeLivePreview(
            theme = displayedTheme,
            isPreview = false,
            // Реальный баланс ребёнка: превью больше не расходится с главной.
            balance = balance
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                if (selectedThemeId != currentThemeId) {
                    ThemeActionChip(text = stringResource(R.string.theme_my_theme)) {
                        onSelectTheme(currentThemeId)
                    }
                }
                if (selectedThemeId != DEFAULT_THEME_ID) {
                    ThemeActionChip(text = stringResource(R.string.theme_default)) {
                        onSelectTheme(DEFAULT_THEME_ID)
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(bottom = 8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
        ) {
            item(span = { GridItemSpan(2) }) {
                ThemeSectionHeader(stringResource(R.string.theme_section_dark))
            }
            items(darkThemes, key = { it.id }, contentType = { "theme_dark" }) { theme ->
                val unlocked = theme.isThemeUnlocked(unlockedThemes, claimedAchievementTitles)
                ThemeShopCard(
                    theme = theme,
                    isSelected = theme.id == selectedThemeId,
                    isUnlocked = unlocked,
                    isPreview = false,
                    kindLabel = darkLabel,
                    lockedLabel = lockedLabel,
                    onClick = { onSelectTheme(theme.id) }
                )
            }

            item(span = { GridItemSpan(2) }) {
                ThemeSectionHeader(stringResource(R.string.theme_section_light))
            }
            items(lightThemes, key = { it.id }, contentType = { "theme_light" }) { theme ->
                val unlocked = theme.isThemeUnlocked(unlockedThemes, claimedAchievementTitles)
                ThemeShopCard(
                    theme = theme,
                    isSelected = theme.id == selectedThemeId,
                    isUnlocked = unlocked,
                    isPreview = false,
                    kindLabel = lightLabel,
                    lockedLabel = lockedLabel,
                    onClick = { onSelectTheme(theme.id) }
                )
            }
        }
    }
}

@Composable
private fun ThemeActionChip(
    text: String,
    onClick: () -> Unit
) {
    Text(
        text = text,
        color = AccentColor,
        fontSize = 11.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(AccentColor.copy(alpha = 0.12f))
            .border(1.dp, AccentColor.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    )
}

@Composable
private fun ThemeSectionHeader(title: String) {
    Text(
        text = title,
        color = TextSecondary,
        fontSize = 13.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp)
    )
}
