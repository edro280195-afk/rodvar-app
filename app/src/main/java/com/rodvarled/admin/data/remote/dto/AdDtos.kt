package com.rodvarled.admin.data.remote.dto

import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------- contenido publicitario

/** De qué trata una pieza. Los valores son los que usa el servidor. */
object AdKind {
    const val PRODUCT = "Producto"
    const val OFFER = "Oferta"
    const val COMBO = "Combo"
    const val BEFORE_AFTER = "AntesDespues"
    const val REVIEW = "Resena"
    const val GENERAL = "General"
    val ALL = listOf(PRODUCT, OFFER, COMBO, BEFORE_AFTER, REVIEW, GENERAL)
}

object AdChannel {
    const val WHATSAPP = "WhatsApp"
    const val FACEBOOK = "Facebook"
    const val INSTAGRAM = "Instagram"
    const val GOOGLE = "Google"
    const val OTHER = "Otro"
    val ALL = listOf(WHATSAPP, FACEBOOK, INSTAGRAM, GOOGLE, OTHER)
}

object AdStatus {
    const val DRAFT = "Borrador"
    const val READY = "Lista"
    const val PUBLISHED = "Publicada"
    const val ARCHIVED = "Archivada"
    val ALL = listOf(DRAFT, READY, PUBLISHED, ARCHIVED)
}

/** De dónde sale una foto o video de una pieza. */
object AdMediaSource {
    const val PRODUCT_MAIN = "ProductoPrincipal"
    const val PRODUCT_PHOTO = "ProductoFoto"
    const val GALLERY = "Galeria"
    const val INSTALLATION = "Instalacion"
    const val OTHER = "Otra"
}

/** Un aviso de la revisión antes de publicar. Avisa, no bloquea. */
@Serializable
data class AdReviewItem(
    val severity: String,
    val code: String,
    val message: String
)

@Serializable
data class AdMedia(
    val id: Int = 0,
    val source: String,
    val sourceId: Int? = null,
    val kind: String = "Foto",
    val url: String,
    val thumbnailUrl: String? = null,
    val caption: String? = null,
    val clientConsent: Boolean = false,
    /** Foto que casi seguro muestra el carro de un cliente (galería o instalación). */
    val isClientPhoto: Boolean = false
)

@Serializable
data class AdContentSummary(
    val id: Int,
    val title: String,
    val kind: String,
    val channel: String,
    val status: String,
    val linkName: String? = null,
    val mediaCount: Int = 0,
    val thumbnailUrl: String? = null,
    val publishedOn: String? = null,
    val updatedAt: String? = null,
    val snippet: String = "",
    val warningCount: Int = 0,
    val topSeverity: String? = null
)

@Serializable
data class AdContent(
    val id: Int,
    val title: String,
    val kind: String,
    val channel: String,
    val status: String,
    val body: String = "",
    val callToAction: String? = null,
    val productId: Int? = null,
    val productName: String? = null,
    val comboId: Int? = null,
    val comboName: String? = null,
    val priceRuleId: Int? = null,
    val priceRuleName: String? = null,
    val reviewId: Int? = null,
    val publishedOn: String? = null,
    val notes: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val media: List<AdMedia> = emptyList(),
    /** El texto tal como se va a copiar: con los datos de hoy en los marcadores y la llamada a la acción al final. */
    val text: String = "",
    val missingMarkers: List<String> = emptyList(),
    val unknownMarkers: List<String> = emptyList(),
    val review: List<AdReviewItem> = emptyList(),
    val topSeverity: String? = null
)

/** Lo que devuelve la vista previa mientras se edita (no guarda nada). */
@Serializable
data class AdPreview(
    val text: String = "",
    val missingMarkers: List<String> = emptyList(),
    val unknownMarkers: List<String> = emptyList(),
    val review: List<AdReviewItem> = emptyList(),
    val topSeverity: String? = null
)

/** Una foto o video que se puede elegir para una pieza. */
@Serializable
data class AdMediaOption(
    val source: String,
    val sourceId: Int? = null,
    val kind: String = "Foto",
    val url: String,
    val thumbnailUrl: String? = null,
    val label: String = "",
    val isClientPhoto: Boolean = false
)

/** Un borrador armado solo con datos que existen. No se guarda hasta que el dueño lo guarda. */
@Serializable
data class AdDraft(
    val title: String = "",
    val kind: String,
    val channel: String,
    val body: String = "",
    val callToAction: String? = null,
    val productId: Int? = null,
    val comboId: Int? = null,
    val priceRuleId: Int? = null,
    val reviewId: Int? = null,
    val media: List<AdMediaOption> = emptyList(),
    /** Lo que se dejó fuera y por qué ("no hay dato de lúmenes en la ficha"). */
    val hints: List<String> = emptyList()
)

@Serializable
data class AdMarker(
    val name: String,
    val description: String,
    val example: String
)

@Serializable
data class AdSuggestion(
    val code: String,
    val priority: Int = 3,
    val kind: String,
    val productId: Int? = null,
    val productName: String? = null,
    val comboId: Int? = null,
    val priceRuleId: Int? = null,
    val title: String,
    val reason: String,
    val stock: Int = 0,
    val marginPercent: Double? = null,
    val listPrice: Double? = null,
    /** Ya hay una pieza abierta (borrador, lista o publicada) de esto. */
    val hasPiece: Boolean = false,
    val hasPhoto: Boolean = false
)

@Serializable
data class AdAvoid(
    val productId: Int,
    val productName: String,
    val reason: String
)

@Serializable
data class AdSuggestions(
    val generatedAt: String? = null,
    val suggestions: List<AdSuggestion> = emptyList(),
    /** Productos que no conviene anunciar ahora (agotados o apagados). */
    val avoid: List<AdAvoid> = emptyList()
)

// -- lo que se manda al servidor (sin valores por omisión: el JSON de la app no manda los que valen lo mismo que el default)

@Serializable
data class SaveAdMediaRequest(
    val source: String,
    val sourceId: Int?,
    val kind: String,
    val url: String,
    val thumbnailUrl: String?,
    val caption: String?,
    val clientConsent: Boolean
)

@Serializable
data class SaveAdContentRequest(
    val title: String,
    val kind: String,
    val channel: String,
    val status: String,
    val body: String,
    val callToAction: String?,
    val productId: Int?,
    val comboId: Int?,
    val priceRuleId: Int?,
    val reviewId: Int?,
    val publishedOn: String?,
    val notes: String?,
    val media: List<SaveAdMediaRequest>
)

@Serializable
data class SaveAdStatusRequest(
    val status: String,
    val publishedOn: String?
)

@Serializable
data class AdDraftRequest(
    val kind: String,
    val channel: String,
    val productId: Int?,
    val comboId: Int?,
    val priceRuleId: Int?,
    val reviewId: Int?,
    val galleryItemId: Int?
)
