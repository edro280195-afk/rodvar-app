package com.rodvarled.admin.ui.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.HeaderAction
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarPrimary
import com.rodvarled.admin.ui.theme.RodvarSurfaceVariant
import com.rodvarled.admin.ui.theme.RodvarTextPrimary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary
import kotlinx.coroutines.launch

data class InventoryListActions(
    val onQueryChange: (String) -> Unit = {},
    val onShowAll: () -> Unit = {},
    val onShowLowStock: () -> Unit = {},
    val onShowInactive: () -> Unit = {},
    val onCategory: (Int) -> Unit = {},
    val onRefresh: () -> Unit = {},
    val onOpen: (Int) -> Unit = {},
    val onRemoveOne: (ProductDetail) -> Unit = {},
    val onAddMore: (Int) -> Unit = {},
    val onReceive: () -> Unit = {},
    val onNew: () -> Unit = {}
)

@Composable
fun InventoryListScreen(navController: NavHostController, viewModel: InventoryListViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LifecycleResumeEffect(Unit) {
        viewModel.reload()
        onPauseOrDispose { }
    }
    LaunchedEffect(uiState.snackbarMessage) {
        val message = uiState.snackbarMessage ?: return@LaunchedEffect
        val undoId = uiState.undoProductId
        viewModel.consumeSnackbar()
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = message,
                actionLabel = undoId?.let { "Deshacer" },
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && undoId != null) viewModel.undoRemove(undoId)
        }
    }

    InventoryListContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        actions = InventoryListActions(
            onQueryChange = viewModel::onQueryChange,
            onShowAll = viewModel::showAll,
            onShowLowStock = viewModel::showLowStock,
            onShowInactive = viewModel::showInactive,
            onCategory = viewModel::onCategorySelected,
            onRefresh = viewModel::refresh,
            onOpen = { navController.navigate(Screen.ProductDetail.of(it)) },
            onRemoveOne = viewModel::removeOne,
            // Sumar piezas es dar entrada a mercancía: va a la pantalla que guarda costo y etiquetas.
            onAddMore = { navController.navigate(Screen.ReceiveStock.create(it)) },
            onReceive = { navController.navigate(Screen.ReceiveStock.create()) },
            onNew = { navController.navigate(Screen.ProductForm.create()) }
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InventoryListContent(
    uiState: InventoryListUiState,
    actions: InventoryListActions,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() }
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Mis focos", trailing = { HeaderAction(Icons.Filled.Add, "Nuevo", actions.onNew) })
        BigField(
            value = uiState.query,
            onValueChange = actions.onQueryChange,
            label = "Buscar",
            placeholder = "Nombre o medida",
            icon = Icons.Filled.Search,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp)
        ) {
            item {
                ChoicePill(uiState.selectedCategoryId == null && !uiState.onlyLowStock && !uiState.onlyInactive, "Todos", actions.onShowAll, minHeight = 44.dp)
            }
            item {
                val count = uiState.lowStockCount
                ChoicePill(uiState.onlyLowStock, if (count > 0) "Se acaban ($count)" else "Se acaban", actions.onShowLowStock, minHeight = 44.dp)
            }
            if (uiState.inactiveCount > 0) {
                item {
                    ChoicePill(uiState.onlyInactive, "Sin activar (${uiState.inactiveCount})", actions.onShowInactive, minHeight = 44.dp)
                }
            }
            items(uiState.categories, key = { it.id }) { category ->
                ChoicePill(uiState.selectedCategoryId == category.id, category.name, { actions.onCategory(category.id) }, minHeight = 44.dp)
            }
        }

        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = actions.onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                uiState.error?.let { error ->
                    item(span = { GridItemSpan(maxLineSpan) }) { NoticeCard(error, tone = Tone.Red) }
                }
                // Si no se pudo cargar nada, no se dice que no hay focos.
                if (!uiState.isLoading && uiState.filtered.isEmpty() && (uiState.error == null || uiState.all.isNotEmpty())) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        val none = uiState.all.isEmpty()
                        EmptyState(
                            title = if (none) "Todavía no hay focos" else "No encontré ninguno",
                            subtitle = if (none) "Agrega el primero con «Nuevo»." else "Prueba con otro filtro o nombre.",
                            icon = Icons.Filled.Inventory2,
                            modifier = Modifier.fillMaxWidth().height(320.dp)
                        )
                    }
                }
                items(uiState.filtered, key = { it.id }) { product ->
                    ProductTile(product, actions, Modifier.animateItem())
                }
            }
        }

        SnackbarHost(snackbarHostState)
        BottomDock {
            BigButton("Llegó mercancía", actions.onReceive, icon = Icons.Filled.Inventory2, height = 60.dp)
        }
    }
}

@Composable
private fun ProductTile(product: ProductDetail, actions: InventoryListActions, modifier: Modifier = Modifier) {
    val stock = product.effectiveStock()
    val running = stock <= 0 || product.isLowStock()
    SoftCard(modifier = modifier.alpha(if (product.isActive) 1f else 0.72f), onClick = { actions.onOpen(product.id) }, padding = 10.dp, radius = 26.dp) {
        ProductPhoto(product.mainImageUrl, Modifier.fillMaxWidth().height(84.dp))
        Text(
            product.name,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 8.dp)
        )
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(formatMoney(product.promotionPrice ?: product.price), style = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp))
            if (product.promotionPrice != null) Pill("Oferta", tone = Tone.Green)
        }
        if (!product.isActive) {
            // Los productos nuevos nacen sin precio y apagados: aquí se ve qué les falta para salir a la venta.
            Pill(if (product.price <= 0.0) "Sin precio · sin activar" else "Sin activar", tone = Tone.Amber, modifier = Modifier.padding(top = 4.dp))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
        ) {
            val count: @Composable (Modifier) -> Unit = { countModifier ->
                Text(
                    stock.toString(),
                    style = MaterialTheme.typography.headlineMedium.copy(fontSize = 26.sp),
                    color = if (running) Tone.Red.content else RodvarTextPrimary,
                    textAlign = TextAlign.Center,
                    modifier = countModifier
                )
            }
            if (product.variants.isEmpty()) {
                MiniButton(Icons.Filled.Remove, "Quitar uno", Tone.Blue.container, Tone.Blue.content, stock > 0) { actions.onRemoveOne(product) }
                count(Modifier.weight(1f))
                MiniButton(Icons.Filled.Add, "Llegaron más", RodvarPrimary, Color.White, true) { actions.onAddMore(product.id) }
            } else {
                // Con varias medidas hay que escoger cuál: eso se hace dentro del foco.
                count(Modifier.padding(start = 6.dp))
                Surface(
                    onClick = { actions.onOpen(product.id) },
                    shape = RoundedCornerShape(15.dp),
                    color = Tone.Blue.container,
                    contentColor = Tone.Blue.content,
                    modifier = Modifier.heightIn(min = 44.dp)
                ) {
                    Text(
                        "${product.variants.size} medidas",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 13.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniButton(icon: ImageVector, label: String, container: Color, content: Color, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(15.dp),
        color = if (enabled) container else RodvarSurfaceVariant,
        contentColor = if (enabled) content else RodvarTextSecondary,
        modifier = Modifier.size(44.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(22.dp))
        }
    }
}
