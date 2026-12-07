package com.rodvarled.admin.ui.warranties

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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Draw
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.WarrantySummary
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.navigation.Screen

fun warrantyIcon(state: WarrantyState): ImageVector = when (state) {
    WarrantyState.Voided -> Icons.Outlined.Close
    WarrantyState.Expired -> Icons.Outlined.Schedule
    WarrantyState.Unsigned -> Icons.Outlined.Draw
    WarrantyState.Signed -> Icons.Outlined.VerifiedUser
}

@Composable
fun WarrantiesListScreen(navController: NavHostController, viewModel: WarrantiesListViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()

    LifecycleResumeEffect(Unit) {
        viewModel.reload()
        onPauseOrDispose { }
    }

    WarrantiesListContent(
        uiState = uiState,
        onBack = { navController.popBackStack() },
        onQueryChange = viewModel::onQueryChange,
        onFilterChange = viewModel::onFilterChange,
        onRefresh = viewModel::refresh,
        onOpen = { navController.navigate(Screen.WarrantyDetail.of(it)) }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WarrantiesListContent(
    uiState: WarrantiesListUiState,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterChange: (WarrantyState?) -> Unit,
    onRefresh: () -> Unit,
    onOpen: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader("Garantías", onBack = onBack)
        BigField(
            value = uiState.query,
            onValueChange = onQueryChange,
            label = "Buscar",
            placeholder = "Nombre, teléfono o folio",
            icon = Icons.Filled.Search,
            modifier = Modifier.padding(horizontal = 20.dp)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 12.dp)
        ) {
            WARRANTY_FILTERS.forEach { (label, state) ->
                ChoicePill(selected = uiState.filter == state, label = label, onClick = { onFilterChange(state) }, minHeight = 44.dp)
            }
        }

        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                uiState.error?.let { error -> item { NoticeCard(error, tone = Tone.Red) } }
                if (!uiState.isLoading && uiState.error == null && uiState.filtered.isEmpty()) {
                    item {
                        val none = uiState.all.isEmpty()
                        EmptyState(
                            title = if (none) "Todavía no hay garantías" else "No hay ninguna así",
                            subtitle = if (none) "Se hacen solas al cobrar un trabajo." else "Prueba con otro filtro o nombre.",
                            icon = Icons.Outlined.VerifiedUser,
                            modifier = Modifier.fillParentMaxSize()
                        )
                    }
                }
                items(uiState.filtered, key = { it.id }) { warranty ->
                    WarrantyRow(warranty, onClick = { onOpen(warranty.id) }, modifier = Modifier.animateItem())
                }
            }
        }
    }
}

@Composable
private fun WarrantyRow(warranty: WarrantySummary, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val state = warrantyState(warranty.isActive, warranty.isSigned, warranty.warrantyEnd)
    val until = if (state == WarrantyState.Expired) "venció" else "hasta"
    ListCard(
        title = warranty.customerName,
        subtitle = "${warranty.folio} · $until ${formatLongDate(warranty.warrantyEnd)}",
        onClick = onClick,
        modifier = modifier,
        leading = { IconTile(warrantyIcon(state), tone = state.tone, size = 48.dp) },
        trailing = { Pill(state.label, tone = state.tone) }
    )
}
