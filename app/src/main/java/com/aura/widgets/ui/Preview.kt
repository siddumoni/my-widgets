package com.aura.widgets.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import com.aura.widgets.core.model.WidgetDesign
import com.aura.widgets.core.render.WidgetRenderer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Renders the exact home-screen pipeline (same renderer) over a wallpaper-like backdrop. */
@Composable
fun DesignPreview(design: WidgetDesign, modifier: Modifier = Modifier, version: Int = 0) {
    val ctx = LocalContext.current
    val ratio = design.widthDp.toFloat() / design.heightDp.coerceAtLeast(1)
    BoxWithConstraints(
        modifier
            .aspectRatio(ratio)
            .background(Brush.linearGradient(listOf(Color(0xFF3B6EA5), Color(0xFF8E5CA8), Color(0xFFE08A5C)))),
    ) {
        val wPx = constraints.maxWidth.coerceAtLeast(2)
        val hPx = (wPx / ratio).toInt().coerceAtLeast(2)
        val density = wPx.toFloat() / design.widthDp.coerceAtLeast(1)
        val bmp by produceState<ImageBitmap?>(null, design, wPx, version) {
            value = withContext(Dispatchers.Default) {
                WidgetRenderer.render(ctx, design, wPx, hPx, density, drawLive = true).bitmap.asImageBitmap()
            }
        }
        bmp?.let { Image(it, contentDescription = design.name, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
    }
}
