package com.rodvarled.admin.ui.strategy

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.CommercialRole
import com.rodvarled.admin.data.remote.dto.StrategyProduct
import com.rodvarled.admin.data.remote.dto.StrategyPromo
import com.rodvarled.admin.data.remote.dto.StrategyVariant
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.costing.formatPercent
import com.rodvarled.admin.ui.costing.piecesText
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/** Un foco: su margen de hoy, por medida, sus ofertas, lo que se ha cobrado de verdad y lo que tú decides de él. */
@Composable
fun StrategyDetailScreen(navController: NavHostController, viewModel: StrategyDetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    StrategyDetailContent(
        state = state,
        onBack = { navController.popBackStack() },
        onRetry = viewModel::load,
        onRole = viewModel::onRoleChange,
        onMin = viewModel::onMinChange,
        onTarget = viewModel::onTargetChange,
        onNotes = viewModel::onNotesChange,
        onSave = viewModel::save
    )
}

@Composable
fun StrategyDetailContent(
    state: StrategyDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onRole: (String) -> Unit,
    onMin: (String) -> Unit,
    onTarget: (String) -> Unit,
    onNotes: (String) -> Unit,
    onSave: () -> Unit
) {
    val product = state.product
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(product?.productName ?: "Estrategia", subtitle = product?.let { "Precio ${formatMoney(it.listPrice)}" }, onBack = onBack)
        when {
            state.isLoading && product == null -> FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            product == null -> ErrorState(state.error ?: "No se pudo cargar", onRetry = onRetry, modifier = Modifier.weight(1f))
            else -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    MarginCard(product)
                    product.alerts.sortedBy { severityRank(it.severity) }.forEach { alert ->
                        NoticeCard("${severityLabel(alert.severity)}: ${alert.message}", tone = severityTone(alert.severity))
                    }
                    SalesCard(product)
                    product.variants?.takeIf { it.isNotEmpty() }?.let { variants ->
                        SectionTitle("Por medida")
                        variants.forEach { VariantCard(it) }
                    }
                    product.promos?.takeIf { it.isNotEmpty() }?.let { promos ->
                        SectionTitle("Ofertas vigentes")
                        promos.forEach { PromoCard(it) }
                    }
                    DecisionSection(state, onRole, onMin, onTarget, onNotes)
                }
                BottomDock {
                    state.error?.let { NoticeCard(it, tone = Tone.Red) }
                    state.message?.let { NoticeCard(it, tone = Tone.Green, icon = Icons.Filled.Check) }
                    BigButton(
                        if (state.isDirty) "Guardar cambios" else "Sin cambios",
                        onSave,
                        icon = Icons.Filled.Check,
                        enabled = state.isDirty,
                        loading = state.isSaving
                    )
                }
            }
        }
    }
}

@Composable
private fun MarginCard(product: StrategyProduct) {
    val tone = marginTone(product.marginStatus)
    SoftCard(color = tone.container, contentColor = tone.content) {
        Text(marginStatusText(product.marginStatus), style = MaterialTheme.typography.titleSmall)
        Text(
            marginPillText(product.marginStatus, product.marginPercent),
            style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold)
        )
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 10.dp)) {
            FactLine("Precio de lista", formatMoney(product.listPrice))
            FactLine("Costo", product.referenceCostMxn?.let { formatMoney(it) } ?: "Sin costo")
            product.costSource?.let { Text("De dónde sale: $it", style = MaterialTheme.typography.bodySmall) }
            FactLine("Tu mínimo / objetivo", "${formatPercent(product.minMarginPercent)} / ${formatPercent(product.targetMarginPercent)}")
            product.floorPrice?.let { FactLine("Precio mínimo para tu piso", formatMoney(it)) }
            product.suggestedPrice?.let { FactLine("Precio para tu objetivo", formatMoney(it)) }
        }
    }
}

@Composable
private fun SalesCard(product: StrategyProduct) {
    SoftCard {
        Text("Lo que ha pasado", style = MaterialTheme.typography.titleSmall, color = RodvarTextSecondary)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.padding(top = 6.dp)) {
            FactLine("En existencia", piecesText(product.stock))
            product.oldestAgeDays?.let { FactLine("La pieza más vieja", "$it días") }
            FactLine("Vendidos (últimos 90 días)", piecesText(product.piecesSold))
            if (product.piecesSold > 0) {
                product.realizedAvgPrice?.let { FactLine("Cobrado en promedio", formatMoney(it)) }
                product.realizedMarginPercent?.let { FactLine("Margen real", formatPercent(it)) }
                if (product.agreedPieces > 0) FactLine("Con precio acordado", piecesText(product.agreedPieces))
            }
        }
    }
}

@Composable
private fun FactLine(label: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold))
    }
}

@Composable
private fun VariantCard(variant: StrategyVariant) {
    SoftCard(padding = 14.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(variant.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                Text(
                    buildString {
                        append("Precio ${formatMoney(variant.listPrice)}")
                        variant.referenceCostMxn?.let { append(" · costo ${formatMoney(it)}") }
                        append(" · ${piecesText(variant.stock)}")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
                variant.floorPrice?.let {
                    Text("Para tu piso: ${formatMoney(it)}", style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary)
                }
            }
            Pill(marginPillText(variant.marginStatus, variant.marginPercent), tone = marginTone(variant.marginStatus))
        }
    }
}

@Composable
private fun PromoCard(promo: StrategyPromo) {
    SoftCard(padding = 14.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(promo.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                Text(
                    listOfNotNull(
                        "Queda en ${formatMoney(promo.promoPrice)}",
                        promo.variantName,
                        promo.minimumQuantity.takeIf { it > 1 }?.let { "desde $it" }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
            }
            Pill(marginPillText(promo.marginStatus, promo.marginPercent), tone = marginTone(promo.marginStatus))
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DecisionSection(
    state: StrategyDetailUiState,
    onRole: (String) -> Unit,
    onMin: (String) -> Unit,
    onTarget: (String) -> Unit,
    onNotes: (String) -> Unit
) {
    val product = state.product ?: return
    SectionTitle("Lo que tú decides")
    Text("Papel del foco", style = MaterialTheme.typography.titleSmall, color = RodvarTextSecondary)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        CommercialRole.all.forEach { role ->
            ChoicePill(state.role == role, role, { onRole(role) }, minHeight = 44.dp)
        }
    }
    state.role?.let { Text(roleHint(it), style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary) }

    BigField(
        value = state.minText,
        onValueChange = onMin,
        label = "Margen mínimo propio (%)",
        placeholder = if (product.hasOwnMin) "Usa el general" else "Usa el general: ${formatPercent(product.minMarginPercent)}",
        supportingText = "Déjalo vacío para usar el general.",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
    BigField(
        value = state.targetText,
        onValueChange = onTarget,
        label = "Margen objetivo propio (%)",
        placeholder = if (product.hasOwnTarget) "Usa el general" else "Usa el general: ${formatPercent(product.targetMarginPercent)}",
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
    )
    BigField(
        value = state.notes,
        onValueChange = onNotes,
        label = "Notas",
        placeholder = "Lo que quieras recordar de este foco",
        singleLine = false,
        minLines = 3
    )
}
