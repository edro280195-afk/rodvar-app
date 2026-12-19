package com.rodvarled.admin.ui.costing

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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.ProfitabilityLine
import com.rodvarled.admin.data.remote.dto.ProfitabilityReport
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarRed
import com.rodvarled.admin.ui.theme.RodvarSecondary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

@Composable
fun ProfitabilityScreen(navController: NavHostController, viewModel: ProfitabilityViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    ProfitabilityContent(
        state = state,
        onBack = { navController.popBackStack() },
        onPeriod = viewModel::selectPeriod,
        onToggle = viewModel::toggle,
        onRetry = viewModel::load,
        onFixCosts = { navController.navigate(Screen.PendingCosts.route) }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfitabilityContent(
    state: ProfitabilityUiState,
    onBack: () -> Unit,
    onPeriod: (ProfitPeriod) -> Unit,
    onToggle: (Int) -> Unit,
    onRetry: () -> Unit,
    onFixCosts: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader("Ganancia por foco", subtitle = "Lo que de verdad te deja cada uno", onBack = onBack)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        ) {
            ProfitPeriod.values().forEach { period ->
                ChoicePill(selected = state.period == period, label = period.label, onClick = { onPeriod(period) }, minHeight = 44.dp)
            }
        }

        val report = state.report
        when {
            state.isLoading && report == null -> FullScreenLoading()
            report == null -> ErrorState(state.error ?: "No se pudo cargar", onRetry = onRetry)
            else -> ProfitabilityList(report, state, onToggle, onFixCosts)
        }
    }
}

@Composable
private fun ProfitabilityList(report: ProfitabilityReport, state: ProfitabilityUiState, onToggle: (Int) -> Unit, onFixCosts: () -> Unit) {
    val totals = report.totals
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        state.error?.let { error -> item { NoticeCard(error, tone = Tone.Red) } }

        item {
            SoftCard(color = Tone.Green.container, contentColor = Tone.Green.content) {
                Text("Ganancia conocida", style = MaterialTheme.typography.titleSmall)
                Text(formatMoney(totals.knownProfitAmount), style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold))
                Text(
                    "Cobraste ${formatMoney(totals.collectedAmount)} en ${totals.installationCount} ${if (totals.installationCount == 1) "trabajo" else "trabajos"}",
                    style = MaterialTheme.typography.bodyMedium
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 10.dp)) {
                    SummaryLine("Focos vendidos", formatMoney(totals.productSalesAmount))
                    SummaryLine("Su costo (confirmado + aproximado)", "−" + formatMoney(totals.confirmedCostAmount + totals.estimatedCostAmount))
                    SummaryLine("Mano de obra y otros cobros", formatMoney(totals.serviceAndOtherAmount))
                    if (totals.warrantyClaimCount > 0) {
                        SummaryLine("Garantías (${totals.warrantyClaimCount})", "−" + formatMoney(totals.warrantyCostAmount))
                    }
                }
            }
        }

        if (!totals.isComplete) {
            item {
                NoticeCard(
                    "Faltan costos en ${piecesText(totals.missingCostQuantity)} (${formatMoney(totals.missingCostSalesAmount)} vendidos). " +
                        "Tu ganancia real es distinta a la de arriba. Toca para corregirlos.",
                    tone = Tone.Amber,
                    icon = Icons.Outlined.Warning,
                    onClick = onFixCosts
                )
            }
        }
        if (totals.estimatedCostAmount > 0.0) {
            item {
                NoticeCard(
                    "Hay ${formatMoney(totals.estimatedCostAmount)} de costo aproximado (del catálogo o estimado). Confírmalo cuando tengas el dato.",
                    tone = Tone.Blue,
                    onClick = onFixCosts
                )
            }
        }

        if (report.products.isEmpty()) {
            item {
                EmptyState(
                    title = "Sin ventas de focos",
                    subtitle = "En este periodo no hay focos vendidos. Prueba con otro.",
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            item { SectionTitle("Por foco") }
            items(report.products, key = { it.productId }) { product ->
                ProductProfitCard(product, expanded = product.productId in state.expanded, onToggle = { onToggle(product.productId) })
            }
        }

        if (report.months.size > 1) {
            item { SectionTitle("Por mes") }
            items(report.months, key = { it.month }) { month ->
                SoftCard(padding = 14.dp, radius = 22.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(month.month, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                            Text(
                                "Cobrado ${formatMoney(month.collectedAmount)} · ${month.installationCount} trabajos",
                                style = MaterialTheme.typography.bodyMedium,
                                color = RodvarTextSecondary
                            )
                            if (month.missingCostSalesAmount > 0.0) {
                                Text("Sin costo: ${formatMoney(month.missingCostSalesAmount)}", style = MaterialTheme.typography.bodySmall, color = RodvarRed)
                            }
                        }
                        Text(
                            formatMoney(month.knownProfitAmount),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (month.knownProfitAmount < 0) RodvarRed else RodvarSecondary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun ProductProfitCard(line: ProfitabilityLine, expanded: Boolean, onToggle: () -> Unit) {
    SoftCard(onClick = onToggle, padding = 14.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(line.productName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                Text(
                    "${piecesText(line.quantity)} · vendiste ${formatMoney(line.salesAmount)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
            }
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    formatMoney(line.netProfitAmount),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = if (line.netProfitAmount < 0) RodvarRed else RodvarSecondary
                )
                Pill(formatPercent(line.marginPercent), tone = if ((line.marginPercent ?: 0.0) < 0) Tone.Red else Tone.Green)
            }
        }
        if (line.costCoveragePercent < 100.0) {
            Pill(
                "Sin costo en ${formatPercent(100.0 - line.costCoveragePercent)} de lo vendido",
                tone = Tone.Amber,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        if (expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 12.dp)) {
                line.profitPerPiece?.let { DetailLine("Ganancia por pieza", formatMoney(it)) }
                DetailLine("Costo confirmado", formatMoney(line.confirmedCostAmount))
                if (line.estimatedCostAmount > 0.0) DetailLine("Costo aproximado", formatMoney(line.estimatedCostAmount))
                if (line.missingCostSalesAmount > 0.0) DetailLine("Vendido sin costo (${piecesText(line.missingCostQuantity)})", formatMoney(line.missingCostSalesAmount))
                if (line.discountAmount > 0.0) DetailLine("Descuentos dados", formatMoney(line.discountAmount))
                if (line.warrantyProductCostAmount > 0.0) DetailLine("Focos repuestos por garantía", "−" + formatMoney(line.warrantyProductCostAmount))
                val variants = line.variants.orEmpty()
                if (variants.size > 1 || variants.any { it.bulbTypeName != null }) {
                    Text("Por medida", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 6.dp))
                    variants.forEach { variant ->
                        DetailLine(
                            "${variant.bulbTypeName ?: "Sin medida"} · ${piecesText(variant.quantity)}",
                            formatMoney(variant.profitAmount) + " (" + formatPercent(variant.marginPercent) + ")"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
    }
}
