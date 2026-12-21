package com.rodvarled.admin.data.remote.dto

import kotlinx.serialization.Serializable

// ---------------------------------------------------------------------- estrategia comercial

/** Cómo queda un precio frente al costo y a los márgenes del dueño. Los textos son los que manda el servidor. */
object MarginStatus {
    const val NO_COST = "SinCosto"
    const val BELOW_COST = "BajoCosto"
    const val BELOW_FLOOR = "BajoPiso"
    const val BELOW_TARGET = "BajoObjetivo"
    const val GOOD = "Bien"
}

/** Papel comercial de un producto: una nota del dueño, no cambia ningún precio. */
object CommercialRole {
    const val ENTRY = "Entrada"
    const val MAIN = "Principal"
    const val PREMIUM = "Premium"
    const val COMPLEMENT = "Complemento"
    const val CLEARANCE = "Liquidar"

    val all = listOf(ENTRY, MAIN, PREMIUM, COMPLEMENT, CLEARANCE)
}

object AlertSeverity {
    const val HIGH = "Alta"
    const val MEDIUM = "Media"
    const val INFO = "Info"
}

@Serializable
data class StrategyAlert(
    val code: String,
    val severity: String,
    val message: String
)

/** Márgenes generales: valen para todos los productos que no tengan los suyos. */
@Serializable
data class StrategySettings(
    val minMarginPercent: Double = 40.0,
    val targetMarginPercent: Double = 60.0,
    val isCustom: Boolean = false
)

@Serializable
data class SaveStrategySettingsRequest(
    val minMarginPercent: Double,
    val targetMarginPercent: Double
)

/** Lo que el dueño decide de un producto. Todo vacío = usa lo general. */
@Serializable
data class SaveProductStrategyRequest(
    val role: String? = null,
    val minMarginPercent: Double? = null,
    val targetMarginPercent: Double? = null,
    val notes: String? = null
)

@Serializable
data class StrategyVariant(
    val productBulbTypeId: Int,
    val name: String,
    val stock: Int = 0,
    val listPrice: Double = 0.0,
    val hasOwnPrice: Boolean = false,
    val referenceCostMxn: Double? = null,
    val costSource: String? = null,
    val marginPercent: Double? = null,
    val marginStatus: String = MarginStatus.NO_COST,
    val floorPrice: Double? = null,
    val suggestedPrice: Double? = null,
    val piecesSold: Int = 0,
    val realizedAvgPrice: Double? = null
)

@Serializable
data class StrategyPromo(
    val ruleId: Int,
    val name: String,
    val ruleType: String,
    val discountType: String,
    val value: Double,
    val minimumQuantity: Int = 1,
    val startsAt: String? = null,
    val endsAt: String? = null,
    val variantName: String? = null,
    val promoPrice: Double = 0.0,
    val marginPercent: Double? = null,
    val marginStatus: String = MarginStatus.NO_COST
)

@Serializable
data class StrategyProduct(
    val productId: Int,
    val productName: String,
    val isActive: Boolean = true,
    val role: String? = null,
    val notes: String? = null,
    val listPrice: Double = 0.0,
    val referenceCostMxn: Double? = null,
    val costSource: String? = null,
    val marginPercent: Double? = null,
    val marginStatus: String = MarginStatus.NO_COST,
    val minMarginPercent: Double = 40.0,
    val targetMarginPercent: Double = 60.0,
    val hasOwnMin: Boolean = false,
    val hasOwnTarget: Boolean = false,
    val floorPrice: Double? = null,
    val suggestedPrice: Double? = null,
    val stock: Int = 0,
    val oldestAgeDays: Int? = null,
    val piecesSold: Int = 0,
    val realizedAvgPrice: Double? = null,
    val realizedListAvgPrice: Double? = null,
    val realizedMarginPercent: Double? = null,
    val agreedPieces: Int = 0,
    val activePromoCount: Int = 0,
    val lowestPromoPrice: Double? = null,
    val lowestPromoMarginPercent: Double? = null,
    val alerts: List<StrategyAlert> = emptyList(),
    val topSeverity: String? = null,
    val variants: List<StrategyVariant>? = null,
    val promos: List<StrategyPromo>? = null
)

@Serializable
data class StrategyOverview(
    val generatedAt: String? = null,
    val windowDays: Int = 90,
    val slowDays: Int = 90,
    val settings: StrategySettings = StrategySettings(),
    val highAlerts: Int = 0,
    val mediumAlerts: Int = 0,
    val infoAlerts: Int = 0,
    val products: List<StrategyProduct> = emptyList()
)

/** Qué tan bueno es un precio frente al costo: se usa al capturar una oferta. */
@Serializable
data class PriceMargin(
    val listPrice: Double = 0.0,
    val price: Double = 0.0,
    val referenceCostMxn: Double? = null,
    val costSource: String? = null,
    val marginPercent: Double? = null,
    val minMarginPercent: Double = 40.0,
    val targetMarginPercent: Double = 60.0,
    val status: String = MarginStatus.NO_COST,
    val floorPrice: Double? = null,
    val suggestedPrice: Double? = null,
    val message: String = ""
)

// ---------------------------------------------------------------------- combos

@Serializable
data class SaveComboItemRequest(
    val productId: Int,
    /** Nulo = la medida se escoge al vender. */
    val productBulbTypeId: Int? = null,
    val quantity: Int = 1
)

@Serializable
data class SaveComboRequest(
    val name: String,
    val description: String? = null,
    val price: Double,
    val startsAt: String? = null,
    val endsAt: String? = null,
    val isActive: Boolean = true,
    val items: List<SaveComboItemRequest> = emptyList()
)

@Serializable
data class ComboItem(
    val id: Int,
    val productId: Int,
    val productName: String,
    val productBulbTypeId: Int? = null,
    val variantName: String? = null,
    val quantity: Int = 1,
    val listUnitPrice: Double = 0.0,
    val referenceCostMxn: Double? = null
) {
    /** "Led Pro · H11 ×2" o "Led Ultra (medida al vender)". */
    val label: String
        get() {
            val name = when {
                !variantName.isNullOrBlank() -> "$productName · $variantName"
                else -> productName
            }
            return if (quantity > 1) "$name ×$quantity" else name
        }
}

@Serializable
data class Combo(
    val id: Int,
    val name: String,
    val description: String? = null,
    val price: Double = 0.0,
    val startsAt: String? = null,
    val endsAt: String? = null,
    val isActive: Boolean = true,
    val isCurrent: Boolean = true,
    val items: List<ComboItem> = emptyList(),
    val pieces: Int = 0,
    val listTotal: Double = 0.0,
    val savings: Double = 0.0,
    val savingsPercent: Double? = null,
    val referenceCostTotalMxn: Double? = null,
    val costComplete: Boolean = false,
    val marginPercent: Double? = null,
    val marginStatus: String = MarginStatus.NO_COST,
    val marginMessage: String = "",
    val floorPrice: Double? = null,
    val suggestedPrice: Double? = null,
    val timesSold: Int = 0,
    val soldAmount: Double = 0.0
) {
    /** Hay partes cuya medida se escoge al vender. */
    val needsVariantChoice: Boolean get() = items.any { it.productBulbTypeId == null }
}

@Serializable
data class ComboChoice(
    val comboItemId: Int,
    val productBulbTypeId: Int
)

@Serializable
data class ExpandComboRequest(
    val choices: List<ComboChoice> = emptyList(),
    val multiplier: Int = 1
)

@Serializable
data class ExpandedComboLine(
    val comboItemId: Int,
    val productId: Int,
    val productName: String,
    val productBulbTypeId: Int? = null,
    val variantName: String? = null,
    val quantity: Int = 1,
    val listUnitPrice: Double = 0.0,
    val unitPrice: Double = 0.0
)

@Serializable
data class ExpandedCombo(
    val comboId: Int,
    val name: String,
    val ruleName: String,
    val price: Double = 0.0,
    val listTotal: Double = 0.0,
    val lines: List<ExpandedComboLine> = emptyList()
)

@Serializable
data class ComboSuggestionItem(
    val productId: Int,
    val productName: String,
    val quantity: Int = 1
)

/** Una combinación que ya vendes seguido y todavía no es combo. */
@Serializable
data class ComboSuggestion(
    val suggestedName: String,
    val items: List<ComboSuggestionItem> = emptyList(),
    val timesSold: Int = 0,
    val averageCollected: Double = 0.0,
    val averageList: Double = 0.0,
    val suggestedPrice: Double = 0.0,
    val lastSoldAt: String? = null,
    val referenceCostTotalMxn: Double? = null,
    val marginPercent: Double? = null,
    val marginStatus: String = MarginStatus.NO_COST
)
