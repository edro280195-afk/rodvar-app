package com.rodvarled.admin.ui.replenishment

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.ReplenishmentAlert
import com.rodvarled.admin.data.remote.dto.ReplenishmentOverview
import com.rodvarled.admin.data.remote.dto.ReplenishmentProduct
import com.rodvarled.admin.data.remote.dto.ReplenishmentRow
import com.rodvarled.admin.data.remote.dto.ReplenishmentStatus
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.CountStepper
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.SwitchRow
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.financing.MoneyStat
import com.rodvarled.admin.ui.purchases.todayIso
import com.rodvarled.admin.ui.strategy.severityRank
import com.rodvarled.admin.ui.strategy.severityTone
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/** Qué focos y medidas conviene pedir, cuántos, y cuándo se te acaban. Todo editable: tú decides lo que pides. */
@Composable
fun ReplenishmentScreen(navController: NavHostController, viewModel: ReplenishmentViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    // Al regresar de otra pantalla (una compra recibida, un costo corregido) las cuentas se ponen al día.
    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }
    ReplenishmentContent(
        state = state,
        onBack = { navController.popBackStack() },
        onRefresh = viewModel::load,
        onFilter = viewModel::setFilter,
        onQuantity = viewModel::changeQuantity,
        onResetQuantities = viewModel::resetQuantities,
        onCopy = { text -> clipboard.setText(AnnotatedString(text)) },
        onShare = { text -> shareText(context, text) },
        onOpenSettings = viewModel::openSettings,
        onCloseSettings = viewModel::closeSettings,
        onLeadChange = viewModel::onLeadChange,
        onBufferChange = viewModel::onBufferChange,
        onSaveSettings = viewModel::saveSettings,
        onOpenProduct = viewModel::openProduct,
        onCloseProduct = viewModel::closeProduct,
        onProductReplenished = viewModel::onProductReplenishedChange,
        onProductLead = viewModel::onProductLeadChange,
        onProductBuffer = viewModel::onProductBufferChange,
        onProductNotes = viewModel::onProductNotesChange,
        onSaveProduct = viewModel::saveProduct,
        onDismissMessage = viewModel::dismissMessage
    )
}

private fun shareText(context: Context, text: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, text)
    }
    context.startActivity(Intent.createChooser(send, "Compartir pedido"))
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReplenishmentContent(
    state: ReplenishmentUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onFilter: (ReplenishmentFilter) -> Unit,
    onQuantity: (ReplenishmentRow, Int) -> Unit,
    onResetQuantities: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onCloseSettings: () -> Unit,
    onLeadChange: (String) -> Unit,
    onBufferChange: (String) -> Unit,
    onSaveSettings: () -> Unit,
    onOpenProduct: (ReplenishmentProduct) -> Unit,
    onCloseProduct: () -> Unit,
    onProductReplenished: (Boolean) -> Unit,
    onProductLead: (String) -> Unit,
    onProductBuffer: (String) -> Unit,
    onProductNotes: (String) -> Unit,
    onSaveProduct: () -> Unit,
    onDismissMessage: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader("Qué reponer", subtitle = "Cuánto pedir y cuándo", onBack = onBack)
        val overview = state.overview
        when {
            state.isLoading && overview == null -> FullScreenLoading()
            overview == null -> ErrorState(state.error ?: "No se pudo cargar.", onRetry = onRefresh)
            else -> PullToRefreshBox(isRefreshing = state.isLoading, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                ReplenishmentList(
                    state, overview, onFilter, onQuantity, onResetQuantities, onCopy, onShare,
                    onOpenSettings, onOpenProduct, onDismissMessage
                )
            }
        }
    }

    if (state.editingSettings) {
        SettingsDialog(state, onLeadChange, onBufferChange, onSaveSettings, onCloseSettings)
    }
    state.editingProduct?.let { product ->
        ProductDialog(state, product, onProductReplenished, onProductLead, onProductBuffer, onProductNotes, onSaveProduct, onCloseProduct)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ReplenishmentList(
    state: ReplenishmentUiState,
    overview: ReplenishmentOverview,
    onFilter: (ReplenishmentFilter) -> Unit,
    onQuantity: (ReplenishmentRow, Int) -> Unit,
    onResetQuantities: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenProduct: (ReplenishmentProduct) -> Unit,
    onDismissMessage: () -> Unit
) {
    val products = state.products
    val totals = state.totals
    val orderDate = formatLongDate(overview.today ?: todayIso())
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        state.message?.let { message -> item { NoticeCard(message, tone = Tone.Green, icon = Icons.Filled.Check, onClick = onDismissMessage) } }
        if (!state.editingSettings && state.editingProduct == null) {
            state.error?.let { error -> item { NoticeCard(error, tone = Tone.Red, onClick = onDismissMessage) } }
        }

        item { OrderSummary(state, overview, totals) }

        // Avisos generales (capital por recuperar, kits en camino). Los de cada medida van en su tarjeta.
        val general = overview.alerts.filter { it.productId == null }.sortedBy { severityRank(it.severity) }
        if (general.isNotEmpty()) {
            item { GeneralAlerts(general) }
        }

        item { SettingsCard(overview, onOpenSettings) }

        item {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoicePill(state.filter == ReplenishmentFilter.TO_ORDER, "Por pedir", { onFilter(ReplenishmentFilter.TO_ORDER) }, minHeight = 44.dp)
                ChoicePill(state.filter == ReplenishmentFilter.URGENT, "Urgentes", { onFilter(ReplenishmentFilter.URGENT) }, minHeight = 44.dp)
                ChoicePill(state.filter == ReplenishmentFilter.ALL, "Todos", { onFilter(ReplenishmentFilter.ALL) }, minHeight = 44.dp)
            }
        }

        if (totals.pieces > 0) {
            item {
                val text = orderText(overview.products.filter { it.isActive && it.isReplenished }, orderDate, state::quantityOf)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        BigButton("Copiar pedido", { onCopy(text) }, modifier = Modifier.weight(1f), icon = Icons.Outlined.ContentCopy, style = BigButtonStyle.Soft, height = 52.dp)
                        BigButton("Compartir", { onShare(text) }, modifier = Modifier.weight(1f), icon = Icons.Outlined.Share, style = BigButtonStyle.Primary, height = 52.dp)
                    }
                    if (state.adjusted.isNotEmpty()) {
                        BigButton("Volver a lo sugerido", onResetQuantities, style = BigButtonStyle.Ghost, height = 44.dp)
                    }
                }
            }
        }

        if (products.isEmpty()) {
            item {
                EmptyState(
                    title = when (state.filter) {
                        ReplenishmentFilter.TO_ORDER -> "Nada por pedir"
                        ReplenishmentFilter.URGENT -> "Nada urgente"
                        ReplenishmentFilter.ALL -> "Sin productos"
                    },
                    subtitle = when (state.filter) {
                        ReplenishmentFilter.TO_ORDER -> "Con lo que hay y lo que viene, cubres los ${overview.settings.targetDays} días."
                        ReplenishmentFilter.URGENT -> "Ninguna medida se acaba antes de que llegue un pedido."
                        ReplenishmentFilter.ALL -> "Todavía no hay movimiento de focos."
                    },
                    icon = Icons.Outlined.Inventory2,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            item { SectionTitle("Por foco") }
            items(products, key = { it.productId }) { product ->
                ProductCard(state, product, onQuantity, onOpen = { onOpenProduct(product) })
            }
        }
    }
}

@Composable
private fun OrderSummary(state: ReplenishmentUiState, overview: ReplenishmentOverview, totals: OrderTotals) {
    SoftCard(padding = 18.dp, radius = 28.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                "Tu pedido",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.weight(1f)
            )
            if (overview.urgentCount > 0) Pill("${overview.urgentCount} urgente${if (overview.urgentCount == 1) "" else "s"}", tone = Tone.Red)
            if (overview.soonCount > 0) Pill("${overview.soonCount} pronto", tone = Tone.Amber)
        }
        Text(
            if (state.adjusted.isEmpty()) "Lo que conviene pedir para cubrir ${overview.settings.targetDays} días."
            else "Con las cantidades que ajustaste.",
            style = MaterialTheme.typography.bodySmall,
            color = RodvarTextSecondary,
            modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)
        )
        MoneyStat("Piezas a pedir", totals.pieces.toString(), emphasis = true)
        MoneyStat("Costo estimado", formatMoney(totals.estimatedCostMxn))
        if (totals.unknownCostPieces > 0) {
            Text(
                "${totals.unknownCostPieces} pieza${if (totals.unknownCostPieces == 1) "" else "s"} sin costo conocido: no entran en esa cifra.",
                style = MaterialTheme.typography.bodySmall,
                color = Tone.Amber.content
            )
        }
        MoneyStat("A precio de lista", formatMoney(totals.listValueMxn))
        MoneyStat("Ganancia posible", formatMoney(totals.expectedProfitMxn))
    }
}

@Composable
private fun GeneralAlerts(alerts: List<ReplenishmentAlert>) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        alerts.take(3).forEach { alert -> NoticeCard(alert.message, tone = severityTone(alert.severity)) }
    }
}

@Composable
private fun SettingsCard(overview: ReplenishmentOverview, onOpenSettings: () -> Unit) {
    val settings = overview.settings
    SoftCard(onClick = onOpenSettings) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text("Plazo y colchón", style = MaterialTheme.typography.titleSmall, color = RodvarTextSecondary)
                Text(
                    "Entrega ${leadTimeText(settings)}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    "Colchón ${days(settings.bufferDays)}: pides para cubrir ${days(settings.targetDays)}. Toca para cambiarlos.",
                    style = MaterialTheme.typography.bodySmall,
                    color = RodvarTextSecondary
                )
            }
            Pill("Cambiar", icon = Icons.Outlined.Tune)
        }
    }
}

@Composable
private fun ProductCard(
    state: ReplenishmentUiState,
    product: ReplenishmentProduct,
    onQuantity: (ReplenishmentRow, Int) -> Unit,
    onOpen: () -> Unit
) {
    SoftCard(padding = 14.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(product.productName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                if (product.isReplenished) {
                    Text(
                        "Entrega ${days(product.effectiveLeadTimeDays)} · colchón ${days(product.effectiveBufferDays)}" +
                            if (product.customLeadTimeDays != null || product.customBufferDays != null) " · propios" else "",
                        style = MaterialTheme.typography.bodySmall,
                        color = RodvarTextSecondary
                    )
                }
            }
            Pill(if (product.isReplenished) replenishmentLabel(product.status) else "No se repone", tone = if (product.isReplenished) replenishmentTone(product.status) else Tone.Gray)
        }
        product.notes?.takeIf { it.isNotBlank() }?.let {
            Text("Nota: $it", style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary, modifier = Modifier.padding(top = 6.dp))
        }

        if (product.isReplenished) {
            product.rows.forEach { row -> RowBlock(state, row, onQuantity) }
        } else {
            Text(
                "Lo marcaste como que ya no se repone: no entra en tu pedido.",
                style = MaterialTheme.typography.bodyMedium,
                color = RodvarTextSecondary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        BigButton("Ajustes de ${product.productName}", onOpen, style = BigButtonStyle.Ghost, icon = Icons.Outlined.Tune, height = 44.dp, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun RowBlock(state: ReplenishmentUiState, row: ReplenishmentRow, onQuantity: (ReplenishmentRow, Int) -> Unit) {
    val quantity = state.quantityOf(row)
    Column(modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                row.measureName ?: "Sin medida",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.weight(1f)
            )
            Pill(replenishmentLabel(row.status), tone = replenishmentTone(row.status))
        }
        Text(rowFacts(row), style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary)
        if (row.message.isNotBlank()) {
            Text(
                row.message,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = replenishmentTone(row.status).content,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
        row.expectedArrival?.takeIf { row.incoming > 0 }?.let {
            Text("Lo que viene llega hacia el ${formatLongDate(it)}.", style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary)
        }
        // El mensaje del servidor ya lo dice cuando es el caso; aquí solo se agrega si faltara.
        if (row.salesMayBeLimited && !row.message.contains("Estuvo en cero")) {
            Text(
                "Estuvo en cero: tus ventas reales pudieron ser más.",
                style = MaterialTheme.typography.bodySmall,
                color = Tone.Amber.content
            )
        }
        // Solo se ofrece pedir en las medidas que el sistema podría reponer o que el dueño quiere pedir a mano.
        if (row.status != ReplenishmentStatus.NO_DATA || quantity > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(top = 6.dp)
            ) {
                CountStepper(
                    value = quantity,
                    onMinus = { onQuantity(row, -1) },
                    onPlus = { onQuantity(row, 1) },
                    what = "pieza de ${row.measureName ?: "esta medida"}",
                    canMinus = quantity > 0
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text("a pedir", style = MaterialTheme.typography.labelMedium, color = RodvarTextSecondary)
                    if (quantity != row.suggestedPieces) {
                        Text("sugerido ${row.suggestedPieces}", style = MaterialTheme.typography.labelSmall, color = RodvarTextSecondary)
                    }
                    val unitCost = row.unitCostMxn
                    if (quantity > 0) {
                        Text(
                            if (unitCost != null) formatMoney(unitCost * quantity) else "costo por confirmar",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsDialog(
    state: ReplenishmentUiState,
    onLeadChange: (String) -> Unit,
    onBufferChange: (String) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit
) {
    val settings = state.overview?.settings
    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(32.dp), color = RodvarBackground) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp)
            ) {
                Text("Plazo y colchón", style = MaterialTheme.typography.headlineSmall)
                Text(
                    "Plazo = lo que tarda en llegar un pedido. Colchón = los días extra que quieres tener cubiertos cuando llegue. " +
                        "Déjalos vacíos para que la app use el plazo medido de tus compras recibidas y 30 días de colchón.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
                settings?.let {
                    Text(
                        "Ahora usa: entrega ${leadTimeText(it)} · colchón ${days(it.bufferDays)}.",
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                BigField(
                    value = state.leadText,
                    onValueChange = onLeadChange,
                    label = "Plazo de entrega (días)",
                    placeholder = "Automático",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                BigField(
                    value = state.bufferText,
                    onValueChange = onBufferChange,
                    label = "Colchón (días)",
                    placeholder = "Automático",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
                state.formError?.let { NoticeCard(it, tone = Tone.Red) }
                BigButton("Guardar", onSave, icon = Icons.Filled.Check, loading = state.isSaving)
                BigButton("Cancelar", onClose, style = BigButtonStyle.Ghost)
            }
        }
    }
}

@Composable
private fun ProductDialog(
    state: ReplenishmentUiState,
    product: ReplenishmentProduct,
    onReplenished: (Boolean) -> Unit,
    onLead: (String) -> Unit,
    onBuffer: (String) -> Unit,
    onNotes: (String) -> Unit,
    onSave: () -> Unit,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose) {
        Surface(shape = RoundedCornerShape(32.dp), color = RodvarBackground) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(22.dp)
            ) {
                Text(product.productName, style = MaterialTheme.typography.headlineSmall)
                SwitchRow(
                    title = "Lo sigo surtiendo",
                    checked = state.productReplenished,
                    onCheckedChange = onReplenished,
                    subtitle = if (state.productReplenished) "Entra en tus cuentas de qué pedir." else "No te sugiere pedirlo ni te avisa si se acaba."
                )
                if (state.productReplenished) {
                    Text(
                        "Si este foco tarda distinto en llegar o quieres otro colchón, ponlos aquí. Vacío = usa lo general.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = RodvarTextSecondary
                    )
                    BigField(
                        value = state.productLeadText,
                        onValueChange = onLead,
                        label = "Plazo de entrega propio (días)",
                        placeholder = "General",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    BigField(
                        value = state.productBufferText,
                        onValueChange = onBuffer,
                        label = "Colchón propio (días)",
                        placeholder = "General",
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                }
                BigField(
                    value = state.productNotes,
                    onValueChange = onNotes,
                    label = "Nota",
                    placeholder = "Por ejemplo: solo si lo piden",
                    singleLine = false,
                    minLines = 2
                )
                state.formError?.let { NoticeCard(it, tone = Tone.Red) }
                BigButton("Guardar", onSave, icon = Icons.Filled.Check, loading = state.isSaving)
                BigButton("Cancelar", onClose, style = BigButtonStyle.Ghost)
            }
        }
    }
}
