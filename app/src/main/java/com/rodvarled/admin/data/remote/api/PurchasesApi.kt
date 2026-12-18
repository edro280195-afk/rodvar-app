package com.rodvarled.admin.data.remote.api

import com.rodvarled.admin.data.remote.dto.BulbTypeAdmin
import com.rodvarled.admin.data.remote.dto.BulbTypeSaveRequest
import com.rodvarled.admin.data.remote.dto.CategoryAdmin
import com.rodvarled.admin.data.remote.dto.CategorySaveRequest
import com.rodvarled.admin.data.remote.dto.ChangeLogEntry
import com.rodvarled.admin.data.remote.dto.PurchaseDetail
import com.rodvarled.admin.data.remote.dto.PurchaseReceiveRequest
import com.rodvarled.admin.data.remote.dto.PurchaseSaveRequest
import com.rodvarled.admin.data.remote.dto.PurchaseSummary
import com.rodvarled.admin.data.remote.dto.Supplier
import com.rodvarled.admin.data.remote.dto.SupplierSaveRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface PurchasesApi {
    @GET("api/Purchases")
    suspend fun getPurchases(): List<PurchaseSummary>

    @GET("api/Purchases/{id}")
    suspend fun getPurchase(@Path("id") id: Int): PurchaseDetail

    /** Calcula el costo de cada pieza con lo capturado, sin guardar nada. */
    @POST("api/Purchases/preview")
    suspend fun preview(@Body request: PurchaseSaveRequest): PurchaseDetail

    @POST("api/Purchases")
    suspend fun create(@Body request: PurchaseSaveRequest): PurchaseDetail

    @PUT("api/Purchases/{id}")
    suspend fun update(@Path("id") id: Int, @Body request: PurchaseSaveRequest): PurchaseDetail

    @POST("api/Purchases/{id}/receive")
    suspend fun receive(@Path("id") id: Int, @Body request: PurchaseReceiveRequest): PurchaseDetail

    @POST("api/Purchases/{id}/cancel")
    suspend fun cancel(@Path("id") id: Int): PurchaseDetail

    @POST("api/Purchases/{id}/reopen")
    suspend fun reopen(@Path("id") id: Int): PurchaseDetail

    @GET("api/Purchases/{id}/change-log")
    suspend fun getChangeLog(@Path("id") id: Int): List<ChangeLogEntry>

    @GET("api/Suppliers")
    suspend fun getSuppliers(@Query("includeInactive") includeInactive: Boolean = true): List<Supplier>

    @POST("api/Suppliers")
    suspend fun createSupplier(@Body request: SupplierSaveRequest): Supplier

    @PUT("api/Suppliers/{id}")
    suspend fun updateSupplier(@Path("id") id: Int, @Body request: SupplierSaveRequest): Supplier
}

interface CatalogAdminApi {
    @GET("api/CatalogAdmin/categories")
    suspend fun getCategories(): List<CategoryAdmin>

    @POST("api/CatalogAdmin/categories")
    suspend fun createCategory(@Body request: CategorySaveRequest): CategoryAdmin

    @PUT("api/CatalogAdmin/categories/{id}")
    suspend fun updateCategory(@Path("id") id: Int, @Body request: CategorySaveRequest): CategoryAdmin

    @GET("api/CatalogAdmin/bulb-types")
    suspend fun getBulbTypes(): List<BulbTypeAdmin>

    @POST("api/CatalogAdmin/bulb-types")
    suspend fun createBulbType(@Body request: BulbTypeSaveRequest): BulbTypeAdmin

    @PUT("api/CatalogAdmin/bulb-types/{id}")
    suspend fun updateBulbType(@Path("id") id: Int, @Body request: BulbTypeSaveRequest): BulbTypeAdmin
}
