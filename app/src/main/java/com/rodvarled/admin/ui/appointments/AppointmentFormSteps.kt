package com.rodvarled.admin.ui.appointments

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardArrowUp
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rodvarled.admin.data.remote.dto.SERVICE_TYPE_INSTALLATION
import com.rodvarled.admin.data.remote.dto.SERVICE_TYPE_REVISION
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BigOption
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.CountStepper
import com.rodvarled.admin.ui.components.ExpandRow
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.InitialsTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.MoneyField
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.PhoneInputField
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ProductPickerSheet
import com.rodvarled.admin.ui.components.RodvarDatePickerDialog
import com.rodvarled.admin.ui.components.RodvarTimePickerDialog
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.VehicleSearchField
import com.rodvarled.admin.ui.components.VehicleSearchUiState
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.theme.RodvarLed
import com.rodvarled.admin.ui.theme.RodvarNight
import com.rodvarled.admin.ui.theme.RodvarOnNightMuted
import com.rodvarled.admin.ui.theme.RodvarOutline
import com.rodvarled.admin.ui.theme.RodvarPrimary
import com.rodvarled.admin.ui.theme.RodvarSurface
import com.rodvarled.admin.ui.theme.RodvarTextPrimary
import com.rodvarled.admin.data.remote.dto.VehicleSearchHit
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

private val localeMx = Locale("es", "MX")

/** Acciones del formulario de cita, para que las preguntas no dependan del ViewModel. */
data class AppointmentFormActions(
    val onCustomerQuery: (String) -> Unit = {},
    val onCustomerName: (String) -> Unit = {},
    val onCustomerPhone: (String) -> Unit = {},
    val onPickCustomer: (com.rodvarled.admin.data.remote.dto.CustomerLookup) -> Unit = {},
    val onServiceType: (String) -> Unit = {},
    val onVisitFee: (Double) -> Unit = {},
    val onVehicleQuery: (String) -> Unit = {},
    val onVehicleSelect: (VehicleSearchHit) -> Unit = {},
    val onVehicleClear: () -> Unit = {},
    val onAddProduct: (com.rodvarled.admin.data.remote.dto.ProductDetail, com.rodvarled.admin.data.remote.dto.BulbTypeVariant?) -> Unit = { _, _ -> },
    val onQuantity: (SelectedProduct, Int) -> Unit = { _, _ -> },
    val onRemoveProduct: (SelectedProduct) -> Unit = {},
    val onDate: (String) -> Unit = {},
    val onTime: (String) -> Unit = {},
    val onPlace: (Boolean) -> Unit = {},
    val onAddress: (String) -> Unit = {},
    val onPickAddress: (com.rodvarled.admin.data.repository.AddressSuggestion) -> Unit = {},
    val onSource: (String) -> Unit = {},
    val onTechnician: (String) -> Unit = {},
    val onBay: (String) -> Unit = {},
    val onDuration: (Int) -> Unit = {},
    val onNotes: (String) -> Unit = {},
    val onStatus: (String) -> Unit = {},
    val onCancellationReason: (String) -> Unit = {}
)

// ---------- ¿Quién? ----------

@Composable
fun CustomerStep(uiState: AppointmentFormUiState, actions: AppointmentFormActions) {
    var newCustomer by rememberSaveable { mutableStateOf(false) }
    val chosen = !newCustomer && uiState.customerName.isNotBlank() && uiState.customerPhone.isNotBlank()

    when {
        chosen -> {
            ListCard(
                title = uiState.customerName,
                subtitle = uiState.customerPhone,
                color = RodvarNight,
                contentColor = Color.White,
                border = BorderStroke(3.dp, RodvarLed),
                leading = { InitialsTile(uiState.customerName) }
            )
            BigButton(
                "Es otra persona",
                onClick = {
                    actions.onCustomerName("")
                    actions.onCustomerPhone("")
                },
                icon = Icons.Outlined.Person,
                style = BigButtonStyle.Soft,
                height = 54.dp
            )
        }

        newCustomer -> {
            PhoneInputField(
                phone = uiState.customerPhone,
                onPhoneChange = actions.onCustomerPhone,
                label = "Teléfono",
                modifier = Modifier.fillMaxWidth()
            )
            BigField(
                value = uiState.customerName,
                onValueChange = actions.onCustomerName,
                label = "Nombre completo",
                icon = Icons.Outlined.Person,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )
            CustomerSuggestions(uiState) {
                newCustomer = false
                actions.onPickCustomer(it)
            }
            BigButton(
                "Buscar un cliente que ya tengo",
                onClick = { newCustomer = false },
                icon = Icons.Outlined.Search,
                style = BigButtonStyle.Soft,
                height = 54.dp
            )
        }

        else -> {
            BigField(
                value = uiState.customerQuery,
                onValueChange = actions.onCustomerQuery,
                label = "Nombre o teléfono",
                icon = Icons.Outlined.Search,
                big = true
            )
            CustomerSuggestions(uiState, actions.onPickCustomer)
            BigButton(
                "Es un cliente nuevo",
                onClick = {
                    newCustomer = true
                    // Lo que ya se escribió en la búsqueda se aprovecha como nombre o teléfono.
                    val typed = uiState.customerQuery.trim()
                    if (typed.isNotEmpty() && uiState.customerName.isBlank() && uiState.customerPhone.isBlank()) {
                        if (typed.any { it.isLetter() }) actions.onCustomerName(typed) else actions.onCustomerPhone(typed)
                    }
                },
                icon = Icons.Filled.Add,
                style = BigButtonStyle.Soft,
                height = 58.dp
            )
        }
    }
}

@Composable
private fun CustomerSuggestions(
    uiState: AppointmentFormUiState,
    onPick: (com.rodvarled.admin.data.remote.dto.CustomerLookup) -> Unit
) {
    uiState.customerSuggestions.take(4).forEach { suggestion ->
        ListCard(
            title = suggestion.name,
            subtitle = listOfNotNull(suggestion.phone, suggestion.lastVehicleLabel).joinToString(" · "),
            onClick = { onPick(suggestion) },
            leading = { InitialsTile(suggestion.name) }
        )
    }
}

// ---------- ¿Qué? ----------

@Composable
fun ServiceStep(uiState: AppointmentFormUiState, vehicle: VehicleSearchUiState, actions: AppointmentFormActions) {
    ServiceTypeOptions(uiState, actions)
    VehicleSearchField(vehicle, actions.onVehicleQuery, actions.onVehicleSelect, actions.onVehicleClear)
    if (uiState.isRevision) RevisionFee(uiState, actions) else ProductsSection(uiState, actions)
}

@Composable
fun ServiceTypeOptions(uiState: AppointmentFormUiState, actions: AppointmentFormActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        BigOption(
            selected = !uiState.isRevision,
            icon = Icons.Outlined.Lightbulb,
            title = "Instalar focos",
            onClick = { actions.onServiceType(SERVICE_TYPE_INSTALLATION) },
            modifier = Modifier.weight(1f)
        )
        BigOption(
            selected = uiState.isRevision,
            icon = Icons.Outlined.Search,
            title = "Solo revisar",
            subtitle = "${formatMoney(uiState.homeVisitFee)} a domicilio",
            onClick = { actions.onServiceType(SERVICE_TYPE_REVISION) },
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun RevisionFee(uiState: AppointmentFormUiState, actions: AppointmentFormActions) {
    NoticeCard(
        if (uiState.visitFee > 0)
            "Le avisaremos al cliente que la revisión cuesta ${formatMoney(uiState.visitFee)} si no se instala nada."
        else "Esta revisión no se va a cobrar."
    )
    MoneyField(
        value = uiState.visitFee,
        onValueChange = actions.onVisitFee,
        label = "Costo de la revisión",
        supportingText = "Pon 0 si no se cobrará.",
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
fun ProductsSection(uiState: AppointmentFormUiState, actions: AppointmentFormActions) {
    var showPicker by remember { mutableStateOf(false) }

    SectionTitle("¿Qué focos?") {
        if (uiState.selectedProducts.isNotEmpty()) Pill("Estimado ${formatMoney(uiState.total)}", tone = Tone.Green)
    }
    uiState.selectedProducts.forEach { selected ->
        SoftCard(padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                IconTile(Icons.Outlined.Lightbulb, tone = Tone.Amber, size = 48.dp)
                Column(modifier = Modifier.weight(1f)) {
                    Text(selected.product.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                    Text(
                        listOfNotNull(selected.variant?.bulbTypeName?.takeIf { it.isNotBlank() }, "${formatMoney(selected.unitPrice)} cada uno")
                            .joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
                IconButton(onClick = { actions.onRemoveProduct(selected) }) {
                    Icon(Icons.Outlined.Close, contentDescription = "Quitar ${selected.product.name}")
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            ) {
                CountStepper(
                    value = selected.quantity,
                    onMinus = { actions.onQuantity(selected, selected.quantity - 1) },
                    onPlus = { actions.onQuantity(selected, selected.quantity + 1) },
                    what = "pieza",
                    canMinus = selected.quantity > 1
                )
                Text(formatMoney(selected.unitPrice * selected.quantity), style = MaterialTheme.typography.headlineSmall)
            }
        }
    }
    BigButton(
        if (uiState.selectedProducts.isEmpty()) "Agregar un foco" else "Agregar otro foco",
        onClick = { showPicker = true },
        icon = Icons.Filled.Add,
        style = BigButtonStyle.Soft,
        height = 56.dp
    )

    if (showPicker) {
        ProductPickerSheet(
            products = uiState.availableProducts,
            countOf = { productId, variantId ->
                uiState.selectedProducts.filter { it.product.id == productId && it.bulbTypeId == variantId }.sumOf { it.quantity }
            },
            onPick = actions.onAddProduct,
            onDismiss = { showPicker = false },
            onlyInStock = false
        )
    }
}

// ---------- ¿Cuándo? ----------

@Composable
fun WhenStep(uiState: AppointmentFormUiState, actions: AppointmentFormActions) {
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }
    val today = remember { LocalDate.now() }
    val quickDays = remember(today) { (0L..4L).map { today.plusDays(it) } }
    val chosenDate = runCatching { LocalDate.parse(uiState.requestedDate) }.getOrNull()
    val chosenTime = runCatching { LocalTime.parse(uiState.requestedTime) }.getOrNull()

    quickDays.chunked(3).forEachIndexed { rowIndex, days ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            days.forEach { date ->
                val name = when (date) {
                    today -> "Hoy"
                    today.plusDays(1) -> "Mañana"
                    else -> date.dayOfWeek.getDisplayName(TextStyle.SHORT, localeMx).trimEnd('.').replaceFirstChar { it.uppercase() }
                }
                DayTile(
                    selected = chosenDate == date,
                    top = name,
                    bottom = date.dayOfMonth.toString(),
                    onClick = { actions.onDate(date.toString()) },
                    modifier = Modifier.weight(1f)
                )
            }
            if (rowIndex == 1) {
                val other = chosenDate != null && chosenDate !in quickDays
                DayTile(
                    selected = other,
                    top = if (other) chosenDate!!.month.getDisplayName(TextStyle.SHORT, localeMx).trimEnd('.') else "Otro día",
                    bottom = if (other) chosenDate!!.dayOfMonth.toString() else null,
                    onClick = { showDatePicker = true },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    SectionTitle("Hora")
    QUICK_APPOINTMENT_HOURS.chunked(3).forEach { hours ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            hours.forEach { hour ->
                ChoicePill(
                    selected = chosenTime?.hour == hour && chosenTime.minute == 0,
                    label = hourLabel(hour),
                    onClick = { actions.onTime("%02d:00:00".format(hour)) },
                    minHeight = 56.dp,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
    val otherTime = chosenTime != null && (chosenTime.minute != 0 || chosenTime.hour !in QUICK_APPOINTMENT_HOURS)
    ChoicePill(
        selected = otherTime,
        label = if (otherTime) formatAppointmentTime(uiState.requestedTime).orEmpty() else "Otra hora",
        icon = Icons.Outlined.Schedule,
        onClick = { showTimePicker = true },
        minHeight = 56.dp,
        modifier = Modifier.fillMaxWidth()
    )

    SoftCard(color = RodvarNight, contentColor = Color.White) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = RodvarLed, modifier = Modifier.size(28.dp))
            Text(whenText(uiState), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
        }
    }

    if (showDatePicker) {
        RodvarDatePickerDialog(
            initialDate = uiState.requestedDate.ifBlank { null },
            onDismiss = { showDatePicker = false },
            onConfirm = actions.onDate
        )
    }
    if (showTimePicker) {
        RodvarTimePickerDialog(
            initialTime = uiState.requestedTime.ifBlank { null },
            onDismiss = { showTimePicker = false },
            onConfirm = actions.onTime
        )
    }
}

private fun hourLabel(hour: Int): String =
    "${(hour + 11) % 12 + 1}:00 ${if (hour < 12) "a.m." else "p.m."}"

fun whenText(uiState: AppointmentFormUiState): String {
    val date = uiState.requestedDate.takeIf { it.isNotBlank() }?.let(::formatAppointmentDate)
    val time = formatAppointmentTime(uiState.requestedTime)
    return when {
        date != null && time != null -> "$date · $time"
        date != null -> "$date · falta la hora"
        time != null -> "Falta el día · $time"
        else -> "Todavía sin día ni hora"
    }
}

@Composable
private fun DayTile(
    selected: Boolean,
    top: String,
    bottom: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val content = if (selected) Color.White else RodvarTextPrimary
    Surface(
        color = if (selected) RodvarPrimary else RodvarSurface,
        contentColor = content,
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(2.dp, if (selected) RodvarPrimary else RodvarOutline),
        modifier = modifier.selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.heightIn(min = 84.dp).padding(6.dp)
        ) {
            Text(top, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), textAlign = TextAlign.Center, maxLines = 1)
            if (bottom != null) {
                Text(bottom, style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp))
            } else {
                Icon(Icons.Outlined.CalendarMonth, contentDescription = null, modifier = Modifier.padding(top = 4.dp).size(30.dp))
            }
        }
    }
}

// ---------- ¿Dónde? ----------

@Composable
fun PlaceStep(uiState: AppointmentFormUiState, actions: AppointmentFormActions) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
        BigOption(
            selected = !uiState.atHome,
            icon = Icons.Outlined.Build,
            title = "En el taller",
            onClick = { actions.onPlace(false) },
            minHeight = 100.dp,
            modifier = Modifier.weight(1f)
        )
        BigOption(
            selected = uiState.atHome,
            icon = Icons.Outlined.Home,
            title = "En su casa",
            onClick = { actions.onPlace(true) },
            minHeight = 100.dp,
            modifier = Modifier.weight(1f)
        )
    }
    if (uiState.atHome) AddressFields(uiState, actions)
}

@Composable
private fun AddressFields(uiState: AppointmentFormUiState, actions: AppointmentFormActions) {
    BigField(
        value = uiState.serviceAddress,
        onValueChange = actions.onAddress,
        label = "Dirección",
        placeholder = "Calle, número y colonia",
        icon = Icons.Outlined.LocationOn,
        trailing = if (uiState.isAddressSearching) {
            { CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp) }
        } else null
    )
    uiState.addressSuggestions.forEach { suggestion ->
        ListCard(
            title = suggestion.primaryText,
            subtitle = suggestion.secondaryText,
            onClick = { actions.onPickAddress(suggestion) },
            leading = { IconTile(Icons.Outlined.LocationOn, size = 44.dp) }
        )
    }
    if (uiState.serviceLatitude != null && uiState.serviceLongitude != null) {
        Pill("Ubicación exacta guardada", tone = Tone.Green, icon = Icons.Outlined.LocationOn)
    } else if (uiState.addressError != null) {
        Text(uiState.addressError, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
    }
}

/** "Así queda la cita", antes de guardarla. */
@Composable
fun AppointmentSummaryCard(uiState: AppointmentFormUiState, vehicle: VehicleSearchUiState) {
    val extras = listOfNotNull(
        vehicle.selected?.label,
        if (uiState.isRevision) "Revisión ${formatMoney(uiState.visitFee)}"
        else uiState.selectedProducts.takeIf { it.isNotEmpty() }?.let { products ->
            "${products.sumOf { it.quantity }} pieza(s) · ${formatMoney(uiState.total)}"
        }
    ).joinToString(" · ")

    SoftCard(color = RodvarNight, contentColor = Color.White) {
        Text("Así queda la cita", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = RodvarLed)
        Text(uiState.customerName.ifBlank { "Falta el cliente" }, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 4.dp))
        Text(whenText(uiState), style = MaterialTheme.typography.bodyMedium, color = RodvarOnNightMuted)
        if (extras.isNotBlank()) Text(extras, style = MaterialTheme.typography.bodyMedium, color = RodvarOnNightMuted)
    }
}

/** Lo que casi nunca se llena: cómo llegó el cliente, técnico, bahía, duración y notas. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ExtraDetails(uiState: AppointmentFormUiState, actions: AppointmentFormActions) {
    SectionTitle("¿Cómo te encontró?")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        APPOINTMENT_SOURCES.forEach { source ->
            ChoicePill(selected = uiState.source == source, label = source, onClick = { actions.onSource(source) })
        }
    }
    BigField(value = uiState.source, onValueChange = actions.onSource, label = "Otro canal o referencia")
    BigField(value = uiState.technicianName, onValueChange = actions.onTechnician, label = "Técnico", icon = Icons.Outlined.Person)
    BigField(value = uiState.serviceBayName, onValueChange = actions.onBay, label = "Bahía o espacio", icon = Icons.Outlined.Build)
    SectionTitle("¿Cuánto te vas a tardar?")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(60 to "1 hora", 90 to "1½ horas", 120 to "2 horas", 150 to "2½ horas", 180 to "3 horas", 240 to "4 horas").forEach { (minutes, label) ->
            ChoicePill(selected = uiState.durationMinutes == minutes, label = label, onClick = { actions.onDuration(minutes) })
        }
    }
    BigField(
        value = uiState.notes,
        onValueChange = actions.onNotes,
        label = "Notas",
        icon = Icons.AutoMirrored.Outlined.Notes,
        singleLine = false,
        minLines = 2
    )
}

@Composable
fun ExtraDetailsToggle(uiState: AppointmentFormUiState, actions: AppointmentFormActions) {
    var open by rememberSaveable { mutableStateOf(false) }
    ExpandRow(
        text = "Más detalles (no es obligatorio)",
        expanded = open,
        onClick = { open = !open },
        icon = if (open) Icons.Outlined.KeyboardArrowUp else Icons.Outlined.KeyboardArrowDown
    )
    if (open) ExtraDetails(uiState, actions)
}
