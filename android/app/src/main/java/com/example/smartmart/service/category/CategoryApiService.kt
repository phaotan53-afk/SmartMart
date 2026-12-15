package com.example.smartmart.service.category

import com.example.smartmart.model.Category
import retrofit2.Response
import retrofit2.http.GET

interface CategoryApiService {

    @GET("api/categories")
    suspend fun getCategories(): Response<List<Category>>
}