package com.example.familibalance.feature.admin

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.ui.components.childDisplayName
import com.example.familibalance.ui.theme.*
import com.example.familibalance.ui.theme.icons.ClayIcon

sealed class AdminScreenType(
    @StringRes val titleRes: Int,
    @StringRes val a11yRes: Int,
    val icon: CloudIconType
) {
    object Verification : AdminScreenType(R.string.nav_verify, R.string.a11y_nav_verify, CloudIconType.CHECK)
    object Progress : AdminScreenType(R.string.nav_progress, R.string.a11y_nav_progress, CloudIconType.TROPHY)
    object History : AdminScreenType(R.string.nav_history, R.string.a11y_nav_history, CloudIconType.HISTORY)
    object Settings : AdminScreenType(R.string.nav_settings, R.string.a11y_nav_settings, CloudIconType.SETTINGS)
}

data class AdminTab(
    val tab: AdminScreenType,
    val route: Any
)

/** Верхняя панель админки: заголовок, переключатель языка/профиля, выбор ребёнка. */
@Composable
fun AdminTopBar(
    visibleChildren: List<ChildProfileState>,
    selectedChildId: String,
    onSelectChild: (String) -> Unit,
    onEnterChildMode: () -> Unit = {},
    showEnterChildButton: Boolean = true
) {
    val parentPanelDesc = stringResource(R.string.a11y_parent_panel)
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(TopBarBg.copy(alpha = 0.85f))
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = StatusYellow.copy(alpha = 0.2f),
                    border = BorderStroke(1.dp, StatusYellow),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            "👑",
                            fontSize = 20.sp,
                            modifier = Modifier.semantics {
                                contentDescription = parentPanelDesc
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(stringResource(R.string.admin_panel_title), color = TextSecondary, fontSize = 11.sp)
                    Text(stringResource(R.string.admin_role), color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Переключатель пользователей
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            visibleChildren.forEach { profile ->
                val isSelected = selectedChildId == profile.id
                Surface(
                    onClick = { onSelectChild(profile.id) },
                    shape = GlassCardShape,
                    color = if (isSelected) AccentColor.copy(alpha = 0.25f) else GlassBackground,
                    // Тестовый профиль — заметная янтарная обводка,
                    // чтобы не путать с реальными детьми.
                    border = BorderStroke(
                        1.dp,
                        when {
                            isSelected -> AccentColor
                            profile.isSandbox -> StatusYellow.copy(alpha = 0.8f)
                            else -> GlassStroke
                        }
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(42.dp)
                        .glassCard()
                        .bounceClick()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (profile.isSandbox) {
                                Text("🧪", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(3.dp))
                            }
                            CloudAvatar(
                                avatarId = profile.avatar,
                                size = 22.dp,
                                frameId = profile.selectedFrameId
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = childDisplayName(profile),
                                color = if (isSelected) AccentColor else TextSecondary,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Вход под выбранным ребёнком без PIN — родитель остаётся
        // в сессии и может вернуться в админку одной кнопкой.
        if (visibleChildren.isNotEmpty() && showEnterChildButton) {
            OutlinedButton(
                onClick = onEnterChildMode,
                border = BorderStroke(1.dp, AccentColor.copy(alpha = 0.6f)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = AccentColor),
                shape = AccentButtonShape,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(bottom = 6.dp)
                    .bounceClick()
            ) {
                Text(
                    text = stringResource(R.string.admin_enter_child_mode),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/** Нижняя навигация админки по вкладкам. */
@Composable
fun AdminBottomBar(
    tabs: List<AdminTab>,
    selectedTabRoute: Any,
    hasPending: Boolean = false,
    onTabClick: (Any) -> Unit
) {
    NavigationBar(
        containerColor = GlassBackground,
        tonalElevation = 0.dp
    ) {
        tabs.forEach { adminTab ->
            val showBadge = hasPending && adminTab.tab == AdminScreenType.Verification
            NavigationBarItem(
                selected = adminTab.route == selectedTabRoute,
                onClick = { onTabClick(adminTab.route) },
                icon = {
                    val tabA11y = stringResource(adminTab.tab.a11yRes)
                    BadgedBox(
                        badge = {
                            if (showBadge) {
                                Badge(containerColor = PenaltyRed)
                            }
                        }
                    ) {
                        ClayIcon(
                            type = adminTab.tab.icon,
                            size = 22.dp,
                            contentDescription = tabA11y
                        )
                    }
                },
                label = { Text(stringResource(adminTab.tab.titleRes), color = if (adminTab.route == selectedTabRoute) AccentColor else TextSecondary) },
                colors = NavigationBarItemDefaults.colors(indicatorColor = GlassStroke)
            )
        }
    }
}
