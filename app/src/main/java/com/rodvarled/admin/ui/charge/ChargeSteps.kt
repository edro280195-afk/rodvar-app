package com.rodvarled.admin.ui.charge

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.outlined.CreditCard
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rodvarled.admin.core.pricing.ChargeLine
import com.rodvarled.admin.core.pricing.ChargeMath
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.CountStepper
import com.rodvarled.admin.ui.components.ExpandRow
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.MoneyField
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SignatureBox
import com.rodvarled.admin.ui.components.SignaturePadState
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.StepHeader
import com.rodvarled.admin.ui.components.SwitchRow
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.media.MediaPickerSection
import com.rodvarled.admin.ui.theme.RodvarLed
import com.rodvarled.admin.ui.theme.RodvarNight
import com.rodvarled.admin.ui.theme.RodvarOutline
import com.rodvarled.admin.ui.theme.RodvarPrimary
import com.rodvarled.admin.ui.theme.RodvarSecondary
import com.rodvarled.admin.ui.theme.RodvarSecondaryContainer
import com.rodvarled.admin.ui.theme.RodvarSurface
import com.rodvarled.admin.ui.theme.RodvarTextPrimary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary
import kotlin.math.max

private const val TOTAL_STEPS = 4
private val NightButton = Color(0xFF1C2A52)

/**
 * Cobrar un trabajo en cuatro pasos: cobrar, probar, fotos y firma.
 * Nada se guarda hasta el último paso.
 */
@Composable
fun ChargeWizard(
    state: ChargeFlowState,
    actions: ChargeActions,
    step: Int,
    onStepChange: (Int) -> Unit,
    onExit: () -> Unit,
    signatureState: SignaturePadState,
    /** Si es true no se puede avanzar sin marcar todas las pruebas. */
    checklistRequired: Boolean,
    onFinish: () -> Unit,
    onFinishWithoutSignature: (() -> Unit)? = null
) {
    BackHandler(enabled = step > 1) { onStepChange(step - 1) }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        when (step) {
            1 -> CartStep(state, actions, onBack = onExit, onNext = { onStepChange(2) })
            2 -> ChecklistStep(state, actions, checklistRequired, onBack = { onStepChange(1) }, onNext = { onStepChange(3) })
            3 -> PhotosStep(state, actions, onBack = { onStepChange(2) }, onNext = { onStepChange(4) })
            else -> SignatureStep(state, actions, signatureState, onBack = { onStepChange(3) }, onFinish, onFinishWithoutSignature)
        }
    }
}

@Composable
private fun ColumnScope.StepBody(spacing: Int = 10, content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(spacing.dp),
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp),
        content = content
    )
}

// ---------- 1. Cobrar ----------

@Composable
private fun ColumnScope.CartStep(state: ChargeFlowState, actions: ChargeActions, onBack: () -> Unit, onNext: () -> Unit) {
    val charge = state.charge
    val scanProblem = ChargeMath.scanProblem(charge)

    StepHeader("Cobrar", 1, TOTAL_STEPS, onBack)
    StepBody {
        if (charge.lines.isEmpty()) {
            NoticeCard("Agrega o escanea un foco. Si solo fue mano de obra, escribe el total.", tone = Tone.Blue, icon = Icons.Outlined.Lightbulb)
        }
        charge.lines.forEach { line -> key(line.key) { ChargeLineCard(line, actions) } }
        AddProductButtons(actions, addLabel = if (charge.lines.isEmpty()) "Agregar foco" else "Otro foco")
        VisitCreditRow(state, actions)
        SectionTitle("¿Cómo te pagó?")
        PaymentTiles(state.paymentMethod, actions.onPaymentMethodChange)
        TotalCard(state, actions)
        ExtraDetails("Placa, color y notas") {
            VehicleDetails(state, actions)
            NotesField(state, actions, label = "Notas")
        }
    }
    BottomDock {
        (scanProblem ?: state.error)?.let { NoticeCard(it, tone = Tone.Red) }
        BigButton(
            "Ya cobré ${formatMoney(charge.total)}",
            onNext,
            icon = Icons.Filled.Check,
            style = BigButtonStyle.Money,
            enabled = scanProblem == null
        )
    }
}

@Composable
private fun ChargeLineCard(line: ChargeLine, actions: ChargeActions) {
    var editingPrice by rememberSaveable { mutableStateOf(false) }

    SoftCard(padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            IconTile(Icons.Outlined.Lightbulb, tone = Tone.Amber, size = 46.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    listOfNotNull(line.name, line.variantName).joinToString(" · "),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
                if (line.comboName != null) {
                    Pill("Combo: ${line.comboName}", tone = Tone.Green, icon = Icons.Outlined.LocalOffer)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .toggleable(value = editingPrice, role = Role.Button, onValueChange = { editingPrice = it })
                        .heightIn(min = 32.dp)
                ) {
                    Text(
                        "${formatMoney(line.unitPrice)} cada uno",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                        color = RodvarTextSecondary
                    )
                    if (line.isDiscounted) {
                        Text(
                            formatMoney(line.listUnitPrice),
                            style = MaterialTheme.typography.bodySmall.copy(textDecoration = TextDecoration.LineThrough),
                            color = RodvarTextSecondary
                        )
                    }
                    Icon(Icons.Outlined.Edit, contentDescription = "Cambiar precio", tint = RodvarPrimary, modifier = Modifier.size(16.dp))
                }
            }
            Surface(
                onClick = { actions.onRemoveLine(line.key) },
                shape = RoundedCornerShape(16.dp),
                color = Tone.Red.container,
                contentColor = Tone.Red.content,
                modifier = Modifier.size(48.dp)
            ) {
                Box(contentAlignment = Alignment.Center) { Icon(Icons.Outlined.Delete, contentDescription = "Quitar ${line.name}") }
            }
        }

        if (editingPrice) {
            MoneyField(
                value = line.unitPrice,
                onValueChange = { actions.onUnitPriceChange(line.key, it) },
                label = "Precio de cada uno",
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (line.inventoryUnitCodes.isNotEmpty()) {
            Text(
                if (line.hasIncompleteScan) "Etiquetas leídas: ${line.inventoryUnitCodes.size} de ${line.quantity}"
                else "Etiquetas: ${line.inventoryUnitCodes.joinToString()}",
                style = MaterialTheme.typography.labelMedium,
                color = if (line.hasIncompleteScan) MaterialTheme.colorScheme.error else RodvarPrimary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
        ) {
            CountStepper(
                value = line.quantity,
                onMinus = { actions.onQuantityChange(line.key, line.quantity - 1) },
                onPlus = { actions.onQuantityChange(line.key, line.quantity + 1) },
                what = "foco",
                canMinus = line.quantity > 1
            )
            Text(formatMoney(line.amount), style = MaterialTheme.typography.headlineMedium.copy(fontSize = 27.sp))
        }
    }
}

@Composable
private fun AddProductButtons(actions: ChargeActions, addLabel: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        BigButton(addLabel, actions.onAddProduct, icon = Icons.Filled.Add, style = BigButtonStyle.Soft, height = 52.dp, modifier = Modifier.weight(1f))
        BigButton("Escanear", actions.onScan, icon = Icons.Filled.QrCodeScanner, style = BigButtonStyle.Soft, height = 52.dp, modifier = Modifier.weight(1f))
    }
    BigButton("Agregar combo", actions.onAddCombo, icon = Icons.Outlined.LocalOffer, style = BigButtonStyle.Soft, height = 52.dp)
}

@Composable
private fun VisitCreditRow(state: ChargeFlowState, actions: ChargeActions) {
    val credit = state.charge.visitFeeCredit
    var open by rememberSaveable { mutableStateOf(credit > 0.0) }
    val active = open || credit > 0.0

    SwitchRow(
        title = "Ya pagó revisión",
        checked = active,
        onCheckedChange = {
            open = it
            actions.onVisitCreditChange(if (it) state.homeVisitFee else 0.0)
        },
        subtitle = "Se le descuentan ${formatMoney(if (credit > 0.0) credit else state.homeVisitFee)}",
        icon = Icons.Outlined.LocalOffer,
        tone = Tone.Amber
    )
    if (active) {
        MoneyField(value = credit, onValueChange = actions.onVisitCreditChange, label = "Cuánto había pagado")
    }
}

@Composable
fun PaymentTiles(selected: String, onSelect: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        PAYMENT_METHODS.forEach { method ->
            val icon: ImageVector = when (method) {
                "Tarjeta" -> Icons.Outlined.CreditCard
                "Transferencia" -> Icons.Filled.SwapHoriz
                else -> Icons.Outlined.Payments
            }
            val active = method == selected
            val shape = RoundedCornerShape(24.dp)
            val content = if (active) Color.White else RodvarTextPrimary
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 80.dp)
                    .clip(shape)
                    .background(if (active) RodvarPrimary else RodvarSurface)
                    .border(2.dp, if (active) RodvarPrimary else RodvarOutline, shape)
                    .selectable(selected = active, role = Role.RadioButton, onClick = { onSelect(method) })
                    .padding(horizontal = 2.dp, vertical = 8.dp)
            ) {
                Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(28.dp))
                Text(
                    method,
                    style = MaterialTheme.typography.labelLarge.copy(fontSize = 13.sp, fontWeight = FontWeight.ExtraBold),
                    color = content,
                    maxLines = 1,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

/** Total en grande. "Cambiar" deja bajarlo, subirlo o escribirlo; los precios se reparten solos. */
@Composable
private fun TotalCard(state: ChargeFlowState, actions: ChargeActions) {
    var editing by rememberSaveable { mutableStateOf(false) }
    val charge = state.charge

    SoftCard(color = RodvarNight, contentColor = Color.White, padding = 16.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Total", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = RodvarLed)
                Text(formatMoney(charge.total), style = MaterialTheme.typography.displaySmall.copy(fontSize = 40.sp, fontWeight = FontWeight.ExtraBold))
                if (charge.discount > 0.0) {
                    Text("Rebajaste ${formatMoney(charge.discount)}", style = MaterialTheme.typography.labelMedium, color = RodvarLed)
                }
            }
            Surface(
                onClick = { editing = !editing },
                shape = RoundedCornerShape(18.dp),
                color = Color.White,
                contentColor = RodvarTextPrimary
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp),
                    modifier = Modifier.heightIn(min = 48.dp).padding(horizontal = 14.dp)
                ) {
                    Icon(Icons.Outlined.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text(if (editing) "Cerrar" else "Cambiar", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold))
                }
            }
        }
        if (editing) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth().padding(top = 10.dp)) {
                NightKey("Bajar $50", Modifier.weight(1f)) { actions.onTotalChange(max(0.0, charge.total - 50.0)) }
                NightKey("Subir $50", Modifier.weight(1f)) { actions.onTotalChange(charge.total + 50.0) }
            }
            MoneyField(
                value = charge.total,
                onValueChange = actions.onTotalChange,
                label = "O escribe el total",
                modifier = Modifier.padding(top = 10.dp)
            )
            if (charge.lines.isNotEmpty()) {
                Text(
                    "Los precios de cada foco se reparten solos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB9C6EA),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun NightKey(label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(18.dp), color = NightButton, contentColor = Color.White, modifier = modifier) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.heightIn(min = 52.dp)) {
            Text(label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
        }
    }
}

@Composable
private fun ExtraDetails(label: String, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable { mutableStateOf(false) }
    ExpandRow(label, open, { open = !open }, icon = if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore)
    if (open) Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
}

@Composable
private fun VehicleDetails(state: ChargeFlowState, actions: ChargeActions) {
    BigField(value = state.vehiclePlate, onValueChange = actions.onPlateChange, label = "Placa", placeholder = "ABC-123-D")
    BigField(value = state.vehicleColor, onValueChange = actions.onColorChange, label = "Color", placeholder = "Gris")
}

@Composable
private fun NotesField(state: ChargeFlowState, actions: ChargeActions, label: String) {
    BigField(
        value = state.notes,
        onValueChange = actions.onNotesChange,
        label = label,
        placeholder = "Algo que recordar",
        singleLine = false,
        minLines = 2
    )
}

// ---------- 2. Probar ----------

@Composable
private fun ColumnScope.ChecklistStep(
    state: ChargeFlowState,
    actions: ChargeActions,
    required: Boolean,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    val all = InstallationChecklistItem.entries
    val missing = all.count { it !in state.checks }

    StepHeader("¿Todo funciona?", 2, TOTAL_STEPS, onBack, hint = "Toca cada cosa cuando la pruebes.")
    StepBody(spacing = 8) {
        SectionTitle("${all.size - missing} de ${all.size} listos") {
            Surface(onClick = actions.onCheckAll, shape = RoundedCornerShape(16.dp), color = Tone.Blue.container, contentColor = Tone.Blue.content) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.heightIn(min = 44.dp).padding(horizontal = 14.dp)) {
                    Text("Marcar todo", style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold))
                }
            }
        }
        all.forEach { item ->
            CheckCard(item, checked = item in state.checks, onChange = { actions.onCheckChange(item, it) })
        }
    }
    BottomDock {
        when {
            missing == 0 -> BigButton("Todo bien, seguir", onNext, icon = Icons.AutoMirrored.Filled.ArrowForward)
            required -> BigButton(if (missing == 1) "Falta 1 por probar" else "Faltan $missing por probar", onNext, enabled = false)
            else -> BigButton("Seguir", onNext, icon = Icons.AutoMirrored.Filled.ArrowForward)
        }
    }
}

@Composable
private fun CheckCard(item: InstallationChecklistItem, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(if (checked) RodvarSecondaryContainer else RodvarSurface)
            .toggleable(value = checked, role = Role.Checkbox, onValueChange = onChange)
            .heightIn(min = 66.dp)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        val box = RoundedCornerShape(15.dp)
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(42.dp)
                .clip(box)
                .background(if (checked) RodvarSecondary else Color.White)
                .border(3.dp, if (checked) RodvarSecondary else Color(0xFFA9B3CC), box)
        ) {
            if (checked) Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(26.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(item.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = RodvarTextPrimary)
            Text(item.detail, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = RodvarTextSecondary)
        }
    }
}

// ---------- 3. Fotos ----------

@Composable
private fun ColumnScope.PhotosStep(state: ChargeFlowState, actions: ChargeActions, onBack: () -> Unit, onNext: () -> Unit) {
    StepHeader("Tómale fotos", 3, TOTAL_STEPS, onBack, hint = "Antes y después: son tu respaldo.")
    StepBody(spacing = 12) {
        MediaPickerSection(
            items = state.media,
            onAdd = actions.onAddMedia,
            onRemove = actions.onRemoveMedia,
            onStageChange = actions.onMediaStageChange
        )
    }
    BottomDock {
        BigButton(
            if (state.media.isEmpty()) "Seguir sin fotos" else "Seguir a la firma",
            onNext,
            icon = Icons.AutoMirrored.Filled.ArrowForward
        )
    }
}

// ---------- 4. Firma ----------

/** "2 × LED Ultra H11 · 12 meses": lo que cubre la garantía que se va a firmar. */
private fun warrantySummary(state: ChargeFlowState): String {
    val lines = state.charge.lines
    if (lines.isEmpty()) return "Cubre la mano de obra"
    val products = lines.joinToString(", ") { "${it.quantity} × ${it.name}" }
    val months = lines.mapNotNull { line -> state.availableProducts.firstOrNull { it.id == line.productId }?.warrantyMonths }.maxOrNull()
    return if (months != null) "$products · $months meses" else products
}

@Composable
private fun ColumnScope.SignatureStep(
    state: ChargeFlowState,
    actions: ChargeActions,
    signatureState: SignaturePadState,
    onBack: () -> Unit,
    onFinish: () -> Unit,
    onFinishWithoutSignature: (() -> Unit)?
) {
    StepHeader("Que firme tu cliente", 4, TOTAL_STEPS, onBack)
    // Sin desplazamiento: así el dedo dibuja y no mueve la pantalla.
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp)
    ) {
        ListCard(
            title = "Su garantía",
            subtitle = warrantySummary(state),
            leading = { IconTile(Icons.Outlined.Shield, tone = Tone.Green, size = 48.dp) }
        )
        SignatureBox(signatureState, state.customerName, Modifier.weight(1f, fill = false).heightIn(max = 260.dp).fillMaxWidth())
        SwitchRow(
            title = "Acepto las condiciones",
            checked = state.acceptedTerms,
            onCheckedChange = actions.onAcceptedTermsChange,
            subtitle = "De la garantía Rodvar LED",
            icon = Icons.Outlined.Description
        )
    }
    BottomDock {
        state.error?.let { NoticeCard(it, tone = Tone.Red) }
        val missing = when {
            !signatureState.hasSignature -> "Falta la firma"
            !state.acceptedTerms -> "Falta aceptar las condiciones"
            else -> null
        }
        BigButton(
            missing ?: "Entregar garantía",
            onFinish,
            icon = Icons.Outlined.Shield,
            enabled = missing == null,
            loading = state.isSubmitting
        )
        if (onFinishWithoutSignature != null) {
            BigButton("Firmar después", onFinishWithoutSignature, style = BigButtonStyle.Ghost, enabled = !state.isSubmitting, height = 48.dp)
        }
    }
}

// ---------- Solo revisión ----------

/** Visita sin focos: se cobra la visita, sin pruebas, garantía ni firma. */
@Composable
fun RevisionCharge(
    state: ChargeFlowState,
    actions: ChargeActions,
    subtitle: String?,
    onExit: () -> Unit,
    onFinish: () -> Unit
) {
    var typing by rememberSaveable { mutableStateOf(false) }
    val fee = state.charge.visitFeeCharged

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader("Cobrar revisión", subtitle = subtitle, onBack = onExit)
        StepBody(spacing = 12) {
            SoftCard(color = RodvarNight, contentColor = Color.White) {
                Text(
                    "Costo de la visita",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                    color = RodvarLed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                ) {
                    RoundKey(Icons.Filled.Remove, "Bajar 50 pesos") { actions.onVisitChargedChange(max(0.0, fee - 50.0)) }
                    Text(
                        formatMoney(state.charge.total),
                        style = MaterialTheme.typography.displayMedium.copy(fontSize = 52.sp, fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .toggleable(value = typing, role = Role.Button, onValueChange = { typing = it })
                            .padding(horizontal = 6.dp)
                    )
                    RoundKey(Icons.Filled.Add, "Subir 50 pesos") { actions.onVisitChargedChange(fee + 50.0) }
                }
                if (typing) {
                    MoneyField(value = fee, onValueChange = actions.onVisitChargedChange, label = "Otra cantidad", modifier = Modifier.padding(top = 10.dp))
                }
                Text(
                    "Tarifa normal ${formatMoney(state.homeVisitFee)}. Toca el número para escribir otro.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFB9C6EA),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                )
            }
            SectionTitle("¿Cómo te pagó?")
            PaymentTiles(state.paymentMethod, actions.onPaymentMethodChange)
            SectionTitle("Fotos, si quieres")
            MediaPickerSection(
                items = state.media,
                onAdd = actions.onAddMedia,
                onRemove = actions.onRemoveMedia,
                onStageChange = actions.onMediaStageChange
            )
            NotesField(state, actions, label = "¿Qué encontraste?")
            SectionTitle("¿Instalaste algo?")
            AddProductButtons(actions, addLabel = "Agregar foco")
            ExtraDetails("Placa y color") { VehicleDetails(state, actions) }
        }
        BottomDock {
            state.error?.let { NoticeCard(it, tone = Tone.Red) }
            BigButton(
                "Ya cobré ${formatMoney(state.charge.total)}",
                onFinish,
                icon = Icons.Filled.Check,
                style = BigButtonStyle.Money,
                loading = state.isSubmitting
            )
        }
    }
}

@Composable
private fun RoundKey(icon: ImageVector, label: String, onClick: () -> Unit) {
    Surface(onClick = onClick, shape = RoundedCornerShape(22.dp), color = NightButton, contentColor = Color.White, modifier = Modifier.size(60.dp)) {
        Box(contentAlignment = Alignment.Center) { Icon(icon, contentDescription = label, modifier = Modifier.size(28.dp)) }
    }
}
