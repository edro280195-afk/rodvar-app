package com.rodvarled.admin.ui.reviews

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.ReviewDto
import com.rodvarled.admin.data.repository.ReviewsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ReviewsUiState(
    val isLoading: Boolean = true,
    val reviews: List<ReviewDto> = emptyList(),
    val error: String? = null
) {
    val pending: List<ReviewDto> get() = reviews.filterNot { it.isApproved }
    val published: List<ReviewDto> get() = reviews.filter { it.isApproved }
}

@HiltViewModel
class ReviewsViewModel @Inject constructor(
    private val repository: ReviewsRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ReviewsUiState())
    val uiState = _uiState.asStateFlow()

    init { refresh() }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getAll()
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, reviews = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    fun approve(id: Int, approved: Boolean) {
        viewModelScope.launch {
            repository.approve(id, approved)
                .onSuccess {
                    _uiState.value = _uiState.value.copy(
                        error = null,
                        reviews = _uiState.value.reviews.map { if (it.id == id) it.copy(isApproved = approved) else it }
                    )
                }
                .onFailure { _uiState.value = _uiState.value.copy(error = it.toUserMessage()) }
        }
    }

    fun delete(id: Int) {
        viewModelScope.launch {
            repository.delete(id)
                .onSuccess { _uiState.value = _uiState.value.copy(error = null, reviews = _uiState.value.reviews.filterNot { it.id == id }) }
                .onFailure { _uiState.value = _uiState.value.copy(error = it.toUserMessage()) }
        }
    }
}
