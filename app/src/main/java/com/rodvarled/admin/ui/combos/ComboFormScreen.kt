package com.rodvarled.admin.ui.combos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.core.pricing.ChargeMath
import com.rodvarled.admin.data.remote.dto.BulbTypeVariant
import com.rodvarled.admin.data.remote.dto.Combo
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.CountStepper
import com.rodvarled.admin.ui.components.ExpandRow
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.MoneyField
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ProductPickerSheet
import com.rodvarled.admin.ui.components.RodvarDatePickerDialog
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.SwitchRow
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.costing.formatPercent
import com.rodvarled.admin.ui.strategy.marginPillText
import com.rodvarled.admin.ui.strategy.marginStatusText
import com.rodvarled.admin.ui.strategy.marginTone
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/** Crear o cambiar un combo: los focos, el precio y, en vivo, cuánto ahorra el cliente y cuánto te deja a ti. */
@Composable
fun ComboFormScreen(navController: NavHostController, viewModel: ComboFormViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(state.saved) {
        if (state.saved) navController.popBackStack()
    }
    ComboFormContent(
        state = state,
        onBack = { navController.popBackStack() },
        onName = viewModel::onNameChange,
        onDescription = viewModel::onDescriptionChange,
        onPrice = { viewModel.onPriceChange(ChargeMath.formatInput(it).takeIf { _ -> it > 0.0 } ?: "") },
        onActive = viewModel::onActiveChange,
        onStarts = viewModel::onStartsChange,
        onEnds = viewModel::onEndsChange,
        onAddProduct = viewModel::addProduct,
        onQuantity = viewModel::onQuantityChange,
        onRemove = viewModel::removeItem,
        onSave = viewModel::save
    )
}

@Composable
fun ComboFormContent(
    state: ComboFormUiState,
    onBack: () -> Unit,
    onName: (String) -> Unit,
    onDescription: (String) -> Unit,
    onPrice: (Double) -> Unit,
    onActive: (Boolean) -> Unit,
    onStarts: (String?) -> Unit,
    onEnds: (String?) -> Unit,
    onAddProduct: (ProductDetail, BulbTypeVariant?) -> Unit,
    onQuantity: (String, Int) -> Unit,
    onRemove: (String) -> Unit,
    onSave: () -> Unit
) {
    var showPicker by rememberSaveable { mutableStateOf(false) }
    var showMore by rememberSaveable { mutableStateOf(false) }
    var pickingDate by rememberSaveable { mutableStateOf<String?>(null) }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(if (state.isEditing) "Cambiar combo" else "Nuevo combo", onBack = onBack)
        if (state.isLoading) {
            FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            return@Column
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            BigField(value = state.name, onValueChange = onName, label = "Nombre del combo", placeholder = "Por ejemplo: Par de Pro")

            SectionTitle("Qué lleva")
            if (state.items.isEmpty()) {
                NoticeCard("Agrega los focos del combo. Si dejas un foco sin medida, la medida se escoge al venderlo.", tone = Tone.Blue)
            }
            state.items.forEach { item ->
                SoftCard(padding = 12.dp, radius = 24.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        IconTile(Icons.Outlined.Lightbulb, tone = Tone.Amber, size = 44.dp)
                        Text(item.label, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), modifier = Modifier.weight(1f))
                        Surface(
                            onClick = { onRemove(item.key) },
                            shape = RoundedCornerShape(16.dp),
                            color = Tone.Red.container,
                            contentColor = Tone.Red.content,
                            modifier = Modifier.size(44.dp)
                        ) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.Delete, contentDescription = "Quitar ${item.productName}")
                            }
                        }
                    }
                    CountStepper(
                        value = item.quantity,
                        onMinus = { onQuantity(item.key, item.quantity - 1) },
                        onPlus = { onQuantity(item.key, item.quantity + 1) },
                        what = "pieza",
                        canMinus = item.quantity > 1,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
            BigButton("Agregar foco", { showPicker = true }, icon = Icons.Filled.Add, style = BigButtonStyle.Soft, height = 52.dp)

            SectionTitle("Precio del combo")
            MoneyField(
                value = state.price ?: 0.0,
                onValueChange = onPrice,
                label = "Precio por todo el combo",
                big = true
            )
            Preview(state)

            ExpandRow(
                text = "Más opciones",
                expanded = showMore,
                onClick = { showMore = !showMore },
                icon = if (showMore) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore
            )
            if (showMore) {
                BigField(value = state.description, onValueChange = onDescription, label = "Descripción (opcional)", singleLine = false, minLines = 2)
                SwitchRow(
                    title = if (state.isActive) "Combo prendido" else "Combo apagado",
                    subtitle = "Apagado no se ofrece al cobrar; las ventas pasadas se conservan.",
                    checked = state.isActive,
                    onCheckedChange = onActive
                )
                DateRow("Vale desde", state.startsOn, onPick = { pickingDate = "starts" }, onClear = { onStarts(null) })
                DateRow("Vale hasta", state.endsOn, onPick = { pickingDate = "ends" }, onClear = { onEnds(null) })
            }
        }
        BottomDock {
            state.error?.let { NoticeCard(it, tone = Tone.Red) }
            BigButton(
                if (state.isEditing) "Guardar cambios" else "Guardar combo",
                onSave,
                icon = Icons.Filled.Check,
                loading = state.isSaving
            )
        }
    }

    if (showPicker) {
        ProductPickerSheet(
            products = state.products,
            countOf = { productId, variantId ->
                state.items.filter { it.productId == productId && it.variantId == variantId }.sumOf { it.quantity }
            },
            onPick = onAddProduct,
            onDismiss = { showPicker = false },
            title = "¿Qué foco lleva?",
            onlyInStock = false
        )
    }
    pickingDate?.let { which ->
        RodvarDatePickerDialog(
            initialDate = if (which == "starts") state.startsOn else state.endsOn,
            onDismiss = { pickingDate = null },
            onConfirm = { if (which == "starts") onStarts(it) else onEnds(it) }
        )
    }
}

@Composable
private fun DateRow(label: String, value: String?, onPick: () -> Unit, onClear: () -> Unit) {
    ListCard(
        title = label,
        subtitle = if (value == null) "Sin límite" else formatLongDate(value),
        onClick = onPick,
        trailing = { if (value != null) Pill("Quitar", tone = Tone.Gray) else Pill("Elegir") }
    )
    if (value != null) {
        // Quitar la fecha es un toque aparte para no perderla por accidente al elegir otra.
        BigButton("Quitar «$label»", onClear, style = BigButtonStyle.Ghost, height = 48.dp)
    }
}

/** Lo que calcula el servidor con lo capturado. Solo avisa: nunca impide guardar. */
@Composable
private fun Preview(state: ComboFormUiState) {
    val preview: Combo = state.preview ?: run {
        if (state.pieces >= 2 && state.price != null) {
            Text("Calculando…", style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary)
        } else {
            Text("Cuando elijas al menos 2 piezas y el precio, aquí verás cuánto te deja.", style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary)
        }
        return
    }
    val tone = marginTone(preview.marginStatus)
    SoftCard(color = tone.container, contentColor = tone.content, padding = 16.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(marginStatusText(preview.marginStatus), style = MaterialTheme.typography.titleSmall)
                Text(
                    marginPillText(preview.marginStatus, preview.marginPercent),
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
            if (preview.savings > 0.0) Pill("Cliente ahorra ${formatMoney(preview.savings)}", tone = Tone.White)
        }
        Text(
            "Por separado costarían ${formatMoney(preview.listTotal)}" +
                (preview.savingsPercent?.takeIf { it > 0.0 }?.let { " (${formatPercent(it)} menos)" } ?: ""),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 6.dp)
        )
        preview.referenceCostTotalMxn?.let {
            Text("Te cuestan ${formatMoney(it)}", style = MaterialTheme.typography.bodyMedium)
        }
        if (preview.marginMessage.isNotBlank()) {
            Text(preview.marginMessage, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(top = 4.dp))
        }
    }
}
