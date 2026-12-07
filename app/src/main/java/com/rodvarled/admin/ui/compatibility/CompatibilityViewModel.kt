package com.rodvarled.admin.ui.compatibility

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.CompatibilityResult
import com.rodvarled.admin.data.remote.dto.SimpleLookup
import com.rodvarled.admin.data.remote.dto.VehicleSearchHit
import com.rodvarled.admin.data.repository.CatalogRepository
import com.rodvarled.admin.data.repository.CompatibilityRepository
import com.rodvarled.admin.data.repository.VehiclesRepository
import com.rodvarled.admin.ui.components.VehicleSearcher
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Nombres de las luces tal como los guarda el servidor, con la palabra que se muestra. */
val BULB_POSITIONS = listOf(
    "Faros Principales - Baja" to "Faros baja",
    "Faros Principales - Alta" to "Faros alta",
    "Niebla" to "Niebla",
    "Interiores" to "Interiores",
    "Reversa" to "Reversa",
    "Direccional" to "Direccional",
    "Freno / Stop" to "Freno"
)

data class CompatibilityUiState(
    val bulbTypes: List<SimpleLookup> = emptyList(),
    val results: List<CompatibilityResult> = emptyList(),
    val isLoading: Boolean = false,
    val isSaving: Boolean = false,
    /** Por qué no hay datos del carro elegido (por ejemplo, todavía no se han anotado). */
    val notice: String? = null,
    val snackbarMessage: String? = null
)

@HiltViewModel
class CompatibilityViewModel @Inject constructor(
    vehiclesRepository: VehiclesRepository,
    private val compatibilityRepository: CompatibilityRepository,
    private val catalogRepository: CatalogRepository
) : ViewModel() {

    private val searcher = VehicleSearcher(viewModelScope, vehiclesRepository)
    val vehicle = searcher.state

    private val _uiState = MutableStateFlow(CompatibilityUiState())
    val uiState = _uiState.asStateFlow()

    private var lookup: Job? = null

    init {
        viewModelScope.launch { catalogRepository.getBulbTypes().onSuccess { _uiState.value = _uiState.value.copy(bulbTypes = it) } }
    }

    fun onQueryChange(query: String) = searcher.onQueryChange(query)

    fun onVehicleSelected(hit: VehicleSearchHit) {
        searcher.select(hit)
        // Se borra lo del carro anterior para no enseñar focos que no son de este.
        _uiState.value = _uiState.value.copy(results = emptyList(), notice = null)
        loadResults(hit.trimId)
    }

    fun onClearVehicle() {
        lookup?.cancel()
        searcher.clear()
        _uiState.value = _uiState.value.copy(results = emptyList(), notice = null, isLoading = false)
    }

    private fun loadResults(trimId: Int) {
        lookup?.cancel()
        lookup = viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = _uiState.value.results.isEmpty())
            compatibilityRepository.getByTrim(trimId)
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, results = it, notice = null) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, notice = it.toUserMessage()) }
        }
    }

    /** Anota qué foco usa una luz del carro elegido. */
    fun saveMapping(positionName: String, bulbType: SimpleLookup) {
        val trimId = searcher.selectedTrimId ?: return
        if (_uiState.value.isSaving) return
        _uiState.value = _uiState.value.copy(isSaving = true)
        viewModelScope.launch {
            compatibilityRepository.saveMapping(trimId, positionName, bulbType.id)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(isSaving = false, snackbarMessage = "Anotado.")
                    if (searcher.selectedTrimId == trimId) loadResults(trimId)
                }
                .onFailure { _uiState.value = _uiState.value.copy(isSaving = false, snackbarMessage = it.toUserMessage()) }
        }
    }

    fun consumeSnackbar() { _uiState.value = _uiState.value.copy(snackbarMessage = null) }
}
