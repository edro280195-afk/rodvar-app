package com.rodvarled.admin.ui.charge

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController

/** Claves con las que el escáner le contesta a la pantalla que lo abrió. */
const val SCANNED_UNIT_KEY = "scannedInventoryUnit"
const val OPEN_PRODUCT_LIST_KEY = "openProductPicker"

/** Escucha lo que regresa del escáner: una etiqueta leída o "mejor elijo de la lista". */
@Composable
fun ScannerResults(
    navController: NavHostController,
    onCode: (String) -> Unit,
    onOpenList: () -> Unit
) {
    val handle = remember(navController) { navController.currentBackStackEntry?.savedStateHandle } ?: return
    val code by remember(handle) { handle.getStateFlow<String?>(SCANNED_UNIT_KEY, null) }.collectAsState()
    val openList by remember(handle) { handle.getStateFlow(OPEN_PRODUCT_LIST_KEY, false) }.collectAsState()

    LaunchedEffect(code) {
        val value = code
        if (!value.isNullOrBlank()) {
            handle[SCANNED_UNIT_KEY] = null
            onCode(value)
        }
    }
    LaunchedEffect(openList) {
        if (openList) {
            handle[OPEN_PRODUCT_LIST_KEY] = false
            onOpenList()
        }
    }
}
