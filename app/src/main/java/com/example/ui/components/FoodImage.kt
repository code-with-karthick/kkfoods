package com.example.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.data.resolveFoodDrawable

@Composable
fun KkFoodImage(
    imageKey: String,
    imageUrl: String,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    val fallbackRes = resolveFoodDrawable(imageKey)
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(fallbackRes)
    } else {
        null
    }
    val model: Any = if (imageUrl.startsWith("http://") || imageUrl.startsWith("https://")) {
        imageUrl
    } else {
        fallbackRes
    }

    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        placeholder = previewPainter,
        error = painterResource(fallbackRes),
        modifier = modifier,
        contentScale = contentScale,
    )
}
