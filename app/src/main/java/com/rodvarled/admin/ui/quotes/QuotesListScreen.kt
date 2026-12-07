package com.rodvarled.admin.ui.quotes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.navigation.Screen

@Composable
fun QuotesListScreen(navController: NavHostController, viewModel: QuotesListViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.refresh()
        onPauseOrDispose { }
    }
    QuotesListContent(
        uiState = uiState,
        onBack = { navController.popBackStack() },
        onQuery = viewModel::onQueryChange,
        onFilter = viewModel::onFilterChange,
        onRefresh = viewModel::refresh,
        onOpen = { navController.navigate(Screen.QuoteDetail.of(it)) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuotesListContent(
    uiState: QuotesListUiState,
    onBack: () -> Unit,
    onQuery: (String) -> Unit,
    onFilter: (QuoteStatus?) -> Unit,
    onRefresh: () -> Unit,
    onOpen: (Int) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Cotizaciones", subtitle = "Precios que has mandado", onBack = onBack)

        if (uiState.all.isNotEmpty()) {
            BigField(
                value = uiState.query,
                onValueChange = onQuery,
                label = "Buscar",
                placeholder = "Nombre o folio",
                icon = Icons.Filled.Search,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
            ) {
                item { ChoicePill(uiState.filter == null, "Todas", { onFilter(null) }, minHeight = 44.dp) }
                items(uiState.filters) { status ->
                    ChoicePill(uiState.filter == status, status.filterLabel, { onFilter(status) }, minHeight = 44.dp)
                }
            }
        }

        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth().navigationBarsPadding()
        ) {
            when {
                uiState.error != null && uiState.all.isEmpty() ->
                    ErrorState(uiState.error, onRetry = onRefresh, modifier = Modifier.fillMaxSize())
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    uiState.error?.let { item { NoticeCard(it, tone = Tone.Red) } }
                    if (!uiState.isLoading && uiState.filtered.isEmpty()) {
                        item {
                            EmptyState(
                                title = if (uiState.all.isEmpty()) "Todavía no hay cotizaciones" else "Ninguna así",
                                subtitle = if (uiState.all.isEmpty()) "Las que mandes aparecen aquí." else "Prueba con otro filtro.",
                                icon = Icons.Outlined.RequestQuote,
                                modifier = Modifier.fillParentMaxSize()
                            )
                        }
                    }
                    items(uiState.filtered, key = { it.id }) { quote ->
                        val status = quoteStatus(quote.status)
                        ListCard(
                            title = quote.customerName,
                            subtitle = quote.folio,
                            onClick = { onOpen(quote.id) },
                            modifier = Modifier.animateItem(),
                            leading = { IconTile(status.icon, tone = status.tone, size = 46.dp) },
                            trailing = {
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                    Text(formatMoney(quote.total), style = MaterialTheme.typography.headlineSmall)
                                    Pill(status.word, tone = status.tone)
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
