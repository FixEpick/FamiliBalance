package com.example.familibalance.feature.child.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.getThemeById
import java.time.LocalDate

/**
 * Превью блока «Серия без штрафов» после перерисовки в «глину».
 *
 * Три состояния подряд: пустая неделя, середина недели (есть «сегодня»
 * с приглашением) и закрытая неделя 7/7 с праздничным бейджем. Лежит
 * в `src/debug`, чтобы `@Preview` не попадал в release-сборку.
 */
@Preview(name = "Серия · тёмная тема", widthDp = 380, heightDp = 460, showBackground = true)
@Composable
private fun StreakCardDarkPreview() {
    StreakPreview(themeId = "COSMIC_BLUE")
}

@Preview(name = "Серия · светлая тема", widthDp = 380, heightDp = 460, showBackground = true)
@Composable
private fun StreakCardLightPreview() {
    StreakPreview(themeId = "CLOUD_LIGHT")
}

@Composable
private fun StreakPreview(themeId: String) {
    val theme = getThemeById(themeId)
    val today = LocalDate.now()
    CompositionLocalProvider(LocalAppTheme provides theme) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme.background)
                .padding(16.dp)
        ) {
            // 0/7 — пустая неделя, сегодня ещё не засчитан.
            StreakFlameCard(streakDays = 0, lastStreakDate = yesterday(today), onCheckIn = {})
            // 4/7 — половина пройдена, «сегодня» ждёт нажатия.
            StreakFlameCard(streakDays = 4, lastStreakDate = yesterday(today), onCheckIn = {})
            // 7/7 — неделя закрыта, бейдж и вспышка.
            StreakFlameCard(streakDays = 7, lastStreakDate = today.toString(), onCheckIn = {})
        }
    }
}

private fun yesterday(today: LocalDate): String = today.minusDays(1).toString()
