package com.rodvarled.admin.ui.costing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.core.pricing.ChargeMath
import com.rodvarled.admin.data.remote.dto.InventoryAgingReport
import com.rodvarled.admin.data.remote.dto.InventoryAgingRow
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.MoneyField
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.RodvarDatePickerDialog
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.SwitchRow
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.purchases.todayIso
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarTextPrimary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary
import androidx.compose.foundation.shape.RoundedCornerShape

@Composable
fun InventoryAgingScreen(navController: NavHostController, viewModel: InventoryAgingViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    InventoryAgingContent(
        state = state,
        onBack = { navController.popBackStack() },
        onRefresh = viewModel::load,
        onToggle = viewModel::toggle,
        onAskTrim = viewModel::askTrim,
        onAskOpening = viewModel::askOpening,
        onConfirmTrim = viewModel::confirmTrim,
        onCreateOpening = viewModel::createOpeningLot,
        onDismissMessage = viewModel::dismissMessage
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryAgingContent(
    state: InventoryAgingUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onToggle: (String) -> Unit,
    onAskTrim: (InventoryAgingRow?) -> Unit,
    onAskOpening: (InventoryAgingRow?) -> Unit,
    onConfirmTrim: () -> Unit,
    onCreateOpening: (Int, Double, String?, Boolean) -> Unit,
    onDismissMessage: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader("Valor y antigüedad", subtitle = "Cuánto tienes parado y desde cuándo", onBack = onBack)
        val report = state.report
        when {
            state.isLoading && report == null -> FullScreenLoading()
            report == null -> ErrorState(state.error ?: "No se pudo cargar", onRetry = onRefresh)
            else -> PullToRefreshBox(isRefreshing = state.isLoading, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                AgingList(report, state, onToggle, onAskTrim, onAskOpening, onDismissMessage)
            }
        }
    }

    state.trimTarget?.let { row ->
        ConfirmDialog(
            title = "¿Cuadrar los lotes?",
            message = "A ${row.title} le sobran ${piecesText(row.phantomPieces)} en los lotes: ya se vendieron pero nunca se descontaron. " +
                "Se bajan del lote más viejo. No cambia tu existencia ni tu dinero.",
            confirmLabel = if (state.isWorking) "Cuadrando…" else "Sí, cuadrar",
            dismissLabel = "Mejor no",
            onConfirm = onConfirmTrim,
            onDismiss = { onAskTrim(null) }
        )
    }
    state.openingTarget?.let { row ->
        OpeningLotDialog(
            row = row,
            isWorking = state.isWorking,
            error = state.error,
            onConfirm = onCreateOpening,
            onDismiss = { onAskOpening(null) }
        )
    }
}

@Composable
private fun AgingList(
    report: InventoryAgingReport,
    state: InventoryAgingUiState,
    onToggle: (String) -> Unit,
    onAskTrim: (InventoryAgingRow?) -> Unit,
    onAskOpening: (InventoryAgingRow?) -> Unit,
    onDismissMessage: () -> Unit
) {
    val totals = report.totals
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        state.message?.let { message -> item { NoticeCard(message, tone = Tone.Green, onClick = onDismissMessage) } }
        if (state.openingTarget == null) {
            state.error?.let { error -> item { NoticeCard(error, tone = Tone.Red, onClick = onDismissMessage) } }
        }

        item {
            SoftCard(color = Tone.Blue.container, contentColor = Tone.Blue.content) {
                Text("Dinero en focos", style = MaterialTheme.typography.titleSmall)
                Text(formatMoney(totals.totalCapitalMxn), style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold))
                Text("${piecesText(totals.stock)} en existencia", style = MaterialTheme.typography.bodyMedium)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 10.dp)) {
                    LineValue("Con costo de compra (${piecesText(totals.knownPieces)})", formatMoney(totals.knownValueMxn))
                    if (totals.unknownPieces > 0) {
                        LineValue("Sin lote, a costo de catálogo (${piecesText(totals.unknownPieces)})", formatMoney(totals.unknownValueEstimatedMxn))
                    }
                    if (totals.piecesWithoutSales90 > 0) {
                        LineValue("Sin ventas en ${report.slowDays} días (${piecesText(totals.piecesWithoutSales90)})", formatMoney(totals.valueWithoutSales90Mxn))
                    }
                }
            }
        }
        if (totals.phantomPieces > 0) {
            item {
                NoticeCard(
                    "Los lotes tienen ${piecesText(totals.phantomPieces)} de más: ya se vendieron pero nunca se descontaron. " +
                        "Abre cada foco marcado y toca «Cuadrar lotes».",
                    tone = Tone.Amber,
                    icon = Icons.Outlined.Warning
                )
            }
        }
        if (totals.unknownPieces > 0) {
            item {
                NoticeCard(
                    "${piecesText(totals.unknownPieces)} en existencia no tienen compra registrada. Si sabes cuánto te costaron, " +
                        "dales un «Lote inicial» para que su valor y su ganancia sean reales.",
                    tone = Tone.Blue
                )
            }
        }

        if (report.rows.isEmpty()) {
            item {
                EmptyState(
                    title = "Sin existencias",
                    subtitle = "No hay focos en inventario.",
                    icon = Icons.Outlined.Inventory2,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            item { SectionTitle("Por foco y medida") }
            items(report.rows, key = { it.key }) { row ->
                AgingRowCard(
                    row = row,
                    slowDays = report.slowDays,
                    expanded = row.key in state.expanded,
                    onToggle = { onToggle(row.key) },
                    onAskTrim = { onAskTrim(row) },
                    onAskOpening = { onAskOpening(row) }
                )
            }
        }
    }
}

@Composable
private fun LineValue(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun AgingRowCard(
    row: InventoryAgingRow,
    slowDays: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onAskTrim: () -> Unit,
    onAskOpening: () -> Unit
) {
    SoftCard(onClick = onToggle, padding = 14.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(row.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                Text(
                    listOfNotNull(
                        piecesText(row.stock),
                        row.oldestAgeDays?.let { "la más vieja tiene ${ageText(it)}" }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
            }
            Text(formatMoney(row.capitalMxn), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 8.dp)) {
            if (row.phantomPieces > 0) Pill("Lotes de más", tone = Tone.Amber)
            if (row.unknownPieces > 0) Pill("${row.unknownPieces} sin compra", tone = Tone.Blue)
            if (row.olderThanSlowDays) Pill("Más de $slowDays días", tone = Tone.Red)
            else if (row.noSalesIn90Days) Pill("Sin ventas", tone = Tone.Gray)
        }
        if (expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 12.dp)) {
                row.averageCostMxn?.let { DetailRow("Costo promedio", formatMoney(it)) }
                DetailRow("Con compra registrada", piecesText(row.knownPieces))
                if (row.unknownPieces > 0) DetailRow("Sin compra registrada", piecesText(row.unknownPieces))
                if (row.qrAvailable > 0) DetailRow("Etiquetas QR disponibles", row.qrAvailable.toString())
                Text("Cuánto lleva guardado", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                DetailRow("0 a 30 días", piecesText(row.age0To30))
                DetailRow("31 a 60 días", piecesText(row.age31To60))
                DetailRow("61 a 90 días", piecesText(row.age61To90))
                DetailRow("Más de 90 días", piecesText(row.ageOver90))
                Text("Cómo se mueve", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                DetailRow("Vendidas en 30 días", piecesText(row.sold30))
                DetailRow("Vendidas en 90 días", piecesText(row.sold90))
                row.lastSaleDate?.let { DetailRow("Última venta", formatLongDate(it)) }
                row.daysOfCover?.let { DetailRow("Te alcanzan para", "$it días") }

                if (row.phantomPieces > 0) {
                    BigButton(
                        "Cuadrar lotes (${piecesText(row.phantomPieces)} de más)",
                        onAskTrim,
                        style = BigButtonStyle.Soft,
                        height = 52.dp,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                if (row.unknownPieces > 0) {
                    BigButton(
                        "Lote inicial (${piecesText(row.unknownPieces)} sin compra)",
                        onAskOpening,
                        style = BigButtonStyle.Soft,
                        height = 52.dp
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
    }
}

private fun ageText(days: Int): String = when {
    days < 1 -> "menos de un día"
    days == 1 -> "1 día"
    days < 60 -> "$days días"
    else -> "${days / 30} meses"
}

/** Da de alta las piezas que ya están en existencia pero no tienen compra: con su costo y fecha. */
@Composable
private fun OpeningLotDialog(
    row: InventoryAgingRow,
    isWorking: Boolean,
    error: String?,
    onConfirm: (Int, Double, String?, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var quantityText by remember(row.key) { mutableStateOf(row.unknownPieces.toString()) }
    var unitCost by remember(row.key) { mutableStateOf(0.0) }
    var date by remember(row.key) { mutableStateOf(todayIso()) }
    var isEstimate by remember(row.key) { mutableStateOf(false) }
    var pickingDate by remember { mutableStateOf(false) }

    val quantity = quantityText.toIntOrNull() ?: 0
    val valid = quantity in 1..row.unknownPieces && unitCost > 0.0

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(32.dp), color = RodvarBackground, contentColor = RodvarTextPrimary) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp)
            ) {
                Text("Lote inicial", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${row.title}: ${piecesText(row.unknownPieces)} en existencia sin compra registrada. " +
                        "No cambia tu existencia: solo les pone costo y fecha.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
                BigField(
                    value = quantityText,
                    onValueChange = { quantityText = it.filter(Char::isDigit).take(5) },
                    label = "¿Cuántas piezas?",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                MoneyField(
                    value = unitCost,
                    onValueChange = { unitCost = it },
                    label = "Costo por pieza (MXN)",
                    supportingText = "Lo que te costó cada una, ya con envío e impuestos"
                )
                BigField(
                    value = formatLongDate(date),
                    onValueChange = {},
                    label = "Fecha de llegada",
                    enabled = false,
                    modifier = Modifier.padding(top = 2.dp)
                )
                BigButton("Cambiar fecha", { pickingDate = true }, style = BigButtonStyle.Soft, height = 48.dp)
                SwitchRow(
                    title = "Es un costo aproximado",
                    checked = isEstimate,
                    onCheckedChange = { isEstimate = it },
                    subtitle = "Márcalo si no estás seguro del dato"
                )
                error?.let { NoticeCard(it, tone = Tone.Red) }
                BigButton(
                    if (isWorking) "Guardando…" else "Crear lote inicial",
                    { onConfirm(quantity, unitCost, date, isEstimate) },
                    enabled = valid && !isWorking,
                    loading = isWorking,
                    height = 60.dp,
                    modifier = Modifier.padding(top = 6.dp)
                )
                BigButton("Cancelar", onDismiss, style = BigButtonStyle.White, height = 56.dp)
            }
        }
    }

    if (pickingDate) {
        RodvarDatePickerDialog(
            initialDate = date,
            onDismiss = { pickingDate = false },
            onConfirm = { picked -> date = picked; pickingDate = false }
        )
    }
}
