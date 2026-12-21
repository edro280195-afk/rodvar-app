package com.rodvarled.admin.ui.combos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.Combo
import com.rodvarled.admin.data.remote.dto.ComboSuggestion
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.HeaderAction
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.costing.formatPercent
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.strategy.marginPillText
import com.rodvarled.admin.ui.strategy.marginTone
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/** Paquetes de varios focos a un solo precio, y lo que ya vendes junto sin llamarlo combo. */
@Composable
fun CombosScreen(navController: NavHostController, viewModel: CombosViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    // Al regresar del formulario, la lista se pone al día.
    LifecycleResumeEffect(Unit) {
        viewModel.load()
        onPauseOrDispose { }
    }
    CombosContent(
        state = state,
        onBack = { navController.popBackStack() },
        onRefresh = viewModel::load,
        onNew = { navController.navigate(Screen.ComboForm.create()) },
        onEdit = { navController.navigate(Screen.ComboForm.edit(it)) },
        onFromSuggestion = { navController.navigate(Screen.ComboForm.fromSuggestion(it)) },
        onDismissError = viewModel::dismissError
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CombosContent(
    state: CombosUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onNew: () -> Unit,
    onEdit: (Int) -> Unit,
    onFromSuggestion: (Int) -> Unit,
    onDismissError: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader(
            "Combos",
            subtitle = "Varios focos a un solo precio",
            onBack = onBack,
            trailing = { HeaderAction(Icons.Filled.Add, "Nuevo", onNew, tone = Tone.Blue) }
        )
        when {
            state.isLoading && state.combos.isEmpty() && state.suggestions.isEmpty() -> FullScreenLoading()
            state.error != null && state.combos.isEmpty() -> ErrorState(state.error, onRetry = onRefresh)
            else -> PullToRefreshBox(isRefreshing = state.isLoading, onRefresh = onRefresh, modifier = Modifier.fillMaxSize()) {
                CombosList(state, onNew, onEdit, onFromSuggestion, onDismissError)
            }
        }
    }
}

@Composable
private fun CombosList(
    state: CombosUiState,
    onNew: () -> Unit,
    onEdit: (Int) -> Unit,
    onFromSuggestion: (Int) -> Unit,
    onDismissError: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        state.error?.let { error -> item { NoticeCard(error, tone = Tone.Red, onClick = onDismissError) } }

        if (state.suggestions.isNotEmpty()) {
            item { SectionTitle("Lo que más vendes junto") }
            item {
                Text(
                    "Estos focos ya los has cobrado juntos varias veces. Conviértelos en combo con el precio que ya cobras.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
            }
            itemsIndexed(state.suggestions, key = { index, suggestion -> "s$index-${suggestion.suggestedName}" }) { index, suggestion ->
                SuggestionCard(suggestion, onCreate = { onFromSuggestion(index) })
            }
        }

        item { SectionTitle("Mis combos") }
        if (state.combos.isEmpty()) {
            item {
                EmptyState(
                    title = "Todavía no tienes combos",
                    subtitle = "Crea el primero: elige los focos y ponle un precio.",
                    icon = Icons.Outlined.LocalOffer,
                    modifier = Modifier.padding(vertical = 16.dp)
                )
            }
            item { BigButton("Crear un combo", onNew, icon = Icons.Filled.Add) }
        } else {
            itemsIndexed(state.combos, key = { _, combo -> combo.id }) { _, combo ->
                ComboCard(combo, onClick = { onEdit(combo.id) })
            }
        }
    }
}

@Composable
private fun SuggestionCard(suggestion: ComboSuggestion, onCreate: () -> Unit) {
    SoftCard(color = Tone.Blue.container, contentColor = Tone.Blue.content, padding = 14.dp, radius = 24.dp) {
        Text(suggestion.suggestedName, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
        Text(
            "Lo vendiste ${suggestion.timesSold} veces" + (suggestion.lastSoldAt?.let { " · el último ${formatLongDate(it)}" } ?: ""),
            style = MaterialTheme.typography.bodyMedium
        )
        Text(
            "Cobraste ${formatMoney(suggestion.averageCollected)} en promedio" +
                if (suggestion.averageList > suggestion.averageCollected) " (de lista ${formatMoney(suggestion.averageList)})" else "",
            style = MaterialTheme.typography.bodyMedium
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 6.dp)
        ) {
            Pill("Precio ${formatMoney(suggestion.suggestedPrice)}", tone = Tone.White)
            if (suggestion.marginPercent != null || suggestion.referenceCostTotalMxn == null) {
                Pill(marginPillText(suggestion.marginStatus, suggestion.marginPercent), tone = marginTone(suggestion.marginStatus))
            }
        }
        BigButton(
            "Crear este combo",
            onCreate,
            icon = Icons.Filled.Add,
            style = BigButtonStyle.Primary,
            height = 52.dp,
            modifier = Modifier.padding(top = 10.dp)
        )
    }
}

@Composable
private fun ComboCard(combo: Combo, onClick: () -> Unit) {
    SoftCard(onClick = onClick, padding = 14.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(combo.name, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                Text(
                    combo.items.joinToString(" + ") { it.label },
                    style = MaterialTheme.typography.bodyMedium,
                    color = RodvarTextSecondary
                )
            }
            Text(formatMoney(combo.price), style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold))
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(top = 8.dp)
        ) {
            if (!combo.isActive) Pill("Apagado", tone = Tone.Gray)
            else if (!combo.isCurrent) Pill("Fuera de fechas", tone = Tone.Amber)
            if (combo.savings > 0.0) Pill("Ahorra ${formatMoney(combo.savings)}", tone = Tone.Green)
            Pill(marginPillText(combo.marginStatus, combo.marginPercent), tone = marginTone(combo.marginStatus))
        }
        if (combo.timesSold > 0) {
            Text(
                "Vendido ${combo.timesSold} ${if (combo.timesSold == 1) "vez" else "veces"} · ${formatMoney(combo.soldAmount)}",
                style = MaterialTheme.typography.bodySmall,
                color = RodvarTextSecondary,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
        if (combo.marginPercent != null && combo.margeAlert()) {
            Text(combo.marginMessage, style = MaterialTheme.typography.bodySmall, color = marginTone(combo.marginStatus).content, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

/** El margen del combo merece una línea de explicación (está debajo de tu mínimo o pierde dinero). */
private fun Combo.margeAlert(): Boolean = marginStatus == "BajoPiso" || marginStatus == "BajoCosto"
