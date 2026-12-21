package com.rodvarled.admin.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddShoppingCart
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.PriceCheck
import androidx.compose.material.icons.outlined.TrendingUp
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Payments
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.QueryStats
import androidx.compose.material.icons.outlined.RequestQuote
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation.NavHostController
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.components.formatMoney
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarSurface
import com.rodvarled.admin.ui.theme.RodvarTextPrimary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary

private data class MenuTile(val title: String, val subtitle: String, val icon: ImageVector, val tone: Tone, val route: String)

@Composable
fun MoreScreen(
    navController: NavHostController,
    serviceFeeViewModel: ServiceFeeViewModel = hiltViewModel()
) {
    val feeState by serviceFeeViewModel.uiState.collectAsState()
    // Al regresar de cambiar el precio, el cuadro muestra el nuevo.
    LifecycleResumeEffect(Unit) {
        serviceFeeViewModel.load()
        onPauseOrDispose { }
    }
    MoreContent(
        fee = feeState.fee.takeIf { feeState.isLoaded },
        onOpen = { navController.navigate(it) }
    )
}

@Composable
fun MoreContent(fee: Double?, onOpen: (String) -> Unit) {
    val tiles = listOf(
        MenuTile("Cotizaciones", "Precios que mandé", Icons.Outlined.RequestQuote, Tone.Blue, Screen.QuotesList.route),
        MenuTile("Garantías", "Certificados", Icons.Outlined.VerifiedUser, Tone.Green, Screen.WarrantiesList.route),
        MenuTile("¿Qué foco lleva?", "Busca por carro", Icons.Outlined.DirectionsCar, Tone.Amber, Screen.Compatibility.route),
        MenuTile("Cobrar sin cita", "Llegó de pronto", Icons.Outlined.Payments, Tone.Green, Screen.DirectInstallation.route),
        MenuTile("Compras", "Lo que le compro a proveedores", Icons.Outlined.LocalShipping, Tone.Amber, Screen.Purchases.route),
        MenuTile("Categorías y medidas", "H11, 9005, T10…", Icons.Outlined.Category, Tone.Blue, Screen.CatalogAdmin.route),
        MenuTile("Valor y antigüedad", "Cuánto tienes parado", Icons.Outlined.Inventory2, Tone.Blue, Screen.InventoryAging.route),
        MenuTile("Ganancia por foco", "Lo que deja cada uno", Icons.Outlined.TrendingUp, Tone.Green, Screen.Profitability.route),
        MenuTile("Costos por corregir", "Ventas sin costo", Icons.Outlined.PriceCheck, Tone.Amber, Screen.PendingCosts.route),
        MenuTile("Estrategia de precios", "Margen y avisos", Icons.Outlined.QueryStats, Tone.Blue, Screen.Strategy.route),
        MenuTile("Combos", "Varios focos, un precio", Icons.Outlined.Style, Tone.Green, Screen.Combos.route),
        MenuTile("Financiamiento", "Lo que debes y recuperas", Icons.Outlined.AccountBalanceWallet, Tone.Amber, Screen.Financing.route),
        MenuTile("Qué reponer", "Cuánto pedir y cuándo", Icons.Outlined.AddShoppingCart, Tone.Red, Screen.Replenishment.route),
        MenuTile("Indicadores", "Cómo va el negocio", Icons.Outlined.Dashboard, Tone.Blue, Screen.Indicators.route),
        MenuTile("Publicidad", "Textos y fotos para publicar", Icons.Outlined.Campaign, Tone.Amber, Screen.Ads.route),
        MenuTile("Mis ganancias", "Cuánto gané", Icons.Outlined.BarChart, Tone.Green, Screen.Reports.route),
        MenuTile("Reseñas", "Lo que opinan", Icons.Outlined.StarOutline, Tone.Amber, Screen.Reviews.route),
        MenuTile("Fotos de tu página", "Lo que ven los clientes", Icons.Outlined.Image, Tone.Blue, Screen.Gallery.route),
        MenuTile(
            "Precio de revisión",
            fee?.let { "${formatMoney(it)} a domicilio" } ?: "Visita a domicilio",
            Icons.Outlined.LocalOffer, Tone.Blue, Screen.ServiceFee.route
        )
    )

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Más cosas")
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(start = 20.dp, end = 20.dp, bottom = 16.dp)
        ) {
            tiles.chunked(2).forEach { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { tile -> MenuCard(tile, { onOpen(tile.route) }, Modifier.weight(1f)) }
                }
            }
            ListCard(
                title = "Mis ajustes",
                subtitle = "Huella, avisos y cerrar sesión",
                onClick = { onOpen(Screen.Profile.route) },
                leading = { IconTile(Icons.Outlined.Person, tone = Tone.Gray, size = 46.dp) }
            )
        }
    }
}

@Composable
private fun MenuCard(tile: MenuTile, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = RodvarSurface,
        contentColor = RodvarTextPrimary,
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 118.dp).padding(13.dp)
        ) {
            IconTile(tile.icon, tone = tile.tone, size = 44.dp)
            Column {
                Text(tile.title, style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold), maxLines = 1)
                Text(tile.subtitle, style = MaterialTheme.typography.bodySmall, color = RodvarTextSecondary, maxLines = 1)
            }
        }
    }
}
