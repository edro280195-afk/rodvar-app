package com.rodvarled.admin.data.repository

import com.rodvarled.admin.core.util.safeApiCall
import com.rodvarled.admin.data.remote.api.FinancingApi
import com.rodvarled.admin.data.remote.dto.PayInstallmentRequest
import com.rodvarled.admin.data.remote.dto.SaveFinancingRequest
import com.rodvarled.admin.data.remote.dto.SaveInstallmentRequest
import javax.inject.Inject
import javax.inject.Singleton

/** Compras a plazos y recuperación de capital. Nada se guarda en el teléfono: siempre se pide al servidor. */
@Singleton
class FinancingRepository @Inject constructor(private val api: FinancingApi) {

    suspend fun getOverview() = safeApiCall { api.getOverview() }

    suspend fun getPurchase(purchaseId: Int) = safeApiCall { api.getPurchase(purchaseId) }

    suspend fun preview(purchaseId: Int, request: SaveFinancingRequest) = safeApiCall { api.preview(purchaseId, request) }

    suspend fun savePlan(purchaseId: Int, request: SaveFinancingRequest) = safeApiCall { api.savePlan(purchaseId, request) }

    suspend fun deletePlan(purchaseId: Int) = safeApiCall { api.deletePlan(purchaseId) }

    suspend fun saveInstallment(installmentId: Int, request: SaveInstallmentRequest) =
        safeApiCall { api.saveInstallment(installmentId, request) }

    suspend fun pay(installmentId: Int, request: PayInstallmentRequest) = safeApiCall { api.pay(installmentId, request) }

    suspend fun unpay(installmentId: Int) = safeApiCall { api.unpay(installmentId) }
}
