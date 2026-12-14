package com.example.familibalance.feature.child

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.ui.components.GameIcon
import com.example.familibalance.ui.components.GameIconType
import com.example.familibalance.ui.components.childDisplayName
import com.example.familibalance.ui.theme.CloudAvatar
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.CloudStyleIcon
import com.example.familibalance.ui.theme.icons.ClayIcon
import com.example.familibalance.ui.theme.LocalAppPalette
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.StatusYellowText
import com.example.familibalance.ui.theme.TextMuted
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.bounceClick
import com.example.familibalance.ui.theme.surfaceElevated
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.GamificationEngine

/**
 * Верхняя панель детского раздела: статус синхронизации, информация,
 * настройки и профиль героя с аватаром, именем, уровнем и XP.
 * На «Главной» профиль скрыт — он уже есть в hero-карточке.
 */
@Composable
internal fun ChildTopBar(
    child: ChildProfileState,
    showProfile: Boolean,
    isSynced: Boolean,
    onInfoClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onAvatarClick: () -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val offlineDesc = stringResource(R.string.a11y_offline_status)
    val infoDesc = stringResource(R.string.a11y_info_button)
    val settingsDesc = stringResource(R.string.a11y_nav_settings)
    val isDark = LocalAppTheme.current.isDark

    val theme = LocalAppTheme.current

    Surface(
        // В светлых темах белая шапка без тени сливалась с таким же фоном —
        // добавляем подъём и разделитель, чтобы бар читался.
        // Цвета — из темы (без захардкоженных hex), чтобы шапка
        // перекрашивалась вместе со всем экраном.
        color = if (isDark) theme.surfaceElevated else theme.cardBackground,
        shadowElevation = if (isDark) 0.dp else 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                // Фиксированные 16 dp от краёв: ник справа и иконки слева
                // не наезжают на границы экрана.
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!isSynced) {
                    // Офлайн-статус — глиняный треугольник из общего набора.
                    GameIcon(
                        icon = GameIconType.Warning,
                        size = 16.dp,
                        tint = StatusYellowText,
                        contentDescription = offlineDesc
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                // Иконки шапки — из общего глиняного набора. Цвет не задаём
                // вручную: ClayIcon берёт его из темы (clayIconBaseColor)
                // с гарантированным контрастом, поэтому на светлых темах
                // кнопки не превращаются в чёрные пятна.
                IconButton(
                    onClick = onInfoClick,
                    modifier = Modifier.size(44.dp)
                ) {
                    ClayIcon(
                        type = CloudIconType.INFO,
                        size = 26.dp,
                        contentDescription = infoDesc
                    )
                }
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier.size(44.dp)
                ) {
                    ClayIcon(
                        type = CloudIconType.SETTINGS,
                        size = 26.dp,
                        contentDescription = settingsDesc
                    )
                }
            }

            if (showProfile) {
                ChildTopProfile(
                    child = child,
                    onAvatarClick = {
                        FeedbackManager.playClick(context, haptic)
                        onAvatarClick()
                    }
                )
            }
        }
            // В светлых темах шапку отделяем от контента тонкой линией.
            if (!isDark) {
                HorizontalDivider(color = theme.cardBorder, thickness = 1.dp)
            }
        }
    }
}

@Composable
private fun ChildTopProfile(
    child: ChildProfileState,
    onAvatarClick: () -> Unit
) {
    // В шапке только ник: аватар убран (маскот живёт в карточке баланса),
    // уровень и XP — тоже в карточке баланса.
    Text(
        text = childDisplayName(child),
        color = TextPrimary,
        fontSize = 19.sp,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        textAlign = TextAlign.End,
        // Ровно 16 dp от правого края экрана (отступ уже есть у Row).
        modifier = Modifier.widthIn(max = 200.dp)
    )
}
