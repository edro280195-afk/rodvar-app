package com.rodvarled.admin.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rodvarled.admin.ui.theme.RodvarAmberContainer
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarLed
import com.rodvarled.admin.ui.theme.RodvarNight
import com.rodvarled.admin.ui.theme.RodvarOnAmberContainer
import com.rodvarled.admin.ui.theme.RodvarOnRedContainer
import com.rodvarled.admin.ui.theme.RodvarOnSecondaryContainer
import com.rodvarled.admin.ui.theme.RodvarOutline
import com.rodvarled.admin.ui.theme.RodvarPrimary
import com.rodvarled.admin.ui.theme.RodvarPrimaryContainer
import com.rodvarled.admin.ui.theme.RodvarPrimaryDark
import com.rodvarled.admin.ui.theme.RodvarRedContainer
import com.rodvarled.admin.ui.theme.RodvarSecondaryContainer
import com.rodvarled.admin.ui.theme.RodvarSurface
import com.rodvarled.admin.ui.theme.RodvarSurfaceVariant
import com.rodvarled.admin.ui.theme.RodvarTextPrimary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

/*
 * Piezas del diseño "sigue la luz" que comparten las pantallas:
 * encabezados grandes, tarjetas redondeadas, opciones tipo botón y una zona fija abajo para la acción principal.
 */

/** Color según lo que significa: azul avanza, verde es dinero o listo, ámbar falta algo, rojo borra o alerta. */
enum class Tone(val container: Color, val content: Color) {
    Blue(RodvarPrimaryContainer, RodvarPrimaryDark),
    Green(RodvarSecondaryContainer, RodvarOnSecondaryContainer),
    Amber(RodvarAmberContainer, RodvarOnAmberContainer),
    Red(RodvarRedContainer, RodvarOnRedContainer),
    Gray(RodvarSurfaceVariant, Color(0xFF39435E)),
    Night(RodvarNight, RodvarLed),
    White(RodvarSurface, RodvarTextPrimary)
}

// ---------- Encabezados ----------

@Composable
fun BackButton(onClick: () -> Unit, modifier: Modifier = Modifier, dark: Boolean = false) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (dark) Color.White.copy(alpha = 0.12f) else RodvarSurface,
        contentColor = if (dark) Color.White else RodvarTextPrimary,
        modifier = modifier.size(52.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Regresar", modifier = Modifier.size(26.dp))
        }
    }
}

/** Título grande de pantalla. Con `onBack` muestra el botón de regresar. */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailing: @Composable RowScope.() -> Unit = {}
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 12.dp)
    ) {
        if (onBack != null) BackButton(onBack)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontSize = if (onBack != null) 25.sp else 30.sp,
                    lineHeight = if (onBack != null) 29.sp else 34.sp
                ),
                color = RodvarTextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = RodvarTextSecondary
                )
            }
        }
        trailing()
    }
}

/** Botón chico del encabezado: icono con palabra. */
@Composable
fun HeaderAction(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier, tone: Tone = Tone.White) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = tone.container,
        contentColor = tone.content,
        modifier = modifier
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.heightIn(min = 52.dp).widthIn(min = 52.dp).padding(horizontal = 14.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(8.dp))
            Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.Bold))
        }
    }
}

/** Encabezado de "una pregunta por pantalla": regresar, avance y la pregunta. */
@Composable
fun StepHeader(
    question: String,
    step: Int,
    total: Int,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    hint: String? = null,
    label: String = "$step de $total"
) {
    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 10.dp, bottom = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            BackButton(onBack)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.weight(1f).semantics { contentDescription = "Paso $step de $total" }
            ) {
                repeat(total) { index ->
                    Box(
                        Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (index < step) RodvarPrimary else Color(0xFFCBD4EA))
                    )
                }
            }
            Text(label, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold), color = RodvarTextSecondary)
        }
        Column {
            Text(
                question,
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 30.sp, lineHeight = 33.sp),
                color = RodvarTextPrimary
            )
            if (hint != null) {
                Text(hint, style = MaterialTheme.typography.bodyLarge, color = RodvarTextSecondary, modifier = Modifier.padding(top = 4.dp))
            }
        }
    }
}

/** Zona fija de abajo donde vive la acción principal. */
@Composable
fun BottomDock(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier
            .fillMaxWidth()
            .background(RodvarBackground)
            .navigationBarsPadding()
            .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 14.dp),
        content = content
    )
}

// ---------- Tarjetas y filas ----------

@Composable
fun SoftCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = RodvarSurface,
    contentColor: Color = RodvarTextPrimary,
    padding: Dp = 18.dp,
    radius: Dp = 28.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(radius)
    val body: @Composable () -> Unit = { Column(modifier = Modifier.padding(padding), content = content) }
    if (onClick != null) {
        Surface(onClick = onClick, shape = shape, color = color, contentColor = contentColor, modifier = modifier.fillMaxWidth(), content = body)
    } else {
        Surface(shape = shape, color = color, contentColor = contentColor, modifier = modifier.fillMaxWidth(), content = body)
    }
}

@Composable
fun IconTile(icon: ImageVector, modifier: Modifier = Modifier, tone: Tone = Tone.Blue, size: Dp = 52.dp) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.36f))
            .background(tone.container)
    ) {
        Icon(icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(size * 0.5f))
    }
}

/** Cuadro con las iniciales de una persona. */
@Composable
fun InitialsTile(name: String, modifier: Modifier = Modifier, tone: Tone = Tone.Blue, size: Dp = 52.dp) {
    val initials = name.trim().split(" ").filter { it.isNotBlank() }.take(2)
        .mapNotNull { it.firstOrNull()?.uppercase() }.joinToString("")
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.36f))
            .background(tone.container)
    ) {
        Text(
            initials.ifBlank { "?" },
            style = MaterialTheme.typography.headlineSmall.copy(fontSize = (size.value * 0.36f).sp),
            color = tone.content
        )
    }
}

@Composable
fun Pill(text: String, modifier: Modifier = Modifier, tone: Tone = Tone.Blue, icon: ImageVector? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .clip(RoundedCornerShape(99.dp))
            .background(tone.container)
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = tone.content, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
        }
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = tone.content, maxLines = 1)
    }
}

/** Dato con icono: título grande y explicación debajo. */
@Composable
fun FactRow(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    tone: Tone = Tone.Blue,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        IconTile(icon, tone = tone, size = 46.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold),
                    color = RodvarTextSecondary
                )
            }
        }
        trailing?.invoke()
    }
}

/** Renglón de lista en forma de tarjeta. */
@Composable
fun ListCard(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    color: Color = RodvarSurface,
    contentColor: Color = RodvarTextPrimary,
    border: BorderStroke? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    val shape = RoundedCornerShape(24.dp)
    val body: @Composable () -> Unit = {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(13.dp),
            modifier = Modifier.heightIn(min = 72.dp).padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            leading?.invoke()
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold))
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = contentColor.copy(alpha = 0.74f)
                    )
                }
            }
            trailing?.invoke()
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, shape = shape, color = color, contentColor = contentColor, border = border, modifier = modifier.fillMaxWidth(), content = body)
    } else {
        Surface(shape = shape, color = color, contentColor = contentColor, border = border, modifier = modifier.fillMaxWidth(), content = body)
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable RowScope.() -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier.fillMaxWidth().padding(top = 4.dp)
    ) {
        Text(text, style = MaterialTheme.typography.titleLarge.copy(fontSize = 19.sp), color = RodvarTextPrimary, modifier = Modifier.weight(1f))
        trailing()
    }
}

// ---------- Elegir ----------

/** Opción grande (se usa en cuadrícula): al elegirla se pinta de azul. */
@Composable
fun BigOption(
    selected: Boolean,
    icon: ImageVector,
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    minHeight: Dp = 112.dp
) {
    val shape = RoundedCornerShape(26.dp)
    val content = if (selected) Color.White else RodvarTextPrimary
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(shape)
            .background(if (selected) RodvarPrimary else RodvarSurface)
            .border(2.dp, if (selected) RodvarPrimary else RodvarOutline, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(32.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = content,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 7.dp)
        )
        if (subtitle != null) {
            Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold), color = content, textAlign = TextAlign.Center)
        }
    }
}

/** Opción en píldora (filtros, horas, formas de pago…). */
@Composable
fun ChoicePill(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    minHeight: Dp = 48.dp
) {
    val shape = RoundedCornerShape(99.dp)
    val content = if (selected) Color.White else RodvarTextPrimary
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = minHeight)
            .clip(shape)
            .background(if (selected) RodvarPrimary else RodvarSurface)
            .border(2.dp, if (selected) RodvarPrimary else RodvarOutline, shape)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp)
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = content, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(label, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold), color = content, maxLines = 1)
    }
}

/** Menos / número / más, con botones grandes. */
@Composable
fun CountStepper(
    value: Int,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    what: String,
    modifier: Modifier = Modifier,
    canMinus: Boolean = true,
    canPlus: Boolean = true
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier) {
        StepperButton(Icons.Filled.Remove, "Quitar $what", Tone.Blue.container, Tone.Blue.content, canMinus, onMinus)
        Text(
            value.toString(),
            style = MaterialTheme.typography.headlineMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(min = 40.dp)
        )
        StepperButton(Icons.Filled.Add, "Agregar $what", RodvarPrimary, Color.White, canPlus, onPlus)
    }
}

@Composable
private fun StepperButton(icon: ImageVector, label: String, container: Color, content: Color, enabled: Boolean, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(18.dp),
        color = if (enabled) container else RodvarSurfaceVariant,
        contentColor = if (enabled) content else RodvarTextSecondary.copy(alpha = 0.5f),
        modifier = Modifier.size(52.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(icon, contentDescription = label, modifier = Modifier.size(26.dp))
        }
    }
}

/** Número que se puede escribir o mover con botones grandes de menos y más. */
@Composable
fun NumberStepper(
    value: String,
    onValueChange: (String) -> Unit,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    canMinus: Boolean = true,
    canPlus: Boolean = true,
    decimal: Boolean = false,
    prefix: String? = null,
    suffix: String? = null
) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = modifier.fillMaxWidth()) {
        StepperButton(Icons.Filled.Remove, "Quitar: $label", Tone.Blue.container, Tone.Blue.content, canMinus, onMinus)
        BigField(
            value = value,
            onValueChange = { text -> onValueChange(text.filter { it.isDigit() || (decimal && it == '.') }.take(7)) },
            label = if (suffix == null) label else "$label ($suffix)",
            prefix = prefix,
            big = true,
            keyboardOptions = KeyboardOptions(keyboardType = if (decimal) KeyboardType.Decimal else KeyboardType.Number),
            modifier = Modifier.weight(1f)
        )
        StepperButton(Icons.Filled.Add, "Agregar: $label", RodvarPrimary, Color.White, canPlus, onPlus)
    }
}

/** Botón cuadrado con icono arriba y palabra abajo (WhatsApp, Llamar, Cómo llegar…). */
@Composable
fun ActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    container: Color = RodvarSurface,
    content: Color = RodvarTextPrimary,
    enabled: Boolean = true
) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(26.dp),
        color = container,
        contentColor = content,
        interactionSource = interaction,
        modifier = modifier.pressScale(interaction)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.heightIn(min = 80.dp).padding(8.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(28.dp))
            Text(
                label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }
}

// ---------- Escribir ----------

/** Campo grande y blanco. La etiqueta vive dentro de la caja. */
@Composable
fun BigField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    icon: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null,
    singleLine: Boolean = true,
    minLines: Int = 1,
    big: Boolean = false,
    enabled: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    supportingText: String? = null,
    /** Algo propio al inicio de la caja (por ejemplo la lada). Si viene, se usa en vez del icono. */
    leading: @Composable (() -> Unit)? = null,
    /** Texto fijo antes de lo que se escribe, como "$". */
    prefix: String? = null
) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(20.dp)

    Column(modifier = modifier.fillMaxWidth()) {
        TextField(
            value = value,
            onValueChange = onValueChange,
            label = { Text(label) },
            placeholder = placeholder?.let { { Text(it) } },
            leadingIcon = leading ?: icon?.let { { Icon(it, contentDescription = null) } },
            prefix = prefix?.let { { Text(it) } },
            trailingIcon = trailing,
            singleLine = singleLine,
            minLines = minLines,
            enabled = enabled,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            visualTransformation = visualTransformation,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontSize = if (big) 22.sp else 17.sp,
                fontWeight = FontWeight.SemiBold
            ),
            shape = shape,
            interactionSource = interaction,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = RodvarSurface,
                unfocusedContainerColor = RodvarSurface,
                disabledContainerColor = RodvarSurfaceVariant,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent
            ),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = if (big) 66.dp else 58.dp)
                .border(2.dp, if (focused) RodvarPrimary else RodvarOutline, shape)
        )
        if (supportingText != null) {
            Text(
                supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = RodvarTextSecondary,
                modifier = Modifier.padding(start = 6.dp, top = 4.dp)
            )
        }
    }
}

/** Aviso de color: una frase corta que hay que leer. */
@Composable
fun NoticeCard(
    text: String,
    modifier: Modifier = Modifier,
    tone: Tone = Tone.Amber,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    SoftCard(modifier = modifier, onClick = onClick, color = tone.container, contentColor = tone.content, padding = 16.dp, radius = 24.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (icon != null) {
                Icon(icon, contentDescription = null)
                Spacer(Modifier.width(10.dp))
            }
            Text(text, style = MaterialTheme.typography.titleSmall.copy(fontSize = 15.sp), modifier = Modifier.weight(1f))
        }
    }
}

/** Renglón con interruptor: se puede tocar en cualquier parte. */
@Composable
fun SwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    tone: Tone = Tone.Blue
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(13.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(RodvarSurface)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .heightIn(min = 68.dp)
            .padding(horizontal = 14.dp, vertical = 11.dp)
    ) {
        if (icon != null) IconTile(icon, tone = tone, size = 42.dp)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), color = RodvarTextPrimary)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold), color = RodvarTextSecondary)
            }
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Fila que abre o cierra la parte opcional de un formulario. */
@Composable
fun ExpandRow(text: String, expanded: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(RodvarSurface)
            .clickable(onClickLabel = if (expanded) "Cerrar" else "Abrir", onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = 18.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge.copy(fontSize = 15.sp, fontWeight = FontWeight.ExtraBold), modifier = Modifier.weight(1f))
        Icon(icon, contentDescription = null)
    }
}
