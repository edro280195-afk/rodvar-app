package com.rodvarled.admin.ui.inventory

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
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Percent
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.core.pricing.ChargeMath
import com.rodvarled.admin.data.remote.dto.CustomerLookup
import com.rodvarled.admin.data.remote.dto.MarginStatus
import com.rodvarled.admin.data.remote.dto.PriceMargin
import com.rodvarled.admin.data.remote.dto.PriceRule
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BigOption
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.ExpandRow
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.InitialsTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.NumberStepper
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.SwitchRow
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.costing.formatPercent
import com.rodvarled.admin.ui.strategy.marginPillText
import com.rodvarled.admin.ui.strategy.marginStatusText
import com.rodvarled.admin.ui.strategy.marginTone

private val RULE_TYPES = listOf("Promotion" to "Promoción", "Quantity" to "Por cantidad", "Customer" to "Cliente frecuente")

data class PricingActions(
    val onBack: () -> Unit = {},
    val onVariant: (Int?) -> Unit = {},
    val onRuleType: (String) -> Unit = {},
    val onDiscountType: (String) -> Unit = {},
    val onValue: (String) -> Unit = {},
    val onMinimumQuantity: (Int) -> Unit = {},
    val onCustomerQuery: (String) -> Unit = {},
    val onCustomer: (CustomerLookup?) -> Unit = {},
    val onName: (String) -> Unit = {},
    val onPriority: (String) -> Unit = {},
    val onSave: () -> Unit = {},
    val onToggleRule: (PriceRule, Boolean) -> Unit = { _, _ -> }
)

@Composable
fun PricingScreen(
    navController: NavHostController,
    viewModel: PricingViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    PricingContent(
        state = state,
        actions = PricingActions(
            onBack = { navController.popBackStack() },
            onVariant = viewModel::onVariantChange,
            onRuleType = viewModel::onRuleTypeChange,
            onDiscountType = viewModel::onDiscountTypeChange,
            onValue = viewModel::onValueChange,
            onMinimumQuantity = viewModel::onMinimumQuantityChange,
            onCustomerQuery = viewModel::onCustomerQueryChange,
            onCustomer = viewModel::onCustomerSelected,
            onName = viewModel::onNameChange,
            onPriority = viewModel::onPriorityChange,
            onSave = viewModel::saveRule,
            onToggleRule = viewModel::setRuleActive
        )
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PricingContent(state: PricingUiState, actions: PricingActions) {
    var showMore by rememberSaveable { mutableStateOf(false) }
    val product = state.product
    val value = state.valueText.toDoubleOrNull()

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            "Ofertas",
            subtitle = product?.let { "${it.name} · normal ${formatMoney(state.basePrice)}" },
            onBack = actions.onBack
        )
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
            state.rules.forEach { rule ->
                SwitchRow(
                    title = rule.name,
                    subtitle = describeRule(rule),
                    checked = rule.isActive,
                    onCheckedChange = { actions.onToggleRule(rule, it) },
                    icon = Icons.Filled.LocalOffer,
                    tone = if (rule.isActive) Tone.Green else Tone.Gray
                )
            }

            SectionTitle("Nueva oferta")
            if (product != null && product.variants.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ChoicePill(state.selectedVariantId == null, "Todas las medidas", { actions.onVariant(null) }, minHeight = 44.dp)
                    product.variants.forEach { variant ->
                        ChoicePill(state.selectedVariantId == variant.id, variant.bulbTypeName, { actions.onVariant(variant.id) }, minHeight = 44.dp)
                    }
                }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                RULE_TYPES.forEach { (type, label) ->
                    ChoicePill(state.ruleType == type, label, { actions.onRuleType(type) }, minHeight = 44.dp)
                }
            }
            if (state.ruleType == "Customer") CustomerChooser(state, actions)
            if (state.ruleType == "Quantity") {
                SectionTitle("¿A partir de cuántos?")
                NumberStepper(
                    value = state.minimumQuantity.toString(),
                    onValueChange = { text -> text.toIntOrNull()?.takeIf { it >= 2 }?.let(actions.onMinimumQuantity) },
                    onMinus = { actions.onMinimumQuantity(state.minimumQuantity - 1) },
                    onPlus = { actions.onMinimumQuantity(state.minimumQuantity + 1) },
                    label = "Focos",
                    canMinus = state.minimumQuantity > 2
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                BigOption(state.discountType == "FixedPrice", Icons.Outlined.Payments, "Precio fijo", { actions.onDiscountType("FixedPrice") }, Modifier.weight(1f), minHeight = 96.dp)
                BigOption(state.discountType == "Percentage", Icons.Filled.Percent, "Por ciento", { actions.onDiscountType("Percentage") }, Modifier.weight(1f), minHeight = 96.dp)
                BigOption(state.discountType == "FixedAmount", Icons.Filled.Remove, "Pesos menos", { actions.onDiscountType("FixedAmount") }, Modifier.weight(1f), minHeight = 96.dp)
            }
            val step = if (state.discountType == "Percentage") 5.0 else 10.0
            val limit = if (state.discountType == "Percentage") 100.0 else 1_000_000.0
            // Al tocar menos o más sin número, se parte del precio normal (o de cero si es descuento).
            val from = value ?: if (state.discountType == "FixedPrice") state.basePrice else 0.0
            NumberStepper(
                value = state.valueText,
                onValueChange = actions.onValue,
                onMinus = { actions.onValue(ChargeMath.formatInput((from - step).coerceAtLeast(0.0))) },
                onPlus = { actions.onValue(ChargeMath.formatInput((from + step).coerceAtMost(limit))) },
                label = when (state.discountType) {
                    "Percentage" -> "Por ciento menos"
                    "FixedAmount" -> "Pesos menos"
                    else -> "Precio de oferta"
                },
                decimal = true,
                prefix = if (state.discountType == "Percentage") null else "$",
                suffix = if (state.discountType == "Percentage") "%" else null
            )
            if (value != null) {
                Text(
                    "El foco quedaría en ${formatMoney(offerPrice(state.basePrice, state.discountType, value))}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Tone.Green.content,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            state.margin?.let { MarginCard(it) }
            ExpandRow(
                text = "Más opciones",
                expanded = showMore,
                onClick = { showMore = !showMore },
                icon = if (showMore) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore
            )
            if (showMore) {
                BigField(value = state.name, onValueChange = actions.onName, label = "Nombre de la oferta (se pone solo)")
                BigField(
                    value = state.priorityText,
                    onValueChange = actions.onPriority,
                    label = "Prioridad",
                    supportingText = "Si dos ofertas aplican, gana la del número más alto.",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        }
        BottomDock {
            state.error?.let { NoticeCard(it, tone = Tone.Red) }
            state.message?.let { NoticeCard(it, tone = Tone.Green, icon = Icons.Filled.Check) }
            BigButton(
                if (value == null) "Falta de cuánto es" else "Guardar oferta",
                actions.onSave,
                icon = Icons.Filled.Check,
                enabled = value != null,
                loading = state.isSaving
            )
        }
    }
}

/** Cuánto deja la oferta frente al costo. Solo avisa: guardar siempre se puede. */
@Composable
private fun MarginCard(margin: PriceMargin) {
    val tone = marginTone(margin.status)
    SoftCard(color = tone.container, contentColor = tone.content, padding = 16.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(marginStatusText(margin.status), style = MaterialTheme.typography.titleSmall)
                Text(
                    marginPillText(margin.status, margin.marginPercent),
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
            margin.referenceCostMxn?.let { Pill("Costo ${formatMoney(it)}", tone = Tone.White) }
        }
        if (margin.message.isNotBlank()) {
            Text(margin.message, style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.padding(top = 6.dp))
        }
        margin.costSource?.let {
            Text("Costo de: $it", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun CustomerChooser(state: PricingUiState, actions: PricingActions) {
    val chosen = state.customer
    if (chosen != null) {
        ListCard(
            title = chosen.name,
            subtitle = chosen.phone,
            onClick = { actions.onCustomer(null) },
            leading = { InitialsTile(chosen.name, size = 44.dp) },
            trailing = { Pill("Cambiar") }
        )
        return
    }
    BigField(
        value = state.customerQuery,
        onValueChange = actions.onCustomerQuery,
        label = "¿Para qué cliente?",
        placeholder = "Nombre o teléfono",
        icon = Icons.Filled.Search
    )
    state.customerSuggestions.forEach { customer ->
        ListCard(
            title = customer.name,
            subtitle = customer.phone,
            onClick = { actions.onCustomer(customer) },
            leading = { InitialsTile(customer.name, size = 44.dp) }
        )
    }
}

private fun describeRule(rule: PriceRule): String {
    val type = RULE_TYPES.firstOrNull { it.first == rule.ruleType }?.second ?: rule.ruleType
    val what = when (rule.discountType) {
        "Percentage" -> "${ChargeMath.formatInput(rule.value)}% menos"
        "FixedAmount" -> "${formatMoney(rule.value)} menos"
        else -> "queda en ${formatMoney(rule.value)}"
    }
    return listOfNotNull(
        type,
        what,
        if (rule.ruleType == "Quantity") "desde ${rule.minimumQuantity}" else null,
        rule.variantName,
        rule.customerName,
        rule.marginPercent?.let { "deja ${formatPercent(it)}" }
            ?: if (rule.marginStatus == MarginStatus.NO_COST) "sin costo para calcular" else null
    ).joinToString(" · ")
}
