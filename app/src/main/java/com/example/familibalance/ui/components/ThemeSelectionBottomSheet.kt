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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.example.familibalance.ui.theme.AccentColor
import com.example.familibalance.ui.theme.AllAppThemes
import com.example.familibalance.ui.theme.AppThemeConfig
import com.example.familibalance.ui.theme.AvatarFrameType
import com.example.familibalance.ui.theme.CloudAvatarType
import com.example.familibalance.ui.theme.DefaultUnlockedAvatarIds
import com.example.familibalance.ui.theme.DefaultUnlockedFrameIds
import com.example.familibalance.ui.theme.DefaultUnlockedThemeIds
import com.example.familibalance.ui.theme.GlassBackground
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.GoldBright
import com.example.familibalance.ui.theme.LocalAppPalette
import com.example.familibalance.ui.theme.PenaltyRed
import com.example.familibalance.ui.theme.TextPrimary
import com.example.familibalance.ui.theme.TextSecondary
import com.example.familibalance.ui.theme.ThemeUnlockRule
import com.example.familibalance.ui.theme.avatarFrameTypeOf
import com.example.familibalance.ui.theme.cloudAvatarTypeOf
import com.example.familibalance.ui.theme.isAvatarUnlocked
import com.example.familibalance.ui.theme.isFrameUnlocked
import com.example.familibalance.ui.theme.isThemeUnlocked
import com.example.familibalance.util.FeedbackManager
import com.example.familibalance.util.currencyString

/** Вкладки единой шторки «Магазин стиля». */
enum class StyleShopTab { THEMES, AVATARS, FRAMES }

/**
 * Шторка «Магазин стиля».
 *
 * Логика выбора:
 *  - тап по карточке — ТОЛЬКО выбор (подсветка), без применения и без
 *    запуска предпросмотра;
 *  - нижняя панель: «Применить» для открытого элемента либо
 *    «Купить» (+ глазок предпросмотра у тем и рамок) для закрытого;
 *  - глазок закрывает шторку и запускает 30-секундный предпросмотр;
 *  - «Купить» показывает диалог подтверждения: «Отмена» оставляет
 *    в шторке на той же вкладке, подтверждение — покупает и закрывает.
 */
@Composable
fun ThemeSelectionBottomSheet(
    currentThemeId: String,
    unlockedThemes: List<String> = DefaultUnlockedThemeIds,
    claimedAchievementTitles: Set<String> = emptySet(),
    balance: Int = 0,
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
    var themePurchaseTarget by remember { mutableStateOf<AppThemeConfig?>(null) }

    // Локальный выбор в шторке: по умолчанию — то, что уже стоит в профиле.
    var pickedThemeId by remember { mutableStateOf(currentThemeId) }
    var pickedAvatarId by remember { mutableStateOf(cloudAvatarTypeOf(currentAvatar).name) }
    var pickedFrameId by remember { mutableStateOf(selectedFrameId) }

    val pickedTheme = AllAppThemes.firstOrNull { it.id == pickedThemeId } ?: AllAppThemes.first()
    val pickedThemeUnlocked = pickedTheme.isThemeUnlocked(unlockedThemes, claimedAchievementTitles)
    val pickedThemePrice = (pickedTheme.unlockRule as? ThemeUnlockRule.Paid)?.price
    val pickedThemeCanBuy = !pickedThemeUnlocked && pickedThemePrice != null && balance >= pickedThemePrice

    val pickedAvatar = CloudAvatarType.entries.firstOrNull { it.name == pickedAvatarId }
        ?: cloudAvatarTypeOf(currentAvatar)
    val pickedAvatarUnlocked = pickedAvatar.isAvatarUnlocked(unlockedAvatars, claimedAchievementTitles)
    val pickedAvatarPrice = (pickedAvatar.unlockRule as? ThemeUnlockRule.Paid)?.price
    val pickedAvatarCanBuy = !pickedAvatarUnlocked && pickedAvatarPrice != null && balance >= pickedAvatarPrice

    val pickedFrame = avatarFrameTypeOf(pickedFrameId)
    val pickedFrameUnlocked = pickedFrame.isFrameUnlocked(
        unlockedFrames,
        childLevel,
        claimedAchievementTitles
    )
    val pickedFramePrice = (pickedFrame.unlockRule as? ThemeUnlockRule.Paid)?.price
    val pickedFrameCanBuy = !pickedFrameUnlocked && pickedFramePrice != null && balance >= pickedFramePrice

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
                    // внутри, а нижняя панель закреплена внизу шторки.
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
                    FixIcon(type = FixIconType.STYLE_THEMES, size = 38.dp)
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
                        icon = FixIconType.STYLE_THEMES,
                        onClick = { tab = StyleShopTab.THEMES }
                    )
                    StyleShopTabButton(
                        label = avatarsTabLabel,
                        selected = tab == StyleShopTab.AVATARS,
                        modifier = Modifier.weight(1f),
                        icon = FixIconType.CATEGORY_AVATARS,
                        onClick = { tab = StyleShopTab.AVATARS }
                    )
                    StyleShopTabButton(
                        label = framesTabLabel,
                        selected = tab == StyleShopTab.FRAMES,
                        modifier = Modifier.weight(1f),
                        icon = FixIconType.CATEGORY_CARD_FRAMES,
                        onClick = { tab = StyleShopTab.FRAMES }
                    )
                }

                // Контент вкладок меняется кроссфейдом: раньше он
                // подменялся мгновенно и вёрстка дёргалась.
                AnimatedContent(
                    targetState = tab,
                    // Контент вкладки скроллится сам: нижняя панель
                    // не перекрывается сеткой карточек.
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
                        selectedFrameId = pickedFrameId,
                        unlockedFrames = unlockedFrames,
                        claimedAchievementTitles = claimedAchievementTitles,
                        childLevel = childLevel,
                        balance = balance,
                        onSelectFrame = { pickedFrameId = it }
                    )
                    StyleShopTab.AVATARS -> AvatarShopContent(
                        currentAvatar = currentAvatar,
                        selectedAvatarId = pickedAvatarId,
                        unlockedAvatars = unlockedAvatars,
                        claimedAchievementTitles = claimedAchievementTitles,
                        balance = balance,
                        onSelectAvatar = { pickedAvatarId = it }
                    )
                    StyleShopTab.THEMES -> ThemeShopContent(
                        currentThemeId = currentThemeId,
                        selectedThemeId = pickedThemeId,
                        unlockedThemes = unlockedThemes,
                        claimedAchievementTitles = claimedAchievementTitles,
                        balance = balance,
                        onSelectTheme = { pickedThemeId = it }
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
                        avatarPurchaseTarget = null
                        if (onPurchaseAvatar(target.name)) {
                            FeedbackManager.playCoin(context, haptic)
                            celebrate()
                            onDismissRequest()
                        }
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
                        framePurchaseTarget = null
                        if (onPurchaseFrame(target.name)) {
                            FeedbackManager.playCoin(context, haptic)
                            celebrate()
                            onDismissRequest()
                        }
                    },
                    onDismiss = { framePurchaseTarget = null }
                )
            }

            themePurchaseTarget?.let { target ->
                val rule = target.unlockRule as? ThemeUnlockRule.Paid
                val price = rule?.price ?: 0
                val canAfford = balance >= price
                val title = if (target.titleRes != 0) {
                    stringResource(target.titleRes)
                } else {
                    target.title
                }
                PurchaseDialog(
                    title = stringResource(R.string.theme_buy_title),
                    message = currencyString(R.string.theme_buy_message, title, price),
                    canAfford = canAfford,
                    onConfirm = {
                        themePurchaseTarget = null
                        if (onPurchaseTheme(target.id)) {
                            FeedbackManager.playCoin(context, haptic)
                            celebrate()
                            onDismissRequest()
                        }
                    },
                    onDismiss = { themePurchaseTarget = null }
                )
            }
        }

        // Нижняя панель закреплена внизу шторки (как bottomBar).
        when (tab) {
            StyleShopTab.THEMES -> StyleShopBottomBar(
                unlocked = pickedThemeUnlocked,
                canBuy = pickedThemeCanBuy,
                canPreview = true,
                onApply = {
                    onThemeSelected(pickedTheme.id)
                    onDismissRequest()
                },
                onBuy = { themePurchaseTarget = pickedTheme },
                onPreview = {
                    onPreviewTheme(pickedTheme.id)
                    onDismissRequest()
                },
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
            StyleShopTab.FRAMES -> StyleShopBottomBar(
                unlocked = pickedFrameUnlocked,
                canBuy = pickedFrameCanBuy,
                canPreview = true,
                onApply = {
                    onFrameSelected(pickedFrame.name)
                    onDismissRequest()
                },
                onBuy = { framePurchaseTarget = pickedFrame },
                onPreview = {
                    onFramePreview(pickedFrame.name)
                    onDismissRequest()
                },
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            )
            StyleShopTab.AVATARS -> StyleShopBottomBar(
                unlocked = pickedAvatarUnlocked,
                canBuy = pickedAvatarCanBuy,
                // У аватаров предпросмотра нет — только покупка.
                canPreview = false,
                onApply = {
                    onAvatarSelected(pickedAvatar.name)
                    onDismissRequest()
                },
                onBuy = { avatarPurchaseTarget = pickedAvatar },
                onPreview = {},
                modifier = Modifier
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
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
