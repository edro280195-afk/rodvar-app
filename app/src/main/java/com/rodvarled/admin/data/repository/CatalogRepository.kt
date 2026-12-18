package com.rodvarled.admin.data.repository

import com.rodvarled.admin.core.util.safeApiCall
import com.rodvarled.admin.data.local.CachedProductEntity
import com.rodvarled.admin.data.local.ProductCacheDao
import com.rodvarled.admin.data.remote.api.CatalogApi
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.data.remote.dto.ProductImageOrderRequest
import com.rodvarled.admin.data.remote.dto.ProductImageUploadRequest
import com.rodvarled.admin.data.remote.dto.ProductSaveRequest
import com.rodvarled.admin.data.remote.dto.StockAdjustRequest
import com.rodvarled.admin.data.remote.dto.UploadProductImageRequest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CatalogRepository @Inject constructor(
    private val api: CatalogApi,
    private val cacheDao: ProductCacheDao,
    private val json: Json
) {
    /** Solo los productos a la venta: lo que se puede cotizar, apartar o instalar. */
    fun observeProducts(): Flow<List<ProductDetail>> =
        cacheDao.observeActive().map { rows -> rows.map { json.decodeFromString(ProductDetail.serializer(), it.json) } }

    /** Todos, también los que no están a la venta todavía: para el inventario y las compras. */
    fun observeAllProducts(): Flow<List<ProductDetail>> =
        cacheDao.observeAll().map { rows -> rows.map { json.decodeFromString(ProductDetail.serializer(), it.json) } }

    fun observeLowStock(): Flow<List<ProductDetail>> =
        cacheDao.observeLowStock().map { rows -> rows.map { json.decodeFromString(ProductDetail.serializer(), it.json) } }

    suspend fun refresh(): Result<Unit> = safeApiCall {
        // El administrador también necesita ver los que aún no están a la venta para ponerles precio y activarlos.
        val products = api.getProducts(includeInactive = true)
        cacheDao.replaceAll(products.map { it.toCacheEntity() })
    }

    suspend fun getCategories() = safeApiCall { api.getCategories() }

    suspend fun getBulbTypes() = safeApiCall { api.getBulbTypes() }

    suspend fun getProduct(id: Int) = safeApiCall { api.getProduct(id) }

    suspend fun getProducts() = safeApiCall { api.getProducts(null) }

    suspend fun createProduct(request: ProductSaveRequest) = safeApiCall {
        val result = api.createProduct(request)
        refresh()
        result
    }

    suspend fun updateProduct(id: Int, request: ProductSaveRequest) = safeApiCall {
        api.updateProduct(id, request)
        refresh()
        Unit
    }

    suspend fun deactivateProduct(id: Int) = safeApiCall {
        api.deactivateProduct(id)
        refresh()
        Unit
    }

    suspend fun getLowStockAlerts() = safeApiCall { api.getLowStock() }

    suspend fun adjustStock(
        productId: Int,
        bulbTypeId: Int?,
        delta: Int,
        reason: String,
        note: String? = null,
        unitCostUsd: Double? = null,
        exchangeRate: Double? = null,
        purchaseDate: String? = null,
        receivedDate: String? = null
    ) = safeApiCall {
        val result = api.adjustStock(
            productId,
            StockAdjustRequest(
                bulbTypeId = bulbTypeId,
                delta = delta,
                reason = reason,
                note = note,
                unitCostUsd = unitCostUsd,
                exchangeRate = exchangeRate,
                purchaseDate = purchaseDate,
                receivedDate = receivedDate
            )
        )
        refresh()
        result
    }

    suspend fun getStockMovements(productId: Int) = safeApiCall { api.getStockMovements(productId) }

    suspend fun uploadProductImage(productId: Int, imageBase64: String) = safeApiCall {
        api.uploadProductImage(productId, UploadProductImageRequest(imageBase64))
    }

    // Fotos extra: cada cambio devuelve cómo quedaron las fotos y se refresca la lista (la principal puede cambiar).
    suspend fun addProductImage(productId: Int, imageBase64: String) = safeApiCall {
        api.addProductImage(productId, ProductImageUploadRequest(imageBase64)).also { refresh() }
    }

    suspend fun reorderProductImages(productId: Int, imageIds: List<Int>) = safeApiCall {
        api.reorderProductImages(productId, ProductImageOrderRequest(imageIds)).also { refresh() }
    }

    suspend fun deleteProductImage(productId: Int, imageId: Int) = safeApiCall {
        api.deleteProductImage(productId, imageId).also { refresh() }
    }

    suspend fun makeProductImageMain(productId: Int, imageId: Int) = safeApiCall {
        api.makeProductImageMain(productId, imageId).also { refresh() }
    }

    private fun ProductDetail.toCacheEntity(): CachedProductEntity {
        val effectiveStock = if (variants.isNotEmpty()) variants.sumOf { it.stock } else stock
        val isLow = if (variants.isNotEmpty()) {
            variants.any { it.lowStockThreshold != null && it.stock <= it.lowStockThreshold }
        } else {
            lowStockThreshold != null && stock <= lowStockThreshold
        }
        return CachedProductEntity(
            id = id,
            name = name,
            categoryId = categoryId,
            stock = effectiveStock,
            isLowStock = isLow,
            isActive = isActive,
            json = json.encodeToString(ProductDetail.serializer(), this)
        )
    }
}
