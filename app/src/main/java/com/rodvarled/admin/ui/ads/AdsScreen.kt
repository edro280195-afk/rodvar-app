package com.rodvarled.admin.ui.ads

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.rodvarled.admin.data.remote.dto.AdContentSummary
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.strategy.severityTone
import com.rodvarled.admin.ui.theme.RodvarSurfaceVariant
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

@Composable
fun AdsScreen(navController: NavHostController, viewModel: AdsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    // Al regresar del editor la lista se pone al día.
    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }
    AdsContent(
        state = state,
        onBack = { navController.popBackStack() },
        onRefresh = viewModel::load,
        onFilter = viewModel::setFilter,
        onNew = { navController.navigate(Screen.AdEditor.create()) },
        onSuggestions = { navController.navigate(Screen.AdSuggestions.route) },
        onOpen = { navController.navigate(Screen.AdEditor.edit(it.id)) }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdsContent(
    state: AdsUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onFilter: (AdFilter) -> Unit,
    onNew: () -> Unit,
    onSuggestions: () -> Unit,
    onOpen: (AdContentSummary) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader("Publicidad", subtitle = "Textos y fotos listos para publicar", onBack = onBack)
        when {
            state.isLoading && state.loaded.isEmpty() && state.error == null -> FullScreenLoading()
            state.error != null && state.loaded.isEmpty() -> ErrorState(state.error, onRetry = onRefresh)
            else -> PullToRefreshBox(isRefreshing = state.isLoading, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            BigButton("Nueva pieza", onNew, modifier = Modifier.weight(1f), icon = Icons.Filled.Add, style = BigButtonStyle.Primary, height = 52.dp)
                            BigButton("Qué anunciar", onSuggestions, modifier = Modifier.weight(1f), icon = Icons.Outlined.Lightbulb, style = BigButtonStyle.Soft, height = 52.dp)
                        }
                    }
                    item {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AdFilter.entries.forEach { filter ->
                                val count = state.countOf(filter)
                                ChoicePill(
                                    selected = state.filter == filter,
                                    label = if (count != null) "${filter.label} ($count)" else filter.label,
                                    onClick = { onFilter(filter) },
                                    minHeight = 44.dp
                                )
                            }
                        }
                    }
                    if (state.items.isEmpty()) {
                        item {
                            EmptyState(
                                title = if (state.filter == AdFilter.ACTIVE) "Todavía no hay piezas" else "Nada en ${state.filter.label.lowercase()}",
                                subtitle = if (state.filter == AdFilter.ACTIVE) "Crea una a partir de un producto, una oferta o un combo, o mira qué conviene anunciar." else null,
                                icon = Icons.Outlined.Campaign,
                                modifier = Modifier.padding(vertical = 24.dp)
                            )
                        }
                    } else {
                        items(state.items, key = { it.id }) { item -> AdCard(item, onClick = { onOpen(item) }) }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdCard(item: AdContentSummary, onClick: () -> Unit) {
    SoftCard(onClick = onClick, padding = 14.dp, radius = 24.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
            Box(
                modifier = Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)).background(RodvarSurfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (item.thumbnailUrl != null) {
                    AsyncImage(model = item.thumbnailUrl, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Icon(Icons.Outlined.Campaign, contentDescription = null, tint = RodvarTextSecondary)
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Text(
                    item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    listOfNotNull(kindLabel(item.kind), item.channel, item.linkName).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall,
                    color = RodvarTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.snippet.isNotBlank()) {
                    Text(item.snippet, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill(item.status, tone = statusTone(item.status))
                    item.publishedOn?.let { Pill(formatLongDate(it), tone = Tone.Gray) }
                    if (item.mediaCount > 0) Pill(if (item.mediaCount == 1) "1 foto" else "${item.mediaCount} fotos", tone = Tone.Gray)
                    if (item.warningCount > 0) {
                        Pill(warningsText(item.warningCount), tone = severityTone(item.topSeverity), icon = Icons.Outlined.Warning)
                    }
                }
            }
        }
    }
}
