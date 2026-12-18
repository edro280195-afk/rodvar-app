package com.rodvarled.admin.ui.purchases

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.COST_COMPONENT_KINDS
import com.rodvarled.admin.data.remote.dto.PURCHASE_UNITS
import com.rodvarled.admin.data.remote.dto.PurchaseDetail
import com.rodvarled.admin.data.remote.dto.costComponentLabel
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.MoneyField
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.NumberStepper
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ProductPickerSheet
import com.rodvarled.admin.ui.components.RodvarDatePickerDialog
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarTextSecondary
import kotlin.math.abs

/** Todo lo que la pantalla le pide al ViewModel, junto para poder previsualizarla sin él. */
data class PurchaseFormActions(
    val onBack: () -> Unit = {},
    val onRetryLoad: () -> Unit = {},
    val onNewSupplier: () -> Unit = {},
    val onSupplier: (Int) -> Unit = {},
    val onReference: (String) -> Unit = {},
    val onPaymentReference: (String) -> Unit = {},
    val onPaymentMethod: (String) -> Unit = {},
    val onPurchaseDate: (String) -> Unit = {},
    val onReceivedDate: (String) -> Unit = {},
    val onExchangeRate: (Double) -> Unit = {},
    val onTotalPaid: (Double) -> Unit = {},
    val onNotes: (String) -> Unit = {},
    val onQuantity: (Long, Int) -> Unit = { _, _ -> },
    val onUnit: (Long, String) -> Unit = { _, _ -> },
    val onPriceUsd: (Long, Double) -> Unit = { _, _ -> },
    val onManualCost: (Long, Double) -> Unit = { _, _ -> },
    val onSupplierModel: (Long, String) -> Unit = { _, _ -> },
    val onRemoveLine: (Long) -> Unit = {},
    val onAddComponent: (String) -> Unit = {},
    val onComponentKind: (Long, String) -> Unit = { _, _ -> },
    val onComponentDescription: (Long, String) -> Unit = { _, _ -> },
    val onComponentUsd: (Long, Double) -> Unit = { _, _ -> },
    val onComponentMxn: (Long, Double) -> Unit = { _, _ -> },
    val onRemoveComponent: (Long) -> Unit = {},
    val onSave: () -> Unit = {}
)

@Composable
fun PurchaseFormScreen(
    purchaseId: Int?,
    navController: NavHostController,
    viewModel: PurchaseFormViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    var showProductPicker by remember { mutableStateOf(false) }

    // Al regresar de dar de alta un proveedor, ya aparece en la lista.
    LifecycleResumeEffect(Unit) {
        viewModel.refreshSuppliers()
        onPauseOrDispose { }
    }

    // Una compra nueva abre su detalle; al editar se regresa al detalle que ya estaba abajo.
    LaunchedEffect(state.savedId) {
        val savedId = state.savedId ?: return@LaunchedEffect
        if (purchaseId == null) {
            navController.navigate(Screen.PurchaseDetail.of(savedId)) {
                popUpTo(Screen.PurchaseForm.route) { inclusive = true }
            }
        } else {
            navController.popBackStack()
        }
    }

    PurchaseFormContent(
        state = state,
        actions = PurchaseFormActions(
            onBack = { navController.popBackStack() },
            onRetryLoad = viewModel::retryLoad,
            onNewSupplier = { navController.navigate(Screen.Suppliers.route) },
            onSupplier = viewModel::onSupplier,
            onReference = viewModel::onReference,
            onPaymentReference = viewModel::onPaymentReference,
            onPaymentMethod = viewModel::onPaymentMethod,
            onPurchaseDate = viewModel::onPurchaseDate,
            onReceivedDate = viewModel::onReceivedDate,
            onExchangeRate = viewModel::onExchangeRate,
            onTotalPaid = viewModel::onTotalPaid,
            onNotes = viewModel::onNotes,
            onQuantity = viewModel::onQuantity,
            onUnit = viewModel::onUnit,
            onPriceUsd = viewModel::onPriceUsd,
            onManualCost = viewModel::onManualCost,
            onSupplierModel = viewModel::onSupplierModel,
            onRemoveLine = viewModel::removeLine,
            onAddComponent = viewModel::addComponent,
            onComponentKind = viewModel::onComponentKind,
            onComponentDescription = viewModel::onComponentDescription,
            onComponentUsd = viewModel::onComponentUsd,
            onComponentMxn = viewModel::onComponentMxn,
            onRemoveComponent = viewModel::removeComponent,
            onSave = viewModel::save
        ),
        onPickProduct = { showProductPicker = true }
    )

    if (showProductPicker) {
        ProductPickerSheet(
            products = state.products,
            countOf = viewModel::countOf,
            onPick = { product, variant -> viewModel.addProduct(product, variant) },
            onDismiss = { showProductPicker = false },
            title = "¿Qué foco compraste?",
            onlyInStock = false
        )
    }
}

@Composable
fun PurchaseFormContent(
    state: PurchaseFormUiState,
    actions: PurchaseFormActions,
    onPickProduct: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            title = if (state.isEditing) "Editar compra" else "Nueva compra",
            onBack = actions.onBack
        )
        when {
            state.isLoading -> FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            state.loadError != null -> ErrorState(
                message = state.loadError,
                onRetry = actions.onRetryLoad,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            else -> PurchaseFormBody(state, actions, onPickProduct)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.PurchaseFormBody(
    state: PurchaseFormUiState,
    actions: PurchaseFormActions,
    onPickProduct: () -> Unit
) {
    var showPurchaseDate by remember { mutableStateOf(false) }
    var showReceivedDate by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        if (state.isReceived) {
            NoticeCard(
                "Esta compra ya llegó. Si cambias cantidades, precios o el total, las existencias y los costos del inventario se ajustan solos y el cambio queda en el historial.",
                tone = Tone.Amber
            )
        }

        // --- Proveedor ---
        SectionTitle("¿A quién le compraste?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            state.suppliers.forEach { supplier ->
                ChoicePill(state.supplierId == supplier.id, supplier.name, { actions.onSupplier(supplier.id) }, minHeight = 44.dp)
            }
            ChoicePill(false, if (state.suppliers.isEmpty()) "Agregar proveedor" else "Otro proveedor", actions.onNewSupplier, icon = Icons.Filled.Add, minHeight = 44.dp)
        }

        // --- Datos de la compra ---
        BigField(state.reference, actions.onReference, "Número de factura o proforma", placeholder = "D5261218")
        BigField(state.paymentReference, actions.onPaymentReference, "Orden o comprobante del pago (opcional)")
        BigField(state.paymentMethod, actions.onPaymentMethod, "Con qué pagaste (opcional)", placeholder = "Visa, transferencia…")
        ListCard(
            title = "Fecha de la compra",
            subtitle = formatLongDate(state.purchaseDate),
            onClick = { showPurchaseDate = true },
            leading = { IconTile(Icons.Outlined.CalendarMonth, tone = Tone.Blue, size = 46.dp) },
            trailing = { Pill("Cambiar") }
        )
        if (state.isReceived) {
            ListCard(
                title = "Día que llegó",
                subtitle = formatLongDate(state.receivedDate),
                onClick = { showReceivedDate = true },
                leading = { IconTile(Icons.Outlined.CalendarMonth, tone = Tone.Green, size = 46.dp) },
                trailing = { Pill("Cambiar") }
            )
        }

        // --- Dinero ---
        SectionTitle("¿Cuánto pagaste en total?")
        MoneyField(
            value = state.totalPaid,
            onValueChange = actions.onTotalPaid,
            label = "Total pagado (pesos)",
            supportingText = "Lo que salió de tu cuenta, con envío, comisión e impuestos incluidos.",
            big = true,
            modifier = Modifier.fillMaxWidth()
        )
        MoneyField(
            value = state.exchangeRate,
            onValueChange = actions.onExchangeRate,
            label = "Tipo de cambio (opcional)",
            supportingText = "Sirve para comprobar que el pago cuadra y para pasar a pesos los conceptos en dólares.",
            modifier = Modifier.fillMaxWidth()
        )

        // --- Renglones ---
        SectionTitle("Lo que compraste") {
            Pill("${state.lines.sumOf { it.quantity }} piezas", tone = Tone.Gray)
        }
        state.lines.forEachIndexed { index, line ->
            key(line.key) {
                LineCard(line, state.preview?.takeIf { it.lines.size == state.lines.size }?.lines?.getOrNull(index)?.unitCostMxn, actions)
            }
        }
        BigButton("Agregar foco", onPickProduct, icon = Icons.Outlined.Lightbulb, style = com.rodvarled.admin.ui.components.BigButtonStyle.White, height = 56.dp)

        // --- Conceptos que explican el pago ---
        SectionTitle("¿Qué incluye el pago?")
        Text(
            "Opcional. Envío, comisión de la plataforma, impuestos… Solo explican el total: ya van dentro de lo que pagaste, no se suman otra vez.",
            style = MaterialTheme.typography.bodyMedium,
            color = RodvarTextSecondary
        )
        state.components.forEach { component ->
            key(component.key) { ComponentCard(component, actions) }
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            COST_COMPONENT_KINDS.forEach { (kind, label) ->
                ChoicePill(false, label, { actions.onAddComponent(kind) }, icon = Icons.Filled.Add, minHeight = 44.dp)
            }
        }

        // --- Resumen que calcula el servidor ---
        SummaryCard(state)

        BigField(state.notes, actions.onNotes, "Notas (opcional)", singleLine = false, minLines = 2)
    }

    BottomDock {
        state.error?.let { NoticeCard(it, tone = Tone.Red) }
        val problem = state.problem
        BigButton(
            text = when {
                state.isSaving -> "Guardando…"
                problem != null -> problem
                state.isEditing -> "Guardar cambios"
                else -> "Guardar compra"
            },
            onClick = actions.onSave,
            icon = Icons.Filled.Check,
            enabled = problem == null,
            loading = state.isSaving
        )
    }

    if (showPurchaseDate) {
        RodvarDatePickerDialog(
            initialDate = state.purchaseDate,
            onDismiss = { showPurchaseDate = false },
            onConfirm = actions.onPurchaseDate
        )
    }
    if (showReceivedDate) {
        RodvarDatePickerDialog(
            initialDate = state.receivedDate,
            onDismiss = { showReceivedDate = false },
            onConfirm = actions.onReceivedDate
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LineCard(line: PurchaseLineDraft, computedCost: Double?, actions: PurchaseFormActions) {
    SoftCard(padding = 14.dp, radius = 24.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconTile(Icons.Outlined.Lightbulb, tone = Tone.Amber, size = 44.dp)
                Text(
                    line.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.weight(1f).padding(horizontal = 12.dp)
                )
                IconButton(onClick = { actions.onRemoveLine(line.key) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Quitar ${line.title}", tint = RodvarTextSecondary)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PURCHASE_UNITS.forEach { unit ->
                    ChoicePill(line.unit == unit, unit, { actions.onUnit(line.key, unit) }, minHeight = 40.dp)
                }
            }
            QuantityStepper(line.quantity) { actions.onQuantity(line.key, it) }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MoneyField(
                    value = line.priceUsd,
                    onValueChange = { actions.onPriceUsd(line.key, it) },
                    label = "Dólares cada uno",
                    modifier = Modifier.weight(1f)
                )
                BigField(
                    value = line.supplierModel,
                    onValueChange = { actions.onSupplierModel(line.key, it) },
                    label = "Modelo del proveedor",
                    placeholder = "X9S",
                    modifier = Modifier.weight(1f)
                )
            }
            MoneyField(
                value = line.manualCost,
                onValueChange = { actions.onManualCost(line.key, it) },
                label = "Costo a mano (opcional)",
                supportingText = "Déjalo en 0 para que se calcule solo con lo que pagaste.",
                modifier = Modifier.fillMaxWidth()
            )
            if (computedCost != null) {
                Text(
                    "Cada uno te cuesta ${formatCost(computedCost)}" + if (line.manualCost > 0.0) " (el que escribiste)" else "",
                    style = MaterialTheme.typography.titleSmall,
                    color = Tone.Green.content
                )
            }
        }
    }
}

@Composable
private fun QuantityStepper(quantity: Int, onQuantity: (Int) -> Unit) {
    // El texto va aparte para poder borrar y volver a escribir.
    var text by remember(quantity) { mutableStateOf(quantity.toString()) }
    NumberStepper(
        value = text,
        onValueChange = { typed ->
            text = typed
            typed.toIntOrNull()?.takeIf { it > 0 }?.let(onQuantity)
        },
        onMinus = { onQuantity(quantity - 1) },
        onPlus = { onQuantity(quantity + 1) },
        label = "Cantidad",
        canMinus = quantity > 1
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ComponentCard(component: CostComponentDraft, actions: PurchaseFormActions) {
    SoftCard(padding = 14.dp, radius = 24.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    costComponentLabel(component.kind),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { actions.onRemoveComponent(component.key) }) {
                    Icon(Icons.Filled.Delete, contentDescription = "Quitar ${costComponentLabel(component.kind)}", tint = RodvarTextSecondary)
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                COST_COMPONENT_KINDS.forEach { (kind, label) ->
                    ChoicePill(component.kind == kind, label, { actions.onComponentKind(component.key, kind) }, minHeight = 40.dp)
                }
            }
            BigField(
                value = component.description,
                onValueChange = { actions.onComponentDescription(component.key, it) },
                label = "Detalle (opcional)",
                placeholder = "Envío DDP aéreo, comisión de Alibaba…"
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                MoneyField(
                    value = component.amountUsd,
                    onValueChange = { actions.onComponentUsd(component.key, it) },
                    label = "Dólares",
                    modifier = Modifier.weight(1f)
                )
                MoneyField(
                    value = component.amountMxn,
                    onValueChange = { actions.onComponentMxn(component.key, it) },
                    label = "Pesos",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun SummaryCard(state: PurchaseFormUiState) {
    val preview: PurchaseDetail? = state.preview
    SoftCard(padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Cómo queda el reparto", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
            when {
                state.previewError != null -> NoticeCard(state.previewError, tone = Tone.Amber)
                preview == null -> Text(
                    if (state.previewBusy) "Calculando…" else "Elige proveedor, agrega lo que compraste y captura el total pagado para ver cuánto te cuesta cada foco.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
                else -> {
                    SummaryRow("Total que pagaste", formatCost(preview.totalPaidMxn))
                    SummaryRow("Repartido entre las piezas", formatCost(preview.totalAllocatedMxn))
                    SummaryRow("Mercancía de la factura", formatUsd(preview.merchandiseUsd))
                    preview.merchandiseMxn?.let { SummaryRow("Mercancía en pesos", formatCost(it)) }
                    if (preview.componentsMxn > 0.0) SummaryRow("Envío, comisión y demás", formatCost(preview.componentsMxn))
                    val unexplained = preview.unexplainedMxn
                    when {
                        unexplained == null -> Unit
                        abs(unexplained) < 1.0 -> NoticeCard("Todo lo que pagaste está explicado.", tone = Tone.Green, icon = Icons.Filled.Check)
                        else -> NoticeCard("Faltan ${formatCost(abs(unexplained))} por explicar.", tone = Tone.Amber)
                    }
                    if (state.previewBusy) Text("Actualizando…", style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary)
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = RodvarTextSecondary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
    }
}
