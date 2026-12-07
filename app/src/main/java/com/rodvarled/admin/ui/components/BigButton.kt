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
import androidx.compose.material3.LocalContentColor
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
import com.rodvarled.admin.ui.theme.RodvarOnRedContainer
import com.rodvarled.admin.ui.theme.RodvarOutline
import com.rodvarled.admin.ui.theme.RodvarPrimaryContainer
import com.rodvarled.admin.ui.theme.RodvarPrimaryDark
import com.rodvarled.admin.ui.theme.RodvarRed
import com.rodvarled.admin.ui.theme.RodvarRedContainer
import com.rodvarled.admin.ui.theme.RodvarSurface
import com.rodvarled.admin.ui.theme.RodvarSurfaceVariant
import com.rodvarled.admin.ui.theme.RodvarTextPrimary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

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

enum class BigButtonStyle { Primary, Money, Led, DarkOutline, Soft, White, Ghost, GhostDanger, GhostLight, Night, Dusk, Danger, DangerSolid }

/** Botón grande con icono y palabra. Con `height` menor a 60 se usa como botón secundario. */
@Composable
fun BigButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    style: BigButtonStyle = BigButtonStyle.Primary,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: Dp = 64.dp
) {
    val large = height >= 60.dp
    val corner = if (large) 24.dp else 18.dp
    val interaction = remember { MutableInteractionSource() }
    val container = when (style) {
        BigButtonStyle.Primary -> RodvarPrimary
        BigButtonStyle.Money -> RodvarSecondary
        BigButtonStyle.Led -> RodvarLed
        BigButtonStyle.Soft -> RodvarPrimaryContainer
        BigButtonStyle.White -> RodvarSurface
        BigButtonStyle.DangerSolid -> RodvarRed
        BigButtonStyle.Danger -> RodvarRedContainer
        BigButtonStyle.Night -> RodvarNight
        BigButtonStyle.Dusk -> Color(0xFF1C2A52)
        BigButtonStyle.DarkOutline, BigButtonStyle.Ghost, BigButtonStyle.GhostDanger, BigButtonStyle.GhostLight -> Color.Transparent
    }
    val content = when (style) {
        BigButtonStyle.Led -> RodvarNight
        BigButtonStyle.GhostLight -> RodvarLed
        BigButtonStyle.Soft, BigButtonStyle.Ghost -> RodvarPrimaryDark
        BigButtonStyle.White -> RodvarTextPrimary
        BigButtonStyle.Danger, BigButtonStyle.GhostDanger -> RodvarOnRedContainer
        else -> Color.White
    }
    val glowing = enabled && (style == BigButtonStyle.Primary || style == BigButtonStyle.Led)
    val border = when (style) {
        BigButtonStyle.DarkOutline -> BorderStroke(2.dp, RodvarNightBorder)
        BigButtonStyle.White -> BorderStroke(2.dp, RodvarOutline)
        else -> null
    }

    Surface(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(corner),
        color = if (enabled || container == Color.Transparent) container else RodvarSurfaceVariant,
        contentColor = if (enabled) content else RodvarTextSecondary,
        border = border,
        interactionSource = interaction,
        modifier = modifier
            .fillMaxWidth()
            .pressScale(interaction)
            .then(if (glowing) Modifier.ledGlow(corner) else Modifier)
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = height).padding(horizontal = 18.dp, vertical = if (large) 8.dp else 4.dp)
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(24.dp), color = LocalContentColor.current, strokeWidth = 3.dp)
                Spacer(Modifier.width(12.dp))
            } else if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(if (large) 26.dp else 20.dp))
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (large) 19.sp else 16.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                textAlign = TextAlign.Center
            )
        }
    }
}
