package com.rodvarled.admin.data.repository

import com.rodvarled.admin.core.util.safeApiCall
import com.rodvarled.admin.data.remote.api.AdsApi
import com.rodvarled.admin.data.remote.dto.AdDraftRequest
import com.rodvarled.admin.data.remote.dto.SaveAdContentRequest
import com.rodvarled.admin.data.remote.dto.SaveAdStatusRequest
import javax.inject.Inject
import javax.inject.Singleton

/** Contenido publicitario. Nada se guarda en el teléfono: siempre se pide al servidor. */
@Singleton
class AdsRepository @Inject constructor(private val api: AdsApi) {

    suspend fun getAll(status: String? = null) = safeApiCall { api.getAll(status = status) }

    suspend fun get(id: Int) = safeApiCall { api.get(id) }

    suspend fun create(request: SaveAdContentRequest) = safeApiCall { api.create(request) }

    suspend fun update(id: Int, request: SaveAdContentRequest) = safeApiCall { api.update(id, request) }

    suspend fun setStatus(id: Int, request: SaveAdStatusRequest) = safeApiCall { api.setStatus(id, request) }

    suspend fun delete(id: Int) = safeApiCall { api.delete(id) }

    suspend fun preview(request: SaveAdContentRequest) = safeApiCall { api.preview(request) }

    suspend fun draft(request: AdDraftRequest) = safeApiCall { api.draft(request) }

    suspend fun mediaOptions(productId: Int?) = safeApiCall { api.mediaOptions(productId) }

    suspend fun suggestions() = safeApiCall { api.suggestions() }

    suspend fun markers() = safeApiCall { api.markers() }
}
