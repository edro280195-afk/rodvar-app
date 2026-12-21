package com.rodvarled.admin.ui.charge

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.rodvarled.admin.core.pricing.ChargeLine
import com.rodvarled.admin.data.remote.dto.Combo
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/**
 * "¿Qué combo?": los combos que se ofrecen hoy. Al tocar uno se agregan sus focos al cobro con el precio ya repartido;
 * si el combo deja la medida abierta, primero se escoge. Nada queda bloqueado: después se puede cambiar cualquier precio.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComboPickerSheet(
    /** Productos del catálogo: de aquí salen las medidas que se pueden escoger. */
    products: List<ProductDetail>,
    onAdd: (List<ChargeLine>) -> Unit,
    onDismiss: () -> Unit,
    viewModel: ComboPickerViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val addAndClose: (List<ChargeLine>) -> Unit = { lines ->
        onAdd(lines)
        onDismiss()
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RodvarBackground,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        val selected = state.selected
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(if (selected == null) "¿Qué combo?" else selected.name, style = MaterialTheme.typography.headlineSmall)
            }
            when {
                selected != null -> ChoiceStep(selected, products, state, viewModel, addAndClose)
                state.isLoading -> FullScreenLoading(Modifier.padding(vertical = 40.dp))
                state.combos.isEmpty() -> EmptyCombos(state.error, viewModel::load)
                else -> ComboList(state.combos, state.error) { combo -> viewModel.onComboTapped(combo, addAndClose) }
            }
        }
    }
}

@Composable
private fun EmptyCombos(error: String?, onRetry: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp)
    ) {
        if (error != null) {
            NoticeCard(error, tone = Tone.Red)
            BigButton("Intentar otra vez", onRetry, style = BigButtonStyle.Soft)
        } else {
            Text(
                "Hoy no hay combos. Créalos en Más cosas → Combos.",
                style = MaterialTheme.typography.bodyLarge,
                color = RodvarTextSecondary
            )
        }
    }
}

@Composable
private fun ComboList(combos: List<Combo>, error: String?, onPick: (Combo) -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp)
    ) {
        error?.let { NoticeCard(it, tone = Tone.Red) }
        combos.forEach { combo ->
            SoftCard(onClick = { onPick(combo) }, padding = 14.dp, radius = 24.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(combo.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                        Text(
                            combo.items.joinToString(" + ") { it.label },
                            style = MaterialTheme.typography.bodyMedium,
                            color = RodvarTextSecondary
                        )
                    }
                    Column(horizontalAlignment = androidx.compose.ui.Alignment.Start) {
                        Text(formatMoney(combo.price), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
                        if (combo.savings > 0.0) {
                            Pill("Ahorra ${formatMoney(combo.savings)}", tone = Tone.Green)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChoiceStep(
    combo: Combo,
    products: List<ProductDetail>,
    state: ComboPickerUiState,
    viewModel: ComboPickerViewModel,
    onLines: (List<ChargeLine>) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            Text(
                "${formatMoney(combo.price)} por ${combo.items.joinToString(" + ") { it.label }}",
                style = MaterialTheme.typography.bodyMedium,
                color = RodvarTextSecondary
            )
            combo.items.filter { it.productBulbTypeId == null }.forEach { item ->
                val variants = products.firstOrNull { it.id == item.productId }?.variants.orEmpty()
                SectionTitle(if (item.quantity > 1) "¿Qué medida? ${item.productName} ×${item.quantity}" else "¿Qué medida? ${item.productName}")
                if (variants.isEmpty()) {
                    Text("Este foco no tiene medidas capturadas.", style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary)
                } else {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        variants.forEach { variant ->
                            ChoicePill(
                                selected = state.choices[item.id] == variant.id,
                                label = "${variant.bulbTypeName} · ${variant.stock}",
                                onClick = { viewModel.onChoice(item.id, variant.id) },
                                minHeight = 44.dp
                            )
                        }
                    }
                }
            }
            state.error?.let { NoticeCard(it, tone = Tone.Red) }
        }
        BottomDock {
            BigButton(
                if (state.missingChoices) "Escoge las medidas" else "Agregar combo · ${formatMoney(combo.price)}",
                { viewModel.confirmChoices(onLines) },
                icon = Icons.Filled.Check,
                enabled = !state.missingChoices,
                loading = state.isAdding
            )
            BigButton("Ver otros combos", viewModel::backToList, style = BigButtonStyle.Soft, icon = Icons.Outlined.LocalOffer)
        }
    }
}
