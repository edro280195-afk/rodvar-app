package com.rodvarled.admin.ui.customers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.StickyNote2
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.CustomerAppointmentSummary
import com.rodvarled.admin.data.remote.dto.CustomerDetail
import com.rodvarled.admin.data.remote.dto.CustomerInstallationSummary
import com.rodvarled.admin.data.remote.dto.CustomerWarrantySummary
import com.rodvarled.admin.ui.appointments.appointmentStatusLabel
import com.rodvarled.admin.ui.appointments.appointmentStatusTone
import com.rodvarled.admin.ui.appointments.clockText
import com.rodvarled.admin.ui.appointments.dialPhone
import com.rodvarled.admin.ui.appointments.formatAppointmentDate
import com.rodvarled.admin.ui.appointments.openWhatsApp
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BigOption
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.CountStepper
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FactRow
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.HeaderAction
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarTextSecondary
import com.rodvarled.admin.ui.warranties.WarrantyState
import com.rodvarled.admin.ui.warranties.warrantyIcon
import com.rodvarled.admin.ui.warranties.warrantyState
import kotlinx.coroutines.launch
import java.time.LocalTime

enum class CustomerTab(val label: String) { Warranties("Garantías"), Jobs("Trabajos"), Points("Puntos") }

data class CustomerDetailActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onEdit: () -> Unit = {},
    val onWhatsApp: () -> Unit = {},
    val onCall: () -> Unit = {},
    val onPoints: () -> Unit = {},
    val onPortal: () -> Unit = {},
    val onSchedule: () -> Unit = {},
    val onOpenWarranty: (Int) -> Unit = {},
    val onOpenAppointment: (Int) -> Unit = {},
    val onOpenInstallation: (Int) -> Unit = {}
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    customerId: Int,
    navController: NavHostController,
    viewModel: CustomerDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var tab by rememberSaveable { mutableStateOf(CustomerTab.Warranties) }
    var showPoints by rememberSaveable { mutableStateOf(false) }

    // Al volver de editar o de agendar se traen los datos nuevos sin tapar la pantalla.
    LifecycleResumeEffect(customerId) {
        viewModel.load()
        onPauseOrDispose { }
    }
    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { scope.launch { snackbarHostState.showSnackbar(it) }; viewModel.consumeSnackbar() }
    }

    val customer = uiState.customer
    CustomerDetailContent(
        uiState = uiState,
        tab = tab,
        onTabChange = { tab = it },
        snackbarHostState = snackbarHostState,
        actions = CustomerDetailActions(
            onBack = { navController.popBackStack() },
            onRetry = viewModel::load,
            onEdit = { navController.navigate(Screen.CustomerForm.edit(customerId)) },
            onWhatsApp = { customer?.let { context.openWhatsApp(it.phone) } },
            onCall = { customer?.let { context.dialPhone(it.phone) } },
            onPoints = { showPoints = true },
            onPortal = {
                val url = uiState.portalUrl
                if (customer != null && url != null) {
                    context.openWhatsApp(customer.phone, "Hola ${customer.name}! Aquí está tu enlace para ver tus citas, garantías y puntos: $url")
                }
            },
            onSchedule = { navController.navigate(Screen.AppointmentForm.forCustomer(customerId)) },
            onOpenWarranty = { navController.navigate(Screen.WarrantyDetail.of(it)) },
            onOpenAppointment = { navController.navigate(Screen.AppointmentDetail.of(it)) },
            onOpenInstallation = { navController.navigate(Screen.InstallationMedia.of(it)) }
        )
    )

    if (showPoints && customer != null) {
        ModalBottomSheet(
            onDismissRequest = { showPoints = false },
            containerColor = RodvarBackground,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            PointsSheetContent(
                name = customer.name,
                balance = customer.pointsBalance,
                onApply = { delta, reason ->
                    viewModel.adjustPoints(delta, reason)
                    showPoints = false
                }
            )
        }
    }
}

@Composable
fun CustomerDetailContent(
    uiState: CustomerDetailUiState,
    tab: CustomerTab,
    onTabChange: (CustomerTab) -> Unit,
    actions: CustomerDetailActions,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val customer = uiState.customer
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = customer?.name ?: "Cliente",
            subtitle = customer?.phone,
            onBack = actions.onBack,
            trailing = { if (customer != null) HeaderAction(Icons.Filled.Edit, "Editar", actions.onEdit) }
        )
        when {
            customer == null && uiState.isLoading -> FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            customer == null -> ErrorState(
                uiState.error ?: "No pude abrir a este cliente.",
                onRetry = actions.onRetry,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            else -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    CustomerStats(customer)
                    CustomerContactCard(customer)
                    val hasPhone = customer.phone.isNotBlank() && customer.phone != "N/A"
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BigButton("WhatsApp", actions.onWhatsApp, Modifier.weight(1f), icon = Icons.Outlined.Chat, style = BigButtonStyle.Money, enabled = hasPhone, height = 56.dp)
                        BigButton("Llamar", actions.onCall, Modifier.weight(1f), icon = Icons.Filled.Call, style = BigButtonStyle.White, enabled = hasPhone, height = 56.dp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        BigButton("Puntos", actions.onPoints, Modifier.weight(1f), icon = Icons.Filled.Star, style = BigButtonStyle.Soft, loading = uiState.actionInProgress, height = 52.dp)
                        BigButton("Su portal", actions.onPortal, Modifier.weight(1f), icon = Icons.Filled.Share, style = BigButtonStyle.Soft, enabled = hasPhone && uiState.portalUrl != null, height = 52.dp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        CustomerTab.entries.forEach { entry ->
                            ChoicePill(selected = tab == entry, label = entry.label, onClick = { onTabChange(entry) }, modifier = Modifier.weight(1f))
                        }
                    }
                    when (tab) {
                        CustomerTab.Warranties -> WarrantyRows(customer.warranties, actions.onOpenWarranty)
                        CustomerTab.Jobs -> JobRows(customer.appointments, customer.installations, actions.onOpenAppointment, actions.onOpenInstallation)
                        CustomerTab.Points -> PointRows(customer)
                    }
                }
                SnackbarHost(snackbarHostState)
                BottomDock {
                    BigButton("Agendarle una cita", actions.onSchedule, icon = Icons.Filled.Event)
                }
            }
        }
    }
}

@Composable
private fun CustomerStats(customer: CustomerDetail) {
    val spent = customer.installations.sumOf { it.totalAmount }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        StatBox(customer.installations.size.toString(), if (customer.installations.size == 1) "trabajo" else "trabajos", Modifier.weight(1f))
        StatBox(formatMoney(spent), "ha gastado", Modifier.weight(1.3f))
        StatBox(customer.pointsBalance.toString(), "puntos", Modifier.weight(1f), tone = Tone.Amber)
    }
}

@Composable
private fun StatBox(value: String, label: String, modifier: Modifier = Modifier, tone: Tone = Tone.White) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(tone.container)
            .padding(horizontal = 6.dp, vertical = 12.dp)
    ) {
        Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontSize = if (value.length > 7) 19.sp else 24.sp), color = tone.content, maxLines = 1)
        Text(label, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = if (tone == Tone.White) RodvarTextSecondary else tone.content, maxLines = 1)
    }
}

/** Correo, dirección y notas: solo aparecen si el cliente los tiene. */
@Composable
private fun CustomerContactCard(customer: CustomerDetail) {
    val facts = listOfNotNull(
        customer.email?.takeIf { it.isNotBlank() }?.let { Triple(Icons.Outlined.Email, it, "Correo") },
        customer.address?.takeIf { it.isNotBlank() }?.let { Triple(Icons.Outlined.Place, it, "Dirección") },
        customer.notes?.takeIf { it.isNotBlank() }?.let { Triple(Icons.Outlined.StickyNote2, it, "Notas") }
    )
    if (facts.isEmpty()) return
    SoftCard(padding = 14.dp, radius = 24.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            facts.forEach { (icon, value, label) -> FactRow(icon, value, subtitle = label, tone = Tone.Gray) }
        }
    }
}

@Composable
private fun Chevron() {
    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = RodvarTextSecondary)
}

@Composable
private fun EmptyLine(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyLarge,
        color = RodvarTextSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().padding(vertical = 18.dp)
    )
}

@Composable
private fun WarrantyRows(warranties: List<CustomerWarrantySummary>, onOpen: (Int) -> Unit) {
    if (warranties.isEmpty()) {
        EmptyLine("Todavía no tiene garantías.")
        return
    }
    warranties.forEach { warranty ->
        val state = warrantyState(warranty.isActive, warranty.isSigned, warranty.warrantyEnd)
        val subtitle = when (state) {
            WarrantyState.Voided, WarrantyState.Unsigned -> state.label
            WarrantyState.Expired -> "Venció el ${formatLongDate(warranty.warrantyEnd)}"
            WarrantyState.Signed -> "Vence el ${formatLongDate(warranty.warrantyEnd)}"
        }
        ListCard(
            title = warranty.folio,
            subtitle = subtitle,
            onClick = { onOpen(warranty.id) },
            leading = { IconTile(warrantyIcon(state), tone = state.tone, size = 46.dp) },
            trailing = { Chevron() }
        )
    }
}

private fun appointmentWhen(appointment: CustomerAppointmentSummary): String {
    val day = formatAppointmentDate(appointment.requestedDate)
    val time = appointment.requestedTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
    return if (time == null) day else "$day, ${clockText(time)}"
}

@Composable
private fun JobRows(
    appointments: List<CustomerAppointmentSummary>,
    installations: List<CustomerInstallationSummary>,
    onOpenAppointment: (Int) -> Unit,
    onOpenInstallation: (Int) -> Unit
) {
    // Las citas ya instaladas aparecen abajo como trabajo cobrado: no se repiten.
    val open = appointments.filter { it.status != "Instalada" }
    if (open.isEmpty() && installations.isEmpty()) {
        EmptyLine("Todavía no le has hecho trabajos.")
        return
    }
    open.forEach { appointment ->
        ListCard(
            title = appointmentWhen(appointment),
            subtitle = "Cita · ${appointmentStatusLabel(appointment.status)}",
            onClick = { onOpenAppointment(appointment.id) },
            leading = { IconTile(Icons.Outlined.Schedule, tone = appointmentStatusTone(appointment.status), size = 46.dp) },
            trailing = { Chevron() }
        )
    }
    installations.forEach { installation ->
        val products = installation.items.joinToString(", ") { "${it.quantity} × ${it.productName}" }
        ListCard(
            title = "${formatLongDate(installation.installedAt)} · ${formatMoney(installation.totalAmount)}",
            subtitle = products.ifBlank { "Solo mano de obra" },
            onClick = { onOpenInstallation(installation.id) },
            leading = { IconTile(Icons.Outlined.Payments, tone = Tone.Green, size = 46.dp) },
            trailing = { Chevron() }
        )
    }
}

@Composable
private fun PointRows(customer: CustomerDetail) {
    if (customer.pointsHistory.isEmpty()) {
        EmptyLine("Todavía no tiene movimientos de puntos.")
        return
    }
    customer.pointsHistory.forEach { movement ->
        val tone = if (movement.delta >= 0) Tone.Green else Tone.Red
        ListCard(
            title = movement.reason,
            subtitle = movement.createdAt?.let { formatLongDate(it) },
            leading = { IconTile(Icons.Filled.Star, tone = tone, size = 42.dp) },
            trailing = {
                Text(
                    (if (movement.delta > 0) "+" else "") + movement.delta,
                    style = MaterialTheme.typography.titleLarge,
                    color = if (tone == Tone.Green) Tone.Green.content else Tone.Red.content
                )
            }
        )
    }
}

private const val OTHER_REASON = "Otro"
private val POINT_REASONS = listOf("Regalo", "Canje", "Disculpa", "Corrección", OTHER_REASON)

/** Dar o quitar puntos: cuántos y por qué, sin escribir casi nada. */
@Composable
fun PointsSheetContent(name: String, balance: Int, onApply: (delta: Int, reason: String) -> Unit) {
    var giving by remember { mutableStateOf(true) }
    var quantity by remember { mutableIntStateOf(10) }
    var reason by remember { mutableStateOf(POINT_REASONS.first()) }
    var otherReason by remember { mutableStateOf("") }
    var typing by remember { mutableStateOf(false) }
    var typed by remember { mutableStateOf("") }

    // Al quitar no se puede dejar a nadie con puntos negativos.
    val requested = if (typing) typed.toIntOrNull() ?: 0 else quantity
    val amount = if (giving) requested else requested.coerceAtMost(balance)
    val finalReason = if (reason == OTHER_REASON) otherReason.trim() else reason

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        Column {
            Text("Puntos de ${name.trim().substringBefore(' ')}", style = MaterialTheme.typography.headlineSmall)
            Text("Hoy tiene $balance puntos.", style = MaterialTheme.typography.bodyLarge, color = RodvarTextSecondary)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigOption(giving, Icons.Filled.Add, "Dar puntos", { giving = true }, Modifier.weight(1f), minHeight = 90.dp)
            BigOption(!giving, Icons.Filled.Remove, "Quitar puntos", { giving = false }, Modifier.weight(1f), minHeight = 90.dp)
        }
        SoftCard(padding = 14.dp, radius = 24.dp) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                if (typing) {
                    BigField(
                        value = typed,
                        onValueChange = { value -> typed = value.filter(Char::isDigit).take(5) },
                        label = "¿Cuántos puntos?",
                        big = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                } else {
                    CountStepper(
                        value = amount,
                        onMinus = { quantity = (amount - 5).coerceAtLeast(5) },
                        onPlus = { quantity = amount + 5 },
                        what = "puntos",
                        canMinus = amount > 5,
                        canPlus = giving || amount < balance
                    )
                }
                Text(
                    "Quedará con ${if (giving) balance + amount else balance - amount} puntos",
                    style = MaterialTheme.typography.titleSmall,
                    color = RodvarTextSecondary
                )
                if (!typing) {
                    BigButton("Escribir otra cantidad", { typed = amount.toString(); typing = true }, style = BigButtonStyle.Ghost, height = 44.dp)
                }
            }
        }
        SectionTitle("¿Por qué?")
        PillWrap(POINT_REASONS, reason) { reason = it }
        if (reason == OTHER_REASON) {
            BigField(value = otherReason, onValueChange = { otherReason = it }, label = "Escribe el motivo")
        }
        BigButton(
            text = when {
                !giving && balance == 0 -> "No tiene puntos para quitar"
                amount <= 0 -> "Pon cuántos puntos"
                finalReason.isBlank() -> "Escribe el motivo"
                else -> "${if (giving) "Dar" else "Quitar"} $amount puntos"
            },
            onClick = { onApply(if (giving) amount else -amount, finalReason) },
            enabled = amount > 0 && finalReason.isNotBlank()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PillWrap(options: List<String>, selected: String, onSelect: (String) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        options.forEach { option ->
            ChoicePill(selected = selected == option, label = option, onClick = { onSelect(option) })
        }
    }
}
