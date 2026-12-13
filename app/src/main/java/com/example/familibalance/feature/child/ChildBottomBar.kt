package com.example.familibalance.feature.child

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.familibalance.feature.child.components.CameraCaptureVisibility
import com.example.familibalance.ui.components.PulseBadge
import com.example.familibalance.ui.theme.AppThemeConfig
import com.example.familibalance.ui.theme.CloudStyleIcon
import com.example.familibalance.ui.theme.LocalAppPalette
import com.example.familibalance.ui.theme.LocalAppTheme

/** Вкладка нижней навигации детского раздела. */
internal data class ChildTab(
    val route: Any,
    @StringRes val titleRes: Int,
    @StringRes val a11yRes: Int,
    /** Векторная иконка темы (Material Rounded) вместо миниатюры персонажа. */
    val icon: ImageVector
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
    showThemeSheet: Boolean,
    hasClaimableTasks: Boolean,
    hasClaimableAchievements: Boolean,
    onNavigateToTab: (Any) -> Unit,
    onBuyPreviewTheme: () -> Unit,
    onClosePreview: () -> Unit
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
                    containerColor = if (isDark) Color(0xFF131B33) else theme.cardBackground,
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
                                val iconModifier = Modifier.alpha(if (selected) 1f else 0.82f)
                                if (showBadge) {
                                    BadgedBox(badge = { PulseBadge() }) {
                                        Icon(
                                            imageVector = tab.icon,
                                            contentDescription = a11y,
                                            modifier = iconModifier.size(26.dp)
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = tab.icon,
                                        contentDescription = a11y,
                                        modifier = iconModifier.size(26.dp)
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
