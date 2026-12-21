package com.rodvarled.admin.ui.financing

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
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
import com.rodvarled.admin.data.remote.dto.FinancingOverview
import com.rodvarled.admin.data.remote.dto.FinancingPurchaseSummary
import com.rodvarled.admin.data.remote.dto.RecoveryStatus
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.costing.formatPercent
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/** Lo que debes por tus compras a plazos y cuánto del dinero que invertiste ya recuperaste vendiendo. */
@Composable
fun FinancingScreen(navController: NavHostController, viewModel: FinancingViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    // Al regresar de una compra (donde pudiste pagar una mensualidad) la lista se pone al día.
    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }
    FinancingContent(
        state = state,
        onBack = { navController.popBackStack() },
        onRefresh = viewModel::load,
        onOpen = { navController.navigate(Screen.FinancingDetail.of(it)) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinancingContent(
    state: FinancingUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpen: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader("Financiamiento", subtitle = "Lo que debes y lo que ya recuperaste", onBack = onBack)
        val overview = state.overview
        when {
            state.isLoading && overview == null -> FullScreenLoading()
            overview == null -> ErrorState(state.error ?: "No se pudo cargar.", onRetry = onRefresh)
            else -> PullToRefreshBox(isRefreshing = state.isLoading, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                FinancingList(overview, onOpen)
            }
        }
    }
}

@Composable
private fun FinancingList(overview: FinancingOverview, onOpen: (Int) -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (overview.purchases.isEmpty()) {
            item {
                EmptyState(
                    title = "Todavía no hay compras",
                    subtitle = "Cuando registres una compra en Compras, aquí verás cuánto recuperas y, si la pagas a plazos, tus mensualidades.",
                    icon = Icons.Outlined.AccountBalanceWallet,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
            return@LazyColumn
        }

        item { SummaryCard(overview) }
        if (overview.alerts.isNotEmpty()) {
            item { AlertList(overview.alerts) }
        }
        item { SectionTitle("Mis compras") }
        items(overview.purchases, key = { it.purchaseId }) { purchase ->
            PurchaseCard(purchase, onClick = { onOpen(purchase.purchaseId) })
        }
    }
}

@Composable
private fun SummaryCard(overview: FinancingOverview) {
    val progress = ((overview.recoveredPercent ?: 0.0) / 100.0).coerceIn(0.0, 1.0).toFloat()
    SoftCard(padding = 18.dp, radius = 28.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Capital recuperado",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.weight(1f)
            )
            Pill(formatPercent(overview.recoveredPercent), tone = if ((overview.recoveredPercent ?: 0.0) >= 100.0) Tone.Green else Tone.Blue)
        }
        LinearProgressIndicator(
            progress = { progress },
            color = Tone.Green.content,
            trackColor = Tone.Green.container,
            modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp)
        )
        MoneyStat("Invertido en compras", formatMoney(overview.investedMxn))
        MoneyStat("Cobrado por esas piezas", formatMoney(overview.recoveredMxn))
        if (overview.planTotalMxn > 0.0) {
            MoneyStat("Por pagar de tus planes", formatMoney(overview.pendingMxn), emphasis = true)
            val next = overview.nextDueDate
            Text(
                when {
                    overview.overdueCount > 0 -> "Tienes ${overview.overdueCount} mensualidad${if (overview.overdueCount == 1) "" else "es"} vencida${if (overview.overdueCount == 1) "" else "s"}."
                    next != null -> "Próximo pago: ${overview.nextDueAmountMxn?.let { formatMoney(it) } ?: ""} el ${formatLongDate(next)}"
                    overview.pendingMxn > 0.0 -> "Captura las fechas de tus mensualidades para recibir avisos."
                    else -> "Todo pagado."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = if (overview.overdueCount > 0) Tone.Red.content else RodvarTextSecondary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

@Composable
private fun PurchaseCard(purchase: FinancingPurchaseSummary, onClick: () -> Unit) {
    SoftCard(onClick = onClick, padding = 14.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(purchase.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                Text(
                    listOf(purchase.supplierName, formatLongDate(purchase.purchaseDate)).filter { it.isNotBlank() }.joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
            }
            Text(formatMoney(purchase.investedMxn), style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
            Pill(purchaseStatusText(purchase.status), tone = if (purchase.status == "Recibida") Tone.Green else Tone.Gray)
            Pill(
                if (purchase.recoveryStatus == RecoveryStatus.NOT_RECEIVED) "Aún no llega"
                else "Recuperado ${formatPercent(purchase.recoveredPercent)}",
                tone = recoveryTone(purchase.recoveryStatus)
            )
        }
        if (purchase.hasPlan) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Pill(
                    "${purchase.installmentsPaid} de ${purchase.months} pagadas",
                    tone = if (purchase.overdueCount > 0) Tone.Red else Tone.Blue
                )
                Text(
                    "Por pagar ${formatMoney(purchase.pendingMxn)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
            purchase.nextDueDate?.let {
                Text(
                    "Próxima: ${purchase.nextDueAmountMxn?.let { amount -> formatMoney(amount) } ?: ""} el ${formatLongDate(it)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = RodvarTextSecondary,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        } else {
            Text(
                "Sin plan de pagos: toca para armarlo si la pagas a plazos.",
                style = MaterialTheme.typography.bodySmall,
                color = RodvarTextSecondary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}
