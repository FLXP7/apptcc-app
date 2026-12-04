package com.example.apptcc.avatar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage

@Composable
fun AvatarItemThumbnail(
    item: AvatarShopItem,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val rawSource = item.drawableResOrUrl.trim()
    val isRemoteUrl = rawSource.startsWith("http://") || rawSource.startsWith("https://")
    val resolvedResId = remember(rawSource) {
        if (rawSource.isEmpty() || isRemoteUrl) {
            0
        } else {
            rawSource.toIntOrNull()
                ?: context.resources.getIdentifier(rawSource, "drawable", context.packageName)
        }
    }

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        if (isRemoteUrl || resolvedResId != 0) {
            AsyncImage(
                model = if (isRemoteUrl) rawSource else resolvedResId,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            LudikoVectorThumbnail(
                drawableKey = rawSource,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
