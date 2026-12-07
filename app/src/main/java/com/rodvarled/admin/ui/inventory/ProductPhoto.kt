package com.rodvarled.admin.ui.inventory

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.rodvarled.admin.ui.theme.RodvarLed

/** Foto del foco; si todavía no tiene, un foco encendido sobre fondo de noche. */
@Composable
fun ProductPhoto(url: String?, modifier: Modifier = Modifier, iconSize: Dp = 34.dp, radius: Dp = 20.dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .clip(RoundedCornerShape(radius))
            .background(Brush.radialGradient(listOf(Color(0xFF2B4478), Color(0xFF080E1F))))
    ) {
        if (url.isNullOrBlank()) {
            Icon(Icons.Outlined.Lightbulb, contentDescription = null, tint = RodvarLed, modifier = Modifier.size(iconSize))
        } else {
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
    }
}
