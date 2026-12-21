package com.rodvarled.admin.ui.navigation

sealed class Screen(val route: String) {
    object Login : Screen("login")

    object Dashboard : Screen("dashboard")

    object AppointmentsList : Screen("appointments")
    object AppointmentDetail : Screen("appointments/{id}") {
        fun of(id: Int) = "appointments/$id"
    }
    object AppointmentForm : Screen("appointments/form?id={id}&quoteId={quoteId}&customerId={customerId}") {
        fun create() = "appointments/form"
        fun edit(id: Int) = "appointments/form?id=$id"
        fun fromQuote(id: Int) = "appointments/form?quoteId=$id"
        fun forCustomer(id: Int) = "appointments/form?customerId=$id"
    }
    object CompleteInstallation : Screen("appointments/{id}/complete") {
        fun of(id: Int) = "appointments/$id/complete"
    }

    object DirectInstallation : Screen("installations/direct")
    object QrScanner : Screen("inventory/scanner")

    object WarrantiesList : Screen("warranties")
    object WarrantyDetail : Screen("warranties/{id}") {
        fun of(id: Int) = "warranties/$id"
    }

    object CustomersList : Screen("customers")
    object CustomerDetail : Screen("customers/{id}") {
        fun of(id: Int) = "customers/$id"
    }

    /** Alta de un cliente, o cambio de sus datos si llega con id. */
    object CustomerForm : Screen("customer-form?id={id}") {
        fun create() = "customer-form"
        fun edit(id: Int) = "customer-form?id=$id"
    }

    object InventoryList : Screen("inventory")
    object ProductDetail : Screen("inventory/{id}") {
        fun of(id: Int) = "inventory/$id"
    }
    object InstallationMedia : Screen("installation/{id}/media") {
        fun of(id: Int) = "installation/$id/media"
    }
    object ReceiveStock : Screen("inventory-receive?productId={productId}") {
        fun create(productId: Int? = null) =
            if (productId != null) "inventory-receive?productId=$productId" else "inventory-receive"
    }
    object InventoryLabels : Screen("inventory/{id}/labels") {
        fun of(id: Int) = "inventory/$id/labels"
    }
    object Pricing : Screen("inventory/{id}/pricing") {
        fun of(id: Int) = "inventory/$id/pricing"
    }
    object ProductForm : Screen("inventory/form?id={id}") {
        fun create() = "inventory/form"
        fun edit(id: Int) = "inventory/form?id=$id"
    }

    object QuotesList : Screen("quotes")
    object QuoteDetail : Screen("quotes/{id}") {
        fun of(id: Int) = "quotes/$id"
    }

    object More : Screen("more")
    object Compatibility : Screen("compatibility")
    object Reviews : Screen("reviews")
    object Gallery : Screen("gallery")
    object Profile : Screen("profile")
    object Reports : Screen("reports")
    object ServiceFee : Screen("service-fee")

    object Purchases : Screen("purchases")
    object PurchaseDetail : Screen("purchases/{id}") {
        fun of(id: Int) = "purchases/$id"
    }

    /** Captura de una compra nueva, o cambio de una que ya existe si llega con id. */
    object PurchaseForm : Screen("purchases/form?id={id}") {
        fun create() = "purchases/form"
        fun edit(id: Int) = "purchases/form?id=$id"
    }
    object Suppliers : Screen("suppliers")
    object CatalogAdmin : Screen("catalog-admin")

    /** Valor y antigüedad del inventario, ganancia por foco y ventas con costo por corregir. */
    object InventoryAging : Screen("inventory-aging")
    object Profitability : Screen("profitability")
    object PendingCosts : Screen("pending-costs")

    /** Margen de cada foco con avisos, y lo que decides de cada uno. */
    object Strategy : Screen("strategy")
    object StrategyProduct : Screen("strategy/{id}") {
        fun of(id: Int) = "strategy/$id"
    }

    /** Compras a plazos y capital recuperado: lista, una compra con su plan y el formulario del plan. */
    object Financing : Screen("financing")
    object FinancingDetail : Screen("financing/{id}") {
        fun of(id: Int) = "financing/$id"
    }
    object FinancingPlan : Screen("financing/{id}/plan") {
        fun of(id: Int) = "financing/$id/plan"
    }

    /** Qué reponer (ritmo de venta, cuánto dura y cuánto pedir) e indicadores del negocio. */
    object Replenishment : Screen("replenishment")
    object Indicators : Screen("indicators")

    /** Publicidad: piezas de texto y fotos listas para publicar, y qué conviene anunciar. */
    object Ads : Screen("ads")
    object AdSuggestions : Screen("ads/suggestions")
    object AdEditor : Screen("ads/editor?id={id}&kind={kind}&productId={productId}&comboId={comboId}&ruleId={ruleId}") {
        fun create() = "ads/editor"
        fun edit(id: Int) = "ads/editor?id=$id"

        /** Pieza nueva con el tipo y lo que se anuncia ya elegidos (desde "Qué conviene anunciar"). */
        fun from(kind: String, productId: Int?, comboId: Int?, ruleId: Int?): String {
            val parts = mutableListOf("kind=$kind")
            productId?.let { parts += "productId=$it" }
            comboId?.let { parts += "comboId=$it" }
            ruleId?.let { parts += "ruleId=$it" }
            return "ads/editor?" + parts.joinToString("&")
        }
    }

    /** Combos: varios focos a un solo precio. Se crea nuevo, se cambia uno o se parte de una sugerencia. */
    object Combos : Screen("combos")
    object ComboForm : Screen("combos/form?id={id}&suggestion={suggestion}") {
        fun create() = "combos/form"
        fun edit(id: Int) = "combos/form?id=$id"
        fun fromSuggestion(index: Int) = "combos/form?suggestion=$index"
    }
}
