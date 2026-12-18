package com.rodvarled.admin.ui.purchases

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.Supplier
import com.rodvarled.admin.data.remote.dto.SupplierSaveRequest
import com.rodvarled.admin.data.repository.PurchasesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Lo que se está escribiendo en la hoja. `id == null` es un proveedor nuevo. */
data class SupplierDraft(
    val id: Int? = null,
    val name: String = "",
    val legalName: String = "",
    val country: String = "",
    val contact: String = "",
    val notes: String = "",
    val isActive: Boolean = true
)

data class SuppliersUiState(
    val isLoading: Boolean = true,
    val suppliers: List<Supplier> = emptyList(),
    val error: String? = null,
    /** null = hoja cerrada. */
    val draft: SupplierDraft? = null,
    val isSaving: Boolean = false,
    val draftError: String? = null
)

@HiltViewModel
class SuppliersViewModel @Inject constructor(
    private val repository: PurchasesRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(SuppliersUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = _uiState.value.suppliers.isEmpty(), error = null)
            repository.getSuppliers()
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, suppliers = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun startNew() {
        _uiState.value = _uiState.value.copy(draft = SupplierDraft(), draftError = null)
    }

    fun startEdit(supplier: Supplier) {
        _uiState.value = _uiState.value.copy(
            draft = SupplierDraft(
                id = supplier.id,
                name = supplier.name,
                legalName = supplier.legalName.orEmpty(),
                country = supplier.country.orEmpty(),
                contact = supplier.contact.orEmpty(),
                notes = supplier.notes.orEmpty(),
                isActive = supplier.isActive
            ),
            draftError = null
        )
    }

    fun onDraftChange(draft: SupplierDraft) {
        _uiState.value = _uiState.value.copy(draft = draft, draftError = null)
    }

    fun dismiss() {
        if (_uiState.value.isSaving) return
        _uiState.value = _uiState.value.copy(draft = null, draftError = null)
    }

    fun save() {
        val state = _uiState.value
        val draft = state.draft ?: return
        if (state.isSaving) return
        if (draft.name.isBlank()) {
            _uiState.value = state.copy(draftError = "Escribe el nombre del proveedor.")
            return
        }
        val request = SupplierSaveRequest(
            name = draft.name.trim(),
            legalName = draft.legalName.trim().ifBlank { null },
            country = draft.country.trim().ifBlank { null },
            contact = draft.contact.trim().ifBlank { null },
            notes = draft.notes.trim().ifBlank { null },
            isActive = draft.isActive
        )
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSaving = true, draftError = null)
            val result = if (draft.id == null) repository.createSupplier(request) else repository.updateSupplier(draft.id, request)
            result
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false, draft = null)
                    load()
                }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, draftError = it.toUserMessage()) }
        }
    }
}
