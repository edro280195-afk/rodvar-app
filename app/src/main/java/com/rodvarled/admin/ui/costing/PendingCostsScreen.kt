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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.PendingCostGroup
import com.rodvarled.admin.data.remote.dto.PendingCostItem
import com.rodvarled.admin.data.remote.dto.PendingCostsResponse
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.MoneyField
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.SwitchRow
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.purchases.formatCost
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarTextPrimary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

@Composable
fun PendingCostsScreen(navController: NavHostController, viewModel: PendingCostsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    PendingCostsContent(
        state = state,
        onBack = { navController.popBackStack() },
        onRefresh = viewModel::load,
        onShowEstimated = viewModel::showEstimated,
        onToggle = viewModel::toggle,
        onCost = viewModel::onCost,
        onEstimate = viewModel::onEstimate,
        onUseSuggested = viewModel::useSuggested,
        onApply = viewModel::apply,
        onEditItem = viewModel::editItem,
        onSaveItem = viewModel::saveItem,
        onDismissMessage = viewModel::dismissMessage
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PendingCostsContent(
    state: PendingCostsUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onShowEstimated: (Boolean) -> Unit,
    onToggle: (String) -> Unit,
    onCost: (String, Double) -> Unit,
    onEstimate: (String, Boolean) -> Unit,
    onUseSuggested: (PendingCostGroup) -> Unit,
    onApply: (PendingCostGroup) -> Unit,
    onEditItem: (ItemEdit?) -> Unit,
    onSaveItem: (Double, Boolean) -> Unit,
    onDismissMessage: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader("Costos por corregir", subtitle = "Ventas a las que les falta saber cuánto costaron", onBack = onBack)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)) {
            ChoicePill(selected = !state.estimated, label = "Sin costo", onClick = { onShowEstimated(false) }, minHeight = 44.dp)
            ChoicePill(selected = state.estimated, label = "Aproximados", onClick = { onShowEstimated(true) }, minHeight = 44.dp)
        }

        val data = state.data
        when {
            state.isLoading && data == null -> FullScreenLoading()
            data == null -> ErrorState(state.error ?: "No se pudo cargar", onRetry = onRefresh)
            else -> PullToRefreshBox(isRefreshing = state.isLoading, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                PendingList(data, state, onToggle, onCost, onEstimate, onUseSuggested, onApply, onEditItem, onDismissMessage)
            }
        }
    }

    state.itemEdit?.let { edit ->
        ItemCostDialog(
            edit = edit,
            isWorking = state.applyingKey != null,
            error = state.error,
            onSave = onSaveItem,
            onDismiss = { onEditItem(null) }
        )
    }
}

@Composable
private fun PendingList(
    data: PendingCostsResponse,
    state: PendingCostsUiState,
    onToggle: (String) -> Unit,
    onCost: (String, Double) -> Unit,
    onEstimate: (String, Boolean) -> Unit,
    onUseSuggested: (PendingCostGroup) -> Unit,
    onApply: (PendingCostGroup) -> Unit,
    onEditItem: (ItemEdit?) -> Unit,
    onDismissMessage: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        state.message?.let { message -> item { NoticeCard(message, tone = Tone.Green, onClick = onDismissMessage) } }
        if (state.itemEdit == null) {
            state.error?.let { error -> item { NoticeCard(error, tone = Tone.Red, onClick = onDismissMessage) } }
        }

        if (data.groups.isEmpty()) {
            item {
                EmptyState(
                    title = if (state.estimated) "Nada aproximado" else "Todo tiene costo",
                    subtitle = if (state.estimated) "No hay ventas con costo aproximado por confirmar."
                    else "No hay ventas sin costo. Tu ganancia está completa.",
                    icon = Icons.Outlined.CheckCircle,
                    modifier = Modifier.padding(vertical = 32.dp)
                )
            }
        } else {
            item {
                NoticeCard(
                    "${piecesText(data.quantity)} en ${data.itemCount} ${if (data.itemCount == 1) "renglón" else "renglones"} · " +
                        "${formatMoney(data.salesAmount)} vendidos. " +
                        if (state.estimated) "Confirma el costo cuando tengas el dato real."
                        else "Captura cuánto te costó cada pieza; si no estás seguro, déjalo como aproximado.",
                    tone = Tone.Amber
                )
            }
            items(data.groups, key = { it.key }) { group ->
                GroupCard(
                    group = group,
                    input = state.inputs[group.key],
                    expanded = group.key in state.expanded,
                    isApplying = state.applyingKey == group.key,
                    onToggle = { onToggle(group.key) },
                    onCost = { onCost(group.key, it) },
                    onEstimate = { onEstimate(group.key, it) },
                    onUseSuggested = { onUseSuggested(group) },
                    onApply = { onApply(group) },
                    onEditItem = { item -> onEditItem(ItemEdit(group, item)) }
                )
            }
        }
    }
}

@Composable
private fun GroupCard(
    group: PendingCostGroup,
    input: CostInput?,
    expanded: Boolean,
    isApplying: Boolean,
    onToggle: () -> Unit,
    onCost: (Double) -> Unit,
    onEstimate: (Boolean) -> Unit,
    onUseSuggested: () -> Unit,
    onApply: () -> Unit,
    onEditItem: (PendingCostItem) -> Unit
) {
    val current = input ?: CostInput()
    SoftCard(padding = 14.dp, radius = 24.dp) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(group.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                Text(
                    "${piecesText(group.quantity)} · ${formatMoney(group.salesAmount)} vendidos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
                Text(
                    "${formatLongDate(group.firstSaleDate)} a ${formatLongDate(group.lastSaleDate)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = RodvarTextSecondary
                )
            }
            if (group.currentUnitCostMxn > 0.0) {
                Pill("Hoy ${formatCost(group.currentUnitCostMxn)}", tone = Tone.Amber)
            }
        }

        group.suggestedUnitCostMxn?.let { suggested ->
            Surface(
                onClick = onUseSuggested,
                shape = RoundedCornerShape(18.dp),
                color = Tone.Blue.container,
                contentColor = Tone.Blue.content,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            ) {
                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                    Text("Sugerido: ${formatCost(suggested)} por pieza", style = MaterialTheme.typography.titleSmall)
                    Text(
                        group.suggestionSource ?: "Último costo conocido",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text("Toca para usarlo", style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold))
                }
            }
        } ?: Text(
            "No hay ningún costo conocido para este foco. Captúralo tú o registra su compra.",
            style = MaterialTheme.typography.bodySmall,
            color = RodvarTextSecondary,
            modifier = Modifier.padding(top = 8.dp)
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
            MoneyField(
                value = current.unitCost,
                onValueChange = onCost,
                label = "Costo por pieza (MXN)"
            )
            SwitchRow(
                title = "Es un costo aproximado",
                checked = current.isEstimate,
                onCheckedChange = onEstimate,
                subtitle = if (current.isEstimate) "Se queda por confirmar" else "Dato real: queda confirmado"
            )
            BigButton(
                if (isApplying) "Aplicando…" else "Aplicar a ${piecesText(group.quantity)}",
                onApply,
                enabled = current.unitCost > 0.0 && !isApplying,
                loading = isApplying,
                height = 56.dp,
                style = BigButtonStyle.Primary
            )
            BigButton(
                if (expanded) "Ocultar renglones" else "Ver los ${group.itemCount} renglones",
                onToggle,
                style = BigButtonStyle.Soft,
                height = 48.dp
            )
        }

        if (expanded) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 10.dp)) {
                group.items.forEach { item ->
                    Surface(
                        onClick = { onEditItem(item) },
                        shape = RoundedCornerShape(16.dp),
                        color = RodvarBackground,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.folio, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "${formatLongDate(item.installedAt)} · ${piecesText(item.quantity)} a ${formatMoney(item.unitPrice)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = RodvarTextSecondary
                                )
                            }
                            Pill(
                                if (item.unitCostMxn > 0.0) formatCost(item.unitCostMxn) else costSourceLabel(item.costSource),
                                tone = costSourceTone(item.costSource)
                            )
                        }
                    }
                }
            }
        }
    }
}

/** Corrige el costo de un solo renglón vendido. */
@Composable
private fun ItemCostDialog(
    edit: ItemEdit,
    isWorking: Boolean,
    error: String?,
    onSave: (Double, Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    var unitCost by remember(edit.item.itemId) { mutableStateOf(edit.item.unitCostMxn.takeIf { it > 0.0 } ?: edit.group.suggestedUnitCostMxn ?: 0.0) }
    var isEstimate by remember(edit.item.itemId) { mutableStateOf(false) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(shape = RoundedCornerShape(32.dp), color = RodvarBackground, contentColor = RodvarTextPrimary) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp)
            ) {
                Text("Costo de este renglón", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "${edit.group.title} · ${edit.item.folio}\n${piecesText(edit.item.quantity)} a ${formatMoney(edit.item.unitPrice)} cada una",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
                MoneyField(value = unitCost, onValueChange = { unitCost = it }, label = "Costo por pieza (MXN)")
                SwitchRow(
                    title = "Es un costo aproximado",
                    checked = isEstimate,
                    onCheckedChange = { isEstimate = it },
                    subtitle = "Márcalo si no estás seguro del dato"
                )
                error?.let { NoticeCard(it, tone = Tone.Red) }
                BigButton(
                    if (isWorking) "Guardando…" else "Guardar costo",
                    { onSave(unitCost, isEstimate) },
                    enabled = unitCost > 0.0 && !isWorking,
                    loading = isWorking,
                    height = 60.dp,
                    modifier = Modifier.padding(top = 6.dp)
                )
                BigButton("Cancelar", onDismiss, style = BigButtonStyle.White, height = 56.dp)
            }
        }
    }
}
