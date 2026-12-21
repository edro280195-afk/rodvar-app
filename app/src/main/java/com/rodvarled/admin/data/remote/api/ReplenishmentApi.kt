package com.rodvarled.admin.data.remote.api

import com.rodvarled.admin.data.remote.dto.Indicators
import com.rodvarled.admin.data.remote.dto.ReplenishmentOverview
import com.rodvarled.admin.data.remote.dto.ReplenishmentProduct
import com.rodvarled.admin.data.remote.dto.ReplenishmentSettings
import com.rodvarled.admin.data.remote.dto.SaveProductReplenishmentRequest
import com.rodvarled.admin.data.remote.dto.SaveReplenishmentSettingsRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Qué reponer y cuánto, y el tablero del negocio. Solo para el administrador y siempre se pide al servidor. */
interface ReplenishmentApi {
    @GET("api/Replenishment/overview")
    suspend fun getOverview(): ReplenishmentOverview

    @GET("api/Replenishment/products/{id}")
    suspend fun getProduct(@Path("id") productId: Int): ReplenishmentProduct

    @PUT("api/Replenishment/products/{id}")
    suspend fun saveProduct(@Path("id") productId: Int, @Body request: SaveProductReplenishmentRequest): ReplenishmentProduct

    @PUT("api/Replenishment/settings")
    suspend fun saveSettings(@Body request: SaveReplenishmentSettingsRequest): ReplenishmentSettings

    @GET("api/Indicators/overview")
    suspend fun getIndicators(@Query("days") days: Int): Indicators
}
