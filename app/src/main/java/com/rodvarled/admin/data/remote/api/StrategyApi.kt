package com.rodvarled.admin.data.remote.api

import com.rodvarled.admin.data.remote.dto.Combo
import com.rodvarled.admin.data.remote.dto.ComboSuggestion
import com.rodvarled.admin.data.remote.dto.ExpandComboRequest
import com.rodvarled.admin.data.remote.dto.ExpandedCombo
import com.rodvarled.admin.data.remote.dto.PriceMargin
import com.rodvarled.admin.data.remote.dto.SaveComboRequest
import com.rodvarled.admin.data.remote.dto.SavePriceRuleRequest
import com.rodvarled.admin.data.remote.dto.SaveProductStrategyRequest
import com.rodvarled.admin.data.remote.dto.SaveStrategySettingsRequest
import com.rodvarled.admin.data.remote.dto.StrategyOverview
import com.rodvarled.admin.data.remote.dto.StrategyProduct
import com.rodvarled.admin.data.remote.dto.StrategySettings
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Estrategia comercial (márgenes, avisos) y combos. Todo es solo para el administrador y se pide siempre al servidor. */
interface StrategyApi {
    @GET("api/Strategy/overview")
    suspend fun getOverview(@Query("days") days: Int = 90, @Query("slowDays") slowDays: Int = 90): StrategyOverview

    @GET("api/Strategy/products/{id}")
    suspend fun getProduct(@Path("id") productId: Int): StrategyProduct

    @PUT("api/Strategy/products/{id}")
    suspend fun saveProduct(@Path("id") productId: Int, @Body request: SaveProductStrategyRequest): StrategyProduct

    @GET("api/Strategy/settings")
    suspend fun getSettings(): StrategySettings

    @PUT("api/Strategy/settings")
    suspend fun saveSettings(@Body request: SaveStrategySettingsRequest): StrategySettings

    /** Qué margen deja una oferta con lo capturado, sin guardarla. */
    @POST("api/Pricing/rules/preview")
    suspend fun previewRule(@Body request: SavePriceRuleRequest): PriceMargin

    @GET("api/Combos")
    suspend fun getCombos(@Query("includeInactive") includeInactive: Boolean = true): List<Combo>

    @GET("api/Combos/{id}")
    suspend fun getCombo(@Path("id") id: Int): Combo

    /** Calcula margen y ahorro con lo capturado, sin guardar. `id` = el combo que se está editando. */
    @POST("api/Combos/preview")
    suspend fun previewCombo(@Body request: SaveComboRequest, @Query("id") id: Int? = null): Combo

    @POST("api/Combos")
    suspend fun createCombo(@Body request: SaveComboRequest): Combo

    @PUT("api/Combos/{id}")
    suspend fun updateCombo(@Path("id") id: Int, @Body request: SaveComboRequest): Combo

    /** Un combo no se borra: se desactiva. */
    @DELETE("api/Combos/{id}")
    suspend fun deactivateCombo(@Path("id") id: Int): Combo

    @POST("api/Combos/{id}/expand")
    suspend fun expandCombo(@Path("id") id: Int, @Body request: ExpandComboRequest): ExpandedCombo

    @GET("api/Combos/suggestions")
    suspend fun getSuggestions(@Query("days") days: Int = 365, @Query("minTimes") minTimes: Int = 2): List<ComboSuggestion>
}
