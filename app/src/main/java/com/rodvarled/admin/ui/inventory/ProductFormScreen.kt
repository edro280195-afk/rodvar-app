package com.rodvarled.admin.ui.inventory

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.ProductCategory
import com.rodvarled.admin.data.remote.dto.SimpleLookup
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.ExpandRow
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.PhotoCaptureField
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.SwitchRow
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.theme.RodvarPrimary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

data class ProductFormActions(
    val onBack: () -> Unit = {},
    val onPhoto: (String) -> Unit = {},
    val onName: (String) -> Unit = {},
    val onCategory: (ProductCategory) -> Unit = {},
    val onPrice: (String) -> Unit = {},
    val onCost: (String) -> Unit = {},
    val onDescription: (String) -> Unit = {},
    val onSlug: (String) -> Unit = {},
    val onWarrantyMonths: (String) -> Unit = {},
    val onLumens: (String) -> Unit = {},
    val onColorTemperature: (String) -> Unit = {},
    val onWattage: (String) -> Unit = {},
    val onVoltage: (String) -> Unit = {},
    val onCooling: (String) -> Unit = {},
    val onChip: (String) -> Unit = {},
    val onAddPhoto: (String) -> Unit = {},
    val onSelectImage: (Int?) -> Unit = {},
    val onMakeImageMain: (Int) -> Unit = {},
    val onMoveImage: (Int, Int) -> Unit = { _, _ -> },
    val onRemoveImage: (Int) -> Unit = {},
    val onStock: (String) -> Unit = {},
    val onLowStock: (String) -> Unit = {},
    val onActive: (Boolean) -> Unit = {},
    val onAddVariant: (SimpleLookup) -> Unit = {},
    val onRemoveVariant: (Int) -> Unit = {},
    val onVariantStock: (Int, String) -> Unit = { _, _ -> },
    val onVariantCost: (Int, String) -> Unit = { _, _ -> },
    val onVariantThreshold: (Int, String) -> Unit = { _, _ -> },
    val onSave: () -> Unit = {}
)

@Composable
fun ProductFormScreen(
    productId: Int?,
    navController: NavHostController,
    viewModel: ProductFormViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var showDetails by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(productId) { productId?.let { viewModel.loadForEdit(it) } }
    LaunchedEffect(uiState.saved) { if (uiState.saved) navController.popBackStack() }

    ProductFormContent(
        uiState = uiState,
        showDetails = showDetails,
        onToggleDetails = { showDetails = !showDetails },
        actions = ProductFormActions(
            onBack = { navController.popBackStack() },
            onPhoto = viewModel::uploadImage,
            onName = viewModel::onNameChange,
            onCategory = viewModel::onCategorySelected,
            onPrice = viewModel::onPriceChange,
            onCost = viewModel::onCostChange,
            onDescription = viewModel::onDescriptionChange,
            onSlug = viewModel::onSlugChange,
            onWarrantyMonths = viewModel::onWarrantyMonthsChange,
            onLumens = viewModel::onLumensChange,
            onColorTemperature = viewModel::onColorTemperatureChange,
            onWattage = viewModel::onWattageChange,
            onVoltage = viewModel::onVoltageRangeChange,
            onCooling = viewModel::onCoolingSystemChange,
            onChip = viewModel::onChipChange,
            onAddPhoto = viewModel::addPhoto,
            onSelectImage = viewModel::selectImage,
            onMakeImageMain = viewModel::makeImageMain,
            onMoveImage = viewModel::moveImage,
            onRemoveImage = viewModel::removeImage,
            onStock = viewModel::onStockChange,
            onLowStock = viewModel::onLowStockThresholdChange,
            onActive = viewModel::onActiveChange,
            onAddVariant = viewModel::addVariant,
            onRemoveVariant = viewModel::removeVariant,
            onVariantStock = viewModel::updateVariantStock,
            onVariantCost = viewModel::updateVariantCost,
            onVariantThreshold = viewModel::updateVariantThreshold,
            onSave = viewModel::save
        )
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductFormContent(
    uiState: ProductFormUiState,
    showDetails: Boolean,
    onToggleDetails: () -> Unit,
    actions: ProductFormActions
) {
    val price = uiState.price.toDoubleOrNull()
    val cost = uiState.cost.toDoubleOrNull()

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(if (uiState.isEditMode) "Cambiar foco" else "Foco nuevo", onBack = actions.onBack)
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 4.dp)
        ) {
            val pendingPhoto = uiState.mainImageUrl?.takeIf { it.startsWith("data:") }
            PhotoCaptureField(
                label = if (uiState.isUploadingImage) "Subiendo foto…" else "Tomarle foto",
                base64Value = pendingPhoto,
                imageUrl = uiState.mainImageUrl?.takeUnless { it.startsWith("data:") },
                onValueChange = { it?.let(actions.onPhoto) },
                removable = false
            )
            if (uiState.productId != null) PhotosSection(uiState, actions)
            BigField(
                value = uiState.name,
                onValueChange = actions.onName,
                label = "¿Cómo se llama?",
                placeholder = "Ejemplo: LED Ultra H11",
                icon = Icons.Outlined.Lightbulb,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )
            SectionTitle("¿Para qué es?")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                uiState.categories.forEach { category ->
                    ChoicePill(uiState.selectedCategory?.id == category.id, category.name, { actions.onCategory(category) })
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                NumberField(uiState.price, actions.onPrice, "Lo vendes en", Modifier.weight(1f), money = true)
                NumberField(uiState.cost, actions.onCost, "Te cuesta", Modifier.weight(1f), money = true)
            }
            if (price != null && cost != null && price > 0.0) {
                val profit = price - cost
                Pill(
                    if (profit >= 0) "Ganas ${formatMoney(profit)} en cada uno" else "Pierdes ${formatMoney(-profit)} en cada uno",
                    tone = if (profit >= 0) Tone.Green else Tone.Red,
                    icon = Icons.Outlined.Payments,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                )
            }
            // A la vista y no escondido: los productos nuevos nacen apagados y aquí se activan al ponerles precio.
            SwitchRow(
                title = "A la venta",
                subtitle = "Apagado, no sale en tu página ni al cotizar o instalar",
                checked = uiState.isActive,
                onCheckedChange = actions.onActive
            )

            ExpandRow(
                text = "Más detalles",
                expanded = showDetails,
                onClick = onToggleDetails,
                icon = if (showDetails) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore
            )
            if (showDetails) ProductDetailsFields(uiState, actions)
        }
        BottomDock {
            uiState.error?.let { NoticeCard(it, tone = Tone.Red) }
            val missing = when {
                uiState.name.isBlank() -> "Falta el nombre"
                uiState.selectedCategory == null -> "Falta para qué es"
                price == null -> "Falta en cuánto lo vendes"
                cost == null -> "Falta cuánto te cuesta"
                else -> null
            }
            BigButton(
                missing ?: if (uiState.isEditMode) "Guardar cambios" else "Guardar foco",
                actions.onSave,
                icon = Icons.Filled.Check,
                enabled = missing == null && !uiState.isLoading,
                loading = uiState.isSaving
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProductDetailsFields(uiState: ProductFormUiState, actions: ProductFormActions) {
    BigField(
        value = uiState.description,
        onValueChange = actions.onDescription,
        label = "Descripción",
        placeholder = "Para qué carros, qué trae",
        icon = Icons.Outlined.Description,
        singleLine = false
    )
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        NumberField(uiState.warrantyMonths, actions.onWarrantyMonths, "Meses de garantía", Modifier.weight(1f))
        NumberField(uiState.lumens, actions.onLumens, "Lúmenes", Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        NumberField(uiState.colorTemperature, actions.onColorTemperature, "Color (K)", Modifier.weight(1f))
        NumberField(uiState.wattage, actions.onWattage, "Watts", Modifier.weight(1f))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        BigField(value = uiState.voltageRange, onValueChange = actions.onVoltage, label = "Voltaje", modifier = Modifier.weight(1f))
        BigField(value = uiState.coolingSystem, onValueChange = actions.onCooling, label = "Enfriamiento", modifier = Modifier.weight(1f))
    }
    BigField(
        value = uiState.chip,
        onValueChange = actions.onChip,
        label = "Chip de los LED (solo para ti)",
        placeholder = "Ejemplo: CSP7535",
        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Characters)
    )
    BigField(value = uiState.slug, onValueChange = actions.onSlug, label = "Dirección en tu página (se pone sola)")

    SectionTitle("Cuántos hay")
    if (uiState.variants.isEmpty()) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NumberField(uiState.stock, actions.onStock, "Tienes", Modifier.weight(1f))
            NumberField(uiState.lowStockThreshold, actions.onLowStock, "Avisar al llegar a", Modifier.weight(1f))
        }
    }
    uiState.variants.forEach { variant ->
        SoftCard(padding = 14.dp, radius = 24.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    variant.bulbTypeName,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { actions.onRemoveVariant(variant.bulbTypeId) }) {
                    Icon(Icons.Filled.Close, contentDescription = "Quitar la medida ${variant.bulbTypeName}", tint = Tone.Red.content)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberField(variant.stock, { actions.onVariantStock(variant.bulbTypeId, it) }, "Tienes", Modifier.weight(1f))
                NumberField(variant.costOverride, { actions.onVariantCost(variant.bulbTypeId, it) }, "Cuesta", Modifier.weight(1f), money = true)
                NumberField(variant.lowStockThreshold, { actions.onVariantThreshold(variant.bulbTypeId, it) }, "Avisar", Modifier.weight(1f))
            }
        }
    }
    val available = uiState.bulbTypes.filter { type -> uiState.variants.none { it.bulbTypeId == type.id } }
    if (available.isNotEmpty()) {
        Text("¿Viene en varias medidas? Tócalas para agregarlas.", style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            available.forEach { type -> ChoicePill(false, type.name, { actions.onAddVariant(type) }, minHeight = 44.dp) }
        }
    }
}

/** Fotos extra del foco: se ven en fila, se toca una para hacerla principal, moverla o quitarla. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PhotosSection(uiState: ProductFormUiState, actions: ProductFormActions) {
    var confirmRemove by remember { mutableStateOf<Int?>(null) }
    val shape = RoundedCornerShape(18.dp)

    SectionTitle("Más fotos")
    if (uiState.images.isEmpty()) {
        Text("Agrega fotos desde otros ángulos para tu página.", style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary)
    } else {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            itemsIndexed(uiState.images, key = { _, image -> image.id }) { index, image ->
                val selected = uiState.selectedImageId == image.id
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .clip(shape)
                        .border(if (selected) 3.dp else 0.dp, if (selected) RodvarPrimary else androidx.compose.ui.graphics.Color.Transparent, shape)
                        .clickable { actions.onSelectImage(if (selected) null else image.id) }
                ) {
                    ProductPhoto(image.imageUrl, Modifier.fillMaxSize(), radius = 18.dp)
                    Pill("${index + 1}", modifier = Modifier.align(Alignment.TopStart).padding(4.dp))
                }
            }
        }
        val selectedIndex = uiState.images.indexOfFirst { it.id == uiState.selectedImageId }
        if (selectedIndex >= 0) {
            val image = uiState.images[selectedIndex]
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChoicePill(false, "Hacerla la principal", { actions.onMakeImageMain(image.id) }, icon = Icons.Filled.Star, minHeight = 44.dp)
                if (selectedIndex > 0) {
                    ChoicePill(false, "Antes", { actions.onMoveImage(image.id, -1) }, icon = Icons.AutoMirrored.Filled.ArrowBack, minHeight = 44.dp)
                }
                if (selectedIndex < uiState.images.lastIndex) {
                    ChoicePill(false, "Después", { actions.onMoveImage(image.id, 1) }, icon = Icons.AutoMirrored.Filled.ArrowForward, minHeight = 44.dp)
                }
                ChoicePill(false, "Quitar", { confirmRemove = image.id }, icon = Icons.Outlined.Delete, minHeight = 44.dp)
            }
        }
    }
    PhotoCaptureField(
        label = if (uiState.isUpdatingImages) "Subiendo foto…" else "Agregar otra foto",
        base64Value = null,
        onValueChange = { it?.let(actions.onAddPhoto) },
        height = 96.dp,
        removable = false
    )

    confirmRemove?.let { imageId ->
        ConfirmDialog(
            title = "¿Quitar esta foto?",
            message = "Deja de salir en la página de este foco.",
            confirmLabel = "Quitar",
            isDanger = true,
            onConfirm = {
                actions.onRemoveImage(imageId)
                confirmRemove = null
            },
            onDismiss = { confirmRemove = null }
        )
    }
}

@Composable
private fun NumberField(value: String, onValueChange: (String) -> Unit, label: String, modifier: Modifier = Modifier, money: Boolean = false) {
    BigField(
        value = value,
        onValueChange = { text -> onValueChange(text.filter { it.isDigit() || (money && it == '.') }) },
        label = label,
        prefix = if (money) "$" else null,
        keyboardOptions = KeyboardOptions(keyboardType = if (money) KeyboardType.Decimal else KeyboardType.Number),
        modifier = modifier
    )
}
