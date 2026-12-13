package com.example.familibalance.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import com.example.familibalance.data.supabase.PhotoStorage

/**
 * Фото квеста с разрешением ссылки.
 *
 * В профиле хранится путь внутри приватного бакета `quest-photos`, а не URL.
 * Здесь путь превращается в подписанную ссылку ([PhotoStorage.resolvePhotoUrl]),
 * а в Coil передаётся стабильный ключ кэша (сам путь) — иначе каждая новая
 * подпись считалась бы новой картинкой и фото качалось бы заново.
 *
 * Локальные `content://` и внешние ссылки проходят без изменений.
 */
@Composable
fun PhotoAsyncImage(
    source: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    // Пока ссылка подписывается — показываем пустоту, а не «битую» картинку.
    val resolved by produceState<String?>(initialValue = null, source) {
        value = PhotoStorage.resolvePhotoUrl(source)
    }

    AsyncImage(
        model = ImageRequest.Builder(context)
            .data(resolved)
            // Ключи кэша — по стабильному пути, а не по подписи с токеном.
            .memoryCacheKey(source)
            .diskCacheKey(source)
            .build(),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = contentScale
    )
}
