package com.rodvarled.admin.ui.purchases

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import com.rodvarled.admin.data.remote.dto.CostComponent
import com.rodvarled.admin.data.remote.dto.PurchaseDetail
import com.rodvarled.admin.data.remote.dto.PurchaseLine
import com.rodvarled.admin.data.remote.dto.PurchaseStatus
import com.rodvarled.admin.data.remote.dto.costComponentLabel
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.ExpandRow
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.HeaderAction
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.RodvarDatePickerDialog
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarTextSecondary
import kotlin.math.abs

@Composable
fun PurchaseDetailScreen(
    purchaseId: Int,
    navController: NavHostController,
    viewModel: PurchaseDetailViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()

    // Al regresar de editar, la compra se ve con los cambios.
    LifecycleResumeEffect(Unit) {
        viewModel.reload()
        onPauseOrDispose { }
    }

    PurchaseDetailContent(
        state = state,
        onBack = { navController.popBackStack() },
        onEdit = { navController.navigate(Screen.PurchaseForm.edit(purchaseId)) },
        onOpenFinancing = { navController.navigate(Screen.FinancingDetail.of(purchaseId)) },
        onRetry = viewModel::load,
        onReceive = viewModel::receive,
        onCancel = viewModel::cancel,
        onReopen = viewModel::reopen,
        onToggleHistory = { if (state.history == null) viewModel.loadHistory() else viewModel.hideHistory() },
        onDismissActionError = viewModel::dismissActionError
    )
}

@Composable
fun PurchaseDetailContent(
    state: PurchaseDetailUiState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onOpenFinancing: () -> Unit,
    onRetry: () -> Unit,
    onReceive: (String) -> Unit,
    onCancel: () -> Unit,
    onReopen: () -> Unit,
    onToggleHistory: () -> Unit,
    onDismissActionError: () -> Unit
) {
    val purchase = state.purchase
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = purchase?.supplierName?.ifBlank { null } ?: "Compra",
            subtitle = purchase?.reference?.takeIf { it.isNotBlank() },
            onBack = onBack,
            trailing = {
                if (purchase != null) HeaderAction(Icons.Outlined.Edit, "Editar", onEdit, tone = Tone.Blue)
            }
        )
        when {
            state.isLoading -> FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            purchase == null -> ErrorState(
                message = state.error ?: "No se pudo abrir la compra.",
                onRetry = onRetry,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            else -> PurchaseBody(purchase, state, onReceive, onCancel, onReopen, onToggleHistory, onDismissActionError, onOpenFinancing)
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.PurchaseBody(
    purchase: PurchaseDetail,
    state: PurchaseDetailUiState,
    onReceive: (String) -> Unit,
    onCancel: () -> Unit,
    onReopen: () -> Unit,
    onToggleHistory: () -> Unit,
    onDismissActionError: () -> Unit,
    onOpenFinancing: () -> Unit
) {
    // Fecha con la que se va a recibir; null = ninguna confirmación abierta.
    var pendingReceiveDate by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }
    var confirmCancel by remember { mutableStateOf(false) }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        StatusCard(purchase)
        MoneyCard(purchase)

        if (purchase.status != PurchaseStatus.CANCELLED) {
            ListCard(
                title = "Pagos y capital recuperado",
                subtitle = "Su plan de pagos y cuánto de lo que pagaste ya recuperaste vendiendo",
                onClick = onOpenFinancing,
                leading = { IconTile(Icons.Outlined.AccountBalanceWallet, tone = Tone.Amber, size = 44.dp) }
            )
        }

        SectionTitle("Lo que compraste") {
            Pill("${purchase.pieces} ${if (purchase.pieces == 1) "pieza" else "piezas"}", tone = Tone.Gray)
        }
        purchase.lines.forEach { PurchaseLineRow(it) }

        if (purchase.costComponents.isNotEmpty()) {
            SectionTitle("Qué incluye lo que pagaste")
            purchase.costComponents.forEach { ComponentRow(it) }
            NoticeCard(
                "Son informativos: ya van dentro del total pagado, no se suman otra vez al costo.",
                tone = Tone.Gray
            )
        }

        if (!purchase.notes.isNullOrBlank()) {
            SoftCard(padding = 16.dp) {
                Text("Notas", style = MaterialTheme.typography.titleSmall, color = RodvarTextSecondary)
                Text(purchase.notes, style = MaterialTheme.typography.bodyLarge)
            }
        }

        HistorySection(state, onToggleHistory)
    }

    BottomDock {
        state.actionError?.let { NoticeCard(it, tone = Tone.Red, onClick = onDismissActionError) }
        when (purchase.status) {
            PurchaseStatus.IN_TRANSIT -> {
                BigButton(
                    "Ya llegó hoy",
                    { pendingReceiveDate = todayIso() },
                    icon = Icons.Outlined.LocalShipping,
                    loading = state.isWorking
                )
                BigButton("Llegó otro día", { showDatePicker = true }, style = BigButtonStyle.White, height = 52.dp, enabled = !state.isWorking)
                BigButton("Cancelar compra", { confirmCancel = true }, style = BigButtonStyle.GhostDanger, height = 48.dp, enabled = !state.isWorking)
            }
            PurchaseStatus.CANCELLED -> BigButton("Reabrir compra", onReopen, icon = Icons.Filled.Check, loading = state.isWorking)
            else -> NoticeCard(
                "Ya está en tu inventario. Si algo salió distinto, toca Editar: las existencias y los costos se ajustan solos y el cambio queda en el historial.",
                tone = Tone.Green
            )
        }
    }

    if (showDatePicker) {
        RodvarDatePickerDialog(
            initialDate = todayIso(),
            onDismiss = { showDatePicker = false },
            onConfirm = { pendingReceiveDate = it }
        )
    }
    pendingReceiveDate?.let { date ->
        ConfirmDialog(
            title = "¿Recibir la compra?",
            message = "Entran ${purchase.pieces} piezas al inventario con fecha ${formatLongDate(date)}, " +
                "cada una con su costo. Después puedes corregir lo que haga falta.",
            confirmLabel = "Sí, ya llegó",
            onConfirm = {
                pendingReceiveDate = null
                onReceive(date)
            },
            onDismiss = { pendingReceiveDate = null }
        )
    }
    if (confirmCancel) {
        ConfirmDialog(
            title = "¿Cancelar la compra?",
            message = "No mueve el inventario. Si te arrepientes la puedes reabrir.",
            confirmLabel = "Sí, cancelar",
            isDanger = true,
            onConfirm = {
                confirmCancel = false
                onCancel()
            },
            onDismiss = { confirmCancel = false }
        )
    }
}

@Composable
private fun StatusCard(purchase: PurchaseDetail) {
    ListCard(
        title = purchaseStatusLabel(purchase.status),
        subtitle = buildString {
            append("Compra del ${formatLongDate(purchase.purchaseDate)}")
            if (purchase.status == PurchaseStatus.RECEIVED && purchase.receivedDate != null) {
                append("\nLlegó el ${formatLongDate(purchase.receivedDate)}")
            }
            purchase.paymentMethod?.takeIf { it.isNotBlank() }?.let { append("\nPagada con $it") }
            purchase.paymentReference?.takeIf { it.isNotBlank() }?.let { append("\nOrden $it") }
        },
        leading = { IconTile(Icons.Outlined.LocalShipping, tone = purchaseStatusTone(purchase.status), size = 48.dp) },
        trailing = { Pill(purchaseStatusLabel(purchase.status), tone = purchaseStatusTone(purchase.status)) }
    )
}

@Composable
private fun MoneyCard(purchase: PurchaseDetail) {
    SoftCard(padding = 16.dp) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AmountRow("Total que pagaste", formatCost(purchase.totalPaidMxn), strong = true)
            AmountRow("Mercancía de la factura", formatUsd(purchase.merchandiseUsd))
            purchase.exchangeRate?.let { AmountRow("Tipo de cambio", "%.2f".format(java.util.Locale.US, it)) }
            purchase.merchandiseMxn?.let { AmountRow("Mercancía en pesos", formatCost(it)) }
            if (purchase.componentsMxn > 0.0) AmountRow("Envío, comisión y demás", formatCost(purchase.componentsMxn))
            AmountRow("Repartido entre las piezas", formatCost(purchase.totalAllocatedMxn))

            val unexplained = purchase.unexplainedMxn
            when {
                unexplained == null -> NoticeCard(
                    "Captura el tipo de cambio para comprobar que cuadra lo que pagaste.",
                    tone = Tone.Gray
                )
                abs(unexplained) < 1.0 -> NoticeCard("Todo lo que pagaste está explicado.", tone = Tone.Green, icon = Icons.Filled.Check)
                else -> NoticeCard(
                    "Faltan ${formatCost(abs(unexplained))} por explicar " +
                        (if (unexplained > 0) "(envío, comisión, impuestos…)." else "(pagaste menos de lo que suman mercancía y conceptos)."),
                    tone = Tone.Amber
                )
            }
        }
    }
}

@Composable
private fun AmountRow(label: String, value: String, strong: Boolean = false) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Text(
            label,
            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = if (strong) FontWeight.ExtraBold else FontWeight.SemiBold),
            color = if (strong) MaterialTheme.colorScheme.onSurface else RodvarTextSecondary,
            modifier = Modifier.weight(1f)
        )
        Text(
            value,
            style = if (strong) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun PurchaseLineRow(line: PurchaseLine) {
    ListCard(
        title = listOfNotNull(line.productName, line.variantName?.takeIf { it.isNotBlank() }).joinToString(" · "),
        subtitle = buildString {
            append("${quantityWithUnit(line.quantity, line.unitOfMeasure)} a ${formatUsd(line.unitPriceUsd)} cada uno")
            line.supplierModel?.takeIf { it.isNotBlank() }?.let { append(" · modelo $it") }
            append("\nCada uno te cuesta ${formatCost(line.unitCostMxn)}")
            if (line.manualUnitCostMxn != null) append(" (lo escribiste tú)")
        },
        leading = { IconTile(Icons.Outlined.Lightbulb, tone = Tone.Amber, size = 48.dp) },
        trailing = {
            Text(
                formatCost(line.lineTotalMxn),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
        }
    )
}

@Composable
private fun ComponentRow(component: CostComponent) {
    ListCard(
        title = costComponentLabel(component.kind),
        subtitle = listOfNotNull(
            component.description?.takeIf { it.isNotBlank() },
            component.amountUsd?.takeIf { it > 0.0 }?.let { formatUsd(it) }
        ).joinToString(" · ").ifBlank { null },
        trailing = {
            Text(
                formatCost(component.amountMxn),
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
            )
        }
    )
}

@Composable
private fun HistorySection(state: PurchaseDetailUiState, onToggle: () -> Unit) {
    val open = state.history != null
    ExpandRow(
        text = "Historial de cambios",
        expanded = open,
        onClick = onToggle,
        icon = if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore
    )
    if (state.historyLoading) {
        Row(horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth().padding(8.dp)) {
            CircularProgressIndicator()
        }
    }
    state.historyError?.let { NoticeCard(it, tone = Tone.Red) }
    state.history?.let { entries ->
        if (entries.isEmpty()) {
            NoticeCard("Todavía no hay cambios registrados.", tone = Tone.Gray)
        }
        entries.forEach { entry ->
            ListCard(
                title = entry.summary,
                subtitle = formatLongDate(entry.createdAt),
                leading = { IconTile(Icons.Outlined.History, tone = Tone.Gray, size = 40.dp) }
            )
        }
    }
}
