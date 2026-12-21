package com.rodvarled.admin.ui.ads

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.AdAvoid
import com.rodvarled.admin.data.remote.dto.AdSuggestion
import com.rodvarled.admin.data.remote.dto.AdSuggestions
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.costing.formatPercent
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

@Composable
fun AdSuggestionsScreen(navController: NavHostController, viewModel: AdSuggestionsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }
    AdSuggestionsContent(
        state = state,
        onBack = { navController.popBackStack() },
        onRefresh = viewModel::load,
        onCreate = { suggestion ->
            navController.navigate(Screen.AdEditor.from(suggestion.kind, suggestion.productId, suggestion.comboId, suggestion.priceRuleId))
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdSuggestionsContent(
    state: AdSuggestionsUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onCreate: (AdSuggestion) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader("Qué conviene anunciar", subtitle = "Con la razón de cada una", onBack = onBack)
        val data = state.data
        when {
            state.isLoading && data == null -> FullScreenLoading()
            data == null -> ErrorState(state.error ?: "No se pudo cargar.", onRetry = onRefresh)
            else -> PullToRefreshBox(isRefreshing = state.isLoading, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                SuggestionsList(data, onCreate)
            }
        }
    }
}

@Composable
private fun SuggestionsList(data: AdSuggestions, onCreate: (AdSuggestion) -> Unit) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            NoticeCard(
                "Son ideas con datos de tu inventario, tus promociones y tus márgenes. Tú decides qué publicar; nunca te propongo algo agotado.",
                tone = Tone.Blue,
                icon = Icons.Outlined.Lightbulb
            )
        }
        if (data.suggestions.isEmpty()) {
            item {
                EmptyState(
                    title = "Nada que empujar hoy",
                    subtitle = "No hay inventario parado, promociones por vencer ni productos con margen alto y existencia.",
                    icon = Icons.Outlined.Campaign,
                    modifier = Modifier.padding(vertical = 24.dp)
                )
            }
        } else {
            items(data.suggestions, key = { "${it.code}-${it.productId}-${it.comboId}-${it.priceRuleId}" }) { suggestion ->
                SuggestionCard(suggestion, onCreate)
            }
        }
        if (data.avoid.isNotEmpty()) {
            item { SectionTitle("No anuncies ahora") }
            items(data.avoid, key = { "avoid-${it.productId}" }) { AvoidCard(it) }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SuggestionCard(suggestion: AdSuggestion, onCreate: (AdSuggestion) -> Unit) {
    SoftCard(padding = 16.dp, radius = 24.dp) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Pill(suggestionLabel(suggestion.code), tone = suggestionTone(suggestion.code))
            Pill(kindLabel(suggestion.kind), tone = Tone.Gray)
            if (suggestion.stock > 0) Pill(if (suggestion.stock == 1) "1 pieza" else "${suggestion.stock} piezas", tone = Tone.Gray)
            suggestion.marginPercent?.let { Pill("Margen ${formatPercent(it)}", tone = Tone.Gray) }
        }
        Text(
            suggestion.title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            modifier = Modifier.padding(top = 10.dp)
        )
        Text(suggestion.reason, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
        suggestion.listPrice?.let {
            Text("Precio de lista ${formatMoney(it)}", style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary, modifier = Modifier.padding(top = 4.dp))
        }
        if (!suggestion.hasPhoto) {
            Text(
                "Todavía no tiene foto principal: la pieza usará fotos de tu galería o instalaciones.",
                style = MaterialTheme.typography.bodySmall,
                color = RodvarTextSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (suggestion.hasPiece) {
            Pill("Ya tiene una pieza abierta", tone = Tone.Green, icon = Icons.Filled.Check, modifier = Modifier.padding(top = 10.dp))
        }
        BigButton(
            if (suggestion.hasPiece) "Crear otra pieza" else "Crear pieza",
            { onCreate(suggestion) },
            style = if (suggestion.hasPiece) BigButtonStyle.Soft else BigButtonStyle.Primary,
            height = 48.dp,
            modifier = Modifier.padding(top = 12.dp)
        )
    }
}

@Composable
private fun AvoidCard(item: AdAvoid) {
    SoftCard(color = Tone.Gray.container, padding = 14.dp, radius = 20.dp) {
        Text(item.productName, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
        Text(item.reason, style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary, modifier = Modifier.padding(top = 2.dp))
    }
}
