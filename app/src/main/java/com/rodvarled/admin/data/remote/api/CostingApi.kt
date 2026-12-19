package com.rodvarled.admin.data.remote.api

import com.rodvarled.admin.data.remote.dto.ApplyCostRequest
import com.rodvarled.admin.data.remote.dto.CostCorrectionResult
import com.rodvarled.admin.data.remote.dto.InventoryAgingReport
import com.rodvarled.admin.data.remote.dto.LotRegularizationResult
import com.rodvarled.admin.data.remote.dto.OpeningLotRequest
import com.rodvarled.admin.data.remote.dto.PendingCostsResponse
import com.rodvarled.admin.data.remote.dto.ProfitabilityReport
import com.rodvarled.admin.data.remote.dto.SetItemCostRequest
import com.rodvarled.admin.data.remote.dto.TrimLotsRequest
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Costo real de lo vendido, rentabilidad y valor del inventario. Todo es solo para el administrador. */
interface CostingApi {
    /** Ventas sin costo (por defecto) o con costo aproximado por confirmar (`estimated = true`). */
    @GET("api/Costing/pending")
    suspend fun getPending(@Query("estimated") estimated: Boolean = false): PendingCostsResponse

    @POST("api/Costing/pending/apply")
    suspend fun applyCost(@Body request: ApplyCostRequest): CostCorrectionResult

    @PUT("api/Costing/items/{itemId}")
    suspend fun setItemCost(@Path("itemId") itemId: Int, @Body request: SetItemCostRequest): CostCorrectionResult

    @POST("api/Costing/lots/trim")
    suspend fun trimLots(@Body request: TrimLotsRequest): LotRegularizationResult

    @POST("api/Costing/lots/opening")
    suspend fun createOpeningLot(@Body request: OpeningLotRequest): LotRegularizationResult

    @GET("api/Reports/profitability")
    suspend fun getProfitability(
        @Query("from") from: String? = null,
        @Query("to") to: String? = null
    ): ProfitabilityReport

    @GET("api/Reports/inventory-aging")
    suspend fun getInventoryAging(
        @Query("asOf") asOf: String? = null,
        @Query("slowDays") slowDays: Int = 90
    ): InventoryAgingReport
}
