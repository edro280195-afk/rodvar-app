package com.rodvarled.admin.ui.compatibility

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.CompatibilityResult
import com.rodvarled.admin.data.remote.dto.SimpleLookup
import com.rodvarled.admin.data.remote.dto.VehicleSearchHit
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.VehicleSearchField
import com.rodvarled.admin.ui.components.VehicleSearchUiState
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarSurface
import com.rodvarled.admin.ui.theme.RodvarTextPrimary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

data class CompatibilityActions(
    val onBack: () -> Unit = {},
    val onQuery: (String) -> Unit = {},
    val onVehicle: (VehicleSearchHit) -> Unit = {},
    val onClearVehicle: () -> Unit = {},
    val onPosition: (String) -> Unit = {}
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompatibilityScreen(navController: NavHostController, viewModel: CompatibilityViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val vehicle by viewModel.vehicle.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var openPosition by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(uiState.snackbarMessage) {
        uiState.snackbarMessage?.let {
            viewModel.consumeSnackbar()
            snackbarHostState.showSnackbar(it)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CompatibilityContent(
            uiState = uiState,
            vehicle = vehicle,
            actions = CompatibilityActions(
                onBack = { navController.popBackStack() },
                onQuery = viewModel::onQueryChange,
                onVehicle = viewModel::onVehicleSelected,
                onClearVehicle = viewModel::onClearVehicle,
                onPosition = { openPosition = it }
            )
        )
        SnackbarHost(snackbarHostState, modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }

    openPosition?.let { position ->
        ModalBottomSheet(
            onDismissRequest = { openPosition = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = RodvarBackground
        ) {
            PositionSheetContent(
                position = position,
                result = uiState.results.find { it.positionName == position },
                bulbTypes = uiState.bulbTypes,
                onBulbType = {
                    openPosition = null
                    viewModel.saveMapping(position, it)
                },
                onProduct = {
                    openPosition = null
                    navController.navigate(Screen.ProductDetail.of(it))
                }
            )
        }
    }
}

private fun positionLabel(position: String): String = BULB_POSITIONS.firstOrNull { it.first == position }?.second ?: position

@Composable
fun CompatibilityContent(uiState: CompatibilityUiState, vehicle: VehicleSearchUiState, actions: CompatibilityActions) {
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader("¿Qué foco lleva?", onBack = actions.onBack)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .navigationBarsPadding()
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
        ) {
            VehicleSearchField(
                state = vehicle,
                onQueryChange = actions.onQuery,
                onSelect = actions.onVehicle,
                onClear = actions.onClearVehicle,
                label = "Escribe el carro"
            )

            when {
                vehicle.selected == null -> {
                    if (vehicle.query.isBlank()) {
                        EmptyState(
                            title = "¿Qué carro es?",
                            subtitle = "Escribe la marca, el modelo y el año.",
                            icon = Icons.Outlined.DirectionsCar,
                            modifier = Modifier.heightIn(min = 320.dp)
                        )
                    }
                }
                uiState.isLoading -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                else -> {
                    uiState.notice?.let { NoticeCard(it, tone = Tone.Amber) }
                    uiState.results.mapNotNull { it.importantNotes?.takeIf(String::isNotBlank) }.distinct()
                        .forEach { NoticeCard(it, tone = Tone.Amber) }

                    // Las siete de siempre, más cualquier otra que ya venga anotada del servidor.
                    val positions = (BULB_POSITIONS.map { it.first } + uiState.results.mapNotNull { it.positionName }).distinct()
                    positions.chunked(2).forEach { pair ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            pair.forEach { position ->
                                PositionCard(
                                    label = positionLabel(position),
                                    result = uiState.results.find { it.positionName == position },
                                    onClick = { actions.onPosition(position) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PositionCard(label: String, result: CompatibilityResult?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val stock = result?.compatibleProducts?.sumOf { it.stock } ?: 0
    Surface(onClick = onClick, shape = RoundedCornerShape(22.dp), color = RodvarSurface, contentColor = RodvarTextPrimary, modifier = modifier) {
        Column(modifier = Modifier.fillMaxWidth().heightIn(min = 96.dp).padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold), color = RodvarTextSecondary)
            Text(
                result?.bulbTypeName ?: "—",
                style = MaterialTheme.typography.headlineMedium,
                color = if (result == null) RodvarTextSecondary else RodvarTextPrimary,
                maxLines = 1
            )
            Text(
                when {
                    result == null -> "Anotar"
                    stock > 0 -> "Tienes $stock"
                    else -> "No tienes"
                },
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = when {
                    result == null -> Tone.Blue.content
                    stock > 0 -> Tone.Green.content
                    else -> Tone.Amber.content
                }
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PositionSheetContent(
    position: String,
    result: CompatibilityResult?,
    bulbTypes: List<SimpleLookup>,
    onBulbType: (SimpleLookup) -> Unit,
    onProduct: (Int) -> Unit
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, bottom = 20.dp)
    ) {
        Text(positionLabel(position), style = MaterialTheme.typography.headlineSmall)

        if (result != null) {
            if (result.compatibleProducts.isEmpty()) {
                NoticeCard("No tienes ningún foco ${result.bulbTypeName.orEmpty()}.", tone = Tone.Amber)
            }
            result.compatibleProducts.forEach { product ->
                ListCard(
                    title = product.name,
                    subtitle = "${formatMoney(product.price)} · " + if (product.stock > 0) "quedan ${product.stock}" else "se acabó",
                    onClick = { onProduct(product.id) },
                    leading = { IconTile(Icons.Outlined.Lightbulb, tone = if (product.stock > 0) Tone.Green else Tone.Gray, size = 44.dp) }
                )
            }
        }

        SectionTitle(if (result == null) "¿Qué foco usa?" else "Cambiar el foco que usa")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            bulbTypes.forEach { type ->
                ChoicePill(result?.bulbTypeId == type.id, type.name, { onBulbType(type) }, minHeight = 44.dp)
            }
        }
    }
}
