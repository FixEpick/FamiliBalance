package com.example.familibalance.feature.child

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.data.model.ChildProfileState
import com.example.familibalance.feature.child.components.ChildSettingsBottomSheet
import com.example.familibalance.feature.child.components.InfoBottomSheet
import com.example.familibalance.ui.components.AppDialog
import com.example.familibalance.ui.components.StyleShopTab
import com.example.familibalance.ui.components.ThemeSelectionBottomSheet
import com.example.familibalance.ui.theme.FramePreviewState
import com.example.familibalance.ui.theme.PenaltyRed
import com.example.familibalance.ui.theme.TextMuted
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.ThemePreviewState

/**
 * Все шторки и диалоги детского раздела: магазин стиля, настройки,
 * информация и подтверждение выхода.
 */
@Composable
internal fun ChildSectionSheets(
    child: ChildProfileState,
    showThemeSheet: Boolean,
    styleSheetTab: StyleShopTab,
    showSettingsSheet: Boolean,
    showInfoSheet: Boolean,
    showLogoutDialog: Boolean,
    soundEnabled: Boolean,
    vibrationEnabled: Boolean,
    onThemePreview: (String?) -> Unit,
    onThemeSelected: (String) -> Unit,
    onThemePurchased: (String) -> Boolean,
    onAvatarSelected: (String) -> Unit,
    onAvatarPurchased: (String) -> Boolean,
    onFramePreview: (String?) -> Unit,
    onFrameSelected: (String) -> Unit,
    onFramePurchased: (String) -> Boolean,
    onSoundToggle: (Boolean) -> Unit,
    onVibrationToggle: (Boolean) -> Unit,
    onLanguageSelect: (String) -> Unit,
    onOpenLogout: () -> Unit,
    onDismissTheme: () -> Unit,
    onDismissSettings: () -> Unit,
    onDismissInfo: () -> Unit,
    onDismissLogout: () -> Unit,
    onLogout: () -> Unit
) {
    if (showThemeSheet) {
        ThemeSelectionBottomSheet(
            currentThemeId = child.selectedThemeId,
            unlockedThemes = child.unlockedThemes,
            claimedAchievementTitles = child.achievements
                .filter { it.isClaimed }
                .map { it.title }
                .toSet(),
            balance = child.balance,
            previewThemeId = ThemePreviewState.previewThemeId,
            onPreviewTheme = onThemePreview,
            onThemeSelected = onThemeSelected,
            onPurchaseTheme = onThemePurchased,
            currentAvatar = child.avatar,
            unlockedAvatars = child.unlockedAvatars,
            initialTab = styleSheetTab,
            onAvatarSelected = onAvatarSelected,
            onPurchaseAvatar = onAvatarPurchased,
            selectedFrameId = child.selectedFrameId,
            unlockedFrames = child.unlockedFrames,
            childLevel = child.level,
            previewFrameId = FramePreviewState.previewFrameId,
            onFramePreview = onFramePreview,
            onFrameSelected = onFrameSelected,
            onPurchaseFrame = onFramePurchased,
            onDismissRequest = onDismissTheme
        )
    }

    if (showSettingsSheet) {
        ChildSettingsBottomSheet(
            soundEnabled = soundEnabled,
            vibrationEnabled = vibrationEnabled,
            onSoundToggle = onSoundToggle,
            onVibrationToggle = onVibrationToggle,
            onLanguageSelect = onLanguageSelect,
            onLogoutClick = {
                onDismissSettings()
                onOpenLogout()
            },
            onDismissRequest = onDismissSettings
        )
    }

    if (showInfoSheet) {
        InfoBottomSheet(
            child = child,
            onDismissRequest = onDismissInfo
        )
    }

    if (showLogoutDialog) {
        AppDialog(
            onDismissRequest = onDismissLogout,
            title = {
                Text(
                    text = stringResource(R.string.logout_title),
                    color = PenaltyRed,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(modifier = Modifier.padding(top = 2.dp)) {
                    Text(
                        text = stringResource(R.string.logout_message),
                        color = TextPrimary,
                        fontSize = 14.sp
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDismissLogout()
                        onLogout()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = PenaltyRed,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = stringResource(R.string.logout_confirm),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissLogout,
                    colors = ButtonDefaults.textButtonColors(contentColor = TextMuted)
                ) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }
}
