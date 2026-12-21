package com.rodvarled.admin.ui.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.rodvarled.admin.ui.appointments.AppointmentDetailScreen
import com.rodvarled.admin.ui.appointments.AppointmentFormScreen
import com.rodvarled.admin.ui.appointments.AppointmentsListScreen
import com.rodvarled.admin.ui.appointments.CompleteInstallationScreen
import com.rodvarled.admin.ui.catalogadmin.CatalogAdminScreen
import com.rodvarled.admin.ui.costing.InventoryAgingScreen
import com.rodvarled.admin.ui.costing.PendingCostsScreen
import com.rodvarled.admin.ui.costing.ProfitabilityScreen
import com.rodvarled.admin.ui.combos.ComboFormScreen
import com.rodvarled.admin.ui.combos.CombosScreen
import com.rodvarled.admin.ui.compatibility.CompatibilityScreen
import com.rodvarled.admin.ui.financing.FinancingDetailScreen
import com.rodvarled.admin.ui.financing.FinancingPlanScreen
import com.rodvarled.admin.ui.financing.FinancingScreen
import com.rodvarled.admin.ui.indicators.IndicatorsScreen
import com.rodvarled.admin.ui.replenishment.ReplenishmentScreen
import com.rodvarled.admin.ui.ads.AdEditorScreen
import com.rodvarled.admin.ui.ads.AdSuggestionsScreen
import com.rodvarled.admin.ui.ads.AdsScreen
import com.rodvarled.admin.ui.customers.CustomerDetailScreen
import com.rodvarled.admin.ui.customers.CustomerFormScreen
import com.rodvarled.admin.ui.customers.CustomersListScreen
import com.rodvarled.admin.ui.dashboard.DashboardScreen
import com.rodvarled.admin.ui.gallery.GalleryScreen
import com.rodvarled.admin.ui.installations.DirectInstallationScreen
import com.rodvarled.admin.ui.inventory.InventoryListScreen
import com.rodvarled.admin.ui.inventory.ProductDetailScreen
import com.rodvarled.admin.ui.inventory.PricingScreen
import com.rodvarled.admin.ui.inventory.ProductFormScreen
import com.rodvarled.admin.ui.inventory.StockEntryScreen
import com.rodvarled.admin.ui.media.InstallationMediaScreen
import com.rodvarled.admin.ui.more.MoreScreen
import com.rodvarled.admin.ui.more.ServiceFeeScreen
import com.rodvarled.admin.ui.profile.ProfileScreen
import com.rodvarled.admin.ui.purchases.PurchaseDetailScreen
import com.rodvarled.admin.ui.purchases.PurchaseFormScreen
import com.rodvarled.admin.ui.purchases.PurchasesListScreen
import com.rodvarled.admin.ui.purchases.SuppliersScreen
import com.rodvarled.admin.ui.quotes.QuoteDetailScreen
import com.rodvarled.admin.ui.quotes.QuotesListScreen
import com.rodvarled.admin.ui.reviews.ReviewsScreen
import com.rodvarled.admin.ui.reports.ReportsScreen
import com.rodvarled.admin.ui.scanner.QrScannerScreen
import com.rodvarled.admin.ui.strategy.StrategyDetailScreen
import com.rodvarled.admin.ui.strategy.StrategyScreen
import com.rodvarled.admin.ui.warranties.WarrantyDetailScreen
import com.rodvarled.admin.ui.warranties.WarrantiesListScreen

@Composable
fun RodvarNavHost(navController: NavHostController, modifier: Modifier = Modifier) {
    NavHost(
        navController = navController,
        startDestination = Screen.Dashboard.route,
        modifier = modifier,
        enterTransition = { fadeIn(tween(220)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(220)) },
        exitTransition = { fadeOut(tween(180)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.Start, tween(180)) },
        popEnterTransition = { fadeIn(tween(220)) + slideIntoContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(220)) },
        popExitTransition = { fadeOut(tween(180)) + slideOutOfContainer(AnimatedContentTransitionScope.SlideDirection.End, tween(180)) }
    ) {
        composable(Screen.Dashboard.route) {
            DashboardScreen(navController = navController)
        }

        composable(Screen.AppointmentsList.route) {
            AppointmentsListScreen(navController = navController)
        }
        composable(
            Screen.AppointmentDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: return@composable
            AppointmentDetailScreen(appointmentId = id, navController = navController)
        }
        composable(
            Screen.AppointmentForm.route,
            arguments = listOf(
                navArgument("id") { type = NavType.IntType; defaultValue = -1 },
                navArgument("quoteId") { type = NavType.IntType; defaultValue = -1 },
                navArgument("customerId") { type = NavType.IntType; defaultValue = -1 }
            )
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id")?.takeIf { it > 0 }
            val quoteId = backStackEntry.arguments?.getInt("quoteId")?.takeIf { it > 0 }
            val customerId = backStackEntry.arguments?.getInt("customerId")?.takeIf { it > 0 }
            AppointmentFormScreen(appointmentId = id, quoteId = quoteId, customerId = customerId, navController = navController)
        }
        composable(
            Screen.CompleteInstallation.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: return@composable
            CompleteInstallationScreen(appointmentId = id, navController = navController)
        }
        composable(Screen.DirectInstallation.route) {
            DirectInstallationScreen(navController = navController)
        }
        composable(Screen.QrScanner.route) {
            QrScannerScreen(navController = navController)
        }

        composable(Screen.WarrantiesList.route) {
            WarrantiesListScreen(navController = navController)
        }
        composable(
            Screen.WarrantyDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: return@composable
            WarrantyDetailScreen(warrantyId = id, navController = navController)
        }

        composable(Screen.CustomersList.route) {
            CustomersListScreen(navController = navController)
        }
        composable(
            Screen.CustomerDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: return@composable
            CustomerDetailScreen(customerId = id, navController = navController)
        }

        composable(
            Screen.CustomerForm.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType; defaultValue = -1 })
        ) {
            CustomerFormScreen(navController = navController)
        }

        composable(Screen.InventoryList.route) {
            InventoryListScreen(navController = navController)
        }
        composable(
            Screen.ProductDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: return@composable
            ProductDetailScreen(productId = id, navController = navController)
        }
        composable(
            Screen.ProductForm.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType; defaultValue = -1 })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id")?.takeIf { it > 0 }
            ProductFormScreen(productId = id, navController = navController)
        }
        composable(
            Screen.InventoryLabels.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) {
            StockEntryScreen(navController = navController)
        }
        composable(
            Screen.InstallationMedia.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) {
            InstallationMediaScreen(navController = navController)
        }
        composable(
            Screen.ReceiveStock.route,
            arguments = listOf(navArgument("productId") { type = NavType.IntType; defaultValue = -1 })
        ) {
            StockEntryScreen(navController = navController)
        }
        composable(
            Screen.Pricing.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) {
            PricingScreen(navController = navController)
        }

        composable(Screen.QuotesList.route) {
            QuotesListScreen(navController = navController)
        }
        composable(
            Screen.QuoteDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: return@composable
            QuoteDetailScreen(quoteId = id, navController = navController)
        }

        composable(Screen.More.route) {
            MoreScreen(navController = navController)
        }
        composable(Screen.Compatibility.route) {
            CompatibilityScreen(navController = navController)
        }
        composable(Screen.Reviews.route) {
            ReviewsScreen(navController = navController)
        }
        composable(Screen.Gallery.route) {
            GalleryScreen(navController = navController)
        }
        composable(Screen.Profile.route) {
            ProfileScreen(navController = navController)
        }
        composable(Screen.Reports.route) {
            ReportsScreen(navController = navController)
        }
        composable(Screen.ServiceFee.route) {
            ServiceFeeScreen(navController = navController)
        }

        composable(Screen.Purchases.route) {
            PurchasesListScreen(navController = navController)
        }
        composable(
            Screen.PurchaseDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id") ?: return@composable
            PurchaseDetailScreen(purchaseId = id, navController = navController)
        }
        composable(
            Screen.PurchaseForm.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType; defaultValue = -1 })
        ) { backStackEntry ->
            val id = backStackEntry.arguments?.getInt("id")?.takeIf { it > 0 }
            PurchaseFormScreen(purchaseId = id, navController = navController)
        }
        composable(Screen.Suppliers.route) {
            SuppliersScreen(navController = navController)
        }
        composable(Screen.CatalogAdmin.route) {
            CatalogAdminScreen(navController = navController)
        }
        composable(Screen.InventoryAging.route) {
            InventoryAgingScreen(navController = navController)
        }
        composable(Screen.Profitability.route) {
            ProfitabilityScreen(navController = navController)
        }
        composable(Screen.PendingCosts.route) {
            PendingCostsScreen(navController = navController)
        }
        composable(Screen.Strategy.route) {
            StrategyScreen(navController = navController)
        }
        composable(
            Screen.StrategyProduct.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) {
            StrategyDetailScreen(navController = navController)
        }
        composable(Screen.Financing.route) {
            FinancingScreen(navController = navController)
        }
        composable(
            Screen.FinancingDetail.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) {
            FinancingDetailScreen(navController = navController)
        }
        composable(
            Screen.FinancingPlan.route,
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) {
            FinancingPlanScreen(navController = navController)
        }
        composable(Screen.Replenishment.route) {
            ReplenishmentScreen(navController = navController)
        }
        composable(Screen.Indicators.route) {
            IndicatorsScreen(navController = navController)
        }
        composable(Screen.Ads.route) {
            AdsScreen(navController = navController)
        }
        composable(Screen.AdSuggestions.route) {
            AdSuggestionsScreen(navController = navController)
        }
        composable(
            Screen.AdEditor.route,
            arguments = listOf(
                navArgument("id") { type = NavType.IntType; defaultValue = -1 },
                navArgument("kind") { type = NavType.StringType; defaultValue = "" },
                navArgument("productId") { type = NavType.IntType; defaultValue = -1 },
                navArgument("comboId") { type = NavType.IntType; defaultValue = -1 },
                navArgument("ruleId") { type = NavType.IntType; defaultValue = -1 }
            )
        ) {
            AdEditorScreen(navController = navController)
        }
        composable(Screen.Combos.route) {
            CombosScreen(navController = navController)
        }
        composable(
            Screen.ComboForm.route,
            arguments = listOf(
                navArgument("id") { type = NavType.IntType; defaultValue = -1 },
                navArgument("suggestion") { type = NavType.IntType; defaultValue = -1 }
            )
        ) {
            ComboFormScreen(navController = navController)
        }
    }
}
