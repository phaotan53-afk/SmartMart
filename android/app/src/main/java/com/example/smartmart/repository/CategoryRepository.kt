package com.example.smartmart.repository

import com.example.smartmart.model.Category
import com.example.smartmart.service.category.CategoryApiService

class CategoryRepository(
    private val api: CategoryApiService
) {
    suspend fun getCategories(): Result<List<Category>> {
        return try {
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
}