package com.example.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import coil.request.ImageRequest
import coil.size.Precision
import com.example.util.DeviceProfileDetector

@Composable
fun MediaPosterImage(
    imageUrl: String,
    @DrawableRes fallbackRes: Int,
    contentDescription: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    targetWidthPx: Int? = null,
    targetHeightPx: Int? = null,
) {
    val context = LocalContext.current
    val isLowSpec = remember(context) { DeviceProfileDetector.detect(context).isLowSpecTv }
    val isRemote = imageUrl.startsWith("http://") || imageUrl.startsWith("https://")
    if (isRemote) {
        val request = remember(imageUrl, isLowSpec, targetWidthPx, targetHeightPx) {
            ImageRequest.Builder(context)
                .data(imageUrl)
                .crossfade(!isLowSpec)
                .allowRgb565(isLowSpec)
                .precision(Precision.INEXACT)
                .apply {
                    if (targetWidthPx != null && targetHeightPx != null) {
                        size(targetWidthPx, targetHeightPx)
                    }
                }
                .build()
        }
        AsyncImage(
            model = request,
            contentDescription = contentDescription,
            placeholder = painterResource(id = fallbackRes),
            error = painterResource(id = fallbackRes),
            contentScale = contentScale,
            modifier = modifier,
        )
    } else {
        Image(
            painter = painterResource(id = fallbackRes),
            contentDescription = contentDescription,
            contentScale = contentScale,
            modifier = modifier,
        )
    }
}
