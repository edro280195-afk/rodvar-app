package com.rodvarled.admin.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rodvarled.admin.ui.theme.RodvarLed
import com.rodvarled.admin.ui.theme.RodvarNight
import com.rodvarled.admin.ui.theme.RodvarNightBorder
import com.rodvarled.admin.ui.theme.RodvarPrimary
import com.rodvarled.admin.ui.theme.RodvarSecondary

/** Halo que late alrededor del botón principal: "sigue la luz". */
@Composable
fun Modifier.ledGlow(cornerRadius: Dp, color: Color = RodvarLed): Modifier {
    val transition = rememberInfiniteTransition(label = "halo")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "latido"
    )
    return drawBehind {
        val spread = 7.dp.toPx() * pulse
        drawRoundRect(
            color = color.copy(alpha = 0.6f - 0.35f * pulse),
            topLeft = Offset(-spread, -spread),
            size = Size(size.width + spread * 2, size.height + spread * 2),
            cornerRadius = CornerRadius(cornerRadius.toPx() + spread)
        )
    }
}

/** Se hunde un poquito al tocarlo, para que se sienta que respondió. */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.96f else 1f, label = "presionado")
    return graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

enum class BigButtonStyle { Primary, Money, Led, DarkOutline }

/** Botón grande con icono y palabra. */
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: BigButtonStyle = BigButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false
) {
    val corner = 24.dp
    val interaction = remember { MutableInteractionSource() }
    val container = when (style) {
        BigButtonStyle.Primary -> RodvarPrimary
        BigButtonStyle.Money -> RodvarSecondary
        BigButtonStyle.Led -> RodvarLed
        BigButtonStyle.DarkOutline -> Color.Transparent
    }
    val content = if (style == BigButtonStyle.Led) RodvarNight else Color.White
    val glowing = enabled && (style == BigButtonStyle.Primary || style == BigButtonStyle.Led)

    Surface(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(corner),
        color = container,
        contentColor = content,
        border = if (style == BigButtonStyle.DarkOutline) BorderStroke(2.dp, RodvarNightBorder) else null,
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .then(if (glowing) Modifier.ledGlow(corner) else Modifier)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = 64.dp).padding(horizontal = 18.dp, vertical = 8.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = content, strokeWidth = 3.dp)
                Spacer(Modifier.width(12.dp))
            } else if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 19.sp, fontWeight = FontWeight.ExtraBold),
                textAlign = TextAlign.Center
            )
        }
    }
}
