package com.rodvarled.admin.data.repository

import com.rodvarled.admin.core.util.safeApiCall
import com.rodvarled.admin.data.remote.api.CostingApi
import com.rodvarled.admin.data.remote.dto.ApplyCostRequest
import com.rodvarled.admin.data.remote.dto.OpeningLotRequest
import com.rodvarled.admin.data.remote.dto.SetItemCostRequest
import com.rodvarled.admin.data.remote.dto.TrimLotsRequest
import javax.inject.Inject
import javax.inject.Singleton

/** Costo real de lo vendido, rentabilidad y valor del inventario. Nada de esto se guarda en el teléfono: siempre se pide al servidor. */
@Singleton
class CostingRepository @Inject constructor(private val api: CostingApi) {

    suspend fun getPending(estimated: Boolean) = safeApiCall { api.getPending(estimated) }

    suspend fun applyCost(request: ApplyCostRequest) = safeApiCall { api.applyCost(request) }

    suspend fun setItemCost(itemId: Int, request: SetItemCostRequest) = safeApiCall { api.setItemCost(itemId, request) }

    suspend fun trimLots(productId: Int, variantId: Int?) =
        safeApiCall { api.trimLots(TrimLotsRequest(productId, variantId)) }

    suspend fun createOpeningLot(request: OpeningLotRequest) = safeApiCall { api.createOpeningLot(request) }

    suspend fun getProfitability(from: String?, to: String?) = safeApiCall { api.getProfitability(from, to) }

    suspend fun getInventoryAging(slowDays: Int = 90) = safeApiCall { api.getInventoryAging(null, slowDays) }
}
