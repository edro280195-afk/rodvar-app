package com.rodvarled.admin.ui.catalogadmin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.rodvarled.admin.data.remote.dto.BulbTypeAdmin
import com.rodvarled.admin.data.remote.dto.CategoryAdmin
import com.rodvarled.admin.ui.components.BigButton
import com.rodvarled.admin.ui.components.BigField
import com.rodvarled.admin.ui.components.BottomDock
import com.rodvarled.admin.ui.components.ChoicePill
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

/** Categorías de productos y medidas de foco (H11, 9005, T10…): las creas y cambias tú. */
@Composable
fun CatalogAdminScreen(navController: NavHostController, viewModel: CatalogAdminViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsState()
    CatalogAdminContent(
        state = state,
        onBack = { navController.popBackStack() },
        onTab = viewModel::selectTab,
        onRetry = viewModel::load,
        onNewCategory = viewModel::startNewCategory,
        onEditCategory = viewModel::startEditCategory,
        onCategoryDraft = viewModel::onCategoryDraftChange,
        onSaveCategory = viewModel::saveCategory,
        onNewSize = viewModel::startNewSize,
        onEditSize = viewModel::startEditSize,
        onSizeDraft = viewModel::onSizeDraftChange,
        onSaveSize = viewModel::saveSize,
        onDismiss = viewModel::dismiss
    )
}

@Composable
fun CatalogAdminContent(
    state: CatalogAdminUiState,
    onBack: () -> Unit,
    onTab: (CatalogTab) -> Unit,
    onRetry: () -> Unit,
    onNewCategory: () -> Unit,
    onEditCategory: (CategoryAdmin) -> Unit,
    onCategoryDraft: (CategoryDraft) -> Unit,
    onSaveCategory: () -> Unit,
    onNewSize: () -> Unit,
    onEditSize: (BulbTypeAdmin) -> Unit,
    onSizeDraft: (SizeDraft) -> Unit,
    onSaveSize: () -> Unit,
    onDismiss: () -> Unit
) {
    val categoriesTab = state.tab == CatalogTab.CATEGORIES
    Column(modifier = Modifier.fillMaxSize().navigationBarsPadding()) {
        ScreenHeader(
            "Categorías y medidas",
            onBack = onBack,
            trailing = {
                HeaderAction(
                    Icons.Filled.Add,
                    if (categoriesTab) "Categoría" else "Medida",
                    if (categoriesTab) onNewCategory else onNewSize,
                    tone = Tone.Blue
                )
            }
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(horizontal = 20.dp)) {
            ChoicePill(categoriesTab, "Categorías", { onTab(CatalogTab.CATEGORIES) }, minHeight = 44.dp)
            ChoicePill(!categoriesTab, "Medidas", { onTab(CatalogTab.SIZES) }, minHeight = 44.dp)
        }
        when {
            state.isLoading -> FullScreenLoading(Modifier.weight(1f).fillMaxWidth())
            state.error != null && state.categories.isEmpty() && state.sizes.isEmpty() -> ErrorState(
                message = state.error,
                onRetry = onRetry,
                modifier = Modifier.weight(1f).fillMaxWidth()
            )
            categoriesTab -> CategoriesList(state, onEditCategory, Modifier.weight(1f))
            else -> SizesList(state, onEditSize, Modifier.weight(1f))
        }
    }

    state.categoryDraft?.let { draft ->
        CategorySheet(draft, state.isSaving, state.draftError, onCategoryDraft, onSaveCategory, onDismiss)
    }
    state.sizeDraft?.let { draft ->
        SizeSheet(draft, state.isSaving, state.draftError, onSizeDraft, onSaveSize, onDismiss)
    }
}

@Composable
private fun CategoriesList(state: CatalogAdminUiState, onEdit: (CategoryAdmin) -> Unit, modifier: Modifier) {
    if (state.categories.isEmpty()) {
        EmptyState(
            "Todavía no hay categorías",
            "Crea la primera con el botón de arriba.",
            modifier = modifier,
            icon = Icons.Outlined.Category
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        state.error?.let { error -> item { NoticeCard(error, tone = Tone.Red) } }
        items(state.categories, key = { it.id }) { category ->
            ListCard(
                title = category.name,
                subtitle = "${category.productCount} ${if (category.productCount == 1) "producto" else "productos"}" +
                    (category.slug.takeIf { it.isNotBlank() }?.let { " · /$it" } ?: ""),
                onClick = { onEdit(category) },
                leading = { IconTile(Icons.Outlined.Category, tone = if (category.isActive) Tone.Blue else Tone.Gray, size = 48.dp) },
                trailing = { if (!category.isActive) Pill("Desactivada", tone = Tone.Gray) },
                modifier = Modifier.animateItem()
            )
        }
    }
}

@Composable
private fun SizesList(state: CatalogAdminUiState, onEdit: (BulbTypeAdmin) -> Unit, modifier: Modifier) {
    if (state.sizes.isEmpty()) {
        EmptyState(
            "Todavía no hay medidas",
            "Crea la primera con el botón de arriba.",
            modifier = modifier,
            icon = Icons.Outlined.Lightbulb
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = modifier.fillMaxWidth()
    ) {
        state.error?.let { error -> item { NoticeCard(error, tone = Tone.Red) } }
        items(state.sizes, key = { it.id }) { size ->
            ListCard(
                title = size.name,
                subtitle = "En ${size.productCount} ${if (size.productCount == 1) "producto" else "productos"}",
                onClick = { onEdit(size) },
                leading = { IconTile(Icons.Outlined.Lightbulb, tone = if (size.isActive) Tone.Amber else Tone.Gray, size = 48.dp) },
                trailing = { if (!size.isActive) Pill("Desactivada", tone = Tone.Gray) },
                modifier = Modifier.animateItem()
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CategorySheet(
    draft: CategoryDraft,
    isSaving: Boolean,
    error: String?,
    onChange: (CategoryDraft) -> Unit,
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
                if (draft.id == null) "Categoría nueva" else "Editar categoría",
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
                BigField(draft.name, { onChange(draft.copy(name = it)) }, "Nombre", placeholder = "Interiores, Focos LED…")
                BigField(
                    draft.slug, { onChange(draft.copy(slug = it)) }, "Dirección en la página (opcional)",
                    supportingText = if (draft.id == null) "Si la dejas vacía se arma sola con el nombre."
                    else "Si la cambias, cambia el link de la categoría en tu página."
                )
                BigField(draft.description, { onChange(draft.copy(description = it)) }, "Descripción", singleLine = false, minLines = 2)
                BigField(
                    draft.sortOrder, { onChange(draft.copy(sortOrder = it.filter(Char::isDigit).take(4))) }, "Lugar en la lista (opcional)",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    supportingText = "Las de número menor salen primero."
                )
                SwitchRow(
                    title = "Se muestra en la página",
                    subtitle = "Apagada deja de verse, pero no se borra nada.",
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SizeSheet(
    draft: SizeDraft,
    isSaving: Boolean,
    error: String?,
    onChange: (SizeDraft) -> Unit,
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
                if (draft.id == null) "Medida nueva" else "Editar medida",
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
                BigField(
                    draft.name, { onChange(draft.copy(name = it)) }, "Nombre de la medida",
                    placeholder = "H11, 9005, 31mm 4SMD…",
                    supportingText = "Así la ves al elegir el foco, en las etiquetas y en la página."
                )
                SwitchRow(
                    title = "La sigo vendiendo",
                    subtitle = "Apagada ya no se ofrece al crear productos, pero se conserva en lo que ya tienes.",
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
