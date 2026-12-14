package com.example.familibalance.ui.theme

import androidx.annotation.StringRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familibalance.R
import com.example.familibalance.ui.theme.avatar.AvatarArtwork
import com.example.familibalance.ui.theme.avatar.ClayAvatarExpression
import com.example.familibalance.ui.theme.avatar.ClayAvatarStyle
import com.example.familibalance.ui.theme.avatar.RasterAvatarArt
import com.example.familibalance.ui.theme.avatar.avatarCloudBackdrop
import com.example.familibalance.ui.theme.avatar.avatarCloudHaloAlpha
import com.example.familibalance.ui.theme.avatar.avatarOutlineColor
import com.example.familibalance.ui.theme.avatar.clayMuted
import com.example.familibalance.ui.theme.avatar.drawAlienAvatar
import com.example.familibalance.ui.theme.avatar.drawAstronautAvatar
import com.example.familibalance.ui.theme.avatar.drawAvatarFrame
import com.example.familibalance.ui.theme.avatar.drawCatAvatar
import com.example.familibalance.ui.theme.avatar.drawDragonAvatar
import com.example.familibalance.ui.theme.avatar.drawNinjaAvatar
import com.example.familibalance.ui.theme.avatar.drawPandaAvatar
import com.example.familibalance.ui.theme.avatar.drawPirateAvatar
import com.example.familibalance.ui.theme.avatar.drawRobotAvatar
import com.example.familibalance.ui.theme.avatar.drawUnicornAvatar
import com.example.familibalance.ui.theme.design.ClayGeometry

/**
 * Аватары персонажей в стиле «Cloud Style» + псевдо-3D (claymorphism):
 * крупная объёмная голова с бликами и мягкими тенями на фоне облака
 * и маленькими облачками снизу.
 *
 * Вся «глина» живёт в пакете [com.example.familibalance.ui.theme.avatar]
 * (хелперы DrawScope + персонажи), здесь остаются только данные,
 * маппинг legacy-ID и сам composable.
 *
 * В профиль сохраняется [CloudAvatarType.name] ("CAT", "PANDA", ...).
 * Старые строковые ID/эмодзи маппятся через [cloudAvatarTypeOf].
 */
enum class CloudAvatarType(
    @StringRes val titleRes: Int,
    val unlockRule: ThemeUnlockRule = ThemeUnlockRule.Free
) {
    CAT(R.string.avatar_cat),
    PANDA(R.string.avatar_panda),
    ALIEN(R.string.avatar_alien),
    UNICORN(R.string.avatar_unicorn),
    ROBOT(R.string.avatar_robot, ThemeUnlockRule.Paid(price = 150)),
    NINJA(R.string.avatar_ninja, ThemeUnlockRule.Paid(price = 150)),
    PIRATE(R.string.avatar_pirate, ThemeUnlockRule.Paid(price = 150)),
    ASTRONAUT(
        R.string.avatar_astronaut,
        ThemeUnlockRule.Achievement(
            achievementTitle = "Победитель Монстров",
            titleRes = R.string.sys_ach_wardrobe_5_title
        )
    ),
    DRAGON(
        R.string.avatar_dragon,
        ThemeUnlockRule.Achievement(
            achievementTitle = "Босс Первой Парты",
            titleRes = R.string.sys_ach_diary_10_title
        )
    )
}

/** ID аватаров, доступных бесплатно по умолчанию. */
val DefaultUnlockedAvatarIds: List<String> =
    CloudAvatarType.entries.filter { it.unlockRule is ThemeUnlockRule.Free }.map { it.name }

/**
 * Доступен ли аватар профилю: бесплатный, уже купленный
 * (name в unlockedAvatars) или привязанное достижение заявлено.
 */
fun CloudAvatarType.isAvatarUnlocked(
    unlockedAvatars: List<String>,
    claimedAchievementTitles: Set<String>
): Boolean {
    if (unlockRule is ThemeUnlockRule.Free) return true
    if (name in unlockedAvatars) return true
    val ach = unlockRule as? ThemeUnlockRule.Achievement ?: return false
    return ach.achievementTitle in claimedAchievementTitles
}

/** ID аватаров, открывающихся заявленными (isClaimed) достижениями. */
fun achievementAvatarIds(claimedAchievementTitles: Set<String>): Set<String> =
    CloudAvatarType.entries.mapNotNull { type ->
        val rule = type.unlockRule as? ThemeUnlockRule.Achievement ?: return@mapNotNull null
        if (rule.achievementTitle in claimedAchievementTitles) type.name else null
    }.toSet()

/** Маппинг сохранённого avatar-строки (enum name, эмодзи, старые ID) на персонажа. */
fun cloudAvatarTypeOf(avatarId: String?): CloudAvatarType {
    val id = avatarId?.trim().orEmpty()
    if (id.isEmpty()) return CloudAvatarType.CAT
    // Точное совпадение с именем enum (новый формат).
    CloudAvatarType.entries.firstOrNull { it.name.equals(id, ignoreCase = true) }
        ?.let { return it }
    val lower = id.lowercase()
    return when {
        lower.contains("panda") || lower.contains("панд") || id == "🐼" -> CloudAvatarType.PANDA
        lower.contains("alien") || lower.contains("пришелец") ||
            lower.contains("иноплан") || id == "👽" || id == "🛸" -> CloudAvatarType.ALIEN
        lower.contains("unicorn") || lower.contains("единорог") || id == "🦄" -> CloudAvatarType.UNICORN
        lower.contains("astro") || lower.contains("космо") ||
            id == "🚀" || id.contains("🧑‍🚀") -> CloudAvatarType.ASTRONAUT
        lower.contains("robot") || lower.contains("робот") || id == "🤖" -> CloudAvatarType.ROBOT
        lower.contains("dragon") || lower.contains("дракон") || id == "🐉" -> CloudAvatarType.DRAGON
        lower.contains("ninja") || lower.contains("ниндзя") || id == "🥷" -> CloudAvatarType.NINJA
        lower.contains("pirate") || lower.contains("пират") ||
            id == "🏴‍☠️" || id == "🦜" -> CloudAvatarType.PIRATE
        lower.contains("cat") || lower.contains("кот") ||
            id == "🐱" || id == "🐈" || id == "🧒" -> CloudAvatarType.CAT
        else -> CloudAvatarType.CAT
    }
}


/** Период «дыхания» свечения рамки и полного оборота блика. */
private const val FRAME_PULSE_MS = 1600
private const val FRAME_SPIN_MS = 9000

@Composable
fun CloudAvatar(
    avatarId: String?,
    modifier: Modifier = Modifier,
    size: Dp = 48.dp,
    contentDescription: String? = null,
    frameId: String? = null,
    /**
     * Живые эффекты рамки: «дыхание» свечения и медленный оборот блика.
     * По умолчанию выключены — в сетке 3×3 девять бесконечных анимаций
     * грели бы кадры впустую. Включаем только на крупных превью
     * (магазин рамок и маскот в карточке баланса).
     */
    animateFrame: Boolean = false,
    /**
     * Мимика персонажа: `HAPPY` — прищур и улыбка шире, `EXCITED` —
     * звёздочки в глазах. `NEUTRAL` по умолчанию сохраняет прежние лица.
     */
    expression: ClayAvatarExpression = ClayAvatarExpression.NEUTRAL
) {
    val type = cloudAvatarTypeOf(avatarId)
    val frameType = avatarFrameTypeOf(frameId)

    val framePulse: Float
    val frameSpin: Float
    if (animateFrame && frameType != AvatarFrameType.NONE) {
        val motion = rememberInfiniteTransition(label = "avatarFrameMotion")
        framePulse = motion.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(FRAME_PULSE_MS, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "framePulse"
        ).value
        frameSpin = motion.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(FRAME_SPIN_MS, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "frameSpin"
        ).value
    } else {
        framePulse = 0f
        frameSpin = 0f
    }

    val mod = if (contentDescription != null) {
        modifier.semantics { this.contentDescription = contentDescription }
    } else modifier

    // Новая растровая система аватаров. Переключается одной константой
    // (AvatarArtwork.mode): векторная отрисовка ниже остаётся нетронутой.
    if (AvatarArtwork.usesRaster) {
        RasterAvatarArt(
            type = type,
            expression = expression,
            frameType = frameType,
            framePulse = framePulse,
            frameSpin = frameSpin,
            side = size,
            modifier = mod
        )
        return
    }

    val theme = LocalAppTheme.current
    // Контур и подложка считаются от темы с гарантией контраста
    // (см. AvatarThemeContrast) — маскот не теряется на тёмном фоне.
    val outline = avatarOutlineColor(theme)
    val cloudBg = avatarCloudBackdrop(theme)
    val haloAlpha = avatarCloudHaloAlpha(theme)
    // Уровень детализации зависит от dp, а не от плотности экрана:
    // на 24 dp усы и решётки неразличимы, поэтому формы упрощаются,
    // а блик усиливается (см. ClayAvatarStyle.glossBoost).
    val detail = ((size.value - ClayGeometry.DETAIL_MIN_DP) / ClayGeometry.DETAIL_RANGE_DP)
        .coerceIn(0f, 1f)
    // Закрытый аватар обесцвечивается целиком: силуэт остаётся
    // узнаваемым, но карточка читается как «недоступно».
    Canvas(
        modifier = mod
            .size(size)
            .clayMuted(expression == ClayAvatarExpression.LOCKED)
    ) {
        val unit = this.size.width / 100f
        val style = ClayAvatarStyle(
            outline = outline,
            strokeWidth = ClayGeometry.OUTLINE_STROKE,
            detail = detail,
            expression = expression,
            // Цветной rim справа: единственный «неон» у маскота.
            accent = theme.accent
        )
        withTransform({ scale(unit, unit, Offset.Zero) }) {
            // Слой 0: мягкий ореол — отделяет силуэт от тёмной карточки.
            if (haloAlpha > 0f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = haloAlpha), Color.Transparent),
                        center = Offset(50f, 58f),
                        radius = 46f
                    ),
                    radius = 46f,
                    center = Offset(50f, 58f)
                )
            }
            // Слой 1: облако-подложка
            drawCloudUnit(50f, 58f, 36f, cloudBg)
            // Слой 2: объёмный персонаж
            drawAvatarCharacter(type, style)
            // Слой 3: маленькие облачка снизу (по краям, чтобы не спорить с лапками)
            drawMiniCloudUnit(22f, 93f, 8f, outline)
            drawMiniCloudUnit(78f, 94f, 6.5f, outline)
            // Слой 4: рамка аватара (вокруг головы, не перекрывая лицо)
            drawAvatarFrame(frameType, pulse = framePulse, spin = frameSpin)
        }
    }
}

/** Диспетчер персонажей: объёмные реализации живут в пакете `ui.theme.avatar`. */
private fun DrawScope.drawAvatarCharacter(type: CloudAvatarType, style: ClayAvatarStyle) {
    when (type) {
        CloudAvatarType.CAT -> drawCatAvatar(style)
        CloudAvatarType.PANDA -> drawPandaAvatar(style)
        CloudAvatarType.ALIEN -> drawAlienAvatar(style)
        CloudAvatarType.UNICORN -> drawUnicornAvatar(style)
        CloudAvatarType.ASTRONAUT -> drawAstronautAvatar(style)
        CloudAvatarType.ROBOT -> drawRobotAvatar(style)
        CloudAvatarType.DRAGON -> drawDragonAvatar(style)
        CloudAvatarType.NINJA -> drawNinjaAvatar(style)
        CloudAvatarType.PIRATE -> drawPirateAvatar(style)
    }
}
