package com.rodvarled.admin.ui.customers

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.CreateCustomerRequest
import com.rodvarled.admin.data.remote.dto.CustomerDetail
import com.rodvarled.admin.data.remote.dto.UpdateCustomerRequest
import com.rodvarled.admin.data.repository.CustomersRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CustomerFormUiState(
    val isEditing: Boolean = false,
    val isLoading: Boolean = false,
    val name: String = "",
    val phone: String = "",
    val isSaving: Boolean = false,
    val error: String? = null,
    /** Cliente recién creado, para abrir su ficha. */
    val createdId: Int? = null,
    val updated: Boolean = false
)

@HiltViewModel
class CustomerFormViewModel @Inject constructor(
    private val repository: CustomersRepository,
    savedStateHandle: SavedStateHandle
) : ViewModel() {

    private val customerId: Int? = savedStateHandle.get<Int>("id")?.takeIf { it > 0 }

    private val _uiState = MutableStateFlow(CustomerFormUiState(isEditing = customerId != null))
    val uiState = _uiState.asStateFlow()

    /** Datos que esta pantalla no muestra: se conservan al guardar cambios. */
    private var original: CustomerDetail? = null

    init {
        customerId?.let(::load)
    }

    private fun load(id: Int) {
        _uiState.value = _uiState.value.copy(isLoading = true)
        viewModelScope.launch {
            repository.getCustomer(id)
                .onSuccess {
                    original = it
                    _uiState.value = _uiState.value.copy(isLoading = false, name = it.name, phone = it.phone)
                }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun onNameChange(value: String) { _uiState.value = _uiState.value.copy(name = value, error = null) }
    fun onPhoneChange(value: String) { _uiState.value = _uiState.value.copy(phone = value, error = null) }

    fun save() {
        val state = _uiState.value
        if (state.isSaving || state.name.isBlank() || state.phone.isBlank()) return
        val current = original
        // Sin los datos originales no se guarda: se borrarían el correo, la dirección y las notas.
        if (customerId != null && current == null) return

        _uiState.value = state.copy(isSaving = true, error = null)
        viewModelScope.launch {
            if (customerId == null) {
                repository.createCustomer(CreateCustomerRequest(state.name.trim(), state.phone.trim()))
                    .onSuccess { _uiState.value = _uiState.value.copy(isSaving = false, createdId = it.id) }
                    .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage()) }
            } else {
                val request = UpdateCustomerRequest(state.name.trim(), state.phone.trim(), current?.email, current?.address, current?.notes)
                repository.updateCustomer(customerId, request)
                    .onSuccess { _uiState.value = _uiState.value.copy(isSaving = false, updated = true) }
                    .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, error = it.toUserMessage()) }
            }
        }
    }
}
