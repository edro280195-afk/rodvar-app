package com.rodvarled.admin.ui.appointments

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ChoicePill
import com.rodvarled.admin.ui.components.HeaderAction
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SectionTitle
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.navigation.Screen
import com.rodvarled.admin.ui.theme.RodvarOutline
import com.rodvarled.admin.ui.theme.RodvarPrimary
import com.rodvarled.admin.ui.theme.RodvarSurface
import com.rodvarled.admin.ui.theme.RodvarTextPrimary
import com.rodvarled.admin.ui.theme.RodvarTextSecondary
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

private val localeMx = Locale("es", "MX")

@Composable
fun AppointmentsListScreen(navController: NavHostController, viewModel: AppointmentsListViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    AppointmentsListContent(
        uiState = uiState,
        onRefresh = viewModel::refresh,
        onDateChange = viewModel::onDateChange,
        onOpenSearch = viewModel::openSearch,
        onCloseSearch = viewModel::closeSearch,
        onQueryChange = viewModel::onQueryChange,
        onFilterChange = viewModel::onFilterChange,
        onShowPending = viewModel::showPending,
        onOpenAppointment = { navController.navigate(Screen.AppointmentDetail.of(it)) },
        onSchedule = { navController.navigate(Screen.AppointmentForm.create()) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentsListContent(
    uiState: AppointmentsListUiState,
    onRefresh: () -> Unit,
    onDateChange: (String?) -> Unit,
    onOpenSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onFilterChange: (String) -> Unit,
    onShowPending: () -> Unit,
    onOpenAppointment: (Int) -> Unit,
    onSchedule: () -> Unit
) {
    val today = remember { LocalDate.now() }
    BackHandler(enabled = uiState.searching, onBack = onCloseSearch)

    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Mis citas") {
            if (uiState.searching) {
                HeaderAction(Icons.Outlined.Close, "Cerrar", onCloseSearch)
            } else {
                HeaderAction(Icons.Outlined.Search, "Buscar", onOpenSearch)
            }
        }

        if (uiState.searching) {
            BigField(
                value = uiState.query,
                onValueChange = onQueryChange,
                label = "Nombre o teléfono",
                icon = Icons.Outlined.Search,
                modifier = Modifier.padding(horizontal = 14.dp)
            )
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 14.dp),
                modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
            ) {
                items(APPOINTMENT_FILTERS) { filter ->
                    ChoicePill(
                        selected = uiState.filter == filter,
                        label = if (filter == "Todas") filter else appointmentStatusLabel(filter),
                        onClick = { onFilterChange(filter) }
                    )
                }
            }
        } else {
            DayStrip(uiState, today, onDateChange)
        }

        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            val showingDay = !uiState.searching && uiState.selectedDate != null
            val pending = if (showingDay) pendingElsewhere(uiState.allAppointments, uiState.selectedDate, today) else 0

            LazyColumn(
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                uiState.error?.let { error ->
                    item(key = "error") { NoticeCard(error, tone = Tone.Red, icon = Icons.Outlined.ErrorOutline) }
                }
                if (pending > 0) {
                    item(key = "pending") {
                        NoticeCard(
                            text = if (pending == 1) "Hay 1 cita sin confirmar. Toca para verla." else "Hay $pending citas sin confirmar. Toca para verlas.",
                            icon = Icons.Outlined.Schedule,
                            onClick = onShowPending
                        )
                    }
                }

                if (showingDay) {
                    if (uiState.filtered.isNotEmpty()) {
                        item(key = "title") { SectionTitle(dayTitle(uiState, today), Modifier.padding(horizontal = 4.dp)) }
                    }
                    items(uiState.filtered, key = { it.id }) { appointment ->
                        AppointmentCard(appointment, onClick = { onOpenAppointment(appointment.id) }, modifier = Modifier.animateItem())
                    }
                } else {
                    var lastGroup: String? = null
                    uiState.filtered.forEach { appointment ->
                        val group = dateGroupLabel(appointment.requestedDate, today)
                        if (group != lastGroup) {
                            item(key = "header_${appointment.requestedDate}") {
                                SectionTitle(group, Modifier.padding(horizontal = 4.dp))
                            }
                            lastGroup = group
                        }
                        item(key = appointment.id) {
                            AppointmentCard(appointment, onClick = { onOpenAppointment(appointment.id) }, modifier = Modifier.animateItem())
                        }
                    }
                }

                if (!uiState.isLoading && uiState.filtered.isEmpty()) {
                    item(key = "empty") {
                        if (uiState.error != null && (showingDay || uiState.allAppointments.isEmpty())) {
                            // Si no se pudo actualizar, no se puede asegurar que el día esté libre.
                            EmptyAgenda("No pude revisar tus citas", "Cuando haya señal, jala hacia abajo.")
                        } else if (showingDay) {
                            EmptyAgenda("Día libre", "No hay citas este día.")
                        } else {
                            EmptyAgenda("No encontré citas", "Prueba con otro nombre o quita el filtro.")
                        }
                    }
                }
            }
        }

        BottomDock {
            BigButton(text = "Agendar una cita", icon = Icons.Filled.Add, onClick = onSchedule)
        }
    }
}

private fun dayTitle(uiState: AppointmentsListUiState, today: LocalDate): String {
    val count = uiState.filtered.count { it.status != "Cancelada" }
    val date = runCatching { LocalDate.parse(uiState.selectedDate) }.getOrNull() ?: today
    return when (date) {
        today -> "Hoy tienes $count"
        today.plusDays(1) -> "Mañana tienes $count"
        else -> {
            val day = date.dayOfWeek.getDisplayName(TextStyle.FULL, localeMx).replaceFirstChar { it.uppercase() }
            "$day ${date.dayOfMonth}: tienes $count"
        }
    }
}

/** Cinco días a la mano y "Todas" para ver cualquier fecha. */
@Composable
private fun DayStrip(uiState: AppointmentsListUiState, today: LocalDate, onDateChange: (String?) -> Unit) {
    val counts = remember(uiState.allAppointments) {
        uiState.allAppointments.filter { it.status != "Cancelada" }.groupingBy { it.requestedDate }.eachCount()
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth().padding(start = 14.dp, end = 14.dp, bottom = 4.dp)
    ) {
        (0L..4L).forEach { offset ->
            val date = today.plusDays(offset)
            val key = date.toString()
            val count = counts[key] ?: 0
            val name = if (offset == 0L) "HOY"
            else date.dayOfWeek.getDisplayName(TextStyle.SHORT, localeMx).trimEnd('.').uppercase()
            DayChip(
                selected = uiState.selectedDate == key,
                description = "$name ${date.dayOfMonth}, $count citas",
                onClick = { onDateChange(key) },
                modifier = Modifier.weight(1f)
            ) { color ->
                Text(name, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = color, maxLines = 1)
                Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.headlineSmall, color = color)
                Text("•".repeat(count.coerceAtMost(3)), style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.sp), color = color, textAlign = TextAlign.Center)
            }
        }
        DayChip(
            selected = uiState.selectedDate == null,
            description = "Todas las fechas",
            onClick = { onDateChange(null) },
            modifier = Modifier.weight(1f)
        ) { color ->
            Text("VER", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold), color = color)
            Icon(Icons.Outlined.CalendarMonth, contentDescription = null, tint = color, modifier = Modifier.padding(vertical = 4.dp).size(24.dp))
            Text("todas", style = MaterialTheme.typography.labelSmall, color = color, maxLines = 1)
        }
    }
}

@Composable
private fun DayChip(
    selected: Boolean,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable (Color) -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .heightIn(min = 80.dp)
            .clip(shape)
            .background(if (selected) RodvarPrimary else RodvarSurface)
            .border(2.dp, if (selected) RodvarPrimary else RodvarOutline, shape)
            .selectable(selected = selected, role = Role.Tab, onClick = onClick)
            .semantics { contentDescription = description }
            .padding(vertical = 6.dp)
    ) {
        content(if (selected) Color.White else RodvarTextPrimary)
    }
}

@Composable
private fun EmptyAgenda(title: String, subtitle: String) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth().padding(vertical = 44.dp, horizontal = 24.dp)
    ) {
        IconTile(Icons.Outlined.CalendarMonth, size = 92.dp)
        Text(title, style = MaterialTheme.typography.headlineSmall, color = RodvarTextPrimary, textAlign = TextAlign.Center)
        Text(subtitle, style = MaterialTheme.typography.bodyLarge, color = RodvarTextSecondary, textAlign = TextAlign.Center)
    }
}
