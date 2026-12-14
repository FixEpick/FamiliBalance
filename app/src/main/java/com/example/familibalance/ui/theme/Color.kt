package com.example.familibalance.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

// Цвета фона/карточек/текста теперь берутся из активной AppThemeConfig
// через LocalAppTheme — единый источник правды для всех экранов.
// Семантические цвета (статусы, штрафы) остаются константами.

val SpaceBgStart: Color
    @Composable get() = LocalAppTheme.current.background
val SpaceBgEnd: Color
    @Composable get() = LocalAppTheme.current.backgroundGradientEnd
val GlassBackground: Color
    @Composable get() =
        // Светлые темы: плотный фон без альфы (как у «Купонов»).
        // Раньше здесь был жёстко белый — и токен cardBackground у всех
        // четырёх светлых тем не использовался, из-за чего они выглядели
        // одинаково. Теперь цвет берётся из темы.
        if (LocalAppTheme.current.isDark) {
            LocalAppTheme.current.cardBackground.copy(alpha = 0.90f)
        } else {
            LocalAppTheme.current.cardBackground
        }
val GlassStroke: Color
    @Composable get() = LocalAppTheme.current.cardBorder
val NeonCyan: Color
    @Composable get() = LocalAppTheme.current.accent

/** Акцентный цвет текущей темы. Использовать вместо NeonCyan в Composable. */
val AccentColor: Color
    @Composable get() = LocalAppTheme.current.accent

/** Цвет текста на акцентных кнопках (контрастный к AccentColor). */
val AccentOnColor: Color
    @Composable get() = LocalAppTheme.current.onAccentText

val TextPrimary: Color
    @Composable get() = LocalAppTheme.current.primaryText
val TextSecondary: Color
    @Composable get() = LocalAppTheme.current.secondaryText
/** Приглушённый серый для мелких подписей в подвалах карточек. */
val TextMuted: Color
    @Composable get() =
        // В светлых темах приглушённый текст делаем темнее и насыщеннее
        // (оттенок primaryText), иначе он блёклый на белых карточках.
        if (LocalAppTheme.current.isDark) {
            LocalAppTheme.current.secondaryText.copy(alpha = 0.7f)
        } else {
            LocalAppTheme.current.primaryText.copy(alpha = 0.55f)
        }
val StatusGreen = Color(0xFF4CAF50)
val StatusYellow = Color(0xFFFFC107)
val PenaltyRed = Color(0xFFFF5252)

// --- Текстовые варианты статусных цветов -------------------------------
// Яркие StatusYellow (#FFC107) и PenaltyRed (#FF5252) на белых карточках
// дают контраст ~1.6:1 и ~3.3:1 — мелкий текст не читается. Для текста
// и иконок используем затемнённые оттенки, фоны и обводки — по-прежнему
// яркие константы.

/** Жёлтый текст статуса «внимание» (множитель награды, «на проверке»). */
val StatusYellowText: Color
    @Composable get() = if (LocalAppTheme.current.isDark) StatusYellow else Color(0xFFB45309)

/** Зелёный текст статуса «выполнено». */
val StatusGreenText: Color
    @Composable get() = if (LocalAppTheme.current.isDark) StatusGreen else Color(0xFF15803D)

/** Красный текст ошибки/штрафа/отклонения. */
val DangerText: Color
    @Composable get() = if (LocalAppTheme.current.isDark) PenaltyRed else Color(0xFFDC2626)

// --- Текст ошибок и подсказок на тёмных панелях форм входа/регистрации ---
// Панель форм (#0F172A) одинакова в любой теме, поэтому цвета — константы.
// Контраст: ошибка ~7:1 (WCAG AAA), подсказка ~10:1 — раньше мелкий
// тёмно-красный текст (11 sp) терялся на тёмном фоне.
val AuthErrorText = Color(0xFFFF7A7A)
val AuthHintText = Color(0xFFB8C4D6)
val SpaceBgOverlay: Color
    @Composable get() = LocalAppTheme.current.backgroundGradientEnd
val TopBarBg: Color
    @Composable get() = LocalAppTheme.current.cardBackground
val CardBgDark: Color
    @Composable get() = LocalAppTheme.current.cardBackground
val AdminOverlayBg: Color
    @Composable get() = LocalAppTheme.current.background
val GoldBright = Color(0xFFFFD700)
val FilterSelectedBg: Color
    @Composable get() = LocalAppTheme.current.accent.copy(alpha = 0.15f)
val FilterBg: Color
    @Composable get() = LocalAppTheme.current.cardBackground
