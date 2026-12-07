package com.rodvarled.admin.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * En pantallas con fondo oscuro pone en blanco los iconos de la barra de estado
 * (y los de navegación si [navigationBar] es true). Al salir los regresa a oscuros.
 */
@Composable
fun LightSystemBarIcons(navigationBar: Boolean = false) {
    val view = LocalView.current
    if (view.isInEditMode) return

    DisposableEffect(view, navigationBar) {
        val window = view.context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        if (navigationBar) controller?.isAppearanceLightNavigationBars = false

        onDispose {
            controller?.isAppearanceLightStatusBars = true
            if (navigationBar) controller?.isAppearanceLightNavigationBars = true
        }
    }
}
