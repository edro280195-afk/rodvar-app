package com.rodvarled.admin.ui.inventory

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BigOption
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.NumberStepper
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/** Motivo que entiende el servidor y cómo se le dice a la persona. */
val STOCK_ADJUST_REASONS = listOf(
    "Ajuste" to "Ajuste",
    "Merma" to "Se rompió",
    "Devolucion" to "Devolución",
    "Conteo" to "Lo conté",
    "Otro" to "Otro"
)

/**
 * Corregir cantidad: salieron o entraron, cuántos y qué pasó.
 * `onApply` recibe el id del tipo de foco (o null si no maneja medidas).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CorrectStockSheetContent(
    product: ProductDetail,
    initialBulbTypeId: Int?,
    onApply: (bulbTypeId: Int?, delta: Int, reason: String, note: String?) -> Unit
) {
    var bulbTypeId by remember { mutableStateOf(initialBulbTypeId ?: product.variants.firstOrNull()?.bulbTypeId) }
    var entering by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("1") }
    var reason by remember { mutableStateOf(STOCK_ADJUST_REASONS.first().first) }
    var note by remember { mutableStateOf("") }

    val current = product.variants.firstOrNull { it.bulbTypeId == bulbTypeId }?.stock ?: product.stock
    val typed = text.toIntOrNull() ?: 0
    // No se pueden sacar más de los que hay.
    val amount = if (entering) typed else typed.coerceAtMost(current)

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(start = 20.dp, end = 20.dp, bottom = 24.dp)
    ) {
        Column {
            Text("Corregir cantidad", style = MaterialTheme.typography.headlineSmall)
            Text("${product.name} · hoy hay $current", style = MaterialTheme.typography.bodyLarge, color = RodvarTextSecondary)
        }
        if (product.variants.isNotEmpty()) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                product.variants.forEach { variant ->
                    ChoicePill(bulbTypeId == variant.bulbTypeId, variant.bulbTypeName, { bulbTypeId = variant.bulbTypeId }, minHeight = 44.dp)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            BigOption(!entering, Icons.Filled.Remove, "Salieron", { entering = false }, Modifier.weight(1f), minHeight = 88.dp)
            BigOption(entering, Icons.Filled.Add, "Entraron", { entering = true }, Modifier.weight(1f), minHeight = 88.dp)
        }
        NumberStepper(
            value = text,
            onValueChange = { text = it },
            onMinus = { text = (amount - 1).coerceAtLeast(1).toString() },
            onPlus = { text = (amount + 1).toString() },
            label = "¿Cuántos?",
            canMinus = amount > 1,
            canPlus = entering || amount < current
        )
        SectionTitle("¿Qué pasó?")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            STOCK_ADJUST_REASONS.forEach { (value, label) ->
                ChoicePill(reason == value, label, { reason = value }, minHeight = 44.dp)
            }
        }
        BigField(value = note, onValueChange = { note = it }, label = "Nota (si quieres)")
        if (entering) {
            Text(
                "Si es mercancía nueva usa «Llegaron más»: ahí se guarda lo que costó y salen las etiquetas.",
                style = MaterialTheme.typography.bodyMedium,
                color = RodvarTextSecondary
            )
        }
        val result = if (entering) current + amount else current - amount
        BigButton(
            text = when {
                !entering && current == 0 -> "No hay ninguno que sacar"
                amount <= 0 -> "Pon cuántos"
                else -> "Quedarán $result: guardar"
            },
            onClick = { onApply(bulbTypeId, if (entering) amount else -amount, reason, note.trim().ifBlank { null }) },
            icon = Icons.Filled.Check,
            enabled = amount > 0
        )
    }
}
