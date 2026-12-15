package com.example.familibalance.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.example.familibalance.AppLocaleContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.AccentButtonShape
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AccentOnColor
import com.example.familibalance.ui.theme.bounceClick
import com.example.familibalance.ui.theme.AvatarFrameType
import com.example.familibalance.ui.theme.CloudAvatarType
import com.example.familibalance.ui.theme.CloudStyleIcon
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.DefaultUnlockedAvatarIds
import com.example.familibalance.ui.theme.DefaultUnlockedFrameIds
import com.example.familibalance.ui.theme.DefaultUnlockedThemeIds
import com.example.familibalance.ui.theme.GoldBright
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.LocalAppPalette
import com.example.familibalance.ui.theme.PenaltyRed
import com.example.familibalance.ui.theme.SpaceBgStart
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.ThemeUnlockRule
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.currencyString

/** Вкладки единой шторки «Магазин стиля». */
enum class StyleShopTab { THEMES, AVATARS, FRAMES }

/**
 * Шторка «Магазин стиля»: живой предпросмотр темы, темы/аватары/рамки
 * и лёгкий Canvas-эффект частиц при выборе и покупке.
 */
@Composable
fun ThemeSelectionBottomSheet(
    currentThemeId: String,
    unlockedThemes: List<String> = DefaultUnlockedThemeIds,
    claimedAchievementTitles: Set<String> = emptySet(),
    balance: Int = 0,
    previewThemeId: String? = null,
    onPreviewTheme: (String?) -> Unit = {},
    onThemeSelected: (String) -> Unit,
    onPurchaseTheme: (String) -> Boolean = { false },
    currentAvatar: String? = null,
    unlockedAvatars: List<String> = DefaultUnlockedAvatarIds,
    initialTab: StyleShopTab = StyleShopTab.THEMES,
    onAvatarSelected: (String) -> Unit = {},
    onPurchaseAvatar: (String) -> Boolean = { false },
    selectedFrameId: String = "NONE",
    unlockedFrames: List<String> = DefaultUnlockedFrameIds,
    childLevel: Int = 1,
    previewFrameId: String? = null,
    onFramePreview: (String?) -> Unit = {},
    onFrameSelected: (String) -> Unit = {},
    onPurchaseFrame: (String) -> Boolean = { false },
    onDismissRequest: () -> Unit
) {
    val sheetTitle = stringResource(R.string.style_shop_title)
    val themesTabLabel = stringResource(R.string.style_tab_themes)
    val avatarsTabLabel = stringResource(R.string.style_tab_avatars)
    val framesTabLabel = stringResource(R.string.style_tab_frames)
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val palette = LocalAppPalette.current
    val burstColors = remember(palette) {
        listOf(palette.primaryNeon, GoldBright, Color.White, palette.secondaryNeon)
    }

    var tab by remember { mutableStateOf(initialTab) }
    var burstTrigger by remember { mutableIntStateOf(0) }
    var avatarPurchaseTarget by remember { mutableStateOf<CloudAvatarType?>(null) }
    var framePurchaseTarget by remember { mutableStateOf<AvatarFrameType?>(null) }

    fun celebrate() {
        burstTrigger++
    }

    // Шторка со своим Box-контейнером (частицы рисуются поверх контента),
    // поэтому внутренние отступы и прокрутку она задаёт сама.
    AppBottomSheet(
        onDismissRequest = onDismissRequest,
        scrollable = false,
        applyNavigationBarsPadding = false,
        contentPadding = PaddingValues(0.dp)
    ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    // Занимаем всё доступное место: контент вкладок скроллится
                    // внутри, а «Готово» закреплена внизу шторки.
                    .weight(1f)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    // Высота вкладок разная (темы/аватары/рамки) — без этой
                    // анимации шторка «прыгала» при переключении.
                    .animateContentSize()
                    .padding(horizontal = 16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CloudStyleIcon(type = CloudIconType.SHOP_THEMES, size = 38.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = sheetTitle,
                        color = TextPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(GlassBackground)
                        .border(1.dp, GlassStroke, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StyleShopTabButton(
                        label = themesTabLabel,
                        selected = tab == StyleShopTab.THEMES,
                        modifier = Modifier.weight(1f),
                        onClick = { tab = StyleShopTab.THEMES }
                    )
                    StyleShopTabButton(
                        label = avatarsTabLabel,
                        selected = tab == StyleShopTab.AVATARS,
                        modifier = Modifier.weight(1f),
                        onClick = { tab = StyleShopTab.AVATARS }
                    )
                    StyleShopTabButton(
                        label = framesTabLabel,
                        selected = tab == StyleShopTab.FRAMES,
                        modifier = Modifier.weight(1f),
                        onClick = { tab = StyleShopTab.FRAMES }
                    )
                }

                // Контент вкладок меняется кроссфейдом: раньше он
                // подменялся мгновенно и вёрстка дёргалась.
                AnimatedContent(
                    targetState = tab,
                    // Контент вкладки скроллится сам: кнопка «Готово» ниже
                    // больше не перекрывается сеткой карточек.
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    transitionSpec = {
                        fadeIn(tween(180, easing = FastOutSlowInEasing)) togetherWith
                            fadeOut(tween(140, easing = FastOutSlowInEasing))
                    },
                    label = "styleShopTab"
                ) { activeTab ->
                when (activeTab) {
                    StyleShopTab.FRAMES -> FrameShopContent(
                        selectedFrameId = selectedFrameId,
                        unlockedFrames = unlockedFrames,
                        claimedAchievementTitles = claimedAchievementTitles,
                        childLevel = childLevel,
                        balance = balance,
                        previewFrameId = previewFrameId,
                        onFramePreview = onFramePreview,
                        onFrameSelected = onFrameSelected,
                        onPurchaseRequest = { framePurchaseTarget = it },
                        onCelebrate = { celebrate() },
                        onDone = onDismissRequest
                    )
                    StyleShopTab.AVATARS -> AvatarShopContent(
                        currentAvatar = currentAvatar,
                        unlockedAvatars = unlockedAvatars,
                        claimedAchievementTitles = claimedAchievementTitles,
                        balance = balance,
                        onAvatarSelected = onAvatarSelected,
                        onPurchaseRequest = { avatarPurchaseTarget = it },
                        onCelebrate = { celebrate() },
                        onDone = onDismissRequest
                    )
                    StyleShopTab.THEMES -> ThemeShopContent(
                        currentThemeId = currentThemeId,
                        unlockedThemes = unlockedThemes,
                        claimedAchievementTitles = claimedAchievementTitles,
                        balance = balance,
                        previewThemeId = previewThemeId,
                        onPreviewTheme = onPreviewTheme,
                        onThemeSelected = onThemeSelected,
                        onPurchaseTheme = onPurchaseTheme,
                        onCelebrate = { celebrate() },
                        onDone = onDismissRequest
                    )
                }
                }
            }

            ParticleBurstOverlay(
                trigger = burstTrigger,
                modifier = Modifier.matchParentSize(),
                colors = burstColors,
                originY = 0.22f
            )

            avatarPurchaseTarget?.let { target ->
                val rule = target.unlockRule as? ThemeUnlockRule.Paid
                val price = rule?.price ?: 0
                val canAfford = balance >= price
                PurchaseDialog(
                    title = stringResource(R.string.avatar_buy_title),
                    message = currencyString(
                        R.string.avatar_buy_message,
                        stringResource(target.titleRes),
                        price
                    ),
                    canAfford = canAfford,
                    onConfirm = {
                        if (onPurchaseAvatar(target.name)) {
                            FeedbackManager.playCoin(context, haptic)
                            celebrate()
                        }
                        avatarPurchaseTarget = null
                    },
                    onDismiss = { avatarPurchaseTarget = null }
                )
            }

            framePurchaseTarget?.let { target ->
                val rule = target.unlockRule as? ThemeUnlockRule.Paid
                val price = rule?.price ?: 0
                val canAfford = balance >= price
                PurchaseDialog(
                    title = stringResource(R.string.frame_buy_title),
                    message = currencyString(
                        R.string.frame_buy_message,
                        stringResource(target.titleRes),
                        price
                    ),
                    canAfford = canAfford,
                    onConfirm = {
                        if (onPurchaseFrame(target.name)) {
                            FeedbackManager.playCoin(context, haptic)
                            // Рамка куплена и выбрана — примерка больше не нужна.
                            onFramePreview(null)
                            celebrate()
                        }
                        framePurchaseTarget = null
                    },
                    onDismiss = { framePurchaseTarget = null }
                )
            }
        }

        // «Готово» закреплена внизу шторки (как bottomBar): раньше кнопка
        // уезжала за край или перекрывалась рядом карточек.
        Button(
            onClick = onDismissRequest,
            modifier = Modifier
                .fillMaxWidth()
                // Кнопка вне Box с инсетами — без этого на устройствах
                // с трёхкнопочной навигацией она уезжала под системную панель.
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .height(48.dp)
                .bounceClick(),
            colors = ButtonDefaults.buttonColors(
                containerColor = AccentColor,
                contentColor = AccentOnColor
            ),
            shape = AccentButtonShape
        ) {
            Text(
                text = stringResource(R.string.theme_done),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun PurchaseDialog(
    title: String,
    message: String,
    canAfford: Boolean,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AppDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = title,
                color = AccentColor,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column {
                Text(
                    text = message,
                    color = TextPrimary,
                    fontSize = 14.sp
                )
                if (!canAfford) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.theme_buy_no_funds),
                        color = PenaltyRed,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = canAfford,
                onClick = onConfirm,
                modifier = Modifier.alpha(if (canAfford) 1f else 0.38f)
            ) {
                Text(
                    text = stringResource(R.string.theme_buy_confirm),
                    color = if (canAfford) AccentColor else TextSecondary,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    text = stringResource(R.string.action_cancel),
                    color = TextSecondary
                )
            }
        }
    )
}
