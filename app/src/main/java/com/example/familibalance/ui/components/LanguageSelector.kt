package com.example.familibalance.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.AppLocaleState
import com.example.familibalance.R
import com.example.familibalance.ui.theme.*
import com.example.familibalance.ui.theme.icons.ClayIcon

internal data class LanguageOption(val tag: String, @androidx.annotation.StringRes val nameRes: Int)

internal val languageOptions = listOf(
    LanguageOption("ru", R.string.language_ru),
    LanguageOption("en", R.string.language_en)
)

/**
 * Кнопка переключателя языка: глобус + код текущего языка (RU / EN).
 *
 * Раньше здесь была одна иконка 18 dp в круге 34 dp — на таком размере
 * глобус «схлопывался» в круг с полоской, и назначение кнопки не читалось.
 * Теперь рядом с иконкой виден код языка, а зона нажатия — 48 dp.
 */
@Composable
fun LanguageSelectorButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var showSheet by remember { mutableStateOf(false) }

    val langDesc = stringResource(R.string.a11y_language_button)
    // Тег читаем из общего состояния: кнопка и шторка всегда показывают
    // один и тот же язык.
    val code = AppLocaleState.tag.uppercase()
    val shape = RoundedCornerShape(20.dp)

    Box(
        modifier = modifier
            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
            .clip(CircleShape)
            .clickable(onClickLabel = langDesc) { showSheet = true }
            .semantics(mergeDescendants = true) { contentDescription = langDesc },
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier
                .clip(shape)
                .background(AccentColor.copy(alpha = 0.12f))
                .border(1.dp, AccentColor.copy(alpha = 0.4f), shape)
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            GameIcon(
                icon = GameIconType.Language,
                tint = AccentColor,
                size = 20.dp
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = code,
                color = AccentColor,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (showSheet) {
        LanguageSelectionBottomSheet(
            onSelect = { tag ->
                AppLocaleState.set(context, tag)
                showSheet = false
            },
            onDismiss = { showSheet = false }
        )
    }
}

/**
 * Строка выбора языка: вся область кликабельна, справа показан
 * текущий язык и шеврон. Открывает [LanguageSelectionBottomSheet].
 */
@Composable
fun LanguageSelectorRow(
    label: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showSheet by remember { mutableStateOf(false) }
    val currentNameRes = languageOptions
        .firstOrNull { it.tag == AppLocaleState.tag }
        ?.nameRes ?: R.string.language_ru
    val currentName = stringResource(currentNameRes)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .clickable { showSheet = true }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = TextPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = currentName,
            color = AccentColor,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.width(4.dp))
        GameIcon(
            icon = GameIconType.ArrowForward,
            tint = AccentColor,
            size = 16.dp
        )
    }

    if (showSheet) {
        LanguageSelectionBottomSheet(
            onSelect = { tag ->
                AppLocaleState.set(context, tag)
                showSheet = false
            },
            onDismiss = { showSheet = false }
        )
    }
}

/**
 * BottomSheet выбора языка в киберпанк-стиле.
 *
 * Активный язык берётся напрямую из [AppLocaleState], а не приходит
 * параметром: раньше галочка могла «отставать» от фактической локали,
 * если состояние поменялось после того, как кнопка-триггер уже
 * скомпоновалась.
 */
@Composable
fun LanguageSelectionBottomSheet(
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AppBottomSheet(onDismissRequest = onDismiss) {
        val currentTag = AppLocaleState.tag
        Text(
            text = stringResource(R.string.language_sheet_title),
            color = TextPrimary,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )

        languageOptions.forEach { option ->
            val selected = option.tag == currentTag
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelect(option.tag) }
                    .padding(vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(option.nameRes),
                    color = if (selected) AccentColor else TextPrimary,
                    fontSize = 16.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                    modifier = Modifier.weight(1f)
                )
                if (selected) {
                    ClayIcon(
                        type = CloudIconType.CHECK,
                        size = 18.dp,
                        baseColor = AccentColor
                    )
                }
            }
            HorizontalDivider(color = GlassStroke)
        }
    }
}
