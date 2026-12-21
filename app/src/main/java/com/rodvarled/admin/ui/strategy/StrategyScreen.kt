package com.rodvarled.admin.ui.strategy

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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.StrategyOverview
import com.rodvarled.admin.data.remote.dto.StrategyProduct
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BigField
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
import com.rodvarled.admin.ui.costing.costSourceLabel
import com.rodvarled.admin.ui.costing.formatPercent
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarTextSecondary
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll

/** Margen de cada foco frente a su costo, con avisos de lo que conviene revisar. */
@Composable
fun StrategyScreen(navController: NavHostController, viewModel: StrategyViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    StrategyContent(
        state = state,
        onBack = { navController.popBackStack() },
        onRefresh = viewModel::load,
        onOpenProduct = { navController.navigate(Screen.StrategyProduct.of(it)) },
        onOnlyAlerts = viewModel::toggleOnlyAlerts,
        onOpenSettings = viewModel::openSettings,
        onCloseSettings = viewModel::closeSettings,
        onMinChange = viewModel::onMinChange,
        onTargetChange = viewModel::onTargetChange,
        onSaveSettings = viewModel::saveSettings,
        onDismissMessage = viewModel::dismissMessage
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StrategyContent(
    state: StrategyUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onOpenProduct: (Int) -> Unit,
    onOnlyAlerts: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onMinChange: (String) -> Unit,
    onTargetChange: (String) -> Unit,
    onSaveSettings: () -> Unit,
    onDismissMessage: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader("Estrategia de precios", subtitle = "Cuánto te deja cada foco", onBack = onBack)
        val overview = state.overview
        when {
            state.isLoading && overview == null -> FullScreenLoading()
            overview == null -> ErrorState(state.error ?: "No se pudo cargar", onRetry = onRefresh)
            else -> PullToRefreshBox(isRefreshing = state.isLoading, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                StrategyList(state, overview, onOpenProduct, onOnlyAlerts, onOpenSettings, onDismissMessage)
            }
        }
    }

    if (state.editingSettings) {
        SettingsDialog(state, onMinChange, onTargetChange, onSaveSettings, onCloseSettings)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StrategyList(
    state: StrategyUiState,
    overview: StrategyOverview,
    onOpenProduct: (Int) -> Unit,
    onOnlyAlerts: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onDismissMessage: () -> Unit
) {
    val products = state.products
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        state.message?.let { message -> item { NoticeCard(message, tone = Tone.Green, icon = Icons.Filled.Check, onClick = onDismissMessage) } }
        if (!state.editingSettings) {
            state.error?.let { error -> item { NoticeCard(error, tone = Tone.Red, onClick = onDismissMessage) } }
        }

        item {
            SoftCard(onClick = onOpenSettings) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Tus márgenes", style = MaterialTheme.typography.titleSmall, color = RodvarTextSecondary)
                        Text(
                            "Mínimo ${formatPercent(overview.settings.minMarginPercent)} · Objetivo ${formatPercent(overview.settings.targetMarginPercent)}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                        )
                        Text(
                            "Valen para todos los focos que no tengan los suyos. Toca para cambiarlos.",
                            style = MaterialTheme.typography.bodySmall,
                            color = RodvarTextSecondary
                        )
                    }
                    Pill("Cambiar", icon = Icons.Outlined.Tune)
                }
            }
        }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoicePill(!state.onlyAlerts, "Todos", { onOnlyAlerts(false) }, minHeight = 44.dp)
                val withAlerts = overview.products.count { it.alerts.isNotEmpty() }
                ChoicePill(state.onlyAlerts, "Con avisos ($withAlerts)", { onOnlyAlerts(true) }, minHeight = 44.dp)
            }
        }

        if (overview.highAlerts + overview.mediumAlerts > 0) {
            item {
                NoticeCard(
                    listOfNotNull(
                        overview.highAlerts.takeIf { it > 0 }?.let { "$it urgente${if (it == 1) "" else "s"}" },
                        overview.mediumAlerts.takeIf { it > 0 }?.let { "$it por revisar" }
                    ).joinToString(" · "),
                    tone = if (overview.highAlerts > 0) Tone.Red else Tone.Amber
                )
            }
        }

        if (products.isEmpty()) {
            item {
                EmptyState(
                    title = if (state.onlyAlerts) "Sin avisos" else "Sin productos",
                    subtitle = if (state.onlyAlerts) "Ningún foco necesita revisión." else "Todavía no hay productos.",
                    icon = Icons.Outlined.Inventory2,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            item { SectionTitle("Por foco") }
            items(products, key = { it.productId }) { product ->
                ProductCard(product, onClick = { onOpenProduct(product.productId) })
            }
        }
    }
}

@Composable
private fun ProductCard(product: StrategyProduct, onClick: () -> Unit) {
    SoftCard(onClick = onClick, padding = 14.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(product.productName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                Text(
                    buildString {
                        append("Precio ${formatMoney(product.listPrice)}")
                        product.referenceCostMxn?.let { append(" · costo ${formatMoney(it)}") }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
            }
            Pill(marginPillText(product.marginStatus, product.marginPercent), tone = marginTone(product.marginStatus))
        }
        if (!product.isActive) {
            Pill("Apagado en la tienda", tone = Tone.Gray, modifier = Modifier.padding(top = 6.dp))
        }
        product.role?.let { Pill(it, tone = Tone.Blue, modifier = Modifier.padding(top = 6.dp)) }
        product.alerts.sortedBy { severityRank(it.severity) }.take(2).forEach { alert ->
            Text(
                "${severityLabel(alert.severity)}: ${alert.message}",
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = severityTone(alert.severity).content,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        if (product.alerts.size > 2) {
            Text("y ${product.alerts.size - 2} más…", style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary, modifier = Modifier.padding(top = 2.dp))
        }
        product.costSource?.let {
            Text("Costo: ${it.lowercase().replaceFirstChar { c -> c.uppercase() }}", style = MaterialTheme.typography.labelSmall, color = RodvarTextSecondary, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

@Composable
private fun SettingsDialog(
    state: StrategyUiState,
    onMinChange: (String) -> Unit,
    onTargetChange: (String) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(32.dp), color = RodvarBackground) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp)
            ) {
                Text("Tus márgenes", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Margen = lo que te queda del precio después de pagar el foco. Si un precio queda debajo del mínimo, la app te avisa; no te lo prohíbe.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
                BigField(
                    value = state.minText,
                    onValueChange = onMinChange,
                    label = "Margen mínimo (%)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                BigField(
                    value = state.targetText,
                    onValueChange = onTargetChange,
                    label = "Margen objetivo (%)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                )
                state.error?.let { NoticeCard(it, tone = Tone.Red) }
                BigButton("Guardar márgenes", onSave, icon = Icons.Filled.Check, loading = state.isSaving)
                BigButton("Cancelar", onClose, style = BigButtonStyle.Ghost)
            }
        }
    }
}
