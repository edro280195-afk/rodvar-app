package com.rodvarled.admin.ui.ads

import com.rodvarled.admin.data.remote.dto.AdChannel
import com.rodvarled.admin.data.remote.dto.AdKind
import com.rodvarled.admin.data.remote.dto.AdMedia
import com.rodvarled.admin.data.remote.dto.AdStatus
import com.rodvarled.admin.ui.components.Tone
import java.util.Locale

// Funciones puras de la pantalla de publicidad: textos, colores, y el manejo del texto con marcadores.

/** Máximo de fotos y videos por pieza (igual que en el servidor). */
const val MAX_AD_MEDIA = 10

fun kindLabel(kind: String): String = when (kind) {
    AdKind.PRODUCT -> "Producto"
    AdKind.OFFER -> "Oferta"
    AdKind.COMBO -> "Combo"
    AdKind.BEFORE_AFTER -> "Antes y después"
    AdKind.REVIEW -> "Reseña"
    AdKind.GENERAL -> "Mensaje libre"
    else -> kind
}

fun kindHint(kind: String): String = when (kind) {
    AdKind.PRODUCT -> "Un foco con su ficha y su precio"
    AdKind.OFFER -> "Una promoción con su precio y vigencia"
    AdKind.COMBO -> "Un combo con lo que incluye"
    AdKind.BEFORE_AFTER -> "Una instalación, antes y después"
    AdKind.REVIEW -> "Lo que dijo un cliente"
    else -> "Un mensaje que escribes tú"
}

fun statusTone(status: String): Tone = when (status) {
    AdStatus.READY -> Tone.Blue
    AdStatus.PUBLISHED -> Tone.Green
    else -> Tone.Gray
}

/** El nombre del botón que pasa la pieza al siguiente punto, o null si ya no hay siguiente. */
fun nextStatusLabel(status: String): String? = when (status) {
    AdStatus.DRAFT -> "Marcar lista"
    AdStatus.READY -> "Marcar publicada"
    else -> null
}

/** Máximo de caracteres que acepta el canal; null si no hay un límite práctico. */
fun channelLimit(channel: String): Int? = when (channel) {
    AdChannel.INSTAGRAM -> 2200
    AdChannel.GOOGLE -> 1500
    else -> null
}

fun isOverLimit(length: Int, channel: String): Boolean = channelLimit(channel)?.let { length > it } ?: false

private fun thousands(value: Int): String = String.format(Locale.US, "%,d", value)

fun counterText(length: Int, channel: String): String {
    val limit = channelLimit(channel)
    return if (limit == null) "${thousands(length)} caracteres" else "${thousands(length)} de ${thousands(limit)}"
}

fun warningsText(count: Int): String = if (count == 1) "1 aviso" else "$count avisos"

// ---------------------------------------------------------------------- qué hay que elegir según el tipo

fun needsProduct(kind: String): Boolean = kind == AdKind.PRODUCT || kind == AdKind.OFFER || kind == AdKind.BEFORE_AFTER

fun needsRule(kind: String): Boolean = kind == AdKind.OFFER

fun needsCombo(kind: String): Boolean = kind == AdKind.COMBO

fun needsReview(kind: String): Boolean = kind == AdKind.REVIEW

/** Se puede armar un borrador cuando ya se eligió lo que ese tipo necesita. */
fun canDraft(kind: String, productId: Int?, comboId: Int?, ruleId: Int?, reviewId: Int?): Boolean = when (kind) {
    AdKind.PRODUCT -> productId != null
    AdKind.OFFER -> ruleId != null
    AdKind.COMBO -> comboId != null
    AdKind.REVIEW -> reviewId != null
    else -> true
}

/** Nombre por omisión si el dueño no escribe uno. */
fun defaultTitle(kind: String, channel: String, linkName: String?): String =
    listOfNotNull(linkName?.takeIf { it.isNotBlank() } ?: kindLabel(kind), channel).joinToString(" · ")

// ---------------------------------------------------------------------- marcadores

fun markerTag(name: String): String = "{$name}"

data class TextEdit(val text: String, val cursor: Int)

/** Escribe [insert] en el lugar del cursor (o sobre lo seleccionado) y dice dónde queda el cursor. */
fun insertAtCursor(text: String, selectionStart: Int, selectionEnd: Int, insert: String): TextEdit {
    val start = minOf(selectionStart, selectionEnd).coerceIn(0, text.length)
    val end = maxOf(selectionStart, selectionEnd).coerceIn(0, text.length)
    return TextEdit(text.substring(0, start) + insert + text.substring(end), start + insert.length)
}

// ---------------------------------------------------------------------- fotos

fun mediaKey(source: String, sourceId: Int?, url: String): String = "$source:${sourceId ?: url}"

val AdMedia.key: String get() = mediaKey(source, sourceId, url)

/** Foto de un cliente (galería o instalación) sin el permiso marcado. */
fun AdMedia.needsConsent(): Boolean = isClientPhoto && !clientConsent

/** Extensión del archivo según la dirección; si no se reconoce, jpg para fotos y mp4 para videos. */
fun extensionFor(url: String, kind: String): String {
    val path = url.substringBefore('?').substringBefore('#')
    val ext = path.substringAfterLast('.', "").lowercase(Locale.US)
    return when {
        ext in setOf("jpg", "jpeg", "png", "webp", "gif", "mp4", "mov", "webm") -> ext
        kind == "Video" -> "mp4"
        else -> "jpg"
    }
}

fun mimeTypeFor(extension: String): String = when (extension) {
    "jpg", "jpeg" -> "image/jpeg"
    "png" -> "image/png"
    "webp" -> "image/webp"
    "gif" -> "image/gif"
    "mp4" -> "video/mp4"
    "mov" -> "video/quicktime"
    "webm" -> "video/webm"
    else -> "application/octet-stream"
}

/** Tipo MIME para compartir: el de fotos, el de videos o uno genérico si se mezclan. */
fun shareMimeType(extensions: List<String>): String {
    val kinds = extensions.map { mimeTypeFor(it).substringBefore('/') }.toSet()
    return when {
        kinds.size == 1 && kinds.first() == "image" -> "image/*"
        kinds.size == 1 && kinds.first() == "video" -> "video/*"
        else -> "*/*"
    }
}

// ---------------------------------------------------------------------- sugerencias

fun suggestionLabel(code: String): String = when (code) {
    "Liquidar" -> "Para liquidar"
    "Parado" -> "Parado"
    "Sobra" -> "Hay de sobra"
    "PorVencer" -> "Por vencer"
    "SinPieza" -> "Sin anuncio"
    "MargenAlto" -> "Buen margen"
    else -> code
}

fun suggestionTone(code: String): Tone = when (code) {
    "Liquidar", "PorVencer" -> Tone.Red
    "Parado", "Sobra" -> Tone.Amber
    "MargenAlto" -> Tone.Green
    else -> Tone.Blue
}
