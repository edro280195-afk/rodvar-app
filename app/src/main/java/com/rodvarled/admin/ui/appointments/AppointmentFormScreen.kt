package com.rodvarled.admin.ui.appointments

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BigOption
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.StepHeader
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.VehicleSearchField
import com.rodvarled.admin.ui.components.VehicleSearchUiState
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarBackground

@Composable
fun AppointmentFormScreen(
    appointmentId: Int?,
    quoteId: Int? = null,
    navController: NavHostController,
    customerId: Int? = null,
    viewModel: AppointmentFormViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val vehicle by viewModel.vehicleSearcher.state.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(appointmentId) {
        // Al volver de otra pantalla no se recarga, para no borrar lo que ya se cambió.
        if (appointmentId != null && !viewModel.uiState.value.isEditMode) viewModel.loadForEdit(appointmentId)
    }
    LaunchedEffect(quoteId) {
        if (appointmentId == null) quoteId?.let(viewModel::loadFromQuote)
    }
    LaunchedEffect(customerId) {
        if (appointmentId == null && quoteId == null) customerId?.let(viewModel::loadForCustomer)
    }
    LaunchedEffect(uiState.saved) {
        if (uiState.saved) navController.popBackStack()
    }
    LaunchedEffect(uiState.deleted) {
        // La cita ya no existe: se cierra también su detalle.
        if (uiState.deleted && !navController.popBackStack(Screen.AppointmentDetail.route, inclusive = true)) {
            navController.popBackStack()
        }
    }
    LaunchedEffect(uiState.whatsAppUrlToOpen) {
        uiState.whatsAppUrlToOpen?.let { url ->
            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url))) }
            viewModel.consumeWhatsAppUrl()
        }
    }
    LaunchedEffect(uiState.completeInstallationAppointmentId) {
        val appointmentIdToComplete = uiState.completeInstallationAppointmentId ?: return@LaunchedEffect
        viewModel.consumeCompletionRequest()
        navController.navigate(Screen.CompleteInstallation.of(appointmentIdToComplete)) {
            popUpTo(Screen.AppointmentDetail.of(appointmentIdToComplete)) { inclusive = false }
        }
    }

    val actions = remember(viewModel) {
        AppointmentFormActions(
            onCustomerQuery = viewModel::onCustomerQueryChange,
            onCustomerName = viewModel::onCustomerNameChange,
            onCustomerPhone = viewModel::onCustomerPhoneChange,
            onPickCustomer = viewModel::pickCustomerSuggestion,
            onServiceType = viewModel::onServiceTypeChange,
            onVisitFee = viewModel::onVisitFeeChange,
            onVehicleQuery = viewModel.vehicleSearcher::onQueryChange,
            onVehicleSelect = viewModel.vehicleSearcher::select,
            onVehicleClear = viewModel.vehicleSearcher::clear,
            onAddProduct = viewModel::addProduct,
            onQuantity = viewModel::changeQuantity,
            onRemoveProduct = viewModel::removeProduct,
            onDate = viewModel::onDateChange,
            onTime = viewModel::onTimeChange,
            onPlace = viewModel::onPlaceChange,
            onAddress = viewModel::onServiceAddressChange,
            onPickAddress = viewModel::selectAddress,
            onSource = viewModel::onSourceChange,
            onTechnician = viewModel::onTechnicianChange,
            onBay = viewModel::onServiceBayChange,
            onDuration = viewModel::onDurationChange,
            onNotes = viewModel::onNotesChange,
            onStatus = viewModel::onStatusChange,
            onCancellationReason = viewModel::onCancellationReasonChange
        )
    }
    val onClose: () -> Unit = { navController.popBackStack() }

    if (appointmentId != null) {
        EditAppointmentContent(uiState, vehicle, actions, onClose, onSave = { viewModel.save() }, onDelete = viewModel::delete)
    } else {
        NewAppointmentContent(
            uiState = uiState,
            vehicle = vehicle,
            actions = actions,
            // Desde una cotización ya se sabe quién y qué: se empieza por el día.
            // Desde la ficha de un cliente ya se sabe quién: se empieza por el servicio.
            startStep = when {
                quoteId != null -> 3
                customerId != null -> 2
                else -> 1
            },
            onClose = onClose,
            onSave = viewModel::save
        )
    }
}

// ---------- Cita nueva: una pregunta por pantalla ----------

private const val TOTAL_STEPS = 4

@Composable
fun NewAppointmentContent(
    uiState: AppointmentFormUiState,
    vehicle: VehicleSearchUiState,
    actions: AppointmentFormActions,
    startStep: Int,
    onClose: () -> Unit,
    onSave: (Boolean) -> Unit
) {
    var step by rememberSaveable { mutableIntStateOf(startStep) }
    var missing by rememberSaveable { mutableStateOf<String?>(null) }
    val focusManager = LocalFocusManager.current

    fun back() {
        missing = null
        if (step > 1) step-- else onClose()
    }

    fun next() {
        if (step == 1 && (uiState.customerName.isBlank() || uiState.customerPhone.isBlank())) {
            missing = "Falta el nombre y el teléfono del cliente."
            return
        }
        missing = null
        focusManager.clearFocus()
        step++
    }

    BackHandler(onBack = ::back)

    Column(modifier = Modifier.fillMaxSize().background(RodvarBackground).imePadding()) {
        StepHeader(
            question = when (step) {
                1 -> "¿Quién es tu cliente?"
                2 -> "¿Qué le vamos a hacer?"
                3 -> "¿Qué día y a qué hora?"
                else -> "¿Dónde será?"
            },
            step = step,
            total = TOTAL_STEPS,
            onBack = ::back,
            hint = if (step == 1) "Escribe su nombre o su teléfono." else null
        )

        if (uiState.isLoading) {
            FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
        } else {
            // Cada paso arranca desde arriba.
            key(step) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 12.dp)
                ) {
                    when (step) {
                        1 -> CustomerStep(uiState, actions)
                        2 -> ServiceStep(uiState, vehicle, actions)
                        3 -> WhenStep(uiState, actions)
                        else -> {
                            PlaceStep(uiState, actions)
                            AppointmentSummaryCard(uiState, vehicle)
                            ExtraDetailsToggle(uiState, actions)
                        }
                    }
                }
            }
        }

        BottomDock {
            (missing ?: uiState.error)?.let { FormError(it) }
            if (step < TOTAL_STEPS) {
                BigButton("Siguiente", ::next, icon = Icons.AutoMirrored.Filled.ArrowForward, enabled = !uiState.isLoading)
            } else {
                BigButton(
                    "Guardar y avisar al cliente",
                    { onSave(true) },
                    icon = Icons.AutoMirrored.Outlined.Chat,
                    loading = uiState.isSaving
                )
                BigButton("Solo guardar", { onSave(false) }, style = BigButtonStyle.Ghost, height = 44.dp, enabled = !uiState.isSaving)
            }
        }
    }
}

@Composable
private fun FormError(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.error,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth()
    )
}

// ---------- Cambiar una cita: se toca solo lo que cambia ----------

private enum class EditSection(val title: String) {
    Customer("¿Quién es tu cliente?"),
    Vehicle("¿Qué carro es?"),
    Service("¿Qué le vamos a hacer?"),
    Schedule("¿Qué día y a qué hora?"),
    Place("¿Dónde será?"),
    Products("¿Qué focos?"),
    Status("¿Cómo va la cita?"),
    Details("Más detalles")
}

@Composable
fun EditAppointmentContent(
    uiState: AppointmentFormUiState,
    vehicle: VehicleSearchUiState,
    actions: AppointmentFormActions,
    onClose: () -> Unit,
    onSave: () -> Unit,
    onDelete: () -> Unit
) {
    var section by rememberSaveable { mutableStateOf<EditSection?>(null) }
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val current = section

    BackHandler(enabled = current != null) { section = null }

    Column(modifier = Modifier.fillMaxSize().background(RodvarBackground).imePadding()) {
        ScreenHeader(
            title = current?.title ?: "¿Qué quieres cambiar?",
            onBack = { if (current != null) section = null else onClose() }
        )

        if (uiState.isLoading) {
            FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
        } else {
            key(current) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(if (current == null) 9.dp else 12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 2.dp, bottom = 12.dp)
                ) {
                    when (current) {
                        null -> EditRows(uiState, vehicle) { section = it }
                        EditSection.Customer -> CustomerStep(uiState, actions)
                        EditSection.Vehicle -> VehicleSearchField(vehicle, actions.onVehicleQuery, actions.onVehicleSelect, actions.onVehicleClear)
                        EditSection.Service -> {
                            ServiceTypeOptions(uiState, actions)
                            if (uiState.isRevision) RevisionFee(uiState, actions)
                        }
                        EditSection.Schedule -> WhenStep(uiState, actions)
                        EditSection.Place -> PlaceStep(uiState, actions)
                        EditSection.Products -> ProductsSection(uiState, actions)
                        EditSection.Status -> StatusSection(uiState, actions)
                        EditSection.Details -> ExtraDetails(uiState, actions)
                    }
                }
            }
        }

        BottomDock {
            uiState.error?.let { FormError(it) }
            if (current != null) {
                BigButton("Listo", { section = null }, icon = Icons.Outlined.Check)
            } else {
                BigButton("Guardar cambios", onSave, icon = Icons.Outlined.Check, loading = uiState.isSaving, enabled = !uiState.isLoading)
                BigButton(
                    "Borrar cita", { confirmDelete = true },
                    icon = Icons.Outlined.DeleteOutline, style = BigButtonStyle.Danger, height = 48.dp,
                    enabled = !uiState.isSaving && !uiState.isLoading
                )
            }
        }
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Borrar cita",
            message = "Esto no se puede deshacer. ¿Borrar la cita para siempre?",
            confirmLabel = "Borrar",
            isDanger = true,
            onConfirm = { confirmDelete = false; onDelete() },
            onDismiss = { confirmDelete = false }
        )
    }
}

@Composable
private fun EditRows(uiState: AppointmentFormUiState, vehicle: VehicleSearchUiState, onOpen: (EditSection) -> Unit) {
    @Composable
    fun row(icon: ImageVector, label: String, value: String, section: EditSection) {
        ListCard(
            title = value,
            subtitle = label,
            onClick = { onOpen(section) },
            leading = { IconTile(icon, size = 46.dp) },
            trailing = { Pill("Cambiar", tone = Tone.Gray) }
        )
    }

    row(Icons.Outlined.Person, "Cliente", uiState.customerName.ifBlank { "Sin nombre" }, EditSection.Customer)
    row(Icons.Outlined.DirectionsCar, "Carro", vehicle.selected?.label ?: "Sin registrar", EditSection.Vehicle)
    row(
        Icons.Outlined.Build, "Servicio",
        if (uiState.isRevision) "Solo revisión · ${formatMoney(uiState.visitFee)}" else "Instalación",
        EditSection.Service
    )
    row(Icons.Outlined.CalendarMonth, "Día y hora", whenText(uiState), EditSection.Schedule)
    row(
        Icons.Outlined.Home, "Lugar",
        if (uiState.atHome) uiState.serviceAddress.ifBlank { "En su casa" } else "En el taller",
        EditSection.Place
    )
    if (!uiState.isRevision) {
        row(
            Icons.Outlined.Lightbulb, "Focos",
            uiState.selectedProducts.joinToString { "${it.quantity} × ${it.product.name}" }.ifBlank { "Ninguno" },
            EditSection.Products
        )
    }
    row(Icons.Outlined.Flag, "Estado", appointmentStatusLabel(uiState.status), EditSection.Status)
    row(Icons.Outlined.Edit, "Técnico, origen y notas", "Más detalles", EditSection.Details)
}

@Composable
private fun StatusSection(uiState: AppointmentFormUiState, actions: AppointmentFormActions) {
    APPOINTMENT_STATUSES.forEach { status ->
        BigOption(
            selected = uiState.status == status,
            icon = when (status) {
                "Confirmada" -> Icons.Outlined.Check
                "Instalada" -> Icons.Outlined.Lightbulb
                "Cancelada" -> Icons.Outlined.DeleteOutline
                else -> Icons.Outlined.CalendarMonth
            },
            title = appointmentStatusLabel(status),
            onClick = { actions.onStatus(status) },
            minHeight = 84.dp,
            modifier = Modifier.fillMaxWidth()
        )
    }
    if (uiState.status == "Instalada" && uiState.originalStatus != "Instalada") {
        NoticeCard("Al guardar se abre el cobro, para registrar el trabajo y crear su garantía.", tone = Tone.Blue)
    }
    if (uiState.status == "Cancelada") {
        BigField(
            value = uiState.cancellationReason,
            onValueChange = actions.onCancellationReason,
            label = "¿Por qué se cancela?",
            singleLine = false,
            minLines = 2
        )
    }
}
