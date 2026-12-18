package com.rodvarled.admin.ui.inventory

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.rodvarled.admin.core.util.toUserMessage
import com.rodvarled.admin.data.remote.dto.ProductCategory
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.data.repository.CatalogRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

fun ProductDetail.effectiveStock(): Int = if (variants.isNotEmpty()) variants.sumOf { it.stock } else stock

fun ProductDetail.isLowStock(): Boolean = if (variants.isNotEmpty()) {
    variants.any { it.lowStockThreshold != null && it.stock <= it.lowStockThreshold }
} else {
    lowStockThreshold != null && stock <= lowStockThreshold
}

data class InventoryListUiState(
    val isLoading: Boolean = true,
    val all: List<ProductDetail> = emptyList(),
    val filtered: List<ProductDetail> = emptyList(),
    val categories: List<ProductCategory> = emptyList(),
    val selectedCategoryId: Int? = null,
    val onlyLowStock: Boolean = false,
    /** Solo los que todavía no están a la venta (recién creados, sin precio o apagados). */
    val onlyInactive: Boolean = false,
    val query: String = "",
    val snackbarMessage: String? = null,
    /** Foco al que se le acaba de quitar uno, para poder deshacerlo. */
    val undoProductId: Int? = null,
    val error: String? = null
) {
    // Los totales cuentan solo lo que está a la venta; lo demás aparece aparte como "Sin activar".
    val totalProductsCount: Int get() = all.count { it.isActive }
    val totalStockUnits: Int get() = all.filter { it.isActive }.sumOf { it.effectiveStock() }
    val lowStockCount: Int get() = all.count { it.isActive && it.isLowStock() }
    val inactiveCount: Int get() = all.count { !it.isActive }
}

@HiltViewModel
class InventoryListViewModel @Inject constructor(
    private val repository: CatalogRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(InventoryListUiState())
    val uiState = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeAllProducts().collect { products ->
                _uiState.value = _uiState.value.copy(all = products, filtered = applyFilters(products))
            }
        }
        viewModelScope.launch {
            repository.getCategories().onSuccess { _uiState.value = _uiState.value.copy(categories = it) }
        }
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, error = null)
            repository.refresh().onFailure { _uiState.value = _uiState.value.copy(error = it.toUserMessage()) }
            _uiState.value = _uiState.value.copy(isLoading = false)
        }
    }

    /** Trae lo último del servidor sin mostrar el círculo (al volver de recibir mercancía). */
    fun reload() {
        viewModelScope.launch { repository.refresh() }
    }

    fun onQueryChange(query: String) {
        _uiState.value = _uiState.value.copy(query = query, filtered = applyFilters(_uiState.value.all, query))
    }

    /** Los filtros son de una sola opción: todos, los que se acaban, los sin activar o una categoría. */
    fun showAll() = applySelection(categoryId = null, onlyLowStock = false, onlyInactive = false)

    fun onCategorySelected(categoryId: Int) = applySelection(categoryId = categoryId, onlyLowStock = false, onlyInactive = false)

    fun showLowStock() = applySelection(categoryId = null, onlyLowStock = true, onlyInactive = false)

    fun showInactive() = applySelection(categoryId = null, onlyLowStock = false, onlyInactive = true)

    private fun applySelection(categoryId: Int?, onlyLowStock: Boolean, onlyInactive: Boolean) {
        _uiState.value = _uiState.value.copy(
            selectedCategoryId = categoryId,
            onlyLowStock = onlyLowStock,
            onlyInactive = onlyInactive,
            filtered = applyFilters(_uiState.value.all, categoryId = categoryId, onlyLowStock = onlyLowStock, onlyInactive = onlyInactive)
        )
    }

    fun removeOne(product: ProductDetail) {
        if (product.effectiveStock() <= 0) return
        viewModelScope.launch {
            repository.adjustStock(
                productId = product.id,
                bulbTypeId = null,
                delta = -1,
                reason = "Ajuste",
                note = "Ajuste rápido desde catálogo"
            ).onSuccess {
                _uiState.value = _uiState.value.copy(snackbarMessage = "Quité 1 de ${product.name}", undoProductId = product.id)
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(snackbarMessage = err.toUserMessage(), undoProductId = null)
            }
        }
    }

    fun undoRemove(productId: Int) {
        viewModelScope.launch {
            repository.adjustStock(productId, null, 1, "Ajuste", "Deshacer ajuste rápido")
                .onFailure { err -> _uiState.value = _uiState.value.copy(snackbarMessage = err.toUserMessage(), undoProductId = null) }
        }
    }

    fun consumeSnackbar() {
        _uiState.value = _uiState.value.copy(snackbarMessage = null, undoProductId = null)
    }

    private fun applyFilters(
        list: List<ProductDetail>,
        query: String = _uiState.value.query,
        categoryId: Int? = _uiState.value.selectedCategoryId,
        onlyLowStock: Boolean = _uiState.value.onlyLowStock,
        onlyInactive: Boolean = _uiState.value.onlyInactive
    ): List<ProductDetail> {
        var result = list
        if (categoryId != null) result = result.filter { it.categoryId == categoryId }
        if (onlyLowStock) result = result.filter { it.isActive && it.isLowStock() }
        if (onlyInactive) result = result.filter { !it.isActive }
        if (query.isNotBlank()) {
            val q = query.trim().lowercase()
            result = result.filter { product ->
                val words = listOfNotNull(product.name, product.bulbTypeName) + product.variants.map { it.bulbTypeName }
                words.any { it.lowercase().contains(q) }
            }
        }
        // Primero lo que está a la venta; lo que falta activar va al final.
        return result.sortedWith(compareBy<ProductDetail> { !it.isActive }.thenBy { it.name })
    }
}
