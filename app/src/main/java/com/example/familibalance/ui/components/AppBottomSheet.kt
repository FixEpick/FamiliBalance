package com.example.familibalance.ui.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.familibalance.AppLocaleContent
import com.example.familibalance.ui.theme.GlassStroke
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.design.ScrimTokens
import com.example.familibalance.ui.theme.surfaceElevated

/**
 * Единая нижняя шторка приложения.
 *
 * Раньше каждая шторка (купон, признание, вывод наличных, магазин стиля,
 * настройки, правила) сама собирала `ModalBottomSheet` с одинаковым, но
 * разъехавшимся по мелочам набором параметров: где-то другой цвет фона,
 * где-то нет отступа под навигационную панель, где-то своя ручка.
 *
 * Здесь зафиксированы:
 * - фон и цвет текста — из активной темы, ручка — цвет рамки темы;
 * - затемнение (scrim) — оттенок фона темы (`ScrimTokens`), а не чистый
 *   чёрный: на тёмно-синей палитре чёрный выглядит «провалом»;
 * - скругление верхних углов, отступы контента и отступ под навигацию;
 * - шторка всегда открывается сразу на всю высоту (без промежуточной);
 * - [AppLocaleContent] — строки резолвятся в локали приложения, а не
 *   системной (шторка живёт в отдельном окне).
 *
 * Кривую анимации самого `ModalBottomSheet` Material3 наружу не отдаёт,
 * поэтому «единая кривая замедления» обеспечивается одинаковыми
 * параметрами запуска во всех шторках.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppBottomSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    /** Включает вертикальную прокрутку контента (по умолчанию включена). */
    scrollable: Boolean = true,
    /** Поднимает контент над клавиатурой — нужно шторкам с полями ввода. */
    imeAware: Boolean = false,
    /** Отступ под системную навигацию; выключают шторки со своим Box-контейнером. */
    applyNavigationBarsPadding: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(
        start = 20.dp,
        end = 20.dp,
        // Небольшой отступ сверху: без него контент шторки прилипал
        // к ручке/верхнему краю.
        top = 8.dp,
        bottom = 32.dp
    ),
    horizontalAlignment: Alignment.Horizontal = Alignment.Start,
    content: @Composable ColumnScope.() -> Unit
) {
    val theme = LocalAppTheme.current
    val scrollState = rememberScrollState()
    // Состояние создаём внутри обёртки: помимо единообразия это скрывает
    // экспериментальный тип из публичной сигнатуры — вызывающим шторкам
    // не нужен @OptIn(ExperimentalMaterial3Api::class).
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = sheetState,
        // Второй уровень поверхности: шторка заметно «над» экраном, а не
        // сливается с ним цветом фона.
        containerColor = theme.surfaceElevated,
        contentColor = theme.primaryText,
        scrimColor = ScrimTokens.color,
        // Радиус следует характеру темы (см. cornerScale).
        shape = RoundedCornerShape(
            topStart = 24.dp * theme.cornerScale,
            topEnd = 24.dp * theme.cornerScale
        ),
        dragHandle = { BottomSheetDefaults.DragHandle(color = GlassStroke) }
    ) {
        // ModalBottomSheet отдаёт ColumnScope — сохраняем его, чтобы контент
        // мог пользоваться weight()/align() внутри Column.
        val columnScope = this
        AppLocaleContent {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (applyNavigationBarsPadding) {
                            Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                        } else {
                            Modifier
                        }
                    )
                    .then(if (imeAware) Modifier.imePadding() else Modifier)
                    .then(if (scrollable) Modifier.verticalScroll(scrollState) else Modifier)
                    .padding(contentPadding),
                horizontalAlignment = horizontalAlignment
            ) {
                columnScope.content()
            }
        }
    }
}
