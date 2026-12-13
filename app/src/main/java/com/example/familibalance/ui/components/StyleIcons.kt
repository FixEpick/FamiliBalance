package com.example.familibalance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.GoldBright
import com.example.familibalance.ui.theme.icons.ClayIcon

/**
 * «Служебные» иконки магазина стиля: галочка, замок, кубок, звезда, монета.
 *
 * Раньше здесь были собственные контурные глифы на сетке 16×16: они
 * решали проблему эмодзи (одинаковый вид на всех прошивках), но рядом
 * с объёмными маскотами выглядели как тонкие пиктограммы. Теперь это
 * тонкие обёртки над общим «глиняным» набором (`ui.theme.icons`):
 * геометрия и материал живут в одном месте, а сигнатуры компонентов
 * сохранены, поэтому экраны магазина менять не пришлось.
 *
 * Все иконки декоративные: смысл озвучивает текст рядом, поэтому
 * семантику выставляет вызывающий экран.
 */

/**
 * Галочка «выбрано».
 *
 * [strokeWidth] оставлен для совместимости: толщина штриха теперь
 * пропорциональна размеру иконки, а не задаётся вручную.
 */
@Composable
fun ClayCheckIcon(
    modifier: Modifier = Modifier,
    size: Dp = 12.dp,
    tint: Color = Color.White,
    @Suppress("UNUSED_PARAMETER") strokeWidth: Dp = 2.dp
) {
    ClayIcon(type = CloudIconType.CHECK, modifier = modifier, size = size, baseColor = tint)
}

/** Замок: закрытая награда или закрытый аватар. */
@Composable
fun ClayLockIcon(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = Color.White
) {
    ClayIcon(type = CloudIconType.LOCK, modifier = modifier, size = size, baseColor = tint)
}

/** Кубок достижения: открывается достижением, а не покупкой. */
@Composable
fun ClayTrophyIcon(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = GoldBright
) {
    ClayIcon(type = CloudIconType.TROPHY, modifier = modifier, size = size, baseColor = tint)
}

/** Звезда уровня. */
@Composable
fun ClayStarIcon(
    modifier: Modifier = Modifier,
    size: Dp = 14.dp,
    tint: Color = GoldBright
) {
    ClayIcon(type = CloudIconType.STAR, modifier = modifier, size = size, baseColor = tint)
}

/** Монета: цена в магазине и награда в капсуле. */
@Composable
fun ClayCoinIcon(
    modifier: Modifier = Modifier,
    size: Dp = 12.dp,
    tint: Color = GoldBright
) {
    ClayIcon(type = CloudIconType.COIN, modifier = modifier, size = size, baseColor = tint)
}

/** Вид иконки на затемняющей подложке закрытого элемента. */
enum class LockIconKind { LOCK, TROPHY, STAR }

/**
 * Затемнение закрытого аватара/темы с иконкой причины блокировки.
 *
 * Раньше этот компонент жил в `AvatarShopContent.kt` и рисовал эмодзи
 * строкой — теперь он общий для «Аватаров» и «Рамок».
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
