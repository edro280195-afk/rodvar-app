package com.rodvarled.admin.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.NumberStepper
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone

@Composable
fun ServiceFeeScreen(
    navController: NavHostController,
    viewModel: ServiceFeeViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(state.saved) { if (state.saved) navController.popBackStack() }

    ServiceFeeContent(
        state = state,
        onBack = { navController.popBackStack() },
        onDraft = viewModel::onDraftChange,
        onStep = viewModel::step,
        onSave = viewModel::save,
        onRetry = viewModel::load
    )
}

@Composable
fun ServiceFeeContent(
    state: ServiceFeeUiState,
    onBack: () -> Unit,
    onDraft: (String) -> Unit,
    onStep: (Int) -> Unit,
    onSave: () -> Unit,
    onRetry: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader("Precio de revisión", subtitle = "Visita a domicilio", onBack = onBack)
        when {
            state.isLoading -> FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            !state.isLoaded -> ErrorState(
                message = state.error ?: "No se pudo ver el precio actual.",
                onRetry = onRetry,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            else -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    SoftCard(padding = 16.dp) {
                        NumberStepper(
                            value = state.draft,
                            onValueChange = onDraft,
                            onMinus = { onStep(-50) },
                            onPlus = { onStep(50) },
                            label = "Cobras",
                            canMinus = (state.draftValue ?: 0.0) > 0.0,
                            decimal = true,
                            prefix = "$"
                        )
                    }
                    NoticeCard(
                        "Es lo que cobras cuando vas a revisar el carro a su casa y no se instala nada. " +
                            "El cliente lo ve en el WhatsApp, en su portal y en la página.",
                        tone = Tone.Amber
                    )
                }
                BottomDock {
                    state.error?.let { NoticeCard(it, tone = Tone.Red) }
                    BigButton(
                        "Guardar precio",
                        onSave,
                        icon = Icons.Filled.Check,
                        enabled = state.draftValue != null,
                        loading = state.isSaving
                    )
                }
            }
        }
    }
}
