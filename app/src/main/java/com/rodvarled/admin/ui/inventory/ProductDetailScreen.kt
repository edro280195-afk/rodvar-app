package com.rodvarled.admin.ui.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.data.remote.dto.StockMovement
import com.rodvarled.admin.ui.components.ActionTile
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.HeaderAction
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarLed
import com.rodvarled.admin.ui.theme.RodvarNight
import kotlinx.coroutines.launch

data class ProductDetailActions(
    val onBack: () -> Unit = {},
    val onRetry: () -> Unit = {},
    val onEdit: () -> Unit = {},
    /** Recibe el tipo de foco cuando se toca una medida en particular. */
    val onCorrect: (Int?) -> Unit = {},
    val onLabels: () -> Unit = {},
    val onOffers: () -> Unit = {},
    val onReceive: () -> Unit = {},
    val onStopSelling: () -> Unit = {}
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductDetailScreen(
    productId: Int,
    navController: NavHostController,
    viewModel: ProductDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var correcting by remember { mutableStateOf(false) }
    var correctingBulbTypeId by remember { mutableStateOf<Int?>(null) }
    var confirmStop by remember { mutableStateOf(false) }

    // Al volver de editar o de recibir mercancía se traen los datos nuevos.
    LifecycleResumeEffect(productId) {
        viewModel.load()
        onPauseOrDispose { }
    }
    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let { scope.launch { snackbarHostState.showSnackbar(it) }; viewModel.consumeSnackbar() }
    }
    LaunchedEffect(uiState.deactivated) { if (uiState.deactivated) navController.popBackStack() }

    ProductDetailContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        actions = ProductDetailActions(
            onBack = { navController.popBackStack() },
            onRetry = viewModel::load,
            onEdit = { navController.navigate(Screen.ProductForm.edit(productId)) },
            onCorrect = { correctingBulbTypeId = it; correcting = true },
            onLabels = { navController.navigate(Screen.InventoryLabels.of(productId)) },
            onOffers = { navController.navigate(Screen.Pricing.of(productId)) },
            onReceive = { navController.navigate(Screen.ReceiveStock.create(productId)) },
            onStopSelling = { confirmStop = true }
        )
    )

    val product = uiState.product
    if (correcting && product != null) {
        ModalBottomSheet(
            onDismissRequest = { correcting = false },
            containerColor = RodvarBackground,
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            CorrectStockSheetContent(
                product = product,
                initialBulbTypeId = correctingBulbTypeId,
                onApply = { bulbTypeId, delta, reason, note ->
                    viewModel.adjust(bulbTypeId, delta, reason, note)
                    correcting = false
                }
            )
        }
    }

    if (confirmStop) {
        ConfirmDialog(
            title = "¿Dejar de venderlo?",
            message = "Ya no va a salir para cobrar ni en tu catálogo.",
            confirmLabel = "Dejar de vender",
            isDanger = true,
            onConfirm = { confirmStop = false; viewModel.deactivate() },
            onDismiss = { confirmStop = false }
        )
    }
}

@Composable
fun ProductDetailContent(
    uiState: ProductDetailUiState,
    actions: ProductDetailActions,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    val product = uiState.product
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader(
            title = product?.name ?: "Foco",
            subtitle = product?.let {
                listOfNotNull(it.categoryName.ifBlank { null }, it.bulbTypeName?.let { name -> "Medida $name" })
                    .joinToString(" · ").ifBlank { null }
            },
            onBack = actions.onBack,
            trailing = { if (product != null) HeaderAction(Icons.Filled.Edit, "Editar", actions.onEdit) }
        )
        when {
            product == null && uiState.isLoading -> FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            product == null -> ErrorState(
                uiState.error ?: "No pude abrir este foco.",
                onRetry = actions.onRetry,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            else -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    StockHero(product)
                    if (!product.isActive) NoticeCard("Este foco ya no está a la venta.", tone = Tone.Gray)
                    if (product.isLowStock()) NoticeCard("Se está acabando.")

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ActionTile(Icons.Filled.Check, "Corregir", { actions.onCorrect(null) }, Modifier.weight(1f), enabled = !uiState.actionInProgress)
                        ActionTile(Icons.Filled.Print, "Etiquetas", actions.onLabels, Modifier.weight(1f))
                        ActionTile(Icons.Filled.LocalOffer, "Ofertas", actions.onOffers, Modifier.weight(1f))
                    }

                    if (product.variants.isNotEmpty()) {
                        SectionTitle("Por medida")
                        product.variants.forEach { variant ->
                            val low = variant.stock <= 0 || (variant.lowStockThreshold != null && variant.stock <= variant.lowStockThreshold)
                            ListCard(
                                title = variant.bulbTypeName,
                                subtitle = "Quedan ${variant.stock}" + if (low) " · se está acabando" else "",
                                onClick = { actions.onCorrect(variant.bulbTypeId) },
                                leading = { IconTile(Icons.Filled.Inventory2, tone = if (low) Tone.Amber else Tone.Blue, size = 42.dp) },
                                trailing = { Pill("Corregir") }
                            )
                        }
                    }

                    if (uiState.movements.isNotEmpty()) {
                        SectionTitle("Lo último que pasó")
                        uiState.movements.take(15).forEach { MovementRow(it) }
                    }

                    if (product.isActive) {
                        BigButton("Dejar de vender este foco", actions.onStopSelling, style = BigButtonStyle.GhostDanger, enabled = !uiState.actionInProgress, height = 48.dp)
                    }
                }
                SnackbarHost(snackbarHostState)
                BottomDock {
                    BigButton("Llegaron más", actions.onReceive, icon = Icons.Filled.Inventory2)
                }
            }
        }
    }
}

@Composable
private fun StockHero(product: ProductDetail) {
    SoftCard(color = RodvarNight, contentColor = Color.White, padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            ProductPhoto(product.mainImageUrl, Modifier.size(110.dp), iconSize = 56.dp, radius = 24.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text("Te quedan", style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = RodvarLed)
                Text(product.effectiveStock().toString(), style = MaterialTheme.typography.displayMedium.copy(fontSize = 56.sp, lineHeight = 58.sp))
                val offer = product.promotionPrice
                Text(
                    if (offer == null) "Los vendes en ${formatMoney(product.price)}"
                    else "En oferta: ${formatMoney(offer)} (normal ${formatMoney(product.price)})",
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFFB9C6EA)
                )
                Text("${product.warrantyMonths} meses de garantía", style = MaterialTheme.typography.bodySmall, color = Color(0xFFB9C6EA))
            }
        }
    }
}

private fun movementLook(reason: String, delta: Int): Pair<String, ImageVector> = when (reason) {
    "Compra" -> "Llegó mercancía" to Icons.Filled.Inventory2
    "Instalacion" -> "Se instaló" to Icons.Outlined.Payments
    "Garantia" -> "Cambio por garantía" to Icons.Outlined.VerifiedUser
    "Merma" -> "Se rompió" to Icons.Outlined.Close
    "Devolucion" -> "Devolución" to Icons.Outlined.Replay
    "Conteo" -> "Lo conté" to Icons.Filled.Check
    "Ajuste" -> (if (delta > 0) "Entraron (ajuste)" else "Salieron (ajuste)") to Icons.Filled.Check
    else -> reason to Icons.Filled.Check
}

@Composable
private fun MovementRow(movement: StockMovement) {
    val (label, icon) = movementLook(movement.reason, movement.delta)
    val tone = if (movement.delta > 0) Tone.Green else Tone.Red
    val subtitle = listOfNotNull(
        movement.createdAt?.let { formatLongDate(it) },
        movement.bulbTypeName,
        movement.note?.takeIf { it.isNotBlank() }
    ).joinToString(" · ")
    ListCard(
        title = label,
        subtitle = subtitle,
        leading = { IconTile(icon, tone = tone, size = 42.dp) },
        trailing = { Pill((if (movement.delta > 0) "+" else "") + movement.delta, tone = tone) }
    )
}
