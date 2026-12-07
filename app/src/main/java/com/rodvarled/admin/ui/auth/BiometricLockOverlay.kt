package com.rodvarled.admin.ui.auth

import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Person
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.LightSystemBarIcons
import com.rodvarled.admin.ui.components.pressScale
import com.rodvarled.admin.ui.theme.RodvarLed
import com.rodvarled.admin.ui.theme.RodvarNight
import com.rodvarled.admin.ui.theme.RodvarNightDeep
import com.rodvarled.admin.ui.theme.RodvarOnNightMuted
import com.rodvarled.admin.ui.theme.RodvarOnRedContainer
import com.rodvarled.admin.ui.theme.RodvarRedContainer

@Composable
fun BiometricLockOverlay(
    userName: String,
    errorMessage: String?,
    onAuthenticateClick: () -> Unit,
    onLogoutClick: () -> Unit
) {
    LightSystemBarIcons(navigationBar = true)

    val firstName = userName.trim().substringBefore(' ').ifBlank { "Rodvar" }

    // Onda que sale del botón de la huella para invitar a tocarlo.
    val transition = rememberInfiniteTransition(label = "onda")
    val wave by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1800, easing = LinearOutSlowInEasing), RepeatMode.Restart),
        label = "radio"
    )
    val interaction = remember { MutableInteractionSource() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RodvarNightDeep)
            .systemBarsPadding()
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                "Hola, $firstName",
                style = MaterialTheme.typography.displaySmall,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Text(
                "Toca la huella para entrar",
                style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                color = RodvarOnNightMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp)
            )

            Spacer(Modifier.height(48.dp))

            Surface(
                onClick = onAuthenticateClick,
                shape = RoundedCornerShape(64.dp),
                color = RodvarNight,
                contentColor = RodvarLed,
                interactionSource = interaction,
                modifier = Modifier
                    .size(190.dp)
                    .pressScale(interaction)
                    .drawBehind {
                        val spread = 34.dp.toPx() * wave
                        drawRoundRect(
                            color = RodvarLed.copy(alpha = 0.55f * (1f - wave)),
                            topLeft = Offset(-spread, -spread),
                            size = Size(size.width + spread * 2, size.height + spread * 2),
                            cornerRadius = CornerRadius(64.dp.toPx() + spread)
                        )
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        Icons.Outlined.Fingerprint,
                        contentDescription = "Entrar con mi huella",
                        modifier = Modifier.size(104.dp)
                    )
                }
            }

            if (errorMessage != null) {
                Surface(
                    color = RodvarRedContainer,
                    contentColor = RodvarOnRedContainer,
                    shape = RoundedCornerShape(18.dp),
                    modifier = Modifier.padding(top = 48.dp)
                ) {
                    Text(
                        errorMessage,
                        style = MaterialTheme.typography.titleSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        BigButton(
            text = "Usar otra cuenta",
            icon = Icons.Outlined.Person,
            style = BigButtonStyle.DarkOutline,
            onClick = onLogoutClick
        )
    }
}
