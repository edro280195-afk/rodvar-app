package com.rodvarled.admin.ui.customers

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PersonOff
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.CustomerListItem
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.InitialsTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.navigation.Screen
import kotlin.math.absoluteValue

private val AvatarTones = listOf(Tone.Blue, Tone.Green, Tone.Amber, Tone.Gray, Tone.Red)

/** Cada persona conserva siempre el mismo color. */
fun avatarTone(name: String): Tone = AvatarTones[(name.hashCode() % AvatarTones.size).absoluteValue]

@Composable
fun CustomersListScreen(navController: NavHostController, viewModel: CustomersListViewModel = hiltViewModel()) {
    val uiState by viewModel.uiState.collectAsState()

    CustomersListContent(
        uiState = uiState,
        onQueryChange = viewModel::onQueryChange,
        onRefresh = viewModel::refresh,
        onOpen = { navController.navigate(Screen.CustomerDetail.of(it)) },
        onNew = { navController.navigate(Screen.CustomerForm.create()) }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomersListContent(
    uiState: CustomersListUiState,
    onQueryChange: (String) -> Unit,
    onRefresh: () -> Unit,
    onOpen: (Int) -> Unit,
    onNew: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        ScreenHeader("Mis clientes")
        BigField(
            value = uiState.query,
            onValueChange = onQueryChange,
            label = "Buscar",
            placeholder = "Nombre o teléfono",
            icon = Icons.Filled.Search,
            modifier = Modifier.padding(horizontal = 20.dp)
        )

        PullToRefreshBox(
            isRefreshing = uiState.isLoading,
            onRefresh = onRefresh,
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                uiState.error?.let { error -> item { NoticeCard(error, tone = Tone.Red) } }
                if (!uiState.isLoading && uiState.error == null && uiState.customers.isEmpty()) {
                    item {
                        EmptyState(
                            title = if (uiState.query.isBlank()) "Todavía no hay clientes" else "No encontré a nadie",
                            subtitle = if (uiState.query.isBlank()) "Se guardan solos al cobrar un trabajo." else "Revisa el nombre o el teléfono.",
                            icon = Icons.Filled.PersonOff,
                            modifier = Modifier.fillParentMaxSize()
                        )
                    }
                }
                items(uiState.customers, key = { it.id }) { customer ->
                    CustomerRow(customer, onClick = { onOpen(customer.id) }, modifier = Modifier.animateItem())
                }
            }
        }

        BottomDock {
            BigButton("Cliente nuevo", onNew, icon = Icons.Filled.PersonAdd)
        }
    }
}

@Composable
private fun CustomerRow(customer: CustomerListItem, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val visits = if (customer.appointmentsCount == 1) "1 cita" else "${customer.appointmentsCount} citas"
    ListCard(
        title = customer.name,
        subtitle = "${customer.phone} · $visits",
        onClick = onClick,
        modifier = modifier,
        leading = { InitialsTile(customer.name, tone = avatarTone(customer.name)) },
        trailing = { Pill("${customer.pointsBalance} pts", tone = Tone.Amber, icon = Icons.Filled.Star) }
    )
}
