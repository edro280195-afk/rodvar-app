package com.rodvarled.admin.data.remote.api

import com.rodvarled.admin.data.remote.dto.FinancingDetail
import com.rodvarled.admin.data.remote.dto.FinancingOverview
import com.rodvarled.admin.data.remote.dto.FinancingPreview
import com.rodvarled.admin.data.remote.dto.PayInstallmentRequest
import com.rodvarled.admin.data.remote.dto.SaveFinancingRequest
import com.rodvarled.admin.data.remote.dto.SaveInstallmentRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/** Compras a plazos y recuperación de capital. Solo para el administrador y siempre se pide al servidor. */
interface FinancingApi {
    @GET("api/Financing/overview")
    suspend fun getOverview(): FinancingOverview

    @GET("api/Financing/purchases/{id}")
    suspend fun getPurchase(@Path("id") purchaseId: Int): FinancingDetail

    /** Calcula las mensualidades con lo capturado, sin guardar nada. */
    @POST("api/Financing/purchases/{id}/preview")
    suspend fun preview(@Path("id") purchaseId: Int, @Body request: SaveFinancingRequest): FinancingPreview

    /** Crea el plan de pagos o lo cambia (las mensualidades ya pagadas se conservan). */
    @PUT("api/Financing/purchases/{id}")
    suspend fun savePlan(@Path("id") purchaseId: Int, @Body request: SaveFinancingRequest): FinancingDetail

    /** Quita el plan; la compra, sus lotes y su costo no se tocan. */
    @DELETE("api/Financing/purchases/{id}")
    suspend fun deletePlan(@Path("id") purchaseId: Int): FinancingDetail

    @PUT("api/Financing/installments/{id}")
    suspend fun saveInstallment(@Path("id") installmentId: Int, @Body request: SaveInstallmentRequest): FinancingDetail

    @POST("api/Financing/installments/{id}/pay")
    suspend fun pay(@Path("id") installmentId: Int, @Body request: PayInstallmentRequest): FinancingDetail

    @POST("api/Financing/installments/{id}/unpay")
    suspend fun unpay(@Path("id") installmentId: Int): FinancingDetail
}
