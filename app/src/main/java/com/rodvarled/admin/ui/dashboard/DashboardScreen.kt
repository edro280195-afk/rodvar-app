package com.rodvarled.admin.ui.dashboard

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.core.util.PhoneUtils
import com.rodvarled.admin.core.util.openGoogleMapsNavigation
import com.rodvarled.admin.data.remote.dto.AppointmentSummary
import com.rodvarled.admin.data.remote.dto.SERVICE_TYPE_REVISION
import com.rodvarled.admin.ui.appointments.AppointmentCard
import com.rodvarled.admin.ui.components.LightSystemBarIcons
import com.rodvarled.admin.ui.components.ledGlow
import com.rodvarled.admin.ui.components.pressScale
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.navigation.navigateToTab
import com.rodvarled.admin.ui.theme.RodvarAmberContainer
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarLed
import com.rodvarled.admin.ui.theme.RodvarNight
import com.rodvarled.admin.ui.theme.RodvarNightRaised
import com.rodvarled.admin.ui.theme.RodvarOnAmberContainer
import com.rodvarled.admin.ui.theme.RodvarOnNightMuted
import com.rodvarled.admin.ui.theme.RodvarOnRedContainer
import com.rodvarled.admin.ui.theme.RodvarOnSecondaryContainer
import com.rodvarled.admin.ui.theme.RodvarPrimary
import com.rodvarled.admin.ui.theme.RodvarPrimaryContainer
import com.rodvarled.admin.ui.theme.RodvarPrimaryDark
import com.rodvarled.admin.ui.theme.RodvarRedContainer
import com.rodvarled.admin.ui.theme.RodvarSecondary
import com.rodvarled.admin.ui.theme.RodvarSecondaryContainer
import com.rodvarled.admin.ui.theme.RodvarSurface
import com.rodvarled.admin.ui.theme.RodvarTextPrimary
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

private val localeMx = Locale("es", "MX")

/** Todo lo que se puede tocar en Inicio. */
data class DashboardActions(
    val onRefresh: () -> Unit = {},
    val onProfile: () -> Unit = {},
    val onOpenAppointment: (Int) -> Unit = {},
    val onWhatsApp: (AppointmentSummary) -> Unit = {},
    val onCall: (AppointmentSummary) -> Unit = {},
    val onDirections: (AppointmentSummary) -> Unit = {},
    val onCharge: () -> Unit = {},
    val onSchedule: () -> Unit = {},
    val onReceiveStock: () -> Unit = {},
    val onCompatibility: () -> Unit = {},
    val onSeeAppointments: () -> Unit = {},
    val onSeeStock: () -> Unit = {}
)

@Composable
fun DashboardScreen(navController: NavHostController, viewModel: DashboardViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    DashboardContent(
        uiState = uiState,
        actions = DashboardActions(
            onRefresh = viewModel::refresh,
            onProfile = { navController.navigate(Screen.Profile.route) },
            onOpenAppointment = { navController.navigate(Screen.AppointmentDetail.of(it)) },
            onWhatsApp = { appointment ->
                val url = PhoneUtils.buildWhatsAppUrl(appointment.customerPhone)
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            },
            onCall = { appointment ->
                val phone = appointment.customerPhone.replace(Regex("[^0-9+]"), "")
                runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))) }
            },
            onDirections = { appointment ->
                runCatching {
                    openGoogleMapsNavigation(
                        context,
                        appointment.serviceAddress,
                        appointment.serviceLatitude,
                        appointment.serviceLongitude
                    )
                }
            },
            onCharge = { navController.navigate(Screen.DirectInstallation.route) },
            onSchedule = { navController.navigate(Screen.AppointmentForm.create()) },
            onReceiveStock = { navController.navigate(Screen.ReceiveStock.create()) },
            onCompatibility = { navController.navigate(Screen.Compatibility.route) },
            onSeeAppointments = { navController.navigateToTab(Screen.AppointmentsList) },
            onSeeStock = { navController.navigateToTab(Screen.InventoryList) }
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardContent(uiState: DashboardUiState, actions: DashboardActions) {
    val today = remember { LocalDate.now() }

    LightSystemBarIcons()

    Box(modifier = Modifier.fillMaxSize().background(RodvarBackground)) {
        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = actions.onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item { Hero(uiState, today, actions) }

                if (uiState.error != null) {
                    item {
                        Notice(
                            icon = Icons.Outlined.CloudOff,
                            text = uiState.error,
                            container = RodvarAmberContainer,
                            content = RodvarOnAmberContainer
                        )
                    }
                }

                item { SectionTitle("¿Qué quieres hacer?") }

                item {
                    TileRow {
                        ActionTile("Cobrar un trabajo", Icons.Outlined.Payments, actions.onCharge, primary = true, modifier = Modifier.weight(1f))
                        ActionTile("Agendar una cita", Icons.Outlined.CalendarMonth, actions.onSchedule, modifier = Modifier.weight(1f))
                    }
                }
                item {
                    TileRow {
                        ActionTile("Llegó mercancía", Icons.Outlined.Inventory2, actions.onReceiveStock, modifier = Modifier.weight(1f))
                        ActionTile("¿Qué foco lleva?", Icons.Outlined.DirectionsCar, actions.onCompatibility, modifier = Modifier.weight(1f))
                    }
                }

                val pending = uiState.pendingCount
                val lowStock = uiState.lowStockCount
                if (pending > 0 || lowStock > 0) {
                    item {
                        TileRow {
                            if (pending > 0) {
                                AlertTile(
                                    count = pending,
                                    label = if (pending == 1) "cita sin\nconfirmar" else "citas sin\nconfirmar",
                                    container = RodvarAmberContainer,
                                    content = RodvarOnAmberContainer,
                                    onClick = actions.onSeeAppointments,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (lowStock > 0) {
                                AlertTile(
                                    count = lowStock,
                                    label = if (lowStock == 1) "foco se está\nacabando" else "focos se están\nacabando",
                                    container = RodvarRedContainer,
                                    content = RodvarOnRedContainer,
                                    onClick = actions.onSeeStock,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                } else if (!uiState.isLoading && uiState.error == null) {
                    item {
                        Notice(
                            icon = Icons.Outlined.CheckCircle,
                            text = "Todo al día. No hay pendientes.",
                            container = RodvarSecondaryContainer,
                            content = RodvarOnSecondaryContainer
                        )
                    }
                }

                if (uiState.otherToday.isNotEmpty()) {
                    item { SectionTitle("También hoy") }
                    items(uiState.otherToday, key = { it.id }) { appointment ->
                        AppointmentCard(
                            appointment = appointment,
                            onClick = { actions.onOpenAppointment(appointment.id) },
                            modifier = Modifier.padding(horizontal = 18.dp)
                        )
                    }
                }
            }
        }

        // Franja fija para que la hora y la batería se sigan viendo al deslizar.
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(RodvarNight)
        )
    }
}

@Composable
private fun Hero(uiState: DashboardUiState, today: LocalDate, actions: DashboardActions) {
    val firstName = uiState.userName.trim().substringBefore(' ').ifBlank { "Rodvar" }
    val dateLabel = today.format(DateTimeFormatter.ofPattern("EEEE d 'de' MMMM", localeMx))
        .replaceFirstChar { it.uppercase() }

    Surface(
        color = RodvarNight,
        contentColor = Color.White,
        shape = RoundedCornerShape(bottomStart = 38.dp, bottomEnd = 38.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.statusBarsPadding().padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(horizontal = 4.dp)) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(dateLabel, style = MaterialTheme.typography.labelLarge, color = RodvarLed)
                    Text(
                        "Hola, $firstName",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 32.sp),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Surface(
                    onClick = actions.onProfile,
                    color = RodvarLed,
                    contentColor = RodvarNight,
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.size(54.dp).semantics { contentDescription = "Mis ajustes" }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(firstName.take(1).uppercase(), style = MaterialTheme.typography.titleLarge)
                    }
                }
            }

            NextAppointmentCard(uiState, today, actions)
        }
    }
}

@Composable
private fun NextAppointmentCard(uiState: DashboardUiState, today: LocalDate, actions: DashboardActions) {
    Surface(
        color = RodvarNightRaised,
        contentColor = Color.White,
        shape = RoundedCornerShape(30.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        val featured = uiState.featured
        if (featured == null) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    if (uiState.isLoading) "Buscando tus citas…" else "No tienes citas por atender",
                    style = MaterialTheme.typography.titleLarge
                )
                if (!uiState.isLoading) {
                    Surface(
                        onClick = actions.onSchedule,
                        color = RodvarLed,
                        contentColor = RodvarNight,
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.heightIn(min = 56.dp).padding(horizontal = 12.dp)
                        ) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = null)
                            Spacer(Modifier.width(10.dp))
                            Text("Agendar una", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        } else {
            val appointment = featured.appointment
            val date = runCatching { LocalDate.parse(appointment.requestedDate) }.getOrNull()
            val time = runCatching { LocalTime.parse(appointment.requestedTime) }.getOrNull()
            val hasAddress = !appointment.serviceAddress.isNullOrBlank() ||
                (appointment.serviceLatitude != null && appointment.serviceLongitude != null)

            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClickLabel = "Ver la cita") { actions.onOpenAppointment(appointment.id) }
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            when {
                                featured.isOverdue -> "Quedó sin cerrar"
                                date == null || date == today -> "Tu siguiente cita"
                                date == today.plusDays(1) -> "Tu siguiente cita · mañana"
                                else -> "Tu siguiente cita · " + date.format(DateTimeFormatter.ofPattern("EEE d MMM", localeMx))
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = RodvarOnNightMuted
                        )
                        Text(
                            appointment.customerName,
                            style = MaterialTheme.typography.headlineSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            appointmentDetail(appointment, hasAddress),
                            style = MaterialTheme.typography.bodyMedium,
                            color = RodvarOnNightMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (time != null) {
                        Spacer(Modifier.width(10.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                time.format(DateTimeFormatter.ofPattern("h:mm", localeMx)),
                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                                color = RodvarLed
                            )
                            Text(dayPeriod(time), style = MaterialTheme.typography.labelMedium, color = RodvarLed)
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    QuickButton(Icons.AutoMirrored.Outlined.Chat, "WhatsApp", RodvarSecondary, Color.White, { actions.onWhatsApp(appointment) }, Modifier.weight(1f))
                    QuickButton(Icons.Outlined.Call, "Llamar", Color.White, RodvarTextPrimary, { actions.onCall(appointment) }, Modifier.weight(1f))
                    if (hasAddress) {
                        QuickButton(Icons.Outlined.Place, "Cómo llegar", Color.White, RodvarTextPrimary, { actions.onDirections(appointment) }, Modifier.weight(1f))
                    } else {
                        QuickButton(Icons.Outlined.Visibility, "Ver cita", Color.White, RodvarTextPrimary, { actions.onOpenAppointment(appointment.id) }, Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private fun appointmentDetail(appointment: AppointmentSummary, hasAddress: Boolean): String {
    val vehicle = appointment.vehicleInfo.takeIf { it.isNotBlank() && it != "No especificado" }
    val kind = if (appointment.serviceType == SERVICE_TYPE_REVISION) "Solo revisión" else null
    val place = if (hasAddress) "A domicilio" else null
    return listOfNotNull(vehicle, kind, place).joinToString(" · ").ifBlank { "Sin datos del carro" }
}

private fun dayPeriod(time: LocalTime): String = when {
    time.hour < 12 -> "de la mañana"
    time.hour == 12 -> "del día"
    time.hour < 19 -> "de la tarde"
    else -> "de la noche"
}

@Composable
private fun QuickButton(
    icon: ImageVector,
    label: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(20.dp),
        interactionSource = interaction,
        modifier = modifier.pressScale(interaction)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.heightIn(min = 60.dp).padding(horizontal = 4.dp, vertical = 8.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, fontWeight = FontWeight.SemiBold),
        color = RodvarTextPrimary,
        modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 4.dp)
    )
}

/** Dos mosaicos lado a lado. Miden lo mismo porque todos reservan dos renglones. */
@Composable
private fun TileRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        content = content
    )
}

@Composable
private fun ActionTile(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    primary: Boolean = false
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        color = if (primary) RodvarPrimary else RodvarSurface,
        contentColor = if (primary) Color.White else RodvarTextPrimary,
        shape = RoundedCornerShape(30.dp),
        interactionSource = interaction,
        modifier = modifier
            .pressScale(interaction)
            .then(if (primary) Modifier.ledGlow(30.dp) else Modifier)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.heightIn(min = 128.dp).padding(16.dp)
        ) {
            Surface(
                color = if (primary) Color.White.copy(alpha = 0.18f) else RodvarPrimaryContainer,
                contentColor = if (primary) Color.White else RodvarPrimaryDark,
                shape = RoundedCornerShape(17.dp),
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(26.dp))
                }
            }
            Text(
                title,
                style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp, lineHeight = 22.sp),
                minLines = 2,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
    }
}

@Composable
private fun AlertTile(
    count: Int,
    label: String,
    container: Color,
    content: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(24.dp),
        interactionSource = interaction,
        modifier = modifier.pressScale(interaction)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.heightIn(min = 72.dp).padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Text(count.toString(), style = MaterialTheme.typography.displaySmall.copy(fontSize = 34.sp))
            Text(label, style = MaterialTheme.typography.labelLarge.copy(lineHeight = 17.sp))
        }
    }
}

@Composable
private fun Notice(icon: ImageVector, text: String, container: Color, content: Color) {
    Surface(
        color = container,
        contentColor = content,
        shape = RoundedCornerShape(24.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(icon, contentDescription = null)
            Text(text, style = MaterialTheme.typography.titleSmall)
        }
    }
}
