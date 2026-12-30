package com.example.smartmart.feature.catalog.data

import com.example.smartmart.feature.catalog.domain.Category
import retrofit2.Response
import retrofit2.http.GET

/**
 * Khai báo yêu cầu đọc danh mục sản phẩm (SWA-17).
 *
 * @author Nguyễn Tấn Phao
 */
interface CategoryApiService {
    @GET("api/categories")
    suspend fun getCategories(): Response<List<Category>>
}
