package com.rodvarled.admin.ui.charge

import com.rodvarled.admin.core.media.LocalMedia
import com.rodvarled.admin.core.media.MediaStage
import com.rodvarled.admin.core.pricing.ChargeState
import com.rodvarled.admin.data.remote.dto.DEFAULT_HOME_VISIT_FEE
import com.rodvarled.admin.data.remote.dto.ProductDetail

val PAYMENT_METHODS = listOf("Efectivo", "Tarjeta", "Transferencia")

/** Lo que se prueba antes de entregar. Los títulos quedan escritos en las notas del trabajo. */
enum class InstallationChecklistItem(val title: String, val detail: String) {
    VEHICLE_FITMENT("El foco le queda al carro", "Socket, tipo de faro y medida correctos"),
    CONNECTION("Bien conectado y firme", "Polaridad, conectores y adaptadores"),
    LIGHT_FUNCTIONS("Todas las luces prenden", "Baja, alta, DRL o nieblas, las que apliquen"),
    FLICKER_AND_WARNINGS("Sin parpadeos ni alertas", "Revisa el tablero después de encender"),
    BEAM_PATTERN("La luz apunta bien", "Altura y forma del haz, sin deslumbrar"),
    HOUSING_SEAL("Tapas y cables cerrados", "Sellos puestos y sin cables atrapados")
}

/** Notas del trabajo: lo que escribió el técnico más los puntos que sí se revisaron. */
fun jobNotes(technicianNotes: String, checks: Set<InstallationChecklistItem>): String? {
    val checklist = InstallationChecklistItem.entries.filter { it in checks }
        .takeIf { it.isNotEmpty() }
        ?.joinToString(separator = "\n", prefix = "Verificación de instalación LED:\n") { "• ${it.title}: revisado" }
    return listOfNotNull(technicianNotes.trim().takeIf { it.isNotBlank() }, checklist)
        .joinToString("\n\n")
        .ifBlank { null }
}

/** Lo que las pantallas de cobro necesitan mostrar, venga de una cita o de un cliente sin cita. */
data class ChargeFlowState(
    val customerName: String = "",
    val charge: ChargeState = ChargeState(),
    val homeVisitFee: Double = DEFAULT_HOME_VISIT_FEE,
    val paymentMethod: String = "Efectivo",
    val vehiclePlate: String = "",
    val vehicleColor: String = "",
    val notes: String = "",
    val checks: Set<InstallationChecklistItem> = emptySet(),
    val acceptedTerms: Boolean = false,
    val media: List<LocalMedia> = emptyList(),
    val availableProducts: List<ProductDetail> = emptyList(),
    val isSubmitting: Boolean = false,
    val error: String? = null
)

data class ChargeActions(
    val onAddProduct: () -> Unit = {},
    val onScan: () -> Unit = {},
    val onAddCombo: () -> Unit = {},
    val onUnitPriceChange: (key: String, price: Double) -> Unit = { _, _ -> },
    val onQuantityChange: (key: String, quantity: Int) -> Unit = { _, _ -> },
    val onRemoveLine: (key: String) -> Unit = {},
    val onTotalChange: (Double) -> Unit = {},
    val onVisitChargedChange: (Double) -> Unit = {},
    val onVisitCreditChange: (Double) -> Unit = {},
    val onPaymentMethodChange: (String) -> Unit = {},
    val onPlateChange: (String) -> Unit = {},
    val onColorChange: (String) -> Unit = {},
    val onNotesChange: (String) -> Unit = {},
    val onCheckChange: (InstallationChecklistItem, Boolean) -> Unit = { _, _ -> },
    val onCheckAll: () -> Unit = {},
    val onAcceptedTermsChange: (Boolean) -> Unit = {},
    val onAddMedia: (List<LocalMedia>) -> Unit = {},
    val onRemoveMedia: (LocalMedia) -> Unit = {},
    val onMediaStageChange: (LocalMedia, MediaStage) -> Unit = { _, _ -> }
)

/** Resumen que se enseña al terminar de cobrar. */
data class ChargeDone(
    val customerName: String,
    val customerPhone: String,
    val total: Double,
    val points: Int = 0,
    val warrantyId: Int? = null,
    val warrantyFolio: String? = null,
    val isSigned: Boolean = false,
    /** Mensaje de WhatsApp con el enlace del cliente; null si no hay enlace que mandar. */
    val shareMessage: String? = null,
    /** Algo que salió mal después de guardar el cobro (por ejemplo, la firma). */
    val warning: String? = null,
    val hasMedia: Boolean = false
)
