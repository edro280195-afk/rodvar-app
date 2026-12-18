package com.rodvarled.admin.data.remote.api

import com.rodvarled.admin.data.remote.dto.LowStockItem
import com.rodvarled.admin.data.remote.dto.ProductCategory
import com.rodvarled.admin.data.remote.dto.ProductDetail
import com.rodvarled.admin.data.remote.dto.ProductImageOrderRequest
import com.rodvarled.admin.data.remote.dto.ProductImageUploadRequest
import com.rodvarled.admin.data.remote.dto.ProductImagesResponse
import com.rodvarled.admin.data.remote.dto.ProductSaveRequest
import com.rodvarled.admin.data.remote.dto.SimpleLookup
import com.rodvarled.admin.data.remote.dto.StockAdjustRequest
import com.rodvarled.admin.data.remote.dto.StockAdjustResponse
import com.rodvarled.admin.data.remote.dto.StockMovement
import com.rodvarled.admin.data.remote.dto.UploadProductImageRequest
import com.rodvarled.admin.data.remote.dto.UploadProductImageResponse
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path
import retrofit2.http.Query

interface CatalogApi {
    @GET("api/Catalog/Categories")
    suspend fun getCategories(): List<ProductCategory>

    /** Con includeInactive el servidor (solo al administrador) también manda los productos sin activar. */
    @GET("api/Catalog/Products")
    suspend fun getProducts(
        @Query("categoryId") categoryId: Int? = null,
        @Query("includeInactive") includeInactive: Boolean? = null
    ): List<ProductDetail>

    @GET("api/Catalog/Products/{id}")
    suspend fun getProduct(@Path("id") id: Int): ProductDetail

    @GET("api/Catalog/BulbTypes")
    suspend fun getBulbTypes(): List<SimpleLookup>

    @POST("api/Catalog/Products")
    suspend fun createProduct(@Body request: ProductSaveRequest): ProductDetail

    @PUT("api/Catalog/Products/{id}")
    suspend fun updateProduct(@Path("id") id: Int, @Body request: ProductSaveRequest)

    @DELETE("api/Catalog/Products/{id}")
    suspend fun deactivateProduct(@Path("id") id: Int)

    @GET("api/Catalog/Products/alerts/low-stock")
    suspend fun getLowStock(): List<LowStockItem>

    @POST("api/Catalog/Products/{id}/stock-adjust")
    suspend fun adjustStock(@Path("id") id: Int, @Body request: StockAdjustRequest): StockAdjustResponse

    @GET("api/Catalog/Products/{id}/stock-movements")
    suspend fun getStockMovements(@Path("id") id: Int): List<StockMovement>

    @POST("api/Catalog/Products/{id}/image")
    suspend fun uploadProductImage(@Path("id") id: Int, @Body request: UploadProductImageRequest): UploadProductImageResponse

    @POST("api/Catalog/Products/{id}/images")
    suspend fun addProductImage(@Path("id") id: Int, @Body request: ProductImageUploadRequest): ProductImagesResponse

    @PUT("api/Catalog/Products/{id}/images/order")
    suspend fun reorderProductImages(@Path("id") id: Int, @Body request: ProductImageOrderRequest): ProductImagesResponse

    @DELETE("api/Catalog/Products/{id}/images/{imageId}")
    suspend fun deleteProductImage(@Path("id") id: Int, @Path("imageId") imageId: Int): ProductImagesResponse

    @POST("api/Catalog/Products/{id}/images/{imageId}/make-main")
    suspend fun makeProductImageMain(@Path("id") id: Int, @Path("imageId") imageId: Int): ProductImagesResponse
}
