package com.rodvarled.admin.ui.appointments

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.core.util.openGoogleMapsNavigation
import com.rodvarled.admin.data.remote.dto.AppointmentSummary
import com.rodvarled.admin.ui.components.ActionTile
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BigOption
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FactRow
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.HeaderAction
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarLed
import com.rodvarled.admin.ui.theme.RodvarOnRedContainer
import com.rodvarled.admin.ui.theme.RodvarPrimary
import com.rodvarled.admin.ui.theme.RodvarSecondary
import com.rodvarled.admin.ui.theme.RodvarSurfaceVariant
import com.rodvarled.admin.ui.theme.RodvarTextSecondary
import kotlinx.coroutines.launch

/** Lo que se puede hacer desde el detalle de una cita. */
data class AppointmentDetailActions(
    val onBack: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onCancel: (String?) -> Unit = {},
    val onFinish: () -> Unit = {},
    val onSendItinerary: () -> Unit = {},
    val onReserveStock: () -> Unit = {},
    val onOpenWarranty: (Int) -> Unit = {},
    val onOpenMedia: (Int) -> Unit = {}
)

@Composable
fun AppointmentDetailScreen(
    appointmentId: Int,
    navController: NavHostController,
    viewModel: AppointmentDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    // Al volver de editar o de cobrar se traen los datos nuevos sin tapar la pantalla.
    LifecycleResumeEffect(appointmentId) {
        viewModel.reload()
        onPauseOrDispose { }
    }
    LaunchedEffect(uiState.whatsAppUrlToOpen) {
        uiState.whatsAppUrlToOpen?.let { url ->
            runCatching { context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))) }
            viewModel.consumeWhatsAppUrl()
        }
    }
    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let {
            scope.launch { snackbarHostState.showSnackbar(it) }
            viewModel.consumeSnackbar()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AppointmentDetailContent(
            uiState = uiState,
            actions = AppointmentDetailActions(
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(Screen.AppointmentForm.edit(appointmentId)) },
                onRetry = viewModel::load,
                onConfirm = viewModel::confirm,
                onCancel = viewModel::cancel,
                onFinish = { navController.navigate(Screen.CompleteInstallation.of(appointmentId)) },
                onSendItinerary = viewModel::sendItinerary,
                onReserveStock = viewModel::reserveStock,
                onOpenWarranty = { navController.navigate(Screen.WarrantyDetail.of(it)) },
                onOpenMedia = { navController.navigate(Screen.InstallationMedia.of(it)) }
            )
        )
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter))
    }
}

@Composable
fun AppointmentDetailContent(uiState: AppointmentDetailUiState, actions: AppointmentDetailActions) {
    val appointment = uiState.appointment
    var showCancelSheet by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().background(RodvarBackground)) {
        ScreenHeader(
            title = appointment?.customerName ?: "Cita",
            subtitle = appointment?.let {
                listOfNotNull(dateGroupLabel(it.requestedDate), spokenTime(it.requestedTime)).joinToString(" · ")
            },
            onBack = actions.onBack
        ) {
            if (appointment != null) HeaderAction(Icons.Outlined.Edit, "Cambiar", actions.onEdit)
        }

        when {
            uiState.isLoading -> FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            uiState.error != null -> ErrorState(uiState.error, onRetry = actions.onRetry, modifier = Modifier.weight(1f).fillMaxWidth())
            appointment != null -> {
                AppointmentBody(appointment, uiState.actionInProgress, actions, Modifier.weight(1f))
                AppointmentDock(appointment, uiState.actionInProgress, actions, onAskCancel = { showCancelSheet = true })
            }
        }
    }

    if (showCancelSheet && appointment != null) {
        CancelAppointmentSheet(
            appointment = appointment,
            onDismiss = { showCancelSheet = false },
            onConfirm = { reason ->
                showCancelSheet = false
                actions.onCancel(reason)
            }
        )
    }
}

@Composable
private fun AppointmentBody(
    appointment: AppointmentSummary,
    busy: Boolean,
    actions: AppointmentDetailActions,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val closed = appointment.status == "Cancelada" || appointment.status == "Instalada"

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
    ) {
        if (appointment.status == "Cancelada") {
            NoticeCard(
                text = "Cita cancelada" + (appointment.cancellationReason?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: ""),
                tone = Tone.Red,
                icon = Icons.Outlined.Close
            )
        } else {
            ProgressCard(appointment.status)
        }

        if (appointment.hasPhone || appointment.isAtHome) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                if (appointment.hasPhone) {
                    ActionTile(
                        Icons.AutoMirrored.Outlined.Chat, "WhatsApp",
                        onClick = { context.openWhatsApp(appointment.customerPhone) },
                        container = RodvarSecondary, content = Color.White,
                        modifier = Modifier.weight(1f)
                    )
                    ActionTile(
                        Icons.Outlined.Phone, "Llamar",
                        onClick = { context.dialPhone(appointment.customerPhone) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (appointment.isAtHome) {
                    ActionTile(
                        Icons.Outlined.LocationOn, "Cómo llegar",
                        onClick = {
                            openGoogleMapsNavigation(
                                context = context,
                                address = appointment.serviceAddress,
                                latitude = appointment.serviceLatitude,
                                longitude = appointment.serviceLongitude
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        SoftCard {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                FactRow(
                    Icons.Outlined.DirectionsCar,
                    appointment.vehicleLabel() ?: "Carro sin registrar",
                    subtitle = if (appointment.isRevision) "Revisión a domicilio" else "Instalación"
                )
                FactRow(
                    if (appointment.isAtHome) Icons.Outlined.LocationOn else Icons.Outlined.Home,
                    appointment.serviceAddress?.takeIf { it.isNotBlank() } ?: if (appointment.isAtHome) "Ubicación guardada" else "En el taller",
                    subtitle = if (appointment.isAtHome) "A domicilio" else "El cliente viene"
                )
                if (appointment.stockReservationStatus != "Sin productos") {
                    FactRow(
                        Icons.Outlined.Lightbulb,
                        if (appointment.requestedStockQuantity == 1) "1 pieza" else "${appointment.requestedStockQuantity} piezas",
                        subtitle = stockText(appointment),
                        tone = if (appointment.stockReservationStatus in setOf("Pendiente", "Parcial", "Liberada")) Tone.Amber else Tone.Blue
                    )
                }
                if (appointment.isRevision && appointment.visitFeeAmount != null) {
                    FactRow(Icons.Outlined.Payments, formatMoney(appointment.visitFeeAmount), subtitle = "Costo de la revisión")
                } else {
                    appointment.quoteTotal?.let { FactRow(Icons.Outlined.Payments, formatMoney(it), subtitle = "Precio cotizado") }
                }
                FactRow(
                    Icons.Outlined.Schedule,
                    durationText(appointment.durationMinutes ?: 120),
                    subtitle = listOfNotNull(
                        appointment.technicianName?.takeIf { it.isNotBlank() }?.let { "Técnico: $it" },
                        appointment.serviceBayName?.takeIf { it.isNotBlank() }?.let { "Bahía: $it" }
                    ).joinToString(" · ").ifBlank { "Duración estimada" }
                )
                FactRow(Icons.Outlined.Person, appointment.customerPhone, subtitle = "Llegó por ${appointment.source}")
                if (!appointment.notes.isNullOrBlank()) {
                    FactRow(Icons.AutoMirrored.Outlined.Notes, appointment.notes, subtitle = "Notas")
                }
            }
        }

        if (appointment.stockReservationStatus in setOf("Pendiente", "Parcial", "Liberada") && !closed) {
            BigButton(
                "Apartar los focos", actions.onReserveStock,
                icon = Icons.Outlined.Inventory2, style = BigButtonStyle.Soft, height = 52.dp, enabled = !busy
            )
        }
        appointment.installationId?.let { installationId ->
            BigButton(
                "Fotos y videos del trabajo", { actions.onOpenMedia(installationId) },
                icon = Icons.Outlined.PhotoCamera, style = BigButtonStyle.Soft, height = 52.dp
            )
        }
        if (!closed) {
            BigButton(
                if (appointment.itinerarySentAt != null) "Mandar su itinerario otra vez" else "Mandarle su itinerario",
                actions.onSendItinerary,
                icon = Icons.Outlined.IosShare, style = BigButtonStyle.Soft, height = 52.dp, loading = busy
            )
            if (appointment.itinerarySentAt != null) {
                Text(
                    "Ya se le envió por WhatsApp.",
                    style = MaterialTheme.typography.bodySmall,
                    color = RodvarTextSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

/** Solo la acción que sigue, en grande. */
@Composable
private fun AppointmentDock(
    appointment: AppointmentSummary,
    busy: Boolean,
    actions: AppointmentDetailActions,
    onAskCancel: () -> Unit
) {
    val warrantyId = appointment.warrantyId
    when {
        appointment.status == "Pendiente" || appointment.status == "Confirmada" -> BottomDock {
            if (appointment.status == "Pendiente") {
                BigButton("Confirmar cita", actions.onConfirm, icon = Icons.Outlined.Check, loading = busy)
            } else {
                BigButton(
                    if (appointment.isRevision) "Cobrar la revisión" else "Terminar y cobrar",
                    actions.onFinish,
                    icon = Icons.Outlined.Payments,
                    enabled = !busy
                )
            }
            BigButton(
                "Cancelar esta cita", onAskCancel,
                style = BigButtonStyle.GhostDanger, height = 44.dp, enabled = !busy,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        warrantyId != null -> BottomDock {
            BigButton(
                "Ver su garantía", { actions.onOpenWarranty(warrantyId) },
                icon = Icons.Outlined.VerifiedUser, style = BigButtonStyle.Money
            )
        }
    }
}

private fun stockText(appointment: AppointmentSummary): String = when (appointment.stockReservationStatus) {
    "Completa" -> "Ya están apartadas"
    "Parcial" -> "Solo ${appointment.reservedStockQuantity} apartadas, faltan"
    "Consumida" -> "Usadas en la instalación"
    "Liberada" -> "Se liberaron"
    else -> "Falta apartarlas"
}

private fun durationText(minutes: Int): String = when {
    minutes % 60 == 0 -> if (minutes == 60) "1 hora" else "${minutes / 60} horas"
    else -> "$minutes minutos"
}

/** Agendada → Confirmada → Instalada, con el paso actual encendido. */
@Composable
private fun ProgressCard(status: String) {
    val current = when (status) {
        "Confirmada" -> 1
        "Instalada" -> 3
        else -> 0
    }
    SoftCard(padding = 16.dp) {
        Row(verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxWidth()) {
            val steps: List<Pair<String, ImageVector>> = listOf(
                "Agendada" to Icons.Outlined.CalendarMonth,
                "Confirmada" to Icons.Outlined.Check,
                "Instalada" to Icons.Outlined.VerifiedUser
            )
            steps.forEachIndexed { index, (label, icon) ->
                val done = index < current
                val now = index == current
                if (index > 0) {
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(top = 23.dp)
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (index <= current) RodvarSecondary else RodvarSurfaceVariant)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.width(88.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(22.dp))
                            .background(if (now) RodvarLed.copy(alpha = 0.4f) else Color.Transparent)
                            .padding(4.dp)
                            .size(44.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(
                                when {
                                    done -> RodvarSecondary
                                    now -> RodvarPrimary
                                    else -> RodvarSurfaceVariant
                                }
                            )
                    ) {
                        Icon(
                            if (done) Icons.Outlined.Check else icon,
                            contentDescription = null,
                            tint = if (done || now) Color.White else RodvarTextSecondary,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), textAlign = TextAlign.Center)
                }
            }
        }
    }
}

private val CANCEL_REASONS: List<Pair<String, ImageVector>> = listOf(
    "El cliente no puede" to Icons.Outlined.Person,
    "Cambió de día" to Icons.Outlined.CalendarMonth,
    "No contestó" to Icons.Outlined.Phone,
    "Otro motivo" to Icons.Outlined.Edit
)
private const val OTHER_REASON = "Otro motivo"

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CancelAppointmentSheet(
    appointment: AppointmentSummary,
    onDismiss: () -> Unit,
    onConfirm: (String?) -> Unit
) {
    var reason by rememberSaveable { mutableStateOf<String?>(null) }
    var otherText by rememberSaveable { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = RodvarBackground
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
        ) {
            Column {
                Text("¿Por qué se cancela?", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "La cita de ${appointment.customerName}.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
            }
            CANCEL_REASONS.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    pair.forEach { (label, icon) ->
                        BigOption(
                            selected = reason == label,
                            icon = icon,
                            title = label,
                            onClick = { reason = label },
                            minHeight = 100.dp,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
            if (reason == OTHER_REASON) {
                BigField(value = otherText, onValueChange = { otherText = it.take(300) }, label = "¿Qué pasó?")
            }
            BigButton(
                "Sí, cancelar la cita",
                onClick = {
                    onConfirm(if (reason == OTHER_REASON) otherText.trim().ifBlank { null } else reason)
                },
                icon = Icons.Outlined.Close,
                style = BigButtonStyle.DangerSolid
            )
            BigButton("No, regresar", onDismiss, style = BigButtonStyle.White, height = 52.dp)
        }
    }
}
