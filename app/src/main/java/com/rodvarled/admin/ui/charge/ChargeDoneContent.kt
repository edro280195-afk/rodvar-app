package com.rodvarled.admin.ui.charge

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavHostController
import com.rodvarled.admin.core.util.PhoneUtils
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.LightSystemBarIcons
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.components.ledGlow
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarLed
import com.rodvarled.admin.ui.theme.RodvarNight

private val DoneGreen = Color(0xFF14B36B)
private val NightMuted = Color(0xFFB9C6EA)

/** Pantalla "¡Listo!" con las salidas: mandar al cliente, ver la garantía o volver al inicio. */
@Composable
fun ChargeDoneScreen(done: ChargeDone, navController: NavHostController) {
    val context = LocalContext.current
    ChargeDoneContent(
        done = done,
        onShare = done.shareMessage?.let { message ->
            {
                val url = PhoneUtils.buildWhatsAppUrl(done.customerPhone, message)
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
                Unit
            }
        },
        onOpenWarranty = done.warrantyId?.let { warrantyId ->
            {
                // Al regresar desde la garantía no tiene caso volver a esta pantalla.
                val current = navController.currentBackStackEntry?.destination?.route
                navController.navigate(Screen.WarrantyDetail.of(warrantyId)) {
                    if (current != null) popUpTo(current) { inclusive = true }
                }
            }
        },
        onHome = { navController.popBackStack(Screen.Dashboard.route, inclusive = false) }
    )
}

@Composable
fun ChargeDoneContent(
    done: ChargeDone,
    onShare: (() -> Unit)?,
    onOpenWarranty: (() -> Unit)?,
    onHome: () -> Unit
) {
    LightSystemBarIcons(navigationBar = true)
    val firstName = done.customerName.trim().substringBefore(' ')
    val hasWarranty = done.warrantyId != null

    Column(modifier = Modifier.fillMaxSize().background(RodvarNight).statusBarsPadding()) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(132.dp)
                    .ledGlow(46.dp, DoneGreen)
                    .clip(RoundedCornerShape(46.dp))
                    .background(DoneGreen)
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Color(0xFF04150D), modifier = Modifier.size(80.dp))
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("¡Listo!", style = MaterialTheme.typography.displayMedium.copy(fontSize = 44.sp, fontWeight = FontWeight.ExtraBold), color = Color.White)
                Text(
                    when {
                        hasWarranty && done.isSigned -> "Cobraste y la garantía quedó firmada."
                        hasWarranty -> "Cobraste. La garantía falta de firmar."
                        else -> "Cobraste y quedó registrado."
                    },
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp),
                    color = NightMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                Stat("Cobraste", formatMoney(done.total), Color.White, Modifier.weight(1f))
                if (done.points > 0) {
                    Stat(if (firstName.isBlank()) "Puntos" else "Puntos para $firstName", "+${done.points}", RodvarLed, Modifier.weight(1f))
                }
            }
            val footnote = listOfNotNull(
                done.warrantyFolio?.let { "Garantía $it" },
                if (done.hasMedia) "Tus fotos se están subiendo solas" else null
            )
            if (footnote.isNotEmpty()) {
                Text(
                    footnote.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = NightMuted,
                    textAlign = TextAlign.Center
                )
            }
            done.warning?.let { NoticeCard(it, tone = Tone.Amber) }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp)
        ) {
            if (onShare != null) {
                BigButton(
                    if (hasWarranty) "Mandarle su garantía" else "Mandarle su enlace",
                    onShare,
                    icon = Icons.AutoMirrored.Filled.Chat,
                    style = BigButtonStyle.Money
                )
            }
            if (onOpenWarranty != null) {
                BigButton(
                    if (done.isSigned) "Ver la garantía" else "Firmar la garantía",
                    onOpenWarranty,
                    icon = Icons.Outlined.Shield,
                    style = BigButtonStyle.DarkOutline,
                    height = 56.dp
                )
            }
            BigButton("Ir al inicio", onHome, icon = Icons.Outlined.Home, style = BigButtonStyle.GhostLight, height = 48.dp)
        }
    }
}

@Composable
private fun Stat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(26.dp), color = Color(0xFF111A33), modifier = modifier) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = 10.dp, vertical = 16.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = NightMuted, maxLines = 1)
            Text(value, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, fontWeight = FontWeight.ExtraBold), color = color, maxLines = 1)
        }
    }
}
