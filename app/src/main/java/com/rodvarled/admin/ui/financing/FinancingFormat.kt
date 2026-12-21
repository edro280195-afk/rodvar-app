package com.rodvarled.admin.ui.financing

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.rodvarled.admin.data.remote.dto.FinancingAlert
import com.rodvarled.admin.data.remote.dto.InstallmentStatus
import com.rodvarled.admin.data.remote.dto.PurchaseInstallment
import com.rodvarled.admin.data.remote.dto.RecoveryStatus
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.strategy.severityRank
import com.rodvarled.admin.ui.strategy.severityTone
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/** Color de una mensualidad según cómo va: verde pagada, rojo vencida, ámbar próxima. */
fun installmentTone(status: String): Tone = when (status) {
    InstallmentStatus.PAID -> Tone.Green
    InstallmentStatus.OVERDUE -> Tone.Red
    InstallmentStatus.SOON -> Tone.Amber
    InstallmentStatus.PENDING -> Tone.Blue
    else -> Tone.Gray
}

fun installmentLabel(status: String): String = when (status) {
    InstallmentStatus.PAID -> "Pagada"
    InstallmentStatus.OVERDUE -> "Vencida"
    InstallmentStatus.SOON -> "Próxima"
    InstallmentStatus.PENDING -> "Pendiente"
    else -> "Sin fecha"
}

/** "vence en 4 días", "venció hace 5 días", "vence hoy". */
fun dueText(days: Int): String = when {
    days < -1 -> "venció hace ${-days} días"
    days == -1 -> "venció ayer"
    days == 0 -> "vence hoy"
    days == 1 -> "vence mañana"
    else -> "vence en $days días"
}

/** La línea de abajo de una mensualidad: cuándo toca, o cuándo y cuánto se pagó. */
fun installmentSubtitle(installment: PurchaseInstallment): String {
    val parts = mutableListOf<String>()
    if (installment.isPaid) {
        parts += "Pagada el ${formatLongDate(installment.paidOn)}"
        val paid = installment.paidAmountMxn
        if (paid != null && kotlin.math.abs(paid - installment.amountMxn) > 0.009) parts += "pagaste ${formatMoney(paid)}"
    } else {
        parts += if (installment.dueDate != null) formatLongDate(installment.dueDate) else "Sin fecha"
        installment.daysToDue?.let { parts += dueText(it) }
        if (installment.coveredByRecovered) parts += "ya la cubren tus ventas"
    }
    installment.notes?.takeIf { it.isNotBlank() }?.let { parts += it }
    return parts.joinToString(" · ")
}

fun recoveryTone(status: String): Tone = when (status) {
    RecoveryStatus.RECOVERED -> Tone.Green
    RecoveryStatus.PROJECTED -> Tone.Blue
    RecoveryStatus.NOT_ENOUGH -> Tone.Amber
    else -> Tone.Gray
}

fun recoveryLabel(status: String): String = when (status) {
    RecoveryStatus.RECOVERED -> "Recuperado"
    RecoveryStatus.PROJECTED -> "En camino de recuperarse"
    RecoveryStatus.NOT_ENOUGH -> "No alcanza"
    RecoveryStatus.NO_SALES -> "Sin ventas todavía"
    else -> "Aún no llega"
}

fun purchaseStatusText(status: String): String = if (status == "Recibida") "Recibida" else "En camino"

/** "+$1,200" si sobra y "−$300" si falta. */
fun signedMoney(value: Double): String =
    if (value < 0) "−" + formatMoney(-value) else "+" + formatMoney(value)

/** Los avisos más graves primero; con tope para no llenar la pantalla. */
@Composable
fun AlertList(alerts: List<FinancingAlert>, modifier: Modifier = Modifier, max: Int = 4) {
    if (alerts.isEmpty()) return
    val sorted = alerts.sortedBy { severityRank(it.severity) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        sorted.take(max).forEach { alert -> NoticeCard(alert.message, tone = severityTone(alert.severity)) }
        if (sorted.size > max) {
            Text(
                "y ${sorted.size - max} aviso${if (sorted.size - max == 1) "" else "s"} más en el detalle de cada compra",
                style = MaterialTheme.typography.bodySmall,
                color = RodvarTextSecondary,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}

/** Una cifra con su etiqueta, para las tarjetas de resumen. */
@Composable
fun MoneyStat(label: String, value: String, modifier: Modifier = Modifier, emphasis: Boolean = false) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth().padding(vertical = 3.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary)
        Text(
            value,
            style = if (emphasis) MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
            else MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
        )
    }
}

/** Fila para elegir una fecha. Con `onClear` se puede dejar sin fecha. */
@Composable
fun DatePickRow(
    label: String,
    value: String?,
    onPick: () -> Unit,
    modifier: Modifier = Modifier,
    onClear: (() -> Unit)? = null,
    emptyText: String = "Sin fecha"
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = modifier.fillMaxWidth()) {
        ListCard(
            title = label,
            subtitle = if (value == null) emptyText else formatLongDate(value),
            onClick = onPick,
            trailing = { Pill(if (value == null) "Elegir" else "Cambiar", tone = Tone.Blue) }
        )
        if (value != null && onClear != null) {
            com.rodvarled.admin.ui.components.BigButton(
                "Dejar sin fecha",
                onClear,
                style = com.rodvarled.admin.ui.components.BigButtonStyle.Ghost,
                height = 44.dp
            )
        }
    }
}
