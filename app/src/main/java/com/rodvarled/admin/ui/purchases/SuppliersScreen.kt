package com.rodvarled.admin.ui.purchases

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.Supplier
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.EmptyState
import com.rodvarled.admin.ui.components.ErrorState
import com.rodvarled.admin.ui.components.FullScreenLoading
import com.rodvarled.admin.ui.components.HeaderAction
import com.rodvarled.admin.ui.components.IconTile
import com.rodvarled.admin.ui.components.ListCard
import com.rodvarled.admin.ui.components.NoticeCard
import com.rodvarled.admin.ui.components.Pill
import com.rodvarled.admin.ui.components.ScreenHeader
import com.rodvarled.admin.ui.components.SwitchRow
import com.rodvarled.admin.ui.components.Tone
import com.rodvarled.admin.ui.theme.RodvarBackground

@Composable
fun SuppliersScreen(navController: NavHostController, viewModel: SuppliersViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    SuppliersContent(
        state = state,
        onBack = { navController.popBackStack() },
        onNew = viewModel::startNew,
        onEdit = viewModel::startEdit,
        onRetry = viewModel::load,
        onDraftChange = viewModel::onDraftChange,
        onSave = viewModel::save,
        onDismiss = viewModel::dismiss
    )
}

@Composable
fun SuppliersContent(
    state: SuppliersUiState,
    onBack: () -> Unit,
    onNew: () -> Unit,
    onEdit: (Supplier) -> Unit,
    onRetry: () -> Unit,
    onDraftChange: (SupplierDraft) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader(
            "Proveedores",
            subtitle = "A quién le compras",
            onBack = onBack,
            trailing = { HeaderAction(Icons.Filled.Add, "Nuevo", onNew, tone = Tone.Blue) }
        )
        when {
            state.isLoading -> FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            state.error != null && state.suppliers.isEmpty() -> ErrorState(
                message = state.error,
                onRetry = onRetry,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            state.suppliers.isEmpty() -> EmptyState(
                title = "Todavía no hay proveedores",
                subtitle = "Agrega el primero con el botón Nuevo.",
                icon = Icons.Outlined.Storefront,
                modifier = Modifier.weight(1f)
            )
            else -> LazyColumn(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                items(state.suppliers, key = { it.id }) { supplier ->
                    ListCard(
                        title = supplier.name,
                        subtitle = listOfNotNull(
                            supplier.country?.takeIf { it.isNotBlank() },
                            "${supplier.purchaseCount} ${if (supplier.purchaseCount == 1) "compra" else "compras"}"
                        ).joinToString(" · "),
                        onClick = { onEdit(supplier) },
                        leading = { IconTile(Icons.Outlined.Storefront, tone = if (supplier.isActive) Tone.Blue else Tone.Gray, size = 48.dp) },
                        trailing = { if (!supplier.isActive) Pill("Desactivado", tone = Tone.Gray) },
                        modifier = Modifier.animateItem()
                    )
                }
            }
        }
    }

    state.draft?.let { draft ->
        SupplierSheet(draft, state.isSaving, state.draftError, onDraftChange, onSave, onDismiss)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SupplierSheet(
    draft: SupplierDraft,
    isSaving: Boolean,
    error: String?,
    onChange: (SupplierDraft) -> Unit,
    onSave: () -> Unit,
    onDismiss: () -> Unit
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = RodvarBackground,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(modifier = Modifier.fillMaxWidth().imePadding()) {
            Text(
                if (draft.id == null) "Proveedor nuevo" else "Editar proveedor",
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                BigField(draft.name, { onChange(draft.copy(name = it)) }, "Nombre")
                BigField(
                    draft.legalName, { onChange(draft.copy(legalName = it)) }, "Razón social (como sale en la factura)",
                    singleLine = false
                )
                BigField(draft.country, { onChange(draft.copy(country = it)) }, "País")
                BigField(
                    draft.contact, { onChange(draft.copy(contact = it)) }, "Cómo contactarlo",
                    supportingText = "Teléfono, correo, tienda en Alibaba…"
                )
                BigField(draft.notes, { onChange(draft.copy(notes = it)) }, "Notas", singleLine = false, minLines = 2)
                SwitchRow(
                    title = "Lo sigo usando",
                    subtitle = "Si lo apagas ya no sale al capturar compras, pero conservas su historial.",
                    checked = draft.isActive,
                    onCheckedChange = { onChange(draft.copy(isActive = it)) }
                )
            }
            BottomDock {
                error?.let { NoticeCard(it, tone = Tone.Red) }
                BigButton("Guardar", onSave, icon = Icons.Filled.Check, loading = isSaving, enabled = draft.name.isNotBlank())
            }
        }
    }
}
