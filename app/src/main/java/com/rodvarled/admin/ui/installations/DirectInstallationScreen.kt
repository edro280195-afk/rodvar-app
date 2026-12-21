package com.rodvarled.admin.ui.installations

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.CustomerLookup
import com.rodvarled.admin.data.remote.dto.SERVICE_TYPE_INSTALLATION
import com.rodvarled.admin.data.remote.dto.SERVICE_TYPE_REVISION
import com.rodvarled.admin.data.remote.dto.VehicleSearchHit
import com.rodvarled.admin.ui.charge.ChargeActions
import com.rodvarled.admin.ui.charge.ChargeDoneScreen
import com.rodvarled.admin.ui.charge.ChargeWizard
import com.rodvarled.admin.ui.charge.RevisionCharge
import com.rodvarled.admin.ui.charge.ScannerResults
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BigOption
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.InitialsTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.PhoneInputField
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.charge.ComboPickerSheet
import com.rodvarled.admin.ui.components.ProductPickerSheet
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.VehicleSearchField
import com.rodvarled.admin.ui.components.VehicleSearchUiState
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.components.rememberSignaturePadState
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarSecondary

/** Cobrar a alguien que llegó sin cita. */
@Composable
fun DirectInstallationScreen(
    navController: NavHostController,
    viewModel: DirectInstallationViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val vehicleSearch by viewModel.vehicleSearcher.state.collectAsState()
    val signatureState = rememberSignaturePadState()
    // 0 = ¿a quién le cobras?; de 1 a 4, los pasos del cobro.
    var step by rememberSaveable { mutableIntStateOf(0) }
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

        step == 0 -> DirectCustomerContent(
            uiState = uiState,
            vehicleSearch = vehicleSearch,
            onPhoneChange = viewModel::onCustomerPhoneChange,
            onNameChange = viewModel::onCustomerNameChange,
            onPickCustomer = viewModel::pickCustomerSuggestion,
            onVehicleQuery = viewModel.vehicleSearcher::onQueryChange,
            onVehicleSelect = viewModel.vehicleSearcher::select,
            onVehicleClear = viewModel.vehicleSearcher::clear,
            onServiceType = viewModel::onServiceTypeChange,
            onBack = { navController.popBackStack() },
            onNext = { step = 1 }
        )

        uiState.isRevision -> {
            BackHandler { step = 0 }
            RevisionCharge(
                state = uiState.toFlowState(),
                actions = actions,
                subtitle = uiState.customerName.trim(),
                onExit = { step = 0 },
                onFinish = { viewModel.submit(null) }
            )
        }

        else -> {
            BackHandler(enabled = step == 1) { step = 0 }
            ChargeWizard(
                state = uiState.toFlowState(),
                actions = actions,
                step = step,
                onStepChange = { step = it },
                onExit = { step = 0 },
                signatureState = signatureState,
                // Sin cita las pruebas son recomendadas, no obligatorias, y la firma puede esperar.
                checklistRequired = false,
                onFinish = { viewModel.submit(signatureState.exportPngBase64()) },
                onFinishWithoutSignature = { viewModel.submit(null) }
            )
        }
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

@Composable
fun DirectCustomerContent(
    uiState: DirectInstallationUiState,
    vehicleSearch: VehicleSearchUiState,
    onPhoneChange: (String) -> Unit,
    onNameChange: (String) -> Unit,
    onPickCustomer: (CustomerLookup) -> Unit,
    onVehicleQuery: (String) -> Unit,
    onVehicleSelect: (VehicleSearchHit) -> Unit,
    onVehicleClear: () -> Unit,
    onServiceType: (String) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader("¿A quién le cobras?", subtitle = "Llegó sin cita", onBack = onBack)
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
        ) {
            PhoneInputField(
                phone = uiState.customerPhone,
                onPhoneChange = onPhoneChange,
                label = "Su teléfono",
                placeholder = "10 números",
                big = true,
                modifier = Modifier.fillMaxWidth()
            )
            uiState.customerSuggestions.take(3).forEach { suggestion ->
                ListCard(
                    title = suggestion.name,
                    subtitle = listOfNotNull(suggestion.phone, suggestion.lastVehicleLabel).joinToString(" · "),
                    onClick = { onPickCustomer(suggestion) },
                    border = BorderStroke(3.dp, RodvarSecondary),
                    leading = { InitialsTile(suggestion.name, size = 46.dp) },
                    trailing = { Pill("Usar", tone = Tone.Green, icon = Icons.Filled.Check) }
                )
            }
            BigField(
                value = uiState.customerName,
                onValueChange = onNameChange,
                label = "Su nombre",
                icon = Icons.Outlined.Person,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words)
            )
            VehicleSearchField(
                state = vehicleSearch,
                onQueryChange = onVehicleQuery,
                onSelect = onVehicleSelect,
                onClear = onVehicleClear
            )
            SectionTitle("¿Qué le hiciste?")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                BigOption(
                    selected = !uiState.isRevision,
                    icon = Icons.Outlined.Lightbulb,
                    title = "Le puse focos",
                    onClick = { onServiceType(SERVICE_TYPE_INSTALLATION) },
                    modifier = Modifier.weight(1f)
                )
                BigOption(
                    selected = uiState.isRevision,
                    icon = Icons.Outlined.Search,
                    title = "Solo revisión",
                    subtitle = formatMoney(uiState.homeVisitFee),
                    onClick = { onServiceType(SERVICE_TYPE_REVISION) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        BottomDock {
            uiState.error?.let { NoticeCard(it, tone = Tone.Red) }
            val missing = when {
                uiState.customerPhone.isBlank() -> "Falta su teléfono"
                uiState.customerName.isBlank() -> "Falta su nombre"
                else -> null
            }
            BigButton(
                missing ?: "Seguir a cobrar",
                onNext,
                icon = Icons.AutoMirrored.Filled.ArrowForward,
                enabled = missing == null
            )
        }
    }
}
