
package com.example.smartmart.service

import android.content.Context
import com.example.smartmart.local.TokenManager
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {

    private const val BASE_URL = "http://10.0.2.2:8080/"

    fun create(context: Context): Retrofit {
        val tokenManager = TokenManager(context)

        val logging = HttpLoggingInterceptor().apply {
            // Chỉ ghi method, URL và mã HTTP.
            // Không ghi nội dung request hoặc token.
            level = HttpLoggingInterceptor.Level.BASIC
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenManager))
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
