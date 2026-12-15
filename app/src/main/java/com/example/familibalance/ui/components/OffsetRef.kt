package com.example.familibalance.ui.components

import androidx.compose.ui.geometry.Offset

/**
 * Изменяемая ссылка на позицию в координатах экрана.
 *
 * Обычное поле, а не Compose-state: координаты обновляются в layout-фазе
 * (`Modifier.onGloballyPositioned`, который вызывается на каждом проходе
 * раскладки — в том числе на каждом кадре прокрутки списка) и нужны только
 * в момент действия пользователя (запуск полёта монетки, клик по кнопке).
 *
 * Хранение такой позиции в `mutableStateOf` инвалидировало бы читающий
 * composable на каждом кадре прокрутки — это лишние рекомпозиции.
 */
class OffsetRef(initial: Offset = Offset.Zero) {
    var value: Offset = initial
}
