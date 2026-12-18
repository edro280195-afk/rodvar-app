package com.rodvarled.admin.ui.catalogadmin

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.BulbTypeAdmin
import com.rodvarled.admin.data.remote.dto.BulbTypeSaveRequest
import com.rodvarled.admin.data.remote.dto.CategoryAdmin
import com.rodvarled.admin.data.remote.dto.CategorySaveRequest
import com.rodvarled.admin.data.repository.PurchasesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class CatalogTab { CATEGORIES, SIZES }

/** Lo que se está escribiendo en la hoja de categoría. `id == null` es una nueva. */
data class CategoryDraft(
    val id: Int? = null,
    val name: String = "",
    val slug: String = "",
    val description: String = "",
    val sortOrder: String = "",
    val isActive: Boolean = true
)

/** Lo que se está escribiendo en la hoja de medida. `id == null` es una nueva. */
data class SizeDraft(
    val id: Int? = null,
    val name: String = "",
    val isActive: Boolean = true
)

data class CatalogAdminUiState(
    val tab: CatalogTab = CatalogTab.CATEGORIES,
    val isLoading: Boolean = true,
    val categories: List<CategoryAdmin> = emptyList(),
    val sizes: List<BulbTypeAdmin> = emptyList(),
    val error: String? = null,
    val categoryDraft: CategoryDraft? = null,
    val sizeDraft: SizeDraft? = null,
    val isSaving: Boolean = false,
    val draftError: String? = null
)

@HiltViewModel
class CatalogAdminViewModel @Inject constructor(
    private val repository: PurchasesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(CatalogAdminUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            val first = _uiState.value.categories.isEmpty() && _uiState.value.sizes.isEmpty()
            _uiState.value = _uiState.value.copy(isLoading = first, error = null)
            val categories = repository.getCategories()
            val sizes = repository.getBulbTypes()
            val failure = categories.exceptionOrNull() ?: sizes.exceptionOrNull()
            _uiState.value = _uiState.value.copy(
                isLoading = false,
                categories = categories.getOrNull() ?: _uiState.value.categories,
                sizes = sizes.getOrNull() ?: _uiState.value.sizes,
                error = failure?.toUserMessage()
            )
        }
    }

    fun selectTab(tab: CatalogTab) {
        _uiState.value = _uiState.value.copy(tab = tab)
    }

    // ---------- Categorías ----------

    fun startNewCategory() {
        _uiState.value = _uiState.value.copy(categoryDraft = CategoryDraft(), draftError = null)
    }

    fun startEditCategory(category: CategoryAdmin) {
        _uiState.value = _uiState.value.copy(
            categoryDraft = CategoryDraft(
                id = category.id,
                name = category.name,
                slug = category.slug,
                description = category.description.orEmpty(),
                sortOrder = category.sortOrder?.toString().orEmpty(),
                isActive = category.isActive
            ),
            draftError = null
        )
    }

    fun onCategoryDraftChange(draft: CategoryDraft) {
        _uiState.value = _uiState.value.copy(categoryDraft = draft, draftError = null)
    }

    fun saveCategory() {
        val state = _uiState.value
        val draft = state.categoryDraft ?: return
        if (state.isSaving) return
        if (draft.name.isBlank()) {
            _uiState.value = state.copy(draftError = "Escribe el nombre de la categoría.")
            return
        }
        val request = CategorySaveRequest(
            name = draft.name.trim(),
            slug = draft.slug.trim().ifBlank { null },
            description = draft.description.trim().ifBlank { null },
            sortOrder = draft.sortOrder.trim().toIntOrNull(),
            isActive = draft.isActive
        )
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, draftError = null)
            val result = if (draft.id == null) repository.createCategory(request) else repository.updateCategory(draft.id, request)
            result
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false, categoryDraft = null)
                    load()
                }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, draftError = it.toUserMessage()) }
        }
    }

    // ---------- Medidas ----------

    fun startNewSize() {
        _uiState.value = _uiState.value.copy(sizeDraft = SizeDraft(), draftError = null)
    }

    fun startEditSize(size: BulbTypeAdmin) {
        _uiState.value = _uiState.value.copy(
            sizeDraft = SizeDraft(id = size.id, name = size.name, isActive = size.isActive),
            draftError = null
        )
    }

    fun onSizeDraftChange(draft: SizeDraft) {
        _uiState.value = _uiState.value.copy(sizeDraft = draft, draftError = null)
    }

    fun saveSize() {
        val state = _uiState.value
        val draft = state.sizeDraft ?: return
        if (state.isSaving) return
        if (draft.name.isBlank()) {
            _uiState.value = state.copy(draftError = "Escribe el nombre de la medida.")
            return
        }
        val request = BulbTypeSaveRequest(name = draft.name.trim(), isActive = draft.isActive)
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, draftError = null)
            val result = if (draft.id == null) repository.createBulbType(request) else repository.updateBulbType(draft.id, request)
            result
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false, sizeDraft = null)
                    load()
                }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, draftError = it.toUserMessage()) }
        }
    }

    fun dismiss() {
        if (_uiState.value.isSaving) return
        _uiState.value = _uiState.value.copy(categoryDraft = null, sizeDraft = null, draftError = null)
    }
}
