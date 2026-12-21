package com.rodvarled.admin.ui.financing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.CountStepper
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
import com.rodvarled.admin.ui.components.SwitchRow
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.purchases.todayIso
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/** Armar o cambiar el plan de pagos de una compra: plazo, interés y cuándo cae la primera mensualidad. */
@Composable
fun FinancingPlanScreen(navController: NavHostController, viewModel: FinancingPlanViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    LaunchedEffect(state.saved) {
        if (state.saved) navController.popBackStack()
    }
    FinancingPlanContent(
        state = state,
        onBack = { navController.popBackStack() },
        onRetry = viewModel::load,
        onMonths = viewModel::onMonthsChange,
        onInterest = viewModel::onInterestChange,
        onFirstDue = viewModel::onFirstDueChange,
        onNotes = viewModel::onNotesChange,
        onRegenerate = viewModel::onRegenerateChange,
        onSave = viewModel::save
    )
}

@Composable
fun FinancingPlanContent(
    state: FinancingPlanUiState,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    onMonths: (Int) -> Unit,
    onInterest: (Double) -> Unit,
    onFirstDue: (String?) -> Unit,
    onNotes: (String) -> Unit,
    onRegenerate: (Boolean) -> Unit,
    onSave: () -> Unit
) {
    var pickingDate by rememberSaveable { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(
            if (state.hasPlan) "Cambiar plan de pagos" else "Plan de pagos",
            subtitle = state.title.takeIf { it.isNotBlank() },
            onBack = onBack
        )
        when {
            state.isLoading -> FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            state.totalPaid <= 0.0 && state.error != null -> ErrorState(state.error, onRetry = onRetry, modifier = Modifier.weight(1f).fillMaxWidth())
            else -> {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 4.dp)
                ) {
                    SoftCard(padding = 16.dp, radius = 24.dp) {
                        MoneyStat("Pagaste por la compra", formatMoney(state.totalPaid))
                        MoneyStat(
                            "Total del plan",
                            formatMoney(state.preview?.planTotalMxn ?: (state.totalPaid + state.interest)),
                            emphasis = true
                        )
                    }

                    SectionTitle("¿A cuántos meses?")
                    CountStepper(
                        value = state.months,
                        onMinus = { onMonths(state.months - 1) },
                        onPlus = { onMonths(state.months + 1) },
                        what = "mensualidad",
                        canMinus = state.months > 1
                    )

                    MoneyField(
                        value = state.interest,
                        onValueChange = onInterest,
                        label = "Interés (lo que pagas de más)",
                        supportingText = "Déjalo en 0 si es a meses sin intereses. No cambia el costo de tus focos: ya van con lo que pagaste."
                    )

                    SectionTitle("¿Cuándo es la primera?")
                    DatePickRow(
                        "Primera mensualidad",
                        state.firstDue,
                        onPick = { pickingDate = true },
                        onClear = { onFirstDue(null) },
                        emptyText = "Sin fecha por ahora (las demás caen cada mes)"
                    )
                    if (state.firstDue == null) {
                        NoticeCard("Sin fechas no te puedo avisar cuando toque pagar. Puedes capturarlas después.", tone = Tone.Blue)
                    }

                    if (state.hasPlan) {
                        SwitchRow(
                            title = "Volver a repartir las mensualidades",
                            subtitle = if (state.months != state.existingMonths) "Con otro plazo siempre se reparten de nuevo."
                            else "Apagado: solo cambian las notas y el interés, sin tocar los montos que ya ajustaste.",
                            checked = state.effectiveRegenerate,
                            onCheckedChange = onRegenerate
                        )
                        if (state.paidCount > 0) {
                            NoticeCard(
                                "Las ${state.paidCount} mensualidades que ya marcaste como pagadas se conservan tal cual; lo que falta se reparte entre las demás.",
                                tone = Tone.Green
                            )
                        }
                    }

                    BigField(state.notes, onNotes, "Nota (opcional)", placeholder = "Visa a 6 meses sin intereses", singleLine = false, minLines = 2)

                    SectionTitle("Así quedan")
                    state.previewError?.let { NoticeCard(it, tone = Tone.Red) }
                    val preview = state.preview
                    if (preview == null && state.previewError == null) {
                        Text("Calculando…", style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary)
                    }
                    preview?.installments?.forEach { installment ->
                        ListCard(
                            title = "Mensualidad ${installment.number} · ${formatMoney(installment.amountMxn)}",
                            subtitle = when {
                                installment.isPaid -> "Pagada el ${formatLongDate(installment.paidOn)}"
                                installment.dueDate != null -> formatLongDate(installment.dueDate)
                                else -> "Sin fecha"
                            },
                            trailing = { Pill(installmentLabel(installment.status), tone = installmentTone(installment.status)) }
                        )
                    }
                }
                BottomDock {
                    state.error?.let { NoticeCard(it, tone = Tone.Red) }
                    BigButton(
                        if (state.hasPlan) "Guardar cambios" else "Guardar plan",
                        onSave,
                        icon = Icons.Filled.Check,
                        loading = state.isSaving,
                        enabled = state.previewError == null
                    )
                }
            }
        }
    }

    if (pickingDate) {
        RodvarDatePickerDialog(
            initialDate = state.firstDue ?: todayIso(),
            onDismiss = { pickingDate = false },
            onConfirm = { onFirstDue(it) }
        )
    }
}
