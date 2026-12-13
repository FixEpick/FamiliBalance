package com.example.familibalance.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.theme.GoldBright
import com.example.familibalance.ui.theme.design.GlowTokens

/**
 * Векторные «служебные» иконки магазина стиля.
 *
 * Раньше здесь стояли эмодзи (🔒, 🏆, ✓): они по-разному выглядят на
 * разных прошивках и «прыгают» по размеру и базовой линии в зависимости
 * от системного шрифта. Векторные иконки на сетке 16×16 дают одинаковый
 * результат на любом устройстве и единую толщину штриха с маскотами.
 *
 * Все иконки декоративные: смысл озвучивает текст рядом, поэтому
 * семантику выставляет вызывающий экран.
 */

/** Толщина штриха в юнитах сетки 16×16 — общая для всего набора. */
private const val ICON_STROKE_UNITS = 1.6f

/** Галочка «выбрано»: толстый штрих со скруглёнными концами. */
@Composable
fun ClayCheckIcon(
    modifier: Modifier = Modifier,
    size: Dp = 12.dp,
    tint: Color = Color.White,
    strokeWidth: Dp = 2.dp
) {
    Canvas(modifier.size(size)) {
        val u = this.size.width / 16f
        val path = Path().apply {
            moveTo(3.2f * u, 8.7f * u)
            lineTo(6.5f * u, 11.8f * u)
            lineTo(12.8f * u, 4.4f * u)
        }
        drawPath(
            path = path,
            color = tint,
            style = Stroke(
                width = strokeWidth.toPx(),
                cap = StrokeCap.Round,
                join = StrokeJoin.Round
            )
        )
    }
}

/** Замок: скруглённая дужка + «пухлый» корпус с верхним бликом. */
@Composable
fun ClayLockIcon(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = Color.White
) {
    Canvas(modifier.size(size)) {
        val u = this.size.width / 16f
        val stroke = Stroke(ICON_STROKE_UNITS * u, cap = StrokeCap.Round)
        // Дужка.
        drawArc(
            color = tint,
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(4.6f * u, 2.4f * u),
            size = Size(6.8f * u, 6.8f * u),
            style = stroke
        )
        // Корпус.
        drawRoundRect(
            color = tint,
            topLeft = Offset(2.9f * u, 7.0f * u),
            size = Size(10.2f * u, 6.8f * u),
            cornerRadius = CornerRadius(2.4f * u),
            style = stroke
        )
        // Блик — «глиняная» фаска, а не плоская иконка.
        drawLine(
            color = Color.White.copy(alpha = 0.28f),
            start = Offset(4.8f * u, 8.8f * u),
            end = Offset(11.2f * u, 8.8f * u),
            strokeWidth = 0.9f * u,
            cap = StrokeCap.Round
        )
    }
}

/** Кубок достижения: чаша с заливкой, ручки, ножка и основание. */
@Composable
fun ClayTrophyIcon(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = GoldBright
) {
    Canvas(modifier.size(size)) {
        val u = this.size.width / 16f
        val rect = Size(7.0f * u, 6.0f * u)
        val topLeft = Offset(4.5f * u, 2.4f * u)
        val radius = CornerRadius(2.2f * u)
        drawRoundRect(
            color = tint.copy(alpha = GlowTokens.CHIP_FILL_ALPHA),
            topLeft = topLeft,
            size = rect,
            cornerRadius = radius
        )
        drawRoundRect(
            color = tint,
            topLeft = topLeft,
            size = rect,
            cornerRadius = radius,
            style = Stroke(ICON_STROKE_UNITS * u)
        )
        // Ручки.
        drawArc(
            color = tint,
            startAngle = 90f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(1.3f * u, 3.2f * u),
            size = Size(4.2f * u, 4.2f * u),
            style = Stroke(1.4f * u, cap = StrokeCap.Round)
        )
        drawArc(
            color = tint,
            startAngle = 270f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = Offset(10.5f * u, 3.2f * u),
            size = Size(4.2f * u, 4.2f * u),
            style = Stroke(1.4f * u, cap = StrokeCap.Round)
        )
        // Ножка и основание.
        drawLine(
            color = tint,
            start = Offset(8f * u, 8.4f * u),
            end = Offset(8f * u, 11.2f * u),
            strokeWidth = 1.4f * u
        )
        drawRoundRect(
            color = tint,
            topLeft = Offset(5.3f * u, 11.2f * u),
            size = Size(5.4f * u, 2.0f * u),
            cornerRadius = CornerRadius(0.8f * u),
            style = Stroke(1.3f * u)
        )
    }
}

/** Звезда уровня: её открывает достижение уровня, а не покупка. */
@Composable
fun ClayStarIcon(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = GoldBright
) {
    Canvas(modifier.size(size)) {
        val u = this.size.width / 16f
        val path = Path().apply {
            moveTo(8f * u, 1.6f * u)
            lineTo(9.9f * u, 5.9f * u)
            lineTo(14.4f * u, 6.5f * u)
            lineTo(11.1f * u, 9.6f * u)
            lineTo(12f * u, 14.2f * u)
            lineTo(8f * u, 11.9f * u)
            lineTo(4f * u, 14.2f * u)
            lineTo(4.9f * u, 9.6f * u)
            lineTo(1.6f * u, 6.5f * u)
            lineTo(6.1f * u, 5.9f * u)
            close()
        }
        drawPath(path, tint.copy(alpha = GlowTokens.CHIP_FILL_ALPHA))
        drawPath(
            path = path,
            color = tint,
            style = Stroke(1.3f * u, join = StrokeJoin.Round)
        )
    }
}

/** Монета: мягкий диск с фаской и световым ободком. */
@Composable
fun ClayCoinIcon(
    modifier: Modifier = Modifier,
    size: Dp = 12.dp,
    tint: Color = GoldBright
) {
    Canvas(modifier.size(size)) {
        val u = this.size.width / 16f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = 7f * u
        drawCircle(color = tint.copy(alpha = 0.18f), radius = radius, center = center)
        drawCircle(
            color = tint,
            radius = radius,
            center = center,
            style = Stroke(1.5f * u)
        )
        // Верхне-левый блик: свет всегда сверху-слева, как у маскотов.
        drawArc(
            color = Color.White.copy(alpha = 0.35f),
            startAngle = 170f,
            sweepAngle = 90f,
            useCenter = false,
            topLeft = Offset(center.x - radius * 0.82f, center.y - radius * 0.82f),
            size = Size(radius * 1.64f, radius * 1.64f),
            style = Stroke(1.2f * u, cap = StrokeCap.Round)
        )
    }
}

/** Причина блокировки → иконка. Покупка и уровень — не «достижение». */
enum class LockIconKind { LOCK, TROPHY, STAR }

/**
 * Затемнение закрытой карточки (аватар или рамка).
 *
 * Мягкий радиальный вигнет вместо плоской чёрной плашки: центр почти
 * прозрачный, поэтому блики и объём «глиняной» головы остаются
 * различимыми, а иконка лежит на маленькой плашке с тенью.
 *
 * Раньше этот компонент жил в `AvatarShopContent.kt` и рисовал эмодзи
 * строкой — теперь он общий для «Аватаров» и «Рамок» и работает
 * на векторных иконках.
 */
@Composable
internal fun AvatarLockScrim(
    icon: LockIconKind,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.radialGradient(
                    colors = listOf(
                        Color.Black.copy(alpha = 0.04f),
                        Color.Black.copy(alpha = 0.18f),
                        Color.Black.copy(alpha = 0.32f)
                    )
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(26.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.42f)),
            contentAlignment = Alignment.Center
        ) {
            when (icon) {
                LockIconKind.LOCK -> ClayLockIcon(size = 14.dp)
                LockIconKind.TROPHY -> ClayTrophyIcon(size = 14.dp)
                LockIconKind.STAR -> ClayStarIcon(size = 14.dp)
            }
        }
    }
}
