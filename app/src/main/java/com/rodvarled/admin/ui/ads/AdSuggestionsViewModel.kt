package com.rodvarled.admin.ui.ads

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.AdSuggestions
import com.rodvarled.admin.data.repository.AdsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class AdSuggestionsUiState(
    val isLoading: Boolean = true,
    val data: AdSuggestions? = null,
    val error: String? = null
)

@HiltViewModel
class AdSuggestionsViewModel @Inject constructor(
    private val repository: AdsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AdSuggestionsUiState())
    val uiState = _uiState.asStateFlow()

    fun load() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.suggestions()
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, data = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }
}
