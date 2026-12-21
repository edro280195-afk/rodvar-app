package com.rodvarled.admin.ui.ads

import android.content.ClipData
import android.content.Context
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import coil3.compose.AsyncImage
import com.rodvarled.admin.data.remote.dto.AdChannel
import com.rodvarled.admin.data.remote.dto.AdKind
import com.rodvarled.admin.data.remote.dto.AdMarker
import com.rodvarled.admin.data.remote.dto.AdMedia
import com.rodvarled.admin.data.remote.dto.AdMediaOption
import com.rodvarled.admin.data.remote.dto.AdReviewItem
import com.rodvarled.admin.data.remote.dto.AdStatus
import com.rodvarled.admin.data.remote.dto.Combo
import com.rodvarled.admin.data.remote.dto.PriceRule
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.data.remote.dto.ReviewDto
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigButtonStyle
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.ConfirmDialog
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.RodvarDatePickerDialog
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.SoftCard
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatLongDate
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.purchases.todayIso
import com.rodvarled.admin.ui.strategy.severityLabel
import com.rodvarled.admin.ui.strategy.severityTone
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarOutline
import com.rodvarled.admin.ui.theme.RodvarPrimary
import com.rodvarled.admin.ui.theme.RodvarSurface
import com.rodvarled.admin.ui.theme.RodvarSurfaceVariant
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

@Composable
fun AdEditorScreen(navController: NavHostController, viewModel: AdEditorViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current

    LaunchedEffect(state.deleted) {
        if (state.deleted) navController.popBackStack()
    }
    // El menú de compartir se abre cuando las fotos ya están bajadas. El texto también se copia por si la app destino lo ignora.
    LaunchedEffect(state.shareData) {
        val data = state.shareData ?: return@LaunchedEffect
        clipboard.setText(AnnotatedString(data.text))
        launchShare(context, data)
        viewModel.shareHandled(data.failed)
    }

    AdEditorContent(
        state = state,
        onBack = { navController.popBackStack() },
        onTitle = viewModel::onTitle,
        onKind = viewModel::onKind,
        onChannel = viewModel::onChannel,
        onProduct = viewModel::onProduct,
        onRule = viewModel::onRule,
        onCombo = viewModel::onCombo,
        onReview = viewModel::onReview,
        onDraft = viewModel::makeDraft,
        onBody = viewModel::onBody,
        onMarker = viewModel::insertMarker,
        onCallToAction = viewModel::onCallToAction,
        onLoadMedia = viewModel::loadMediaOptions,
        onToggleMedia = viewModel::toggleMedia,
        onRemoveMedia = viewModel::removeMedia,
        onConsent = viewModel::setConsent,
        onCopy = {
            clipboard.setText(AnnotatedString(state.finalText))
            viewModel.onCopied()
        },
        onShare = viewModel::share,
        onStatus = viewModel::onStatus,
        onPublishedOn = viewModel::onPublishedOn,
        onNotes = viewModel::onNotes,
        onSave = viewModel::save,
        onAdvance = viewModel::advanceStatus,
        onArchive = viewModel::archive,
        onDelete = viewModel::delete,
        onDismissMessage = viewModel::dismissMessage
    )
}

private fun launchShare(context: Context, data: ShareData) {
    val intent = when {
        data.uris.isEmpty() -> Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, data.text)
        }
        data.uris.size == 1 -> Intent(Intent.ACTION_SEND).apply {
            type = shareMimeType(data.extensions)
            putExtra(Intent.EXTRA_STREAM, data.uris.first())
            putExtra(Intent.EXTRA_TEXT, data.text)
        }
        else -> Intent(Intent.ACTION_SEND_MULTIPLE).apply {
            type = shareMimeType(data.extensions)
            putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(data.uris))
            putExtra(Intent.EXTRA_TEXT, data.text)
        }
    }
    if (data.uris.isNotEmpty()) {
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        val clip = ClipData.newRawUri("fotos", data.uris.first())
        data.uris.drop(1).forEach { clip.addItem(ClipData.Item(it)) }
        intent.clipData = clip
    }
    context.startActivity(Intent.createChooser(intent, "Compartir publicidad"))
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AdEditorContent(
    state: AdEditorUiState,
    onBack: () -> Unit,
    onTitle: (String) -> Unit,
    onKind: (String) -> Unit,
    onChannel: (String) -> Unit,
    onProduct: (ProductDetail) -> Unit,
    onRule: (PriceRule) -> Unit,
    onCombo: (Combo) -> Unit,
    onReview: (ReviewDto) -> Unit,
    onDraft: () -> Unit,
    onBody: (TextFieldValue) -> Unit,
    onMarker: (String) -> Unit,
    onCallToAction: (String) -> Unit,
    onLoadMedia: () -> Unit,
    onToggleMedia: (AdMediaOption) -> Unit,
    onRemoveMedia: (String) -> Unit,
    onConsent: (String, Boolean) -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onStatus: (String) -> Unit,
    onPublishedOn: (String?) -> Unit,
    onNotes: (String) -> Unit,
    onSave: () -> Unit,
    onAdvance: () -> Unit,
    onArchive: () -> Unit,
    onDelete: () -> Unit,
    onDismissMessage: () -> Unit
) {
    var picker by rememberSaveable { mutableStateOf<String?>(null) }
    var showMedia by rememberSaveable { mutableStateOf(false) }
    var askLeave by rememberSaveable { mutableStateOf(false) }
    var askDelete by rememberSaveable { mutableStateOf(false) }
    var askReplaceDraft by rememberSaveable { mutableStateOf(false) }
    var pickingDate by rememberSaveable { mutableStateOf(false) }

    val leave = { if (state.dirty) askLeave = true else onBack() }
    BackHandler(enabled = state.dirty) { askLeave = true }

    Column(modifier = Modifier.fillMaxSize().imePadding()) {
        ScreenHeader(if (state.isEditing) "Cambiar pieza" else "Nueva pieza", subtitle = "Textos y fotos para publicar", onBack = leave)
        if (state.isLoading) {
            FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            return@Column
        }
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            state.message?.let { NoticeCard(it, tone = Tone.Green, icon = Icons.Filled.Check, onClick = onDismissMessage) }
            state.error?.let { NoticeCard(it, tone = Tone.Red, onClick = onDismissMessage) }

            // ---- de qué trata
            SectionTitle("¿De qué trata?")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdKind.ALL.forEach { kind ->
                    ChoicePill(state.kind == kind, kindLabel(kind), { onKind(kind) }, minHeight = 44.dp)
                }
            }
            Text(kindHint(state.kind), style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary)

            SectionTitle("¿Dónde la vas a publicar?")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdChannel.ALL.forEach { channel ->
                    ChoicePill(state.channel == channel, channel, { onChannel(channel) }, minHeight = 44.dp)
                }
            }

            // ---- vínculos según el tipo
            if (needsProduct(state.kind)) {
                LinkRow(
                    label = if (state.kind == AdKind.BEFORE_AFTER) "Producto (opcional)" else "Producto",
                    value = state.productName,
                    placeholder = "Elegir producto",
                    onClick = { picker = "product" }
                )
            }
            if (needsRule(state.kind)) {
                LinkRow(
                    label = "Promoción",
                    value = state.priceRuleName,
                    placeholder = if (state.productId == null) "Primero elige el producto" else "Elegir promoción",
                    enabled = state.productId != null,
                    onClick = { picker = "rule" }
                )
            }
            if (needsCombo(state.kind)) {
                LinkRow("Combo", state.comboName, "Elegir combo", onClick = { picker = "combo" })
            }
            if (needsReview(state.kind)) {
                LinkRow("Reseña", state.reviewLabel, "Elegir reseña aprobada", onClick = { picker = "review" })
            }

            BigButton(
                if (state.body.text.isBlank()) "Armar borrador" else "Armar borrador de nuevo",
                onClick = { if (state.body.text.isBlank()) onDraft() else askReplaceDraft = true },
                icon = Icons.Outlined.AutoAwesome,
                style = BigButtonStyle.Soft,
                enabled = state.canDraft,
                loading = state.isDrafting,
                height = 52.dp
            )
            if (!state.canDraft) {
                Text("Elige lo de arriba para que arme el texto con sus datos.", style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary)
            }
            state.hints.forEach { hint ->
                Text("• $hint", style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary)
            }

            // ---- texto
            SectionTitle("Texto")
            MarkerTextField(value = state.body, onValueChange = onBody, label = "Mensaje")
            MarkerChips(state.markers, onMarker)
            BigField(
                value = state.callToAction,
                onValueChange = onCallToAction,
                label = "Llamada a la acción",
                placeholder = "Agenda tu cita con nosotros.",
                singleLine = false,
                minLines = 2
            )

            // ---- fotos
            SectionTitle("Fotos y videos")
            if (state.media.isEmpty()) {
                Text("Todavía no elegiste fotos.", style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary)
            } else {
                state.media.forEach { media -> MediaRow(media, onConsent = { onConsent(media.key, it) }, onRemove = { onRemoveMedia(media.key) }) }
            }
            BigButton(
                "Elegir fotos y videos",
                onClick = {
                    onLoadMedia()
                    showMedia = true
                },
                icon = Icons.Outlined.Image,
                style = BigButtonStyle.Soft,
                height = 52.dp
            )

            // ---- así se va a copiar + avisos
            SectionTitle("Así se va a copiar")
            PreviewCard(state, onCopy = onCopy, onShare = onShare)
            state.preview?.let { ReviewList(it.review) }

            // ---- estado
            SectionTitle("Estado")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AdStatus.ALL.forEach { status -> ChoicePill(state.status == status, status, { onStatus(status) }, minHeight = 44.dp) }
            }
            if (state.status == AdStatus.PUBLISHED) {
                BigButton(
                    "Publicada el ${formatLongDate(state.publishedOn ?: todayIso())}",
                    onClick = { pickingDate = true },
                    icon = Icons.Outlined.CalendarMonth,
                    style = BigButtonStyle.Ghost,
                    height = 48.dp
                )
            }
            BigField(
                value = state.title,
                onValueChange = onTitle,
                label = "Nombre para encontrarla",
                placeholder = defaultTitle(state.kind, state.channel, state.comboName ?: state.productName),
                supportingText = "Solo lo ves tú; no se publica."
            )
            BigField(
                value = state.notes,
                onValueChange = onNotes,
                label = "Notas (solo para ti)",
                singleLine = false,
                minLines = 2
            )

            if (state.isEditing) {
                if (state.status != AdStatus.ARCHIVED) {
                    BigButton("Archivar", onArchive, style = BigButtonStyle.Ghost, height = 48.dp)
                }
                BigButton("Borrar pieza", { askDelete = true }, style = BigButtonStyle.GhostDanger, height = 48.dp)
            }
        }

        // ---- barra de abajo
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().background(RodvarBackground).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            val next = nextStatusLabel(state.status)
            if (state.isEditing && next != null) {
                BigButton(next, onAdvance, modifier = Modifier.weight(1f), style = BigButtonStyle.Soft, enabled = !state.isSaving, height = 54.dp)
            }
            BigButton(
                if (state.dirty || !state.isEditing) "Guardar" else "Guardada",
                onSave,
                modifier = Modifier.weight(1f),
                style = BigButtonStyle.Primary,
                enabled = state.dirty || !state.isEditing,
                loading = state.isSaving,
                height = 54.dp
            )
        }
    }

    // ---- selectores
    when (picker) {
        "product" -> ChoiceSheet(
            title = "¿Qué producto?",
            choices = state.products.map { Choice(it.id, it.name, "${formatMoney(it.price)} · ${it.stock} en existencia") },
            onPick = { id -> state.products.firstOrNull { it.id == id }?.let(onProduct); picker = null },
            onDismiss = { picker = null }
        )
        "rule" -> ChoiceSheet(
            title = "¿Qué promoción?",
            choices = state.rules.map { Choice(it.id, it.name, ruleSubtitle(it)) },
            emptyText = "Este producto no tiene promociones. Créala primero en Estrategia de precios.",
            onPick = { id -> state.rules.firstOrNull { it.id == id }?.let(onRule); picker = null },
            onDismiss = { picker = null }
        )
        "combo" -> ChoiceSheet(
            title = "¿Qué combo?",
            choices = state.combos.map { Choice(it.id, it.name, "${formatMoney(it.price)} · ${if (it.isCurrent) "vigente" else "fuera de fechas"}") },
            emptyText = "Todavía no hay combos.",
            onPick = { id -> state.combos.firstOrNull { it.id == id }?.let(onCombo); picker = null },
            onDismiss = { picker = null }
        )
        "review" -> ChoiceSheet(
            title = "¿Qué reseña?",
            choices = state.reviews.map { Choice(it.id, it.customerName, "${it.rating} de 5 · ${it.text.take(60)}") },
            emptyText = "No hay reseñas aprobadas todavía.",
            onPick = { id -> state.reviews.firstOrNull { it.id == id }?.let(onReview); picker = null },
            onDismiss = { picker = null }
        )
    }
    if (showMedia) {
        MediaSheet(
            options = state.mediaOptions,
            isLoading = state.isLoadingMedia,
            selected = state.media.map { it.key }.toSet(),
            onToggle = onToggleMedia,
            onDismiss = { showMedia = false }
        )
    }
    if (pickingDate) {
        RodvarDatePickerDialog(
            initialDate = state.publishedOn ?: todayIso(),
            onDismiss = { pickingDate = false },
            onConfirm = {
                onPublishedOn(it)
                pickingDate = false
            }
        )
    }
    if (askLeave) {
        ConfirmDialog(
            title = "¿Salir sin guardar?",
            message = "Los cambios de esta pieza se pierden.",
            confirmLabel = "Salir",
            dismissLabel = "Seguir editando",
            isDanger = true,
            onConfirm = {
                askLeave = false
                onBack()
            },
            onDismiss = { askLeave = false }
        )
    }
    if (askDelete) {
        ConfirmDialog(
            title = "¿Borrar la pieza?",
            message = "Se borra el texto y las fotos elegidas (las fotos originales no se tocan). Queda en la bitácora.",
            confirmLabel = "Borrar",
            isDanger = true,
            onConfirm = {
                askDelete = false
                onDelete()
            },
            onDismiss = { askDelete = false }
        )
    }
    if (askReplaceDraft) {
        ConfirmDialog(
            title = "¿Reemplazar el texto?",
            message = "El borrador nuevo sustituye el mensaje, la llamada a la acción y las fotos que tienes ahora.",
            confirmLabel = "Reemplazar",
            onConfirm = {
                askReplaceDraft = false
                onDraft()
            },
            onDismiss = { askReplaceDraft = false }
        )
    }
}

private fun ruleSubtitle(rule: PriceRule): String {
    val state = when {
        !rule.isActive -> "apagada"
        rule.endsAt != null -> "hasta ${formatLongDate(rule.endsAt)}"
        else -> "sin fecha de fin"
    }
    return "${formatMoney(rule.promoPrice)} · $state"
}

// ---------------------------------------------------------------------- piezas del editor

@Composable
private fun LinkRow(label: String, value: String?, placeholder: String, onClick: () -> Unit, enabled: Boolean = true) {
    SoftCard(onClick = if (enabled) onClick else null, padding = 14.dp, radius = 20.dp) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = RodvarTextSecondary)
        Text(
            value ?: placeholder,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
            color = if (value == null) RodvarTextSecondary else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/** Igual que BigField pero con el cursor a la vista, para poder escribir los marcadores donde está. */
@Composable
private fun MarkerTextField(value: TextFieldValue, onValueChange: (TextFieldValue) -> Unit, label: String) {
    val interaction = remember { MutableInteractionSource() }
    val focused by interaction.collectIsFocusedAsState()
    val shape = RoundedCornerShape(20.dp)
    TextField(
        value = value,
        onValueChange = onValueChange,
        label = { Text(label) },
        minLines = 6,
        textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 17.sp, fontWeight = FontWeight.SemiBold),
        shape = shape,
        interactionSource = interaction,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = RodvarSurface,
            unfocusedContainerColor = RodvarSurface,
            focusedIndicatorColor = Color.Transparent,
            unfocusedIndicatorColor = Color.Transparent
        ),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 160.dp)
            .border(2.dp, if (focused) RodvarPrimary else RodvarOutline, shape)
    )
}

@Composable
private fun MarkerChips(markers: List<AdMarker>, onMarker: (String) -> Unit) {
    if (markers.isEmpty()) return
    Text(
        "Toca un dato para escribirlo donde está el cursor: se llena solo al copiar, con el precio y la vigencia de hoy.",
        style = MaterialTheme.typography.bodySmall,
        color = RodvarTextSecondary
    )
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(markers, key = { it.name }) { marker ->
            ChoicePill(selected = false, label = markerTag(marker.name), onClick = { onMarker(marker.name) }, minHeight = 40.dp)
        }
    }
}

@Composable
private fun MediaRow(media: AdMedia, onConsent: (Boolean) -> Unit, onRemove: () -> Unit) {
    SoftCard(padding = 10.dp, radius = 20.dp) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            MediaThumb(media.thumbnailUrl ?: media.url.takeIf { media.kind == "Foto" }, isVideo = media.kind == "Video", size = 64)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                Text(
                    media.caption ?: if (media.kind == "Video") "Video" else "Foto",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2
                )
                if (media.isClientPhoto) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { onConsent(!media.clientConsent) }) {
                        Checkbox(checked = media.clientConsent, onCheckedChange = onConsent)
                        Text("El cliente aceptó que se publique", style = MaterialTheme.typography.bodySmall)
                    }
                    if (media.needsConsent()) {
                        Pill("Sin permiso marcado", tone = Tone.Amber)
                    }
                }
            }
            IconButton(onClick = onRemove) { Icon(Icons.Filled.Close, contentDescription = "Quitar") }
        }
    }
}

@Composable
private fun MediaThumb(url: String?, isVideo: Boolean, size: Int) {
    Box(
        modifier = Modifier.size(size.dp).clip(RoundedCornerShape(14.dp)).background(RodvarSurfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        if (url != null) {
            AsyncImage(model = url, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        }
        if (isVideo) {
            Icon(Icons.Outlined.Videocam, contentDescription = "Video", tint = if (url != null) Color.White else RodvarTextSecondary)
        } else if (url == null) {
            Icon(Icons.Outlined.Image, contentDescription = null, tint = RodvarTextSecondary)
        }
    }
}

@Composable
private fun PreviewCard(state: AdEditorUiState, onCopy: () -> Unit, onShare: () -> Unit) {
    val text = state.finalText
    SoftCard(padding = 16.dp, radius = 24.dp, color = RodvarSurfaceVariant) {
        if (text.isBlank()) {
            Text("Escribe el mensaje o arma un borrador para ver cómo queda.", style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary)
        } else {
            Text(text, style = MaterialTheme.typography.bodyLarge)
            val over = isOverLimit(text.length, state.channel)
            Text(
                counterText(text.length, state.channel),
                style = MaterialTheme.typography.labelMedium,
                color = if (over) MaterialTheme.colorScheme.error else RodvarTextSecondary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth().padding(top = 12.dp)) {
            BigButton("Copiar texto", onCopy, modifier = Modifier.weight(1f), icon = Icons.Outlined.ContentCopy, style = BigButtonStyle.Soft, enabled = text.isNotBlank(), height = 52.dp)
            BigButton(
                if (state.media.isEmpty()) "Compartir" else "Compartir con fotos",
                onShare,
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Share,
                style = BigButtonStyle.Primary,
                enabled = text.isNotBlank() || state.media.isNotEmpty(),
                loading = state.isSharing,
                height = 52.dp
            )
        }
        if (state.media.isNotEmpty()) {
            Text(
                "Al compartir con fotos el texto también queda copiado: si la aplicación no lo toma, pégalo.",
                style = MaterialTheme.typography.bodySmall,
                color = RodvarTextSecondary,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
private fun ReviewList(items: List<AdReviewItem>) {
    if (items.isEmpty()) {
        Pill("Sin avisos", tone = Tone.Green, icon = Icons.Filled.Check)
        return
    }
    SectionTitle("Antes de publicar")
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { item ->
            val tone = severityTone(item.severity)
            SoftCard(color = tone.container, contentColor = tone.content, padding = 12.dp, radius = 18.dp) {
                Text(severityLabel(item.severity), style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold))
                Text(item.message, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 2.dp))
            }
        }
        Text("Son avisos: la pieza se puede guardar y copiar de todos modos.", style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary)
    }
}

// ---------------------------------------------------------------------- hojas

private data class Choice(val id: Int, val title: String, val subtitle: String?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ChoiceSheet(
    title: String,
    choices: List<Choice>,
    onPick: (Int) -> Unit,
    onDismiss: () -> Unit,
    emptyText: String = "No hay nada para elegir."
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RodvarBackground,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 620.dp).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 24.dp)
        ) {
            Text(title, style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
            if (choices.isEmpty()) {
                Text(emptyText, style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary, modifier = Modifier.padding(vertical = 16.dp))
            }
            choices.forEach { choice ->
                SoftCard(onClick = { onPick(choice.id) }, padding = 14.dp, radius = 20.dp) {
                    Text(choice.title, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold))
                    choice.subtitle?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary) }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MediaSheet(
    options: List<AdMediaOption>,
    isLoading: Boolean,
    selected: Set<String>,
    onToggle: (AdMediaOption) -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RodvarBackground,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text("Fotos y videos", style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold))
            Text(
                "Toca para elegir (hasta $MAX_AD_MEDIA). Las de tu galería e instalaciones muestran el carro de un cliente: confirma su permiso al elegirlas.",
                style = MaterialTheme.typography.bodySmall,
                color = RodvarTextSecondary,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            when {
                isLoading && options.isEmpty() -> FullScreenLoading(Modifier.fillMaxWidth().heightIn(min = 160.dp))
                options.isEmpty() -> Text("No hay fotos para elegir.", style = MaterialTheme.typography.bodyMedium, color = RodvarTextSecondary, modifier = Modifier.padding(vertical = 16.dp))
                else -> LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp)
                ) {
                    gridItems(options, key = { mediaKey(it.source, it.sourceId, it.url) }) { option ->
                        val isSelected = mediaKey(option.source, option.sourceId, option.url) in selected
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 110.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .border(BorderStroke(if (isSelected) 3.dp else 1.dp, if (isSelected) RodvarPrimary else RodvarOutline), RoundedCornerShape(16.dp))
                                .clickable { onToggle(option) }
                        ) {
                            MediaThumb(option.thumbnailUrl ?: option.url.takeIf { option.kind == "Foto" }, isVideo = option.kind == "Video", size = 110)
                            if (isSelected) {
                                Icon(
                                    Icons.Filled.Check,
                                    contentDescription = "Elegida",
                                    tint = Color.White,
                                    modifier = Modifier.align(Alignment.TopEnd).padding(6.dp).size(22.dp).clip(RoundedCornerShape(11.dp)).background(RodvarPrimary)
                                )
                            }
                            if (option.isClientPhoto) {
                                Text(
                                    "Cliente",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.align(Alignment.BottomStart).padding(6.dp).clip(RoundedCornerShape(8.dp)).background(Color(0x99000000)).padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
            BigButton("Listo", onDismiss, style = BigButtonStyle.Primary, height = 52.dp, modifier = Modifier.padding(top = 12.dp))
        }
    }
}
