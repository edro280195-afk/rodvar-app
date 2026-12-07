package com.rodvarled.admin.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.rodvarled.admin.core.pricing.ChargeMath
import com.rodvarled.admin.core.pricing.listPriceFor
import com.rodvarled.admin.core.pricing.stockFor
import com.rodvarled.admin.data.remote.dto.BulbTypeVariant
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarRed
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/** "$1,200" o "$1,200.50": pesos sin decimales cuando son exactos. */
fun formatMoney(value: Double): String {
    val rounded = ChargeMath.round2(value)
    return if (rounded == kotlin.math.floor(rounded)) "$${"%,.0f".format(java.util.Locale.US, rounded)}"
    else "$${"%,.2f".format(java.util.Locale.US, rounded)}"
}

/**
 * Campo para capturar dinero sin tanto rollo: solo números y punto, con "$" fijo.
 * Mientras se escribe respeta lo que el usuario teclea; al soltarlo refleja el valor real
 * (por ejemplo, cuando el total se reparte entre los renglones).
 */
@Composable
fun MoneyField(
    value: Double,
    onValueChange: (Double) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    supportingText: String? = null,
    big: Boolean = false
) {
    var text by remember { mutableStateOf(ChargeMath.formatInput(value)) }
    var focused by remember { mutableStateOf(false) }

    LaunchedEffect(value, focused) {
        if (!focused) text = ChargeMath.formatInput(value)
    }

    BigField(
        value = text,
        onValueChange = { raw ->
            val clean = raw.filter { it.isDigit() || it == '.' }
            val parts = clean.split('.')
            // Un solo punto decimal y máximo dos decimales.
            val normalized = if (parts.size > 1) parts[0] + "." + parts.drop(1).joinToString("").take(2) else clean
            text = normalized
            onValueChange(ChargeMath.parseMoney(normalized) ?: 0.0)
        },
        label = label,
        prefix = "$",
        big = big,
        supportingText = supportingText,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier.onFocusChanged { focused = it.hasFocus }
    )
}

/**
 * "¿Qué foco?": lista con buscador. Cada toque suma una pieza y la etiqueta muestra cuántas lleva.
 * Las variantes (H11, 9005…) aparecen como renglones aparte.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductPickerSheet(
    products: List<ProductDetail>,
    countOf: (productId: Int, variantId: Int?) -> Int,
    onPick: (ProductDetail, BulbTypeVariant?) -> Unit,
    onDismiss: () -> Unit,
    title: String = "¿Qué foco?",
    /** false al recibir mercancía: también aparecen los productos que hoy no tienen existencia. */
    onlyInStock: Boolean = true,
    /** Si viene, se ofrece leer la etiqueta con la cámara. */
    onScan: (() -> Unit)? = null
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RodvarBackground,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        ProductPickerContent(products, countOf, onPick, onDismiss, title, onlyInStock, onScan)
    }
}

@Composable
fun ProductPickerContent(
    products: List<ProductDetail>,
    countOf: (productId: Int, variantId: Int?) -> Int,
    onPick: (ProductDetail, BulbTypeVariant?) -> Unit,
    onDone: () -> Unit,
    title: String = "¿Qué foco?",
    onlyInStock: Boolean = true,
    onScan: (() -> Unit)? = null
) {
    var query by remember { mutableStateOf("") }

    val rows = remember(products, query, onlyInStock) {
        val needle = query.trim().lowercase()
        products.flatMap { product ->
            val base = if (product.variants.isEmpty() || product.stock > 0 || !onlyInStock) listOf(product to null as BulbTypeVariant?) else emptyList()
            val variants = product.variants.map { product to it as BulbTypeVariant? }
            (base + variants).filter { (p, v) -> !onlyInStock || p.stockFor(v) > 0 }
        }.filter { (p, v) ->
            needle.isEmpty() || "${p.name} ${v?.bulbTypeName.orEmpty()}".lowercase().contains(needle)
        }
    }
    val chosen = rows.sumOf { (p, v) -> countOf(p.id, v?.id) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(horizontal = 20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(title, style = MaterialTheme.typography.headlineSmall)
            if (onScan != null) {
                BigButton("Leer la etiqueta con la cámara", onScan, icon = Icons.Filled.QrCodeScanner, style = BigButtonStyle.Night)
            }
            BigField(
                value = query,
                onValueChange = { query = it },
                label = "Búscalo",
                placeholder = "Nombre o medida (H11, 9005…)",
                icon = Icons.Filled.Search
            )
        }
        if (rows.isEmpty()) {
            Text(
                if (onlyInStock) "No hay focos con existencia que coincidan." else "No hay focos que coincidan.",
                style = MaterialTheme.typography.bodyLarge,
                color = RodvarTextSecondary,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
            )
        }
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            items(rows, key = { (p, v) -> "${p.id}-${v?.id}" }) { (product, variant) ->
                ProductRow(
                    product = product,
                    variant = variant,
                    count = countOf(product.id, variant?.id),
                    onClick = { onPick(product, variant) }
                )
            }
        }
        BottomDock {
            BigButton(
                if (chosen > 0) "Listo · $chosen ${if (chosen == 1) "foco" else "focos"}" else "Cerrar",
                onDone,
                icon = Icons.Filled.Check,
                style = if (chosen > 0) BigButtonStyle.Primary else BigButtonStyle.Soft
            )
        }
    }
}

@Composable
private fun ProductRow(product: ProductDetail, variant: BulbTypeVariant?, count: Int, onClick: () -> Unit) {
    val stock = product.stockFor(variant)
    SoftCard(onClick = onClick, padding = 12.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
            IconTile(Icons.Outlined.Lightbulb, tone = Tone.Amber, size = 48.dp)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    listOfNotNull(product.name, variant?.bulbTypeName?.takeIf { it.isNotBlank() }).joinToString(" · "),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                )
                Text(
                    "${formatMoney(product.listPriceFor(variant))} · ${if (stock == 1) "queda 1" else "quedan $stock"}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = if (stock <= 1) RodvarRed else RodvarTextSecondary
                )
            }
            if (count > 0) Pill("Lleva $count", tone = Tone.Green, icon = Icons.Filled.Check)
            else Pill("Elegir", tone = Tone.Blue)
        }
    }
}
