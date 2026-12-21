package com.rodvarled.admin.data.repository

import com.rodvarled.admin.core.util.safeApiCall
import com.rodvarled.admin.data.remote.api.ReplenishmentApi
import com.rodvarled.admin.data.remote.dto.SaveProductReplenishmentRequest
import com.rodvarled.admin.data.remote.dto.SaveReplenishmentSettingsRequest
import javax.inject.Inject
import javax.inject.Singleton

/** Reposición e indicadores. Nada se guarda en el teléfono: siempre se pide al servidor. */
@Singleton
class ReplenishmentRepository @Inject constructor(private val api: ReplenishmentApi) {

    suspend fun getOverview() = safeApiCall { api.getOverview() }

    suspend fun getProduct(productId: Int) = safeApiCall { api.getProduct(productId) }

    suspend fun saveProduct(productId: Int, request: SaveProductReplenishmentRequest) =
        safeApiCall { api.saveProduct(productId, request) }

    suspend fun saveSettings(request: SaveReplenishmentSettingsRequest) = safeApiCall { api.saveSettings(request) }

    suspend fun getIndicators(days: Int) = safeApiCall { api.getIndicators(days) }
}
