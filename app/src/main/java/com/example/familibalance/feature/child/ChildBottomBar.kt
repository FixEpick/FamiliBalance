package com.example.familibalance.feature.child

import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.familibalance.feature.child.components.CameraCaptureVisibility
import com.example.familibalance.ui.components.PulseBadge
import com.example.familibalance.ui.theme.AppThemeConfig
import com.example.familibalance.ui.theme.AvatarFrameType
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.CloudStyleIcon
import com.example.familibalance.ui.theme.LocalAppPalette
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.surfaceElevated

/** Вкладка нижней навигации детского раздела. */
internal data class ChildTab(
    val route: Any,
    @StringRes val titleRes: Int,
    @StringRes val a11yRes: Int,
    /**
     * Иконка вкладки — облачная иллюстрация проекта, а не Material-вектор.
     * Раньше навигация была единственным местом с плоскими системными
     * иконками, и детский раздел выглядел собранным из двух наборов.
     */
    val icon: CloudIconType
)

/**
 * Нижняя часть детского раздела: плашка предпросмотра темы
 * и навигация по четырём вкладкам с бейджами доступных наград.
 */
@Composable
internal fun ChildBottomBar(
    selectedTabRoute: Any,
    tabs: List<ChildTab>,
    balance: Int,
    previewTheme: AppThemeConfig?,
    previewSecondsLeft: Int,
    /** Примеряемая рамка карточки баланса (живой предпросмотр). */
    previewFrame: AvatarFrameType?,
    showThemeSheet: Boolean,
    hasClaimableTasks: Boolean,
    hasClaimableAchievements: Boolean,
    onNavigateToTab: (Any) -> Unit,
    onBuyPreviewTheme: () -> Unit,
    onClosePreview: () -> Unit,
    onBuyPreviewFrame: () -> Unit,
    onCloseFramePreview: () -> Unit
) {
    Column {
        if (previewTheme != null && !showThemeSheet) {
            ThemePreviewBar(
                theme = previewTheme,
                balance = balance,
                secondsLeft = previewSecondsLeft,
                onBuy = onBuyPreviewTheme,
                onClose = onClosePreview
            )
            // Отступ от нижней навигации: баннер предпросмотра не должен
            // прилипать к панели вкладок.
            Spacer(modifier = Modifier.height(6.dp))
        }
        if (previewFrame != null && !showThemeSheet) {
            FramePreviewBar(
                frame = previewFrame,
                balance = balance,
                secondsLeft = previewSecondsLeft,
                onBuy = onBuyPreviewFrame,
                onClose = onCloseFramePreview
            )
            Spacer(modifier = Modifier.height(6.dp))
        }

        if (!CameraCaptureVisibility.isCameraOpen) {
            val theme = LocalAppTheme.current
            val isDark = theme.isDark
            // В светлых темах неактивные подписи делаем заметнее.
            val navInactiveColor = if (isDark) Color(0xFFB6C2D4) else Color(0xFF1E293B)

            Column {
                HorizontalDivider(
                    color = if (isDark) theme.cardBorder.copy(alpha = 0.7f) else theme.cardBorder,
                    thickness = 1.dp
                )
                NavigationBar(
                    // Белый бар на светлом фоне без тени сливался с контентом.
                    modifier = if (isDark) Modifier else Modifier.shadow(8.dp),
                    // Цвет панели — из темы, без захардкоженных hex:
                    // в тёмных темах чуть светлее фона, в светлых — цвет карточек.
                    containerColor = if (isDark) theme.surfaceElevated else theme.cardBackground,
                    tonalElevation = 0.dp
                ) {
                    tabs.forEach { tab ->
                        val selected = tab.route == selectedTabRoute
                        val showBadge = when {
                            tab.route == com.example.familibalance.navigation.ChildTasksRoute ->
                                hasClaimableTasks
                            tab.route == com.example.familibalance.navigation.ChildAchievementsRoute ->
                                hasClaimableAchievements
                            else -> false
                        }
                        NavigationBarItem(
                            selected = selected,
                            onClick = { onNavigateToTab(tab.route) },
                            icon = {
                                val a11y = stringResource(tab.a11yRes)
                                // Выбранная иконка пружинно подпрыгивает:
                                // переключение вкладки становится заметным.
                                val iconScale by animateFloatAsState(
                                    targetValue = if (selected) 1.12f else 1f,
                                    animationSpec = spring(
                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                        stiffness = Spring.StiffnessMedium
                                    ),
                                    label = "tabIconScale"
                                )
                                val iconModifier = Modifier
                                    .alpha(if (selected) 1f else 0.82f)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
                                if (showBadge) {
                                    BadgedBox(badge = { PulseBadge() }) {
                                        CloudStyleIcon(
                                            type = tab.icon,
                                            modifier = iconModifier,
                                            size = 26.dp,
                                            contentDescription = a11y,
                                            compact = true
                                        )
                                    }
                                } else {
                                    CloudStyleIcon(
                                        type = tab.icon,
                                        modifier = iconModifier,
                                        size = 26.dp,
                                        contentDescription = a11y,
                                        compact = true
                                    )
                                }
                            },
                            label = {
                                Text(
                                    text = stringResource(tab.titleRes),
                                    color = if (selected) {
                                        LocalAppPalette.current.primaryNeon
                                    } else {
                                        navInactiveColor
                                    },
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = LocalAppPalette.current.primaryNeon,
                                selectedTextColor = LocalAppPalette.current.primaryNeon,
                                unselectedIconColor = navInactiveColor,
                                unselectedTextColor = navInactiveColor,
                                indicatorColor = LocalAppPalette.current.primaryNeon.copy(alpha = 0.18f)
                            )
                        )
                    }
                }
            }
        }
    }
}
