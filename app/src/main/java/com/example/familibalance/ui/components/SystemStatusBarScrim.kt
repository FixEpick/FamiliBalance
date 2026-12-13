package com.example.familibalance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.statusBarColor

/** Цвет системного статус-бара по умолчанию (тёмная тема). */
val StatusBarColor = Color(0xFF0F172A)

/**
 * Непрозрачная полоса под системный статус-бар.
 *
 * Начиная с Android 15 (targetSdk 35+) edge-to-edge включается принудительно,
 * а `Window.setStatusBarColor` игнорируется — задать цвет бара из активности
 * нельзя. Поэтому полосу рисуем сами: она перекрывает фон экрана ровно на
 * высоту статус-бара, и время/иконки всегда читаются.
 *
 * Вызывать последним элементом корневого контейнера активности, поверх
 * контента: экраны сами отступают от статус-бара через `statusBarsPadding()`.
 */
@Composable
fun SystemStatusBarScrim() {
    // Цвет полосы берём из темы: в светлых темах тёмно-синяя плашка
    // над белой шапкой выглядела как «отрезанная» чёрная полоса,
    // в тёмных — не совпадала с цветом верхней панели.
    val theme = LocalAppTheme.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            // Та же величина, которую экраны отступают через statusBarsPadding() —
            // полоса и контент совпадают пиксель в пиксель.
            .windowInsetsTopHeight(WindowInsets.statusBars)
            .background(theme.statusBarColor)
    )
}
