package com.rodvarled.admin.ui.inventory

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.core.printing.InventoryLabelRenderer
import com.rodvarled.admin.core.printing.NiimbotB1Printer
import com.rodvarled.admin.data.remote.dto.BulbTypeVariant
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.MoneyField
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.NumberStepper
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ProductPickerSheet
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SwitchRow
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

data class StockEntryActions(
    val onBack: () -> Unit = {},
    val onPickProduct: () -> Unit = {},
    val onVariant: (BulbTypeVariant?) -> Unit = {},
    val onQuantity: (Int) -> Unit = {},
    val onCost: (Double) -> Unit = {},
    val onUsd: (Double) -> Unit = {},
    val onExchangeRate: (Double) -> Unit = {},
    val onShowUsd: (Boolean) -> Unit = {},
    val onPrintLabels: (Boolean) -> Unit = {},
    val onSubmit: () -> Unit = {},
    val onReprint: () -> Unit = {},
    val onRetryPrint: () -> Unit = {},
    val onAnother: () -> Unit = {}
)

/**
 * Una sola pantalla para dos cosas:
 *  - Llegó mercancía: qué foco, cuántos y a cómo salió cada uno. Un botón guarda la entrada
 *    y manda a imprimir las etiquetas QR.
 *  - Etiquetas: solo imprimir etiquetas de piezas que ya están en el inventario, o reimprimir.
 */
@Composable
fun StockEntryScreen(
    navController: NavHostController,
    viewModel: StockEntryViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    var showProductPicker by remember { mutableStateOf(false) }

    // Si falta el permiso de Bluetooth se pide una vez y, al concederlo, sigue la acción que lo necesitaba.
    var pendingAfterPermission by remember { mutableStateOf<(() -> Unit)?>(null) }
    val bluetoothPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        val action = pendingAfterPermission
        pendingAfterPermission = null
        if (grants.values.all { it }) action?.invoke()
    }

    fun withBluetooth(action: () -> Unit) {
        if (Build.VERSION.SDK_INT < 31 || NiimbotB1Printer.hasPermission(context)) {
            action()
        } else {
            pendingAfterPermission = action
            bluetoothPermissionLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT))
        }
    }

    StockEntryContent(
        state = state,
        actions = StockEntryActions(
            onBack = { navController.popBackStack() },
            onPickProduct = { showProductPicker = true },
            onVariant = viewModel::selectVariant,
            onQuantity = viewModel::onQuantityChange,
            onCost = viewModel::onCostChange,
            onUsd = viewModel::onUsdChange,
            onExchangeRate = viewModel::onExchangeRateChange,
            onShowUsd = viewModel::onShowUsdChange,
            onPrintLabels = viewModel::onPrintLabelsChange,
            onSubmit = { if (state.willPrint) withBluetooth { viewModel.submit() } else viewModel.submit() },
            onReprint = { withBluetooth { viewModel.reprintAvailable() } },
            onRetryPrint = { withBluetooth { viewModel.retryPrint() } },
            onAnother = viewModel::startAnother
        )
    )

    if (showProductPicker) {
        ProductPickerSheet(
            products = state.products,
            countOf = { _, _ -> 0 },
            onPick = { product, variant ->
                viewModel.selectProduct(product, variant)
                showProductPicker = false
            },
            onDismiss = { showProductPicker = false },
            title = "¿Qué foco es?",
            onlyInStock = false
        )
    }
}

@Composable
fun StockEntryContent(state: StockEntryUiState, actions: StockEntryActions) {
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            title = if (state.isReceive) "Llegó mercancía" else "Etiquetas",
            subtitle = if (state.isReceive) null else state.product?.name,
            onBack = actions.onBack
        )
        if (state.saved) {
            StockEntryResult(state, actions)
        } else {
            StockEntryForm(state, actions)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColumnScope.StockEntryForm(state: StockEntryUiState, actions: StockEntryActions) {
    val product = state.product
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        if (!state.isReceive && product != null) LabelPreview(product.name, state.variantLabel)

        if (product == null) {
            BigButton("¿Qué foco es?", actions.onPickProduct, icon = Icons.Outlined.Lightbulb, style = BigButtonStyle.White)
        } else {
            ListCard(
                title = product.name,
                subtitle = listOfNotNull(state.variantLabel, "Hoy tienes ${state.variant?.stock ?: product.stock}").joinToString(" · "),
                onClick = actions.onPickProduct,
                leading = { IconTile(Icons.Outlined.Lightbulb, tone = Tone.Amber, size = 48.dp) },
                trailing = { Pill("Cambiar") }
            )
            if (product.variants.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoicePill(state.variant == null, "Sin medida", { actions.onVariant(null) }, minHeight = 44.dp)
                    product.variants.forEach { variant ->
                        ChoicePill(state.variant?.id == variant.id, variant.bulbTypeName, { actions.onVariant(variant) }, minHeight = 44.dp)
                    }
                }
            }
        }

        SectionTitle(if (state.isReceive) "¿Cuántos llegaron?" else "¿Cuántas etiquetas?")
        QuantityPicker(state.quantity, actions.onQuantity)

        if (state.isReceive) {
            if (!state.showUsd) {
                MoneyField(
                    value = state.costMxn,
                    onValueChange = actions.onCost,
                    label = "¿Cuánto te costó cada uno?",
                    supportingText = "Solo lo ves tú.",
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    MoneyField(value = state.usd, onValueChange = actions.onUsd, label = "Dólares cada uno", modifier = Modifier.weight(1f))
                    MoneyField(value = state.exchangeRate, onValueChange = actions.onExchangeRate, label = "Tipo de cambio", modifier = Modifier.weight(1f))
                }
                Text(
                    if (state.usd > 0.0 && state.exchangeRate > 0.0) "Son ${formatMoney(state.effectiveCostMxn)} pesos cada uno"
                    else "Escribe los dólares y el tipo de cambio de hoy.",
                    style = MaterialTheme.typography.titleSmall,
                    color = Tone.Green.content,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            SwitchRow(
                title = "Lo compré en dólares",
                checked = state.showUsd,
                onCheckedChange = actions.onShowUsd,
                icon = Icons.Outlined.Payments
            )
            SwitchRow(
                title = "Imprimir etiquetas",
                subtitle = "Impresora ${state.printerName ?: "NIIMBOT B1"}",
                checked = state.printLabels,
                onCheckedChange = actions.onPrintLabels,
                icon = Icons.Filled.Print
            )
        } else {
            ListCard(
                title = state.printerName ?: "NIIMBOT B1",
                subtitle = "Préndela y deja el Bluetooth encendido",
                leading = { IconTile(Icons.Filled.Print, tone = Tone.Green, size = 44.dp) }
            )
        }
    }

    BottomDock {
        state.error?.let { NoticeCard(it, tone = Tone.Red) }
        val labels = if (state.quantity == 1) "1 etiqueta" else "${state.quantity} etiquetas"
        val missingCost = state.isReceive && state.effectiveCostMxn <= 0.0
        BigButton(
            text = when {
                state.isBusy -> state.busyMessage ?: "Trabajando…"
                product == null -> "Elige el foco"
                missingCost -> "Falta cuánto te costó"
                state.isReceive && state.printLabels -> "Guardar e imprimir $labels"
                state.isReceive -> "Guardar ${state.quantity} ${if (state.quantity == 1) "foco" else "focos"}"
                else -> "Imprimir $labels"
            },
            onClick = actions.onSubmit,
            icon = if (state.willPrint) Icons.Filled.Print else Icons.Filled.Inventory2,
            enabled = product != null && !missingCost,
            loading = state.isBusy
        )
        if (!state.isReceive) {
            BigButton(
                "Reimprimir las que siguen disponibles",
                actions.onReprint,
                style = BigButtonStyle.Ghost,
                enabled = !state.isBusy && product != null,
                height = 48.dp
            )
        }
    }
}

@Composable
private fun QuantityPicker(quantity: Int, onQuantity: (Int) -> Unit) {
    // El texto va aparte para poder borrar y volver a escribir.
    var text by remember(quantity) { mutableStateOf(quantity.toString()) }
    NumberStepper(
        value = text,
        onValueChange = { typed ->
            text = typed
            typed.toIntOrNull()?.takeIf { it > 0 }?.let(onQuantity)
        },
        onMinus = { onQuantity(quantity - 1) },
        onPlus = { onQuantity(quantity + 1) },
        label = "Cantidad",
        canMinus = quantity > 1
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BigButton("+5", { onQuantity(quantity + 5) }, Modifier.weight(1f), style = BigButtonStyle.Night, height = 48.dp)
        BigButton("+10", { onQuantity(quantity + 10) }, Modifier.weight(1f), style = BigButtonStyle.Night, height = 48.dp)
    }
}

/** La etiqueta tal como sale de la impresora, con un código de ejemplo. */
@Composable
private fun ColumnScope.LabelPreview(productName: String, variantName: String?) {
    val label = remember(productName, variantName) {
        InventoryLabelRenderer.render(productName, variantName, "EJEMPLO").asImageBitmap()
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        modifier = Modifier.align(Alignment.CenterHorizontally).shadow(12.dp, RoundedCornerShape(18.dp))
    ) {
        Image(bitmap = label, contentDescription = "Vista de la etiqueta", modifier = Modifier.padding(10.dp).size(170.dp))
    }
}

@Composable
private fun ColumnScope.StockEntryResult(state: StockEntryUiState, actions: StockEntryActions) {
    val printing = state.printStatus == PrintStatus.PRINTING
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .weight(1f)
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
    ) {
        IconTile(Icons.Filled.Check, tone = Tone.Green, size = 112.dp)
        Text(
            if (state.isReceive) "¡Guardado!" else "Etiquetas listas",
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center
        )
        state.product?.let {
            Text(listOfNotNull(it.name, state.variantLabel).joinToString(" · "), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
        }
        if (state.isReceive) {
            Text(
                "+${state.quantity} a ${formatMoney(state.effectiveCostMxn)} cada uno" + (state.newStock?.let { " · ahora hay $it" } ?: ""),
                style = MaterialTheme.typography.bodyLarge,
                color = RodvarTextSecondary,
                textAlign = TextAlign.Center
            )
        }
        if (state.units.isEmpty()) {
            if (state.isReceive) NoticeCard("Sin etiquetas. Las puedes imprimir después desde el foco.", tone = Tone.Gray)
        } else when (state.printStatus) {
            PrintStatus.PRINTING -> {
                CircularProgressIndicator()
                Text(state.busyMessage ?: "Imprimiendo…", style = MaterialTheme.typography.bodyLarge)
            }
            PrintStatus.DONE -> NoticeCard(
                "Enviadas ${state.units.size} a ${state.printerName ?: "la impresora"}. Si no salen, imprime otra vez.",
                tone = Tone.Green,
                icon = Icons.Filled.Print
            )
            PrintStatus.FAILED -> NoticeCard(
                (if (state.isReceive) "La entrada ya quedó guardada, pero no se pudo imprimir: " else "No se pudo imprimir: ") +
                    (state.printError ?: "error desconocido"),
                tone = Tone.Red
            )
            PrintStatus.IDLE -> Unit
        }
        state.error?.let { NoticeCard(it, tone = Tone.Red) }
        if (state.units.isNotEmpty() && !printing) {
            BigButton("Imprimir otra vez", actions.onRetryPrint, icon = Icons.Filled.Print, style = BigButtonStyle.White, height = 56.dp)
        }
    }
    BottomDock {
        BigButton("Listo", actions.onBack, icon = Icons.Filled.Check, enabled = !printing)
        BigButton(
            if (state.isReceive) "Registrar otra entrada" else "Hacer más etiquetas",
            actions.onAnother,
            style = BigButtonStyle.Ghost,
            enabled = !printing,
            height = 48.dp
        )
    }
}
