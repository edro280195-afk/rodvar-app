package com.rodvarled.admin.ui.costing

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.ProfitabilityReport
import com.rodvarled.admin.data.repository.CostingRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneOffset
import javax.inject.Inject

/** Periodos que se pueden ver; `days == null` es todo lo que hay. */
enum class ProfitPeriod(val label: String, val days: Int?) {
    Month("Este mes", 0),
    Days30("30 días", 30),
    Days90("90 días", 90),
    All("Todo", null)
}

data class ProfitabilityUiState(
    val isLoading: Boolean = true,
    val period: ProfitPeriod = ProfitPeriod.Days90,
    val report: ProfitabilityReport? = null,
    val expanded: Set<Int> = emptySet(),
    val error: String? = null
)

@HiltViewModel
class ProfitabilityViewModel @Inject constructor(
    private val repository: CostingRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfitabilityUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun selectPeriod(period: ProfitPeriod) {
        if (period == _uiState.value.period && _uiState.value.report != null) return
        _uiState.value = _uiState.value.copy(period = period)
        load()
    }

    fun toggle(productId: Int) {
        val state = _uiState.value
        _uiState.value = state.copy(expanded = if (productId in state.expanded) state.expanded - productId else state.expanded + productId)
    }

    fun load() {
        val period = _uiState.value.period
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.getProfitability(from = fromFor(period), to = null)
                .onSuccess { _uiState.value = _uiState.value.copy(isLoading = false, report = it) }
                .onFailure { _uiState.value = _uiState.value.copy(isLoading = false, error = it.toUserMessage()) }
        }
    }

    private fun fromFor(period: ProfitPeriod): String {
        val today = LocalDate.now()
        val start = when {
            period == ProfitPeriod.Month -> today.withDayOfMonth(1)
            period.days != null -> today.minusDays(period.days.toLong())
            else -> LocalDate.of(2000, 1, 1)
        }
        return start.atStartOfDay().toInstant(ZoneOffset.UTC).toString()
    }
}
