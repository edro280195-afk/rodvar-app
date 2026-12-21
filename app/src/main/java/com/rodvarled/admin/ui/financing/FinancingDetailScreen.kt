package com.rodvarled.admin.ui.financing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.CapitalRecovery
import com.rodvarled.admin.data.remote.dto.FinancingDetail
import com.rodvarled.admin.data.remote.dto.FinancingPlan
import com.rodvarled.admin.data.remote.dto.PurchaseInstallment
import com.rodvarled.admin.data.remote.dto.RecoveryLine
import com.rodvarled.admin.data.remote.dto.RecoveryStatus
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.DateChip
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.MoneyField
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.RodvarDatePickerDialog
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.costing.formatPercent
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.purchases.todayIso
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/** Una compra: cuánto ya recuperaste de lo que pagaste, su plan de pagos y lo que llevas cobrado por producto. */
@Composable
fun FinancingDetailScreen(navController: NavHostController, viewModel: FinancingDetailViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    // Al regresar de armar el plan, los números se ponen al día.
    LifecycleResumeEffect(Unit) {
        viewModel.reload()
        onPauseOrDispose { }
    }
    FinancingDetailContent(
        state = state,
        onBack = { navController.popBackStack() },
        onRetry = viewModel::load,
        onOpenPlan = { id -> navController.navigate(Screen.FinancingPlan.of(id)) },
        onPay = viewModel::pay,
        onSaveInstallment = viewModel::saveInstallment,
        onUnpay = viewModel::unpay,
        onDeletePlan = viewModel::deletePlan,
        onDismissActionError = viewModel::dismissActionError
    )
}

@Composable
fun FinancingDetailContent(
    state: FinancingDetailUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onOpenPlan: (Int) -> Unit,
    onPay: (Int, String?, Double?, () -> Unit) -> Unit,
    onSaveInstallment: (Int, Double, String?, String?, () -> Unit) -> Unit,
    onUnpay: (Int, () -> Unit) -> Unit,
    onDeletePlan: (() -> Unit) -> Unit,
    onDismissActionError: () -> Unit
) {
    val detail = state.detail
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader(
            title = detail?.summary?.title ?: "Compra",
            subtitle = detail?.summary?.supplierName?.takeIf { it.isNotBlank() },
            onBack = onBack
        )
        when {
            state.isLoading && detail == null -> FullScreenLoading()
            detail == null -> ErrorState(state.error ?: "No se pudo abrir la compra.", onRetry = onRetry)
            else -> DetailBody(detail, state, onOpenPlan, onPay, onSaveInstallment, onUnpay, onDeletePlan, onDismissActionError)
        }
    }
}

@Composable
private fun DetailBody(
    detail: FinancingDetail,
    state: FinancingDetailUiState,
    onOpenPlan: (Int) -> Unit,
    onPay: (Int, String?, Double?, () -> Unit) -> Unit,
    onSaveInstallment: (Int, Double, String?, String?, () -> Unit) -> Unit,
    onUnpay: (Int, () -> Unit) -> Unit,
    onDeletePlan: (() -> Unit) -> Unit,
    onDismissActionError: () -> Unit
) {
    var selected by remember { mutableStateOf<PurchaseInstallment?>(null) }
    var paying by remember { mutableStateOf<PurchaseInstallment?>(null) }
    var editing by remember { mutableStateOf<PurchaseInstallment?>(null) }
    var confirmUnpay by remember { mutableStateOf<PurchaseInstallment?>(null) }
    var confirmDeletePlan by remember { mutableStateOf(false) }
    val purchaseId = detail.summary.purchaseId

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        AlertList(detail.alerts, max = 6)
        RecoveryCard(detail.recovery, hasPlan = detail.plan != null)

        SectionTitle("Plan de pagos")
        val plan = detail.plan
        if (plan == null) {
            NoPlanCard(onCreate = { onOpenPlan(purchaseId) })
        } else {
            PlanSummary(plan)
            plan.installments.forEach { installment ->
                InstallmentRow(installment, onClick = { selected = installment })
            }
            BigButton("Cambiar plan", { onOpenPlan(purchaseId) }, icon = Icons.Outlined.Edit, style = BigButtonStyle.Soft, height = 52.dp)
            BigButton("Quitar el plan de pagos", { confirmDeletePlan = true }, style = BigButtonStyle.GhostDanger, height = 48.dp)
        }

        if (detail.recovery.lines.isNotEmpty()) {
            SectionTitle("Por producto")
            detail.recovery.lines.forEach { LineRow(it, received = detail.recovery.status != RecoveryStatus.NOT_RECEIVED) }
        }
        state.actionError?.let { if (selected == null && paying == null && editing == null) NoticeCard(it, tone = Tone.Red, onClick = onDismissActionError) }
    }

    selected?.let { installment ->
        InstallmentActionsSheet(
            installment = installment,
            onDismiss = { selected = null },
            onPay = { selected = null; paying = installment },
            onEdit = { selected = null; editing = installment },
            onUnpay = { selected = null; confirmUnpay = installment }
        )
    }
    paying?.let { installment ->
        PaySheet(
            installment = installment,
            isWorking = state.isWorking,
            error = state.actionError,
            onDismiss = { paying = null; onDismissActionError() },
            onConfirm = { paidOn, amount -> onPay(installment.id, paidOn, amount) { paying = null } }
        )
    }
    editing?.let { installment ->
        EditInstallmentSheet(
            installment = installment,
            isWorking = state.isWorking,
            error = state.actionError,
            onDismiss = { editing = null; onDismissActionError() },
            onConfirm = { amount, dueDate, notes -> onSaveInstallment(installment.id, amount, dueDate, notes) { editing = null } }
        )
    }
    confirmUnpay?.let { installment ->
        ConfirmDialog(
            title = "¿Quitar el pago?",
            message = "La mensualidad ${installment.number} vuelve a quedar pendiente. Queda anotado en el historial.",
            confirmLabel = "Quitar pago",
            isDanger = true,
            onConfirm = { onUnpay(installment.id) { confirmUnpay = null } },
            onDismiss = { confirmUnpay = null }
        )
    }
    if (confirmDeletePlan) {
        ConfirmDialog(
            title = "¿Quitar el plan de pagos?",
            message = "La compra, sus piezas y su costo no se tocan. Se pierde el calendario y los pagos que marcaste, aunque queda anotado en el historial.",
            confirmLabel = "Quitar plan",
            isDanger = true,
            onConfirm = { onDeletePlan { confirmDeletePlan = false } },
            onDismiss = { confirmDeletePlan = false }
        )
    }
}

// ───────────────────────── Capital recuperado ─────────────────────────

@Composable
private fun RecoveryCard(recovery: CapitalRecovery, hasPlan: Boolean) {
    val tone = recoveryTone(recovery.status)
    val progress = ((recovery.recoveredPercent ?: 0.0) / 100.0).coerceIn(0.0, 1.0).toFloat()
    SoftCard(padding = 18.dp, radius = 28.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Lo que has recuperado",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.weight(1f)
            )
            Pill(recoveryLabel(recovery.status), tone = tone)
        }
        Text(
            formatPercent(recovery.recoveredPercent),
            style = MaterialTheme.typography.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
            modifier = Modifier.padding(top = 6.dp)
        )
        LinearProgressIndicator(
            progress = { progress },
            color = tone.content,
            trackColor = tone.container,
            modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp)
        )
        MoneyStat("Pagaste por la compra", formatMoney(recovery.investedMxn))
        MoneyStat("Cobrado por sus piezas", formatMoney(recovery.recoveredMxn))
        if (recovery.missingMxn > 0.0) MoneyStat("Te falta recuperar", formatMoney(recovery.missingMxn), emphasis = true)
        else if (recovery.status == RecoveryStatus.RECOVERED) MoneyStat("Ganancia sobre lo pagado", formatMoney(recovery.profitSoFarMxn), emphasis = true)
        if (hasPlan && (recovery.recoveredMxn > 0.0 || recovery.cashPositionMxn != 0.0)) {
            MoneyStat("Cobrado menos lo que ya pagaste a plazos", signedMoney(recovery.cashPositionMxn))
        }
        if (recovery.message.isNotBlank()) {
            Text(
                recovery.message,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        recovery.recoveredOn?.let {
            Text("Lo recuperaste el ${formatLongDate(it)}.", style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary)
        }

        if (recovery.status != RecoveryStatus.NOT_RECEIVED) {
            Text(
                "${recovery.piecesSold} vendidas · ${recovery.piecesToSell} por vender · ${recovery.piecesReceived} recibidas" +
                    if (recovery.piecesOtherOut > 0) " · ${recovery.piecesOtherOut} salieron sin venta" else "",
                style = MaterialTheme.typography.bodySmall,
                color = RodvarTextSecondary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        recovery.remainingListValueMxn?.takeIf { recovery.piecesToSell > 0 }?.let { value ->
            Text(
                "Lo que queda vale ${formatMoney(value)} a tus precios de lista" +
                    (recovery.projectedProfitMxn?.let { " (ganancia posible sobre la compra: ${signedMoney(it)})" } ?: "") + ".",
                style = MaterialTheme.typography.bodySmall,
                color = RodvarTextSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
        if (recovery.excludedKitUnits > 0) {
            Text(
                "No cuento ${recovery.excludedKitUnits} kit${if (recovery.excludedKitUnits == 1) "" else "s"} de interior en ese valor: se venden por pieza y todavía no se abren en el sistema.",
                style = MaterialTheme.typography.bodySmall,
                color = RodvarTextSecondary,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

// ───────────────────────── Plan de pagos ─────────────────────────

@Composable
private fun NoPlanCard(onCreate: () -> Unit) {
    SoftCard(padding = 16.dp, radius = 24.dp) {
        Text(
            "Esta compra no tiene plan de pagos. Si la pagas a plazos (por ejemplo con la tarjeta a meses), arma el plan y aquí llevas lo que debes y cuándo toca pagar.",
            style = MaterialTheme.typography.bodyMedium
        )
        BigButton("Armar plan de pagos", onCreate, icon = Icons.Filled.Add, modifier = Modifier.padding(top = 12.dp))
    }
}

@Composable
private fun PlanSummary(plan: FinancingPlan) {
    SoftCard(padding = 16.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "${plan.months} mensualidades",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                modifier = Modifier.weight(1f)
            )
            Pill("${plan.installmentsPaid} de ${plan.installments.size} pagadas", tone = if (plan.overdueCount > 0) Tone.Red else Tone.Blue)
        }
        MoneyStat("Total del plan", formatMoney(plan.planTotalMxn))
        if (plan.interestMxn > 0.0) MoneyStat("Incluye interés de", formatMoney(plan.interestMxn))
        MoneyStat("Ya pagaste", formatMoney(plan.paidMxn))
        MoneyStat("Por pagar", formatMoney(plan.pendingMxn), emphasis = true)
        if (!plan.notes.isNullOrBlank()) {
            Text(plan.notes, style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary, modifier = Modifier.padding(top = 6.dp))
        }
    }
}

@Composable
private fun InstallmentRow(installment: PurchaseInstallment, onClick: () -> Unit) {
    ListCard(
        title = "Mensualidad ${installment.number} · ${formatMoney(installment.amountMxn)}",
        subtitle = installmentSubtitle(installment),
        onClick = onClick,
        leading = { DateChip(installment.dueDate ?: installment.paidOn) },
        trailing = { Pill(installmentLabel(installment.status), tone = installmentTone(installment.status)) }
    )
}

@Composable
private fun LineRow(line: RecoveryLine, received: Boolean) {
    val name = listOfNotNull(line.productName, line.variantName?.takeIf { it.isNotBlank() }).joinToString(" · ")
    val detail = if (received) {
        "Pedidas ${line.ordered} · vendidas ${line.sold} · quedan ${line.remaining}"
    } else {
        "Pedidas ${line.ordered} (todavía no llegan)"
    }
    ListCard(
        title = name,
        subtitle = listOfNotNull(line.supplierModel?.takeIf { it.isNotBlank() }, detail, "costo ${formatMoney(line.unitCostMxn)}").joinToString(" · "),
        trailing = {
            if (received && line.collectedMxn > 0.0) {
                Text(formatMoney(line.collectedMxn), style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
            }
        }
    )
}

// ───────────────────────── Hojas de una mensualidad ─────────────────────────

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun InstallmentActionsSheet(
    installment: PurchaseInstallment,
    onDismiss: () -> Unit,
    onPay: () -> Unit,
    onEdit: () -> Unit,
    onUnpay: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RodvarBackground,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)
        ) {
            Text("Mensualidad ${installment.number}", style = MaterialTheme.typography.headlineSmall)
            Text(
                "${formatMoney(installment.amountMxn)} · ${installmentSubtitle(installment)}",
                style = MaterialTheme.typography.bodyMedium,
                color = RodvarTextSecondary
            )
            if (installment.isPaid) {
                BigButton("Cambiar lo que pagué", onPay, icon = Icons.Outlined.Edit, style = BigButtonStyle.Soft, height = 56.dp)
            } else {
                BigButton("Marcar como pagada", onPay, icon = Icons.Filled.Check)
            }
            BigButton("Cambiar monto o fecha", onEdit, style = BigButtonStyle.White, height = 52.dp)
            if (installment.isPaid) BigButton("Quitar el pago", onUnpay, style = BigButtonStyle.GhostDanger, height = 48.dp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PaySheet(
    installment: PurchaseInstallment,
    isWorking: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (String, Double) -> Unit
) {
    var paidOn by rememberSaveable { mutableStateOf(installment.paidOn ?: todayIso()) }
    var amount by rememberSaveable { mutableStateOf(installment.paidAmountMxn ?: installment.amountMxn) }
    var pickingDate by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RodvarBackground,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth().imePadding().padding(horizontal = 20.dp).padding(bottom = 24.dp)
        ) {
            Text("Pago de la mensualidad ${installment.number}", style = MaterialTheme.typography.headlineSmall)
            DatePickRow("Día que pagaste", paidOn, onPick = { pickingDate = true })
            MoneyField(
                value = amount,
                onValueChange = { amount = it },
                label = "Lo que pagaste",
                supportingText = "Programado: ${formatMoney(installment.amountMxn)}. Cámbialo si pagaste otra cantidad."
            )
            error?.let { NoticeCard(it, tone = Tone.Red) }
            BigButton("Guardar pago", { onConfirm(paidOn, amount) }, icon = Icons.Filled.Check, loading = isWorking, enabled = amount > 0.0)
        }
    }
    if (pickingDate) {
        RodvarDatePickerDialog(initialDate = paidOn, onDismiss = { pickingDate = false }, onConfirm = { paidOn = it })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EditInstallmentSheet(
    installment: PurchaseInstallment,
    isWorking: Boolean,
    error: String?,
    onDismiss: () -> Unit,
    onConfirm: (Double, String?, String?) -> Unit
) {
    var amount by rememberSaveable { mutableStateOf(installment.amountMxn) }
    var dueDate by rememberSaveable { mutableStateOf(installment.dueDate) }
    var notes by rememberSaveable { mutableStateOf(installment.notes.orEmpty()) }
    var pickingDate by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RodvarBackground,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().imePadding()
        ) {
            Text(
                "Cambiar la mensualidad ${installment.number}",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                MoneyField(value = amount, onValueChange = { amount = it }, label = "Monto de la mensualidad")
                DatePickRow("Vence el", dueDate, onPick = { pickingDate = true }, onClear = { dueDate = null }, emptyText = "Sin fecha: no te avisaré de ella")
                BigField(notes, { notes = it.take(300) }, "Nota (opcional)", singleLine = false, minLines = 2)
            }
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)
            ) {
                error?.let { NoticeCard(it, tone = Tone.Red) }
                BigButton("Guardar cambios", { onConfirm(amount, dueDate, notes) }, icon = Icons.Filled.Check, loading = isWorking)
            }
        }
    }
    if (pickingDate) {
        RodvarDatePickerDialog(initialDate = dueDate ?: todayIso(), onDismiss = { pickingDate = false }, onConfirm = { dueDate = it })
    }
}
