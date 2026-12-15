package com.example.familibalance.ui.theme.avatar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.familibalance.ui.components.AvatarLockScrim
import com.example.familibalance.ui.components.LockIconKind
import com.example.familibalance.ui.components.MiniBalanceCard
import com.example.familibalance.ui.theme.AvatarFrameType
import com.example.familibalance.ui.theme.CloudAvatar
import com.example.familibalance.ui.theme.CloudAvatarType
import com.example.familibalance.ui.theme.LocalAppTheme
import com.example.familibalance.ui.theme.getThemeById

/**
 * Галерея «глиняных» аватаров для быстрой визуальной проверки в IDE.
 *
 * Показывает всех 9 персонажей в боевых размерах (сетка магазина 76 dp,
 * мелкие иконки 24/32/44 dp), со всеми рамками и в закрытом состоянии,
 * в светлой и тёмной теме — без сборки и прокликивания экранов на устройстве.
 *
 * Файл лежит в `src/debug`, чтобы `@Preview` не попадал в release-сборку.
 */
@Preview(name = "Аватары 3D · светлая тема", widthDp = 400, heightDp = 720, showBackground = true)
@Composable
private fun ClayAvatarsLightPreview() {
    AvatarGallery(themeId = "CLOUD_LIGHT")
}

@Preview(name = "Аватары 3D · тёмная тема", widthDp = 400, heightDp = 720, showBackground = true)
@Composable
private fun ClayAvatarsDarkPreview() {
    AvatarGallery(themeId = "COSMIC_BLUE")
}

@Preview(
    name = "Аватары 3D · крупный шрифт 1.5×",
    widthDp = 360,
    heightDp = 720,
    fontScale = 1.5f,
    showBackground = true
)
@Composable
private fun ClayAvatarsLargeFontPreview() {
    AvatarGallery(themeId = "CLOUD_LIGHT")
}

@Preview(name = "Аватары 3D · узкий экран 320 dp", widthDp = 320, heightDp = 640, showBackground = true)
@Composable
private fun ClayAvatarsNarrowPreview() {
    AvatarGallery(themeId = "BUBBLE_GUM")
}

@Composable
private fun AvatarGallery(themeId: String) {
    val theme = getThemeById(themeId)
    CompositionLocalProvider(LocalAppTheme provides theme) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(theme.background)
                .padding(horizontal = 12.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GalleryTitle("Сетка магазина · 76 dp")

            // 3×3 — ровно как в магазине стиля.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CloudAvatarType.entries.chunked(3).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        row.forEach { type ->
                            CloudAvatar(avatarId = type.name, size = 76.dp)
                        }
                    }
                }
            }

            GalleryTitle("Масштабы · 24 / 32 / 44 dp")

            listOf(24.dp, 32.dp, 44.dp).forEach { avatarSize ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    CloudAvatarType.entries.forEach { type ->
                        CloudAvatar(avatarId = type.name, size = avatarSize)
                    }
                }
            }

            GalleryTitle("Рамки · мини-карточка баланса")

            AvatarFrameType.entries.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    row.forEach { frame ->
                        MiniBalanceCard(
                            type = frame,
                            modifier = Modifier.width(104.dp)
                        )
                    }
                }
            }

            GalleryTitle("Закрыто · как в магазине")

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CloudAvatarType.entries.take(5).forEach { type ->
                    Box {
                        CloudAvatar(avatarId = type.name, size = 56.dp)
                        AvatarLockScrim(
                            icon = LockIconKind.LOCK,
                            modifier = Modifier.matchParentSize()
                        )
                    }
                }
            }

            // Мимика: те же лица, но с прищуром (HAPPY) и звёздочками (EXCITED).
            listOf(
                "Обычное" to ClayAvatarExpression.NEUTRAL,
                "Довольное (HAPPY)" to ClayAvatarExpression.HAPPY,
                "Восторг (EXCITED)" to ClayAvatarExpression.EXCITED
            ).forEach { (label, expression) ->
                GalleryTitle("Эмоция · $label")
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    CloudAvatarType.entries.forEach { type ->
                        CloudAvatar(
                            avatarId = type.name,
                            size = 30.dp,
                            expression = expression
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GalleryTitle(text: String) {
    Text(
        text = text,
        color = LocalAppTheme.current.primaryText.copy(alpha = 0.75f),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold
    )
}
