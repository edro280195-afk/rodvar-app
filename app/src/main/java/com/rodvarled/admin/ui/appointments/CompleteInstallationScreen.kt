package com.rodvarled.admin.ui.appointments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.ui.charge.ChargeActions
import com.rodvarled.admin.ui.charge.ChargeDoneScreen
import com.rodvarled.admin.ui.charge.ChargeWizard
import com.rodvarled.admin.ui.charge.RevisionCharge
import com.rodvarled.admin.ui.charge.ScannerResults
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.charge.ComboPickerSheet
import com.rodvarled.admin.ui.components.ProductPickerSheet
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.rememberSignaturePadState
import com.rodvarled.admin.ui.navigation.Screen

/** Cobrar el trabajo de una cita. */
@Composable
fun CompleteInstallationScreen(
    appointmentId: Int,
    navController: NavHostController,
    viewModel: CompleteInstallationViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val signatureState = rememberSignaturePadState()
    var step by rememberSaveable { mutableIntStateOf(1) }
    var showProductSheet by remember { mutableStateOf(false) }
    var showComboSheet by remember { mutableStateOf(false) }
    val openScanner = { navController.navigate(Screen.QrScanner.route) }

    ScannerResults(navController, onCode = viewModel::onInventoryUnitScanned, onOpenList = { showProductSheet = true })

    val actions = ChargeActions(
        onAddProduct = { showProductSheet = true },
        onScan = openScanner,
        onAddCombo = { showComboSheet = true },
        onUnitPriceChange = viewModel::onUnitPriceChange,
        onQuantityChange = viewModel::onQuantityChange,
        onRemoveLine = viewModel::removeLine,
        onTotalChange = viewModel::onTotalChange,
        onVisitChargedChange = viewModel::onVisitChargedChange,
        onVisitCreditChange = viewModel::onVisitCreditChange,
        onPaymentMethodChange = viewModel::onPaymentMethodChange,
        onPlateChange = viewModel::onPlateChange,
        onColorChange = viewModel::onColorChange,
        onNotesChange = viewModel::onNotesChange,
        onCheckChange = viewModel::onInstallationCheckChange,
        onCheckAll = viewModel::checkAll,
        onAcceptedTermsChange = viewModel::onAcceptedTermsChange,
        onAddMedia = viewModel::addMedia,
        onRemoveMedia = viewModel::removeMedia,
        onMediaStageChange = viewModel::changeMediaStage
    )

    val done = uiState.done
    when {
        done != null -> ChargeDoneScreen(done, navController)

        uiState.isLoading || !uiState.itemsLoaded -> Column(Modifier.fillMaxSize()) {
            ScreenHeader("Cobrar", onBack = { navController.popBackStack() })
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (uiState.isLoading) {
                    CircularProgressIndicator()
                } else {
                    Column(modifier = Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        NoticeCard(uiState.error ?: "No se pudo cargar la cita.", tone = Tone.Red)
                        BigButton("Intentar otra vez", viewModel::load, icon = Icons.Filled.Refresh)
                    }
                }
            }
        }

        uiState.isVisitOnly -> RevisionCharge(
            state = uiState.toFlowState(),
            actions = actions,
            subtitle = listOfNotNull(uiState.appointment?.customerName, "A domicilio").joinToString(" · "),
            onExit = { navController.popBackStack() },
            onFinish = { viewModel.submit(null) }
        )

        else -> ChargeWizard(
            state = uiState.toFlowState(),
            actions = actions,
            step = step,
            onStepChange = { step = it },
            onExit = { navController.popBackStack() },
            signatureState = signatureState,
            checklistRequired = true,
            onFinish = { viewModel.submit(signatureState.exportPngBase64()) }
        )
    }

    if (showComboSheet && uiState.done == null) {
        ComboPickerSheet(
            products = uiState.availableProducts,
            onAdd = viewModel::addCombo,
            onDismiss = { showComboSheet = false }
        )
    }

    if (showProductSheet && uiState.done == null) {
        ProductPickerSheet(
            products = uiState.availableProducts,
            countOf = { productId, variantId ->
                uiState.charge.lines.filter { it.productId == productId && it.variantId == variantId }.sumOf { it.quantity }
            },
            onPick = viewModel::addProduct,
            onDismiss = { showProductSheet = false },
            onScan = {
                showProductSheet = false
                openScanner()
            }
        )
    }
}
