package com.rodvarled.admin.data.repository

import com.rodvarled.admin.core.util.safeApiCall
import com.rodvarled.admin.data.remote.api.StrategyApi
import com.rodvarled.admin.data.remote.dto.ExpandComboRequest
import com.rodvarled.admin.data.remote.dto.SaveComboRequest
import com.rodvarled.admin.data.remote.dto.SavePriceRuleRequest
import com.rodvarled.admin.data.remote.dto.SaveProductStrategyRequest
import com.rodvarled.admin.data.remote.dto.SaveStrategySettingsRequest
import javax.inject.Inject
import javax.inject.Singleton

/** Estrategia comercial y combos. Nada se guarda en el teléfono: siempre se pide al servidor. */
@Singleton
class StrategyRepository @Inject constructor(private val api: StrategyApi) {

    suspend fun getOverview() = safeApiCall { api.getOverview() }

    suspend fun getProduct(productId: Int) = safeApiCall { api.getProduct(productId) }

    suspend fun saveProduct(productId: Int, request: SaveProductStrategyRequest) =
        safeApiCall { api.saveProduct(productId, request) }

    suspend fun getSettings() = safeApiCall { api.getSettings() }

    suspend fun saveSettings(request: SaveStrategySettingsRequest) = safeApiCall { api.saveSettings(request) }

    suspend fun previewRule(request: SavePriceRuleRequest) = safeApiCall { api.previewRule(request) }

    suspend fun getCombos() = safeApiCall { api.getCombos(includeInactive = true) }

    /** Solo los combos que se ofrecen hoy al cobrar. */
    suspend fun getCurrentCombos() = safeApiCall { api.getCombos(includeInactive = false).filter { it.isCurrent } }

    suspend fun getCombo(id: Int) = safeApiCall { api.getCombo(id) }

    suspend fun previewCombo(request: SaveComboRequest, id: Int? = null) = safeApiCall { api.previewCombo(request, id) }

    suspend fun createCombo(request: SaveComboRequest) = safeApiCall { api.createCombo(request) }

    suspend fun updateCombo(id: Int, request: SaveComboRequest) = safeApiCall { api.updateCombo(id, request) }

    suspend fun deactivateCombo(id: Int) = safeApiCall { api.deactivateCombo(id) }

    suspend fun expandCombo(id: Int, request: ExpandComboRequest) = safeApiCall { api.expandCombo(id, request) }

    suspend fun getSuggestions() = safeApiCall { api.getSuggestions() }
}
