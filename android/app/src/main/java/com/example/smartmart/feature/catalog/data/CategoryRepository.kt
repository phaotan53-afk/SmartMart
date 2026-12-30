package com.example.smartmart.feature.catalog.data

import com.example.smartmart.feature.catalog.domain.Category
import com.example.smartmart.feature.catalog.domain.CategoryGateway

/**
 * Tải danh mục và xử lý phản hồi lỗi khi lọc sản phẩm (SWA-17).
 *
 * @author Nguyễn Tấn Phao
 */
class CategoryRepository(private val api: CategoryApiService) : CategoryGateway {
    override suspend fun getCategories(): Result<List<Category>> = try {
        val response = api.getCategories()

        if (response.isSuccessful) {
            Result.success(response.body().orEmpty())
        } else {
            Result.failure(
                Exception("Không thể tải danh mục. Mã lỗi: ${response.code()}")
            )
        }
    } catch (e: Exception) {
        Result.failure(e)
    }
}
