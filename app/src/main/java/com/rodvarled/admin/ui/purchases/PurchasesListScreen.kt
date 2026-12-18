package com.rodvarled.admin.ui.purchases

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.PurchaseStatus
import com.rodvarled.admin.data.remote.dto.PurchaseSummary
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.HeaderAction
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.navigation.Screen

@Composable
fun PurchasesListScreen(navController: NavHostController, viewModel: PurchasesListViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()

    LifecycleResumeEffect(Unit) {
        viewModel.reload()
        onPauseOrDispose { }
    }

    PurchasesListContent(
        state = state,
        onBack = { navController.popBackStack() },
        onFilter = viewModel::onFilterChange,
        onRefresh = viewModel::refresh,
        onOpen = { navController.navigate(Screen.PurchaseDetail.of(it)) },
        onNew = { navController.navigate(Screen.PurchaseForm.create()) },
        onSuppliers = { navController.navigate(Screen.Suppliers.route) }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PurchasesListContent(
    state: PurchasesListUiState,
    onBack: () -> Unit,
    onFilter: (String?) -> Unit,
    onRefresh: () -> Unit,
    onOpen: (Int) -> Unit,
    onNew: () -> Unit,
    onSuppliers: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader(
            "Compras",
            subtitle = "Lo que le compras a tus proveedores",
            onBack = onBack,
            trailing = { HeaderAction(Icons.Filled.Add, "Nueva", onNew, tone = Tone.Blue) }
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp)
        ) {
            PURCHASE_FILTERS.forEach { (label, status) ->
                ChoicePill(selected = state.filter == status, label = label, onClick = { onFilter(status) }, minHeight = 44.dp)
            }
        }

        PullToRefreshBox(
            isRefreshing = state.isLoading,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                item {
                    ListCard(
                        title = "Proveedores",
                        subtitle = "A quién le compras",
                        onClick = onSuppliers,
                        leading = { IconTile(Icons.Outlined.Storefront, tone = Tone.Gray, size = 46.dp) }
                    )
                }
                state.error?.let { error -> item { NoticeCard(error, tone = Tone.Red) } }
                if (!state.isLoading && state.error == null && state.filtered.isEmpty()) {
                    item {
                        val none = state.all.isEmpty()
                        EmptyState(
                            title = if (none) "Todavía no hay compras" else "No hay ninguna así",
                            subtitle = if (none) "Captura lo que pediste y cuánto pagaste: el sistema calcula lo que te cuesta cada foco."
                            else "Prueba con otro filtro.",
                            icon = Icons.Outlined.LocalShipping,
                            modifier = Modifier.fillParentMaxSize()
                        )
                    }
                }
                items(state.filtered, key = { it.id }) { purchase ->
                    PurchaseRow(purchase, onClick = { onOpen(purchase.id) }, modifier = Modifier.animateItem())
                }
            }
        }
    }
}

@Composable
private fun PurchaseRow(purchase: PurchaseSummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val dateText = if (purchase.status == PurchaseStatus.RECEIVED && purchase.receivedDate != null)
        "llegó ${formatLongDate(purchase.receivedDate)}" else formatLongDate(purchase.purchaseDate)
    ListCard(
        title = purchase.supplierName.ifBlank { "Proveedor" },
        subtitle = listOfNotNull(
            purchase.reference?.takeIf { it.isNotBlank() },
            dateText,
            "${purchase.pieces} ${if (purchase.pieces == 1) "pieza" else "piezas"}"
        ).joinToString(" · "),
        onClick = onClick,
        modifier = modifier,
        leading = { IconTile(Icons.Outlined.LocalShipping, tone = purchaseStatusTone(purchase.status), size = 48.dp) },
        trailing = {
            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Pill(purchaseStatusLabel(purchase.status), tone = purchaseStatusTone(purchase.status))
                Text(
                    formatCost(purchase.totalPaidMxn),
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }
    )
}
