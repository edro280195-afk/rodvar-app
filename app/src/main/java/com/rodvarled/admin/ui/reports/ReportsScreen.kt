package com.rodvarled.admin.ui.reports

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.PricingReport
import com.rodvarled.admin.data.remote.dto.PricingReportLine
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarLed
import com.rodvarled.admin.ui.theme.RodvarNight
import com.rodvarled.admin.ui.theme.RodvarPrimary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

@Composable
fun ReportsScreen(
    navController: NavHostController,
    viewModel: ReportsViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    ReportsContent(
        state = state,
        onBack = { navController.popBackStack() },
        onRange = viewModel::selectRange,
        onRetry = viewModel::load,
        onWarranties = { navController.navigate(Screen.WarrantiesList.route) }
    )
}

@Composable
fun ReportsContent(
    state: ReportsUiState,
    onBack: () -> Unit,
    onRange: (Int) -> Unit,
    onRetry: () -> Unit,
    onWarranties: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Mis ganancias", onBack = onBack)
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 10.dp)
        ) {
            listOf(7, 30, 90).forEach { days ->
                ChoicePill(state.selectedDays == days, "$days días", { onRange(days) }, Modifier.weight(1f), minHeight = 44.dp)
            }
        }
        val report = state.report
        when {
            report != null -> ReportBody(report, state.selectedDays, onWarranties, Modifier.weight(1f))
            state.error != null -> ErrorState(state.error, onRetry = onRetry, modifier = Modifier.weight(1f).fillMaxWidth())
            else -> FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
        }
    }
}

/** Dinero que puede salir negativo: "-$50" en vez de "$-50". */
private fun signedMoney(value: Double): String = if (value < 0) "-${formatMoney(-value)}" else formatMoney(value)

@Composable
private fun ReportBody(report: PricingReport, days: Int, onWarranties: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
    ) {
        SoftCard(color = RodvarNight, contentColor = Color.White) {
            val lost = report.netProfitAmount < 0
            Text(
                if (lost) "Saliste perdiendo" else "Te quedó de ganancia",
                style = MaterialTheme.typography.titleSmall,
                color = if (lost) Tone.Red.container else RodvarLed
            )
            Text(signedMoney(report.netProfitAmount), style = MaterialTheme.typography.displayMedium.copy(fontSize = 52.sp, lineHeight = 56.sp))
            Text("En los últimos $days días", style = MaterialTheme.typography.bodyMedium, color = Color(0xFFB9C6EA))
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Figure("Entró", formatMoney(report.netAmount), Modifier.weight(1f))
            Figure("Trabajos", report.installationCount.toString(), Modifier.weight(1f))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Figure("Te costaron los focos", formatMoney(report.costAmount), Modifier.weight(1f))
            Figure("Descuentos", formatMoney(report.discountAmount), Modifier.weight(1f))
        }

        val missingCost = report.installationCount - report.installationsWithCost
        if (missingCost > 0) {
            NoticeCard(
                if (missingCost == 1) "1 trabajo no tiene anotado lo que costó el foco: la ganancia puede ser menor."
                else "$missingCost trabajos no tienen anotado lo que costó el foco: la ganancia puede ser menor.",
                tone = Tone.Amber
            )
        }

        ListCard(
            title = "Garantías usadas",
            subtitle = if (report.warrantyClaimCount == 0) null else "Te costaron ${formatMoney(report.warrantyClaimCostAmount)}",
            onClick = onWarranties,
            leading = { IconTile(Icons.Outlined.VerifiedUser, tone = Tone.Amber, size = 44.dp) },
            trailing = { Text(report.warrantyClaimCount.toString(), style = MaterialTheme.typography.headlineSmall) }
        )

        if (report.byProduct.isNotEmpty()) {
            SectionTitle("Lo que más vendes")
            val top = report.byProduct.sortedByDescending { it.quantity }.take(8)
            SoftCard(padding = 16.dp) {
                top.forEachIndexed { index, line -> SalesBar(line, top.first().quantity, Modifier.padding(top = if (index == 0) 0.dp else 14.dp)) }
            }
        }

        if (report.byRule.isNotEmpty()) {
            SectionTitle("Ofertas usadas")
            report.byRule.take(8).forEach { line ->
                ListCard(
                    title = line.name,
                    subtitle = pieces(line.quantity) + if (line.discountAmount > 0) " · descontaste ${formatMoney(line.discountAmount)}" else "",
                    trailing = { Text(formatMoney(line.netAmount), style = MaterialTheme.typography.titleMedium) }
                )
            }
        }
    }
}

private fun pieces(count: Int) = if (count == 1) "1 pieza" else "$count piezas"

@Composable
private fun Figure(label: String, value: String, modifier: Modifier = Modifier) {
    SoftCard(modifier = modifier, padding = 14.dp, radius = 22.dp) {
        Text(label, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold), color = RodvarTextSecondary, maxLines = 1)
        Text(value, style = MaterialTheme.typography.headlineSmall, maxLines = 1)
    }
}

/** Una barra por foco, proporcional a las piezas del que más se vendió. */
@Composable
private fun SalesBar(line: PricingReportLine, max: Int, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(line.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, modifier = Modifier.weight(1f))
            Text(pieces(line.quantity), style = MaterialTheme.typography.titleSmall, color = RodvarTextSecondary)
        }
        val fraction = if (max > 0) line.quantity.toFloat() / max else 0f
        Box(Modifier.padding(top = 5.dp).fillMaxWidth().height(10.dp)) {
            Box(
                Modifier
                    .fillMaxWidth(fraction.coerceIn(0.02f, 1f))
                    .height(10.dp)
                    .background(RodvarPrimary, RoundedCornerShape(topEnd = 4.dp, bottomEnd = 4.dp))
            )
        }
    }
}
