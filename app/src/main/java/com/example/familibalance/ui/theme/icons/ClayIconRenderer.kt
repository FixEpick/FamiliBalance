package com.example.familibalance.ui.theme.icons

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.familibalance.ui.components.FixIcon
import com.example.familibalance.ui.components.fixIconFor
import com.example.familibalance.ui.theme.AppThemeConfig
import com.example.familibalance.ui.theme.CloudIconType
import com.example.familibalance.ui.theme.avatar.blendColor

/**
 * Точка входа для иконок разделов.
 *
 * Все иконки разделов — растровые (наборы `fix_all_icons_complete` и
 * `fix_missing_icons`): [ClayIcon] просто делегирует в [FixIcon].
 * Векторный движок остался только для игровых иконок ([ClayGameIcon])
 * и для «глиняной» плашки под иконку ([ClayIconPlate]).
 */

/**
 * Общий холст векторных иконок: центрирует сетку 100×100 и масштабирует
 * её под размер слота. Используется [ClayGameIcon].
 */
@Composable
internal fun ClayIconCanvas(
    modifier: Modifier = Modifier,
    size: Dp,
    contentDescription: String? = null,
    draw: DrawScope.() -> Unit
) {
    val semantic = if (contentDescription != null) {
        Modifier.semantics { this.contentDescription = contentDescription }
    } else {
        Modifier
    }
    Canvas(modifier = modifier.then(semantic).size(size)) {
        val unit = this.size.minDimension / 100f
        val dx = (this.size.width - 100f * unit) / 2f
        val dy = (this.size.height - 100f * unit) / 2f
        withTransform({
            translate(dx, dy)
            scale(unit, unit, Offset.Zero)
        }) {
            draw()
        }
    }
}

/**
 * Иконка раздела.
 *
 * Рисуется растровым набором; для моно-версий явный [baseColor]
 * применяется через `ColorFilter.tint`, для цветных — игнорируется.
 * Для типов без растра (`CELEBRATION`) иконка не рисуется.
 */
@Composable
fun ClayIcon(
    type: CloudIconType,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    baseColor: Color = Color.Unspecified,
    contentDescription: String? = null
) {
    val fixType = fixIconFor(type) ?: return
    FixIcon(
        type = fixType,
        modifier = modifier,
        size = size,
        tint = baseColor,
        contentDescription = contentDescription
    )
}

/**
 * Плашка под иконку: приподнятая «глиняная» плитка вместо прежней
 * плоской заливки акцентом с прозрачностью.
 *
 * Основа — смесь фона карточки и акцента темы: плашка держит иконку
 * на любом фоне, но не превращается во второе цветовое пятно.
 */
@Composable
internal fun ClayIconPlate(
    theme: AppThemeConfig,
    modifier: Modifier = Modifier
) {
    val base = blendColor(
        from = theme.cardBackground,
        to = theme.accent,
        fraction = if (theme.isDark) 0.22f else 0.14f
    )
    val shade = clayIconShade(base)
    val outline = theme.accent.copy(alpha = 0.30f)
    Canvas(modifier = modifier) {
        drawClayPlate(shade = shade, outline = outline)
    }
}
