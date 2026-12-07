package com.rodvarled.admin.ui.appointments

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.EventBusy
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.SearchField
import com.rodvarled.admin.ui.navigation.Screen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppointmentsListScreen(navController: NavHostController, viewModel: AppointmentsListViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()
    val pullState = rememberPullToRefreshState()

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { navController.navigate(Screen.AppointmentForm.create()) }) {
                Icon(Icons.Filled.Add, contentDescription = "Nueva cita")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).fillMaxSize()) {
            Text(
                "Citas",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(start = 20.dp, top = 12.dp, end = 20.dp)
            )

            SearchField(
                query = uiState.query,
                onQueryChange = viewModel::onQueryChange,
                placeholder = "Buscar por nombre o teléfono",
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp)
            ) {
                items(APPOINTMENT_FILTERS) { filter ->
                    FilterChip(
                        selected = uiState.filter == filter,
                        onClick = { viewModel.onFilterChange(filter) },
                        label = { Text(filter) }
                    )
                }
            }

            val agendaDays = remember { (0L..6L).map { LocalDate.now().plusDays(it) } }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 16.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                item(key = "all_dates") {
                    FilterChip(
                        selected = uiState.selectedDate == null,
                        onClick = { viewModel.onDateChange(null) },
                        label = { Text("Todos los días") }
                    )
                }
                items(agendaDays) { date ->
                    val dateValue = date.toString()
                    val label = when (date.dayOfMonth) {
                        LocalDate.now().dayOfMonth -> "Hoy"
                        LocalDate.now().plusDays(1).dayOfMonth -> "Mañana"
                        else -> "${date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("es", "MX")).replaceFirstChar { it.uppercase() }} ${date.dayOfMonth}"
                    }
                    FilterChip(
                        selected = uiState.selectedDate == dateValue,
                        onClick = { viewModel.onDateChange(dateValue) },
                        label = { Text(label) }
                    )
                }
            }

            PullToRefreshBox(
                isRefreshing = uiState.isLoading,
                onRefresh = viewModel::refresh,
                state = pullState,
                modifier = Modifier.fillMaxSize().padding(top = 4.dp)
            ) {
                if (!uiState.isLoading && uiState.filtered.isEmpty()) {
                    EmptyState(
                        title = "No hay citas",
                        subtitle = if (uiState.query.isNotBlank() || uiState.filter != "Todas")
                            "Intenta cambiar el filtro o la búsqueda." else "Crea tu primera cita con el botón +.",
                        icon = Icons.Filled.EventBusy,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        var lastGroup: String? = null
                        uiState.filtered.forEach { appointment ->
                            val group = dateGroupLabel(appointment.requestedDate)
                            if (group != lastGroup) {
                                item(key = "header_$group") {
                                    Text(
                                        group,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(top = 16.dp, bottom = 4.dp)
                                    )
                                }
                                lastGroup = group
                            }
                            item(key = appointment.id) {
                                AppointmentCard(
                                    appointment = appointment,
                                    onClick = { navController.navigate(Screen.AppointmentDetail.of(appointment.id)) },
                                    modifier = Modifier.animateItem()
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
