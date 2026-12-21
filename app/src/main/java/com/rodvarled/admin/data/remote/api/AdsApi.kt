package com.rodvarled.admin.data.remote.api

import com.rodvarled.admin.data.remote.dto.AdContent
import com.rodvarled.admin.data.remote.dto.AdContentSummary
import com.rodvarled.admin.data.remote.dto.AdDraft
import com.rodvarled.admin.data.remote.dto.AdDraftRequest
import com.rodvarled.admin.data.remote.dto.AdMarker
import com.rodvarled.admin.data.remote.dto.AdMediaOption
import com.rodvarled.admin.data.remote.dto.AdPreview
import com.rodvarled.admin.data.remote.dto.AdSuggestions
import com.rodvarled.admin.data.remote.dto.SaveAdContentRequest
import com.rodvarled.admin.data.remote.dto.SaveAdStatusRequest
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

/** Contenido publicitario: piezas de texto y fotos listas para copiar. Solo para el administrador; siempre se pide al servidor. */
interface AdsApi {
    @GET("api/AdContents")
    suspend fun getAll(
        @Query("status") status: String? = null,
        @Query("channel") channel: String? = null,
        @Query("productId") productId: Int? = null
    ): List<AdContentSummary>

    @GET("api/AdContents/{id}")
    suspend fun get(@Path("id") id: Int): AdContent

    @POST("api/AdContents")
    suspend fun create(@Body request: SaveAdContentRequest): AdContent

    @PUT("api/AdContents/{id}")
    suspend fun update(@Path("id") id: Int, @Body request: SaveAdContentRequest): AdContent

    @PUT("api/AdContents/{id}/status")
    suspend fun setStatus(@Path("id") id: Int, @Body request: SaveAdStatusRequest): AdContent

    @DELETE("api/AdContents/{id}")
    suspend fun delete(@Path("id") id: Int)

    @POST("api/AdContents/preview")
    suspend fun preview(@Body request: SaveAdContentRequest): AdPreview

    @POST("api/AdContents/draft")
    suspend fun draft(@Body request: AdDraftRequest): AdDraft

    @GET("api/AdContents/media-options")
    suspend fun mediaOptions(@Query("productId") productId: Int? = null): List<AdMediaOption>

    @GET("api/AdContents/suggestions")
    suspend fun suggestions(): AdSuggestions

    @GET("api/AdContents/markers")
    suspend fun markers(): List<AdMarker>
}
