package com.example.familibalance.ui.theme.icons

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.theme.CloudGlyph
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.CloudStyleIcon
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.getThemeById

/**
 * Галерея «глиняных» иконок разделов для визуальной проверки в IDE.
 *
 * Показывает все 18 иконок в боевых размерах (76 dp в карточке, 40 dp
 * в бейдже, 26 dp в навигации, 16 dp в статусе), в трёх вариантах
 * рендера (с плашкой, без плашки, приглушённая) и в двух темах —
 * без сборки и прокликивания экранов на устройстве.
 *
 * Файл лежит в `src/debug`, чтобы `@Preview` не попадал в release.
 */
@Preview(name = "Иконки 3D · светлая тема", widthDp = 400, heightDp = 1750, showBackground = true)
@Composable
private fun ClayIconsLightPreview() {
    IconGallery(themeId = "CLOUD_LIGHT")
}

@Preview(name = "Иконки 3D · тёмная тема", widthDp = 400, heightDp = 1750, showBackground = true)
@Composable
private fun ClayIconsDarkPreview() {
    IconGallery(themeId = "COSMIC_BLUE")
}

@Preview(name = "Иконки 3D · неон", widthDp = 400, heightDp = 1750, showBackground = true)
@Composable
private fun ClayIconsNeonPreview() {
    IconGallery(themeId = "CYBER_NEON")
}

@Composable
private fun IconGallery(themeId: String) {
    val theme = getThemeById(themeId)
    CompositionLocalProvider(LocalAppTheme provides theme) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme.background)
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            GalleryTitle("С плашкой · 56 dp")
            CloudIconType.entries.chunked(6).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { type ->
                        CloudStyleIcon(type = type, size = 56.dp)
                    }
                }
            }

            GalleryTitle("Без плашки · глиф 40 dp")
            CloudIconType.entries.chunked(6).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { type ->
                        CloudGlyph(type = type, size = 40.dp)
                    }
                }
            }

            GalleryTitle("Крупно · 76 dp (все штрихи)")
            CloudIconType.entries.chunked(4).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { type ->
                        ClayIcon(type = type, size = 76.dp)
                    }
                }
            }

            GalleryTitle("Масштабы · 16 / 24 / 32 dp")
            listOf(16.dp, 24.dp, 32.dp).forEach { iconSize ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    CloudIconType.entries.forEach { type ->
                        ClayIcon(type = type, size = iconSize)
                    }
                }
            }

            GalleryTitle("Навигация · выбранная / невыбранная вкладка")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                // Выбранная вкладка — цвет акцента, невыбранная — цвет текста.
                listOf(
                    theme.accent to CloudIconType.HOME,
                    theme.primaryText.copy(alpha = 0.55f) to CloudIconType.TASKS
                ).forEach { (tint, type) ->
                    ClayIcon(type = type, size = 26.dp, baseColor = tint)
                }
            }

            GalleryTitle("Приглушённая · как статус в списке")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(CloudIconType.LOCK, CloudIconType.CHECK, CloudIconType.CROSS).forEach { type ->
                    CloudGlyph(type = type, size = 20.dp, tint = theme.secondaryText)
                }
            }

            GalleryTitle("Игровые иконки · 32 dp")
            GameIconType.entries.chunked(6).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    row.forEach { type ->
                        GameIcon(icon = type, size = 32.dp)
                    }
                }
            }

            GalleryTitle("Ячейка серии · пройдено / сегодня / будущее")
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    ClayStreakCellState.DONE,
                    ClayStreakCellState.TODAY,
                    ClayStreakCellState.FUTURE
                ).forEach { state ->
                    ClayStreakDayCell(
                        state = state,
                        glowAlpha = { if (state == ClayStreakCellState.TODAY) 0.35f else 0f },
                        modifier = Modifier
                            .width(72.dp)
                            .height(44.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun GalleryTitle(text: String) {
    Text(
        text = text,
        color = LocalAppTheme.current.primaryText.copy(alpha = 0.75f),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold
    )
}
