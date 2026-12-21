package com.rodvarled.admin.ui.indicators

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.IndicatorAlert
import com.rodvarled.admin.data.remote.dto.IndicatorProduct
import com.rodvarled.admin.data.remote.dto.Indicators
import com.rodvarled.admin.data.remote.dto.OutOfStockItem
import com.rodvarled.admin.data.remote.dto.StalledStock
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.costing.formatPercent
import com.rodvarled.admin.ui.financing.MoneyStat
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.strategy.severityRank
import com.rodvarled.admin.ui.strategy.severityTone
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/** Cómo va el negocio: ventas, ganancia, inventario, capital y qué reponer, contra los mismos días de antes. */
@Composable
fun IndicatorsScreen(navController: NavHostController, viewModel: IndicatorsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }
    IndicatorsContent(
        state = state,
        onBack = { navController.popBackStack() },
        onRefresh = viewModel::load,
        onWindow = viewModel::setWindow,
        onOpenReplenishment = { navController.navigate(Screen.Replenishment.route) },
        onOpenFinancing = { navController.navigate(Screen.Financing.route) },
        onOpenAging = { navController.navigate(Screen.InventoryAging.route) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IndicatorsContent(
    state: IndicatorsUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onWindow: (Int) -> Unit,
    onOpenReplenishment: () -> Unit,
    onOpenFinancing: () -> Unit,
    onOpenAging: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader("Indicadores", subtitle = "Cómo va el negocio", onBack = onBack)
        val data = state.indicators
        when {
            state.isLoading && data == null -> FullScreenLoading()
            data == null -> ErrorState(state.error ?: "No se pudo cargar.", onRetry = onRefresh)
            else -> PullToRefreshBox(isRefreshing = state.isLoading, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                IndicatorsList(state, data, onWindow, onOpenReplenishment, onOpenFinancing, onOpenAging)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun IndicatorsList(
    state: IndicatorsUiState,
    data: Indicators,
    onWindow: (Int) -> Unit,
    onOpenReplenishment: () -> Unit,
    onOpenFinancing: () -> Unit,
    onOpenAging: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        state.error?.let { error -> item { NoticeCard(error, tone = Tone.Red) } }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    IndicatorWindows.forEach { days ->
                        ChoicePill(state.windowDays == days, windowLabel(days), { onWindow(days) }, minHeight = 44.dp)
                    }
                }
                Text(comparisonText(state.windowDays), style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary)
            }
        }

        if (data.alerts.isNotEmpty()) {
            item { AlertsBlock(data.alerts) }
        }

        item { SalesCard(data) }
        item { InventoryCard(data, onOpenAging) }
        item { CapitalCard(data, onOpenFinancing) }
        item { ReplenishmentCard(data, onOpenReplenishment) }

        if (data.topProducts.isNotEmpty()) {
            item { SectionTitle("Lo que más te deja") }
            item { TopProductsBlock(data.topProducts) }
        }
        if (data.outOfStock.isNotEmpty()) {
            item { SectionTitle("Agotados que sí vendías") }
            item { OutOfStockBlock(data.outOfStock) }
        }
        if (data.stalled.isNotEmpty()) {
            item { SectionTitle("Parado en el estante") }
            item { StalledBlock(data.stalled) }
        }
    }
}

@Composable
private fun AlertsBlock(alerts: List<IndicatorAlert>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        alerts.sortedBy { severityRank(it.severity) }.take(5).forEach { alert ->
            NoticeCard(alert.message, tone = severityTone(alert.severity))
        }
    }
}

/** Una cifra del periodo, con cuánto cambió contra el periodo anterior. */
@Composable
private fun ChangeStat(label: String, value: String, change: Double?, emphasis: Boolean = false) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        MoneyStat(label, value, emphasis = emphasis)
        if (change != null) {
            Text(
                changeText(change),
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = changeTone(change).content
            )
        }
    }
}

@Composable
private fun SalesCard(data: Indicators) {
    val current = data.current
    SoftCard(padding = 18.dp, radius = 28.dp) {
        Text("Ventas y ganancia", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
        ChangeStat("Cobrado", formatMoney(current.revenueMxn), data.revenueChangePercent, emphasis = true)
        ChangeStat("Ganancia", formatMoney(current.profitMxn), data.profitChangePercent)
        MoneyStat("Margen", marginText(current.marginPercent))
        marginPointsChange(data)?.let { points ->
            if (kotlin.math.abs(points) >= 0.5) {
                Text(
                    (if (points > 0) "Subió " else "Bajó ") + String.format(java.util.Locale.US, "%.0f", kotlin.math.abs(points)) +
                        " puntos frente a ${marginText(data.previous.marginPercent)}",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = (if (points > 0) Tone.Green else Tone.Amber).content
                )
            }
        }
        MoneyStat("Trabajos", current.installations.toString())
        ChangeStat("Piezas vendidas", current.pieces.toString(), data.piecesChangePercent)
        current.averageTicketMxn?.let { MoneyStat("Ticket promedio", formatMoney(it)) }
        if (current.installationsWithoutCost > 0) {
            Text(
                "${current.installationsWithoutCost} trabajo${if (current.installationsWithoutCost == 1) "" else "s"} sin costo: la ganancia se ve mejor de lo que es hasta que lo corrijas.",
                style = MaterialTheme.typography.bodySmall,
                color = Tone.Amber.content,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun InventoryCard(data: Indicators, onOpen: () -> Unit) {
    SoftCard(onClick = onOpen, padding = 18.dp, radius = 28.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Inventario",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.weight(1f)
            )
            if (data.stalledPieces > 0) Pill("${data.stalledPieces} parada${if (data.stalledPieces == 1) "" else "s"}", tone = Tone.Blue)
        }
        MoneyStat("Piezas en existencia", data.inventoryPieces.toString())
        MoneyStat("Dinero en esas piezas", formatMoney(data.inventoryCapitalMxn), emphasis = true)
        if (data.stalledPieces > 0) {
            MoneyStat("Parado sin vender", formatMoney(data.stalledValueMxn))
        } else {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Icons.Outlined.CheckCircle.let { icon ->
                    androidx.compose.material3.Icon(icon, contentDescription = null, tint = Tone.Green.content)
                }
                Text("Nada parado: todo lo que tienes se ha movido.", style = MaterialTheme.typography.bodySmall, color = Tone.Green.content)
            }
        }
    }
}

@Composable
private fun CapitalCard(data: Indicators, onOpen: () -> Unit) {
    val progress = ((data.recoveredPercent ?: 0.0) / 100.0).coerceIn(0.0, 1.0).toFloat()
    SoftCard(onClick = onOpen, padding = 18.dp, radius = 28.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Capital de tus compras",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.weight(1f)
            )
            Pill(formatPercent(data.recoveredPercent), tone = if ((data.recoveredPercent ?: 0.0) >= 100.0) Tone.Green else Tone.Blue)
        }
        LinearProgressIndicator(
            progress = { progress },
            color = Tone.Green.content,
            trackColor = Tone.Green.container,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
        )
        MoneyStat("Invertido", formatMoney(data.investedMxn))
        MoneyStat("Recuperado", formatMoney(data.recoveredMxn))
        if (data.pendingToPayMxn > 0.0) MoneyStat("Por pagar", formatMoney(data.pendingToPayMxn), emphasis = true)
        if (data.overdueInstallments > 0) {
            Text(
                "Tienes ${data.overdueInstallments} mensualidad${if (data.overdueInstallments == 1) "" else "es"} vencida${if (data.overdueInstallments == 1) "" else "s"}.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = Tone.Red.content
            )
        }
        nextPaymentText(data, ::formatLongDate)?.let {
            Text(it, style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary)
        }
    }
}

@Composable
private fun ReplenishmentCard(data: Indicators, onOpen: () -> Unit) {
    SoftCard(onClick = onOpen, padding = 18.dp, radius = 28.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Qué reponer",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.weight(1f)
            )
            if (data.urgentCount > 0) Pill("${data.urgentCount} urgente${if (data.urgentCount == 1) "" else "s"}", tone = Tone.Red)
            if (data.soonCount > 0) Pill("${data.soonCount} pronto", tone = Tone.Amber)
        }
        if (data.suggestedPieces > 0) {
            MoneyStat("Piezas sugeridas", data.suggestedPieces.toString(), emphasis = true)
            MoneyStat("Costo estimado", formatMoney(data.estimatedOrderCostMxn))
        } else {
            Text("No hace falta pedir nada por ahora.", style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary)
        }
        if (data.outOfStockCount > 0) {
            Text(
                "${data.outOfStockCount} medida${if (data.outOfStockCount == 1) "" else "s"} agotada${if (data.outOfStockCount == 1) "" else "s"} que sí se vendía${if (data.outOfStockCount == 1) "" else "n"}.",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = Tone.Red.content,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

@Composable
private fun TopProductsBlock(products: List<IndicatorProduct>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        products.forEach { product ->
            ListCard(
                title = product.productName,
                subtitle = buildString {
                    append("${product.pieces} pieza${if (product.pieces == 1) "" else "s"} · cobrado ${formatMoney(product.revenueMxn)}")
                    product.marginPercent?.let { append(" · margen ${formatPercent(it)}") }
                    if (product.uncostedPieces > 0) append(" · ${product.uncostedPieces} sin costo")
                },
                trailing = { Pill(formatMoney(product.profitMxn), tone = Tone.Green) }
            )
        }
    }
}

@Composable
private fun OutOfStockBlock(items: List<OutOfStockItem>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            ListCard(
                title = listOfNotNull(item.productName, item.measureName).joinToString(" "),
                subtitle = "Vendiste ${item.sold30} en 30 días y ${item.sold90} en 90" +
                    if (item.incoming > 0) " · vienen ${item.incoming}" else " · no viene nada",
                trailing = { Pill(if (item.incoming > 0) "Viene" else "Sin pedido", tone = if (item.incoming > 0) Tone.Amber else Tone.Red) }
            )
        }
    }
}

@Composable
private fun StalledBlock(items: List<StalledStock>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            ListCard(
                title = listOfNotNull(item.productName, item.measureName).joinToString(" "),
                subtitle = buildString {
                    append("${item.stock} pieza${if (item.stock == 1) "" else "s"}")
                    item.daysSinceLastSale?.let { append(" · sin venderse hace $it días") } ?: append(" · nunca se ha vendido")
                },
                trailing = { item.valueMxn?.let { Pill(formatMoney(it), tone = Tone.Blue) } }
            )
        }
    }
}
