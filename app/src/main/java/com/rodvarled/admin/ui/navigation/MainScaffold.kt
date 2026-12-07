package com.rodvarled.admin.ui.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.People
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.rodvarled.admin.ui.media.MediaUploadBanner
import com.rodvarled.admin.ui.theme.RodvarBackground
import com.rodvarled.admin.ui.theme.RodvarLed
import com.rodvarled.admin.ui.theme.RodvarNight

private data class BottomTab(
    val screen: Screen,
    val label: String,
    val icon: ImageVector
)

private val bottomTabs = listOf(
    BottomTab(Screen.Dashboard, "Inicio", Icons.Outlined.Home),
    BottomTab(Screen.AppointmentsList, "Citas", Icons.Outlined.CalendarMonth),
    BottomTab(Screen.CustomersList, "Clientes", Icons.Outlined.People),
    BottomTab(Screen.InventoryList, "Focos", Icons.Outlined.Lightbulb),
    BottomTab(Screen.More, "Más", Icons.Outlined.GridView)
)

private val UnselectedTab = Color(0xFFC3CCE6)

/** Cambia de pestaña conservando lo que se estaba viendo en cada una. */
fun NavHostController.navigateToTab(screen: Screen) {
    navigate(screen.route) {
        popUpTo(graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
fun MainScaffold(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = RodvarBackground,
        bottomBar = {
            // El menú solo se ve en las cinco pantallas principales; en las demás manda la tarea que se está haciendo.
            val showTabs = currentRoute == null || bottomTabs.any { it.screen.route == currentRoute }
            Column {
                // Avisa de fotos y videos que se están subiendo (o que fallaron) sin importar en qué pantalla estés.
                MediaUploadBanner(modifier = if (showTabs) Modifier else Modifier.navigationBarsPadding())
                if (showTabs) {
                    RodvarBottomBar(
                        currentRoute = currentRoute,
                        onSelect = { navController.navigateToTab(it) }
                    )
                }
            }
        }
    ) { padding ->
        RodvarNavHost(
            navController = navController,
            modifier = Modifier.padding(padding).consumeWindowInsets(padding)
        )
    }
}

/** Menú de abajo: píldora oscura flotante con la pestaña actual encendida. */
@Composable
fun RodvarBottomBar(currentRoute: String?, onSelect: (Screen) -> Unit) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .fillMaxWidth()
            .background(RodvarBackground)
            .navigationBarsPadding()
            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)
            .clip(RoundedCornerShape(30.dp))
            .background(RodvarNight)
            .padding(7.dp)
            .selectableGroup()
    ) {
        bottomTabs.forEach { tab ->
            val selected = currentRoute == tab.screen.route
            val container by animateColorAsState(if (selected) RodvarLed else Color.Transparent, label = "pestaña")
            val content = if (selected) RodvarNight else UnselectedTab

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(23.dp))
                    .background(container)
                    .selectable(selected = selected, role = Role.Tab) { onSelect(tab.screen) }
                    .heightIn(min = 56.dp)
                    .padding(vertical = 6.dp)
            ) {
                Icon(tab.icon, contentDescription = null, tint = content, modifier = Modifier.size(25.dp))
                Text(tab.label, style = MaterialTheme.typography.labelMedium, color = content, maxLines = 1)
            }
        }
    }
}
