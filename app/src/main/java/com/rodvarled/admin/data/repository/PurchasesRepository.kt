package com.rodvarled.admin.data.repository

import com.rodvarled.admin.core.util.safeApiCall
import com.rodvarled.admin.data.remote.api.CatalogAdminApi
import com.rodvarled.admin.data.remote.api.PurchasesApi
import com.rodvarled.admin.data.remote.dto.BulbTypeSaveRequest
import com.rodvarled.admin.data.remote.dto.CategorySaveRequest
import com.rodvarled.admin.data.remote.dto.PurchaseReceiveRequest
import com.rodvarled.admin.data.remote.dto.PurchaseSaveRequest
import com.rodvarled.admin.data.remote.dto.SupplierSaveRequest
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Compras, proveedores y catálogo (categorías y medidas). Cuando una compra mueve el inventario
 * se vuelve a bajar el catálogo para que existencias y costos se vean al momento en toda la app.
 */
@Singleton
class PurchasesRepository @Inject constructor(
    private val api: PurchasesApi,
    private val catalogAdminApi: CatalogAdminApi,
    private val catalogRepository: CatalogRepository
) {
    suspend fun getPurchases() = safeApiCall { api.getPurchases() }

    suspend fun getPurchase(id: Int) = safeApiCall { api.getPurchase(id) }

    suspend fun preview(request: PurchaseSaveRequest) = safeApiCall { api.preview(request) }

    suspend fun create(request: PurchaseSaveRequest) = safeApiCall { api.create(request) }

    suspend fun update(id: Int, request: PurchaseSaveRequest) = safeApiCall {
        val result = api.update(id, request)
        catalogRepository.refresh()
        result
    }

    suspend fun receive(id: Int, receivedDate: String?) = safeApiCall {
        val result = api.receive(id, PurchaseReceiveRequest(receivedDate))
        catalogRepository.refresh()
        result
    }

    suspend fun cancel(id: Int) = safeApiCall { api.cancel(id) }

    suspend fun reopen(id: Int) = safeApiCall { api.reopen(id) }

    suspend fun getChangeLog(id: Int) = safeApiCall { api.getChangeLog(id) }

    // ---------- Proveedores ----------

    suspend fun getSuppliers() = safeApiCall { api.getSuppliers(true) }

    suspend fun createSupplier(request: SupplierSaveRequest) = safeApiCall { api.createSupplier(request) }

    suspend fun updateSupplier(id: Int, request: SupplierSaveRequest) = safeApiCall { api.updateSupplier(id, request) }

    // ---------- Categorías y medidas ----------

    suspend fun getCategories() = safeApiCall { catalogAdminApi.getCategories() }

    suspend fun createCategory(request: CategorySaveRequest) = safeApiCall { catalogAdminApi.createCategory(request) }

    suspend fun updateCategory(id: Int, request: CategorySaveRequest) = safeApiCall { catalogAdminApi.updateCategory(id, request) }

    suspend fun getBulbTypes() = safeApiCall { catalogAdminApi.getBulbTypes() }

    suspend fun createBulbType(request: BulbTypeSaveRequest) = safeApiCall { catalogAdminApi.createBulbType(request) }

    suspend fun updateBulbType(id: Int, request: BulbTypeSaveRequest) = safeApiCall { catalogAdminApi.updateBulbType(id, request) }
}
