package com.example.familibalance.ui.theme.icons

import androidx.compose.ui.graphics.Color
import com.example.familibalance.ui.theme.AllAppThemes
import com.example.familibalance.ui.theme.contrastRatio
import com.example.familibalance.ui.theme.avatar.perceivedLuminance
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Инварианты ячейки дня блока «Серия без штрафов».
 *
 * Блок перерисован с плоских градиентов и бордеров на «глину», и главный
 * риск такой перерисовки — потерять различие состояний: пройденный день
 * должен читаться, «сегодня» — приглашать, будущий — молчать. Проверяем
 * это численно и на **всех** темах сразу (блок обязан работать и на
 * светлой, и на тёмной палитре).
 */
class ClayStreakCellTest {

    /** «Тепло» цвета: у оранжевого красный канал заметно выше синего. */
    private fun warmth(color: Color): Float = color.red - color.blue

    @Test
    fun `done day contrasts with the card on every theme`() {
        AllAppThemes.forEach { theme ->
            val shade = clayStreakCellShade(theme, ClayStreakCellState.DONE)
            val ratio = contrastRatio(shade.base, theme.cardBackground)
            assertTrue(
                "пройденный день должен выделяться на карточке (${theme.id}): $ratio",
                ratio >= STREAK_DONE_MIN_CONTRAST
            )
        }
    }

    @Test
    fun `today cell is visible and warm on every theme`() {
        AllAppThemes.forEach { theme ->
            val shade = clayStreakCellShade(theme, ClayStreakCellState.TODAY)
            assertTrue(
                "«сегодня» должно быть видно (${theme.id})",
                contrastRatio(shade.base, theme.cardBackground) >= STREAK_TODAY_MIN_CONTRAST
            )
            assertTrue(
                "«сегодня» должно оставаться тёплым, а не серым (${theme.id})",
                warmth(shade.base) > warmth(theme.cardBackground)
            )
        }
    }

    @Test
    fun `future days are quieter than today`() {
        AllAppThemes.forEach { theme ->
            val today = contrastRatio(
                clayStreakCellShade(theme, ClayStreakCellState.TODAY).base,
                theme.cardBackground
            )
            val future = contrastRatio(
                clayStreakCellShade(theme, ClayStreakCellState.FUTURE).base,
                theme.cardBackground
            )
            assertTrue(
                "будущий день не должен спорить с сегодняшним (${theme.id})",
                future < today
            )
        }
    }

    @Test
    fun `done day is warmer than future day`() {
        AllAppThemes.forEach { theme ->
            val done = clayStreakCellShade(theme, ClayStreakCellState.DONE).base
            val future = clayStreakCellShade(theme, ClayStreakCellState.FUTURE).base
            assertTrue(
                "заработанный день должен быть заметно теплее будущего (${theme.id})",
                warmth(done) > warmth(future)
            )
        }
    }

    @Test
    fun `cell keeps the clay shading order in every state`() {
        AllAppThemes.forEach { theme ->
            ClayStreakCellState.entries.forEach { state ->
                val shade = clayStreakCellShade(theme, state)
                assertTrue(
                    "блик светлее основы (${theme.id}, $state)",
                    perceivedLuminance(shade.light) > perceivedLuminance(shade.base)
                )
                assertTrue(
                    "тень темнее основы (${theme.id}, $state)",
                    perceivedLuminance(shade.dark) < perceivedLuminance(shade.base)
                )
            }
        }
    }

    @Test
    fun `future cell stays close to the card`() {
        AllAppThemes.forEach { theme ->
            val shade = clayStreakCellShade(theme, ClayStreakCellState.FUTURE)
            assertTrue(
                "будущий день не должен превращаться в пройденный (${theme.id})",
                contrastRatio(shade.base, theme.cardBackground) < STREAK_DONE_MIN_CONTRAST
            )
        }
    }
}
