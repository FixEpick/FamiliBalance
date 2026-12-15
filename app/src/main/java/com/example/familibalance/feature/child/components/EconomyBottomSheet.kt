package com.example.familibalance.feature.child.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.data.model.*
import com.example.familibalance.util.*
import com.example.familibalance.R
import com.example.familibalance.ui.components.FixIcon
import com.example.familibalance.ui.components.FixIconType
import com.example.familibalance.ui.theme.*


/**
 * Контент «Тарифы и награды» без обёртки ModalBottomSheet —
 * используется внутри [InfoBottomSheet] на одноимённой вкладке.
 */
@Composable
internal fun EconomySheetContent(
    child: ChildProfileState
) {
    val claimedTitles = remember(child) {
        child.achievements.filter { it.isClaimed }.map { it.title }.toSet()
    }
    val curSym = RewardCurrency.symbolOf(child.rewardCurrency)
    // Диапазон наград за достижения — для одной строки «от X до Y»
    // вместо полного списка на десятки строк.
    val achievementRewardRange = remember(child.achievements) {
        val rewards = child.achievements.filter { it.isVisible }.map { it.reward }
        if (rewards.isEmpty()) {
            null
        } else {
            (rewards.minOrNull() ?: 0) to (rewards.maxOrNull() ?: 0)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
            // ===== Секция 1: Заработок (базовые ставки) =====
            item {
                EconomySectionTitle(stringResource(R.string.economy2_earn_section))
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_wardrobe_photo),
                    value = "+${child.wardrobeReward} $curSym",
                    icon = FixIconType.TASK_WARDROBE
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_room_photo),
                    value = "+${child.roomReward} $curSym",
                    icon = FixIconType.TASK_BEDROOM
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_diary_grade5),
                    value = "+50 $curSym",
                    icon = FixIconType.TASK_DIARY
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_diary_grade4),
                    value = "+30 $curSym",
                    icon = FixIconType.TASK_DIARY
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_xp),
                    value = stringResource(R.string.eco_xp_value),
                    icon = FixIconType.RATE_XP_BOLT
                )
            }

            // ===== Секция 2: Бонусы и множители =====
            item {
                EconomySectionTitle(stringResource(R.string.economy2_bonuses_section))
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_streak),
                    value = currencyString(R.string.eco_streak_value),
                    icon = FixIconType.RATE_STREAK_FIRE
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_perfect_day),
                    value = currencyString(R.string.eco_perfect_day_value),
                    icon = FixIconType.RATE_PERFECT_DAY
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_chest),
                    value = currencyString(R.string.eco_chest_value),
                    icon = FixIconType.RATE_BONUS_CHEST
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_level_up),
                    value = stringResource(R.string.eco_level_up_value),
                    icon = FixIconType.RATE_LEVEL_UP
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_reward_mult),
                    value = stringResource(R.string.eco_reward_mult_value),
                    icon = FixIconType.RATE_MULTIPLIER
                )
            }

            // ===== Секция 3: На что потратить =====
            item {
                EconomySectionTitle(stringResource(R.string.economy2_spend_section))
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_time30),
                    value = "${ScreenTimeTariffs.PACKAGES[0].cost} $curSym",
                    icon = FixIconType.SCREEN_TIME
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_time60),
                    value = "${ScreenTimeTariffs.PACKAGES[1].cost} $curSym",
                    icon = FixIconType.SCREEN_TIME
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_time90),
                    value = "${ScreenTimeTariffs.PACKAGES[2].cost} $curSym",
                    icon = FixIconType.SCREEN_TIME
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_parent_gifts),
                    value = currencyString(R.string.eco_parent_gifts_value),
                    icon = FixIconType.COUPONS
                )
            }

            // ===== Секция 4: Штрафы и честное признание =====
            item {
                EconomySectionTitle(stringResource(R.string.economy2_fines_section))
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_diary_grade3),
                    value = "−20 $curSym",
                    valueColor = PenaltyRed,
                    icon = FixIconType.TASK_DIARY
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_diary_grade2),
                    value = "−50 $curSym",
                    valueColor = PenaltyRed,
                    icon = FixIconType.TASK_DIARY
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_mischief),
                    value = "−30 $curSym",
                    valueColor = PenaltyRed,
                    icon = FixIconType.PENALTY_WARNING
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_lie),
                    value = "−100 $curSym",
                    valueColor = PenaltyRed,
                    icon = FixIconType.PENALTY_WARNING
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_honest),
                    value = stringResource(R.string.eco_honest_discount),
                    icon = FixIconType.HONEST_CONFESSION
                )
            }
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_parent_fine),
                    value = stringResource(R.string.eco_set_by_dad),
                    valueColor = PenaltyRed,
                    icon = FixIconType.PENALTY_PARENT_LOCK
                )
            }

            // ===== Секция 5: Достижения и магазин =====
            item {
                EconomySectionTitle(stringResource(R.string.economy2_shop_section))
            }
            // Достижения — одной строкой-диапазоном: раньше здесь был
            // полный список на десятки строк, и шторка тарифов превращалась
            // в бесконечную прокрутку.
            item {
                EconomyRow(
                    title = stringResource(R.string.eco_achievements_row),
                    value = when {
                        achievementRewardRange == null -> "—"
                        achievementRewardRange.first == achievementRewardRange.second ->
                            "+${achievementRewardRange.first} $curSym"
                        else -> stringResource(
                            R.string.eco_achievements_range,
                            "+${achievementRewardRange.first} $curSym",
                            "+${achievementRewardRange.second} $curSym"
                        )
                    },
                    valueColor = StatusGreen,
                    icon = FixIconType.TROPHY
                )
            }

            // ===== Секция 5: Темы оформления =====
            item {
                EconomySectionTitle(
                    text = stringResource(R.string.economy_themes_section),
                    icon = FixIconType.STYLE_THEMES
                )
            }
            AllAppThemes.forEach { theme ->
                val unlocked = theme.isThemeUnlocked(child.unlockedThemes, claimedTitles)
                item(key = "theme_${theme.id}") {
                    ThemeEconomyRow(theme = theme, unlocked = unlocked)
                }
            }

            // ===== Секция 6: Аватары =====
            item {
                EconomySectionTitle(
                    text = stringResource(R.string.economy_avatars_section),
                    icon = FixIconType.CATEGORY_AVATARS
                )
            }
            CloudAvatarType.entries.forEach { type ->
                val unlocked = type.isAvatarUnlocked(child.unlockedAvatars, claimedTitles)
                item(key = "avatar_${type.name}") {
                    AvatarEconomyRow(type = type, unlocked = unlocked)
                }
            }

            // ===== Секция 5 (продолжение): Рамки аватара =====
            item {
                EconomySectionTitle(
                    text = stringResource(R.string.economy_frames_section),
                    icon = FixIconType.CATEGORY_CARD_FRAMES
                )
            }
            AvatarFrameType.entries.forEach { type ->
                val unlocked = type.isFrameUnlocked(child.unlockedFrames, child.level, claimedTitles)
                item(key = "frame_${type.name}") {
                    FrameEconomyRow(type = type, unlocked = unlocked)
                }
            }

            item {
                Spacer(modifier = Modifier.height(8.dp))
            }
    }
}

@Composable
private fun EconomySectionTitle(text: String, icon: FixIconType? = null) {
    val theme = LocalAppTheme.current
    // Заголовок закреплён (stickyHeader): при быстрой прокрутке списка
    // тарифов/наград всегда видно, в каком разделе находишься.
    // Непрозрачный фон обязателен — иначе строки просвечивают под ним.
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (theme.cardBackground.alpha >= 1f) theme.cardBackground else theme.background)
            .padding(top = 6.dp, bottom = 6.dp)
    ) {
        HorizontalDivider(color = theme.cardBorder, thickness = 1.dp)
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                FixIcon(type = icon, size = 22.dp)
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = text,
                color = TextPrimary,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
private fun ThemeEconomyRow(
    theme: AppThemeConfig,
    unlocked: Boolean
) {
    val title = if (theme.titleRes != 0) stringResource(theme.titleRes) else theme.title
    val condition = when (val rule = theme.unlockRule) {
        is ThemeUnlockRule.Free -> stringResource(R.string.theme_free_label)
        is ThemeUnlockRule.Paid -> currencyString(R.string.theme_price, rule.price)
        is ThemeUnlockRule.Achievement ->
            stringResource(R.string.theme_ach_prefix, stringResource(rule.titleRes))
        is ThemeUnlockRule.Level -> stringResource(R.string.frame_level_req, rule.minLevel)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, color = TextMuted, fontSize = 14.sp)
        Text(
            text = buildAnnotatedString {
                append(condition)
                if (unlocked) {
                    append("  ")
                    withStyle(SpanStyle(color = StatusGreen)) {
                        append(stringResource(R.string.theme_unlocked_label))
                    }
                }
            },
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun FrameEconomyRow(
    type: AvatarFrameType,
    unlocked: Boolean
) {
    val title = stringResource(type.titleRes)
    val condition = when (val rule = type.unlockRule) {
        is ThemeUnlockRule.Free -> stringResource(R.string.theme_free_label)
        is ThemeUnlockRule.Paid -> currencyString(R.string.theme_price, rule.price)
        is ThemeUnlockRule.Level -> stringResource(R.string.frame_level_req, rule.minLevel)
        is ThemeUnlockRule.Achievement ->
            stringResource(R.string.theme_ach_prefix, stringResource(rule.titleRes))
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, color = TextMuted, fontSize = 14.sp)
        Text(
            text = buildAnnotatedString {
                append(condition)
                if (unlocked) {
                    append("  ")
                    withStyle(SpanStyle(color = StatusGreen)) {
                        append(stringResource(R.string.theme_unlocked_label))
                    }
                }
            },
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun AvatarEconomyRow(
    type: CloudAvatarType,
    unlocked: Boolean
) {
    val title = stringResource(type.titleRes)
    val condition = when (val rule = type.unlockRule) {
        is ThemeUnlockRule.Free -> stringResource(R.string.theme_free_label)
        is ThemeUnlockRule.Paid -> currencyString(R.string.theme_price, rule.price)
        is ThemeUnlockRule.Achievement ->
            stringResource(R.string.theme_ach_prefix, stringResource(rule.titleRes))
        is ThemeUnlockRule.Level -> stringResource(R.string.frame_level_req, rule.minLevel)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, color = TextMuted, fontSize = 14.sp)
        Text(
            text = buildAnnotatedString {
                append(condition)
                if (unlocked) {
                    append("  ")
                    withStyle(SpanStyle(color = StatusGreen)) {
                        append(stringResource(R.string.theme_unlocked_label))
                    }
                }
            },
            color = TextPrimary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
