package com.example.smartmart.core.network

import android.content.Context
import com.example.smartmart.BuildConfig
import com.example.smartmart.core.local.TokenManager
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitClient {
    private const val RAG_BASE_URL = "http://10.0.2.2:8001/"

    /** Dùng kết nối riêng để không chuyển JWT của Spring Boot sang dịch vụ AI. */
    private val ragClient: Retrofit by lazy {
        val http = OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl(RAG_BASE_URL)
            .client(http)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    fun createRagClient(): Retrofit = ragClient

    @Volatile
    private var instance: Retrofit? = null

    /** Dùng chung kết nối và bộ đọc token cho mọi tính năng. Không giữ tham chiếu đến Activity. */
    fun create(context: Context): Retrofit = instance ?: synchronized(this) {
        instance ?: build(context.applicationContext).also { instance = it }
    }

    private fun build(context: Context): Retrofit {
        val tokenManager = TokenManager(context)

        val logging = HttpLoggingInterceptor().apply {
            // Chỉ ghi method, URL và mã HTTP.
            // Không ghi nội dung request hoặc token.
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }

        val okHttpClient = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(tokenManager))
            .addInterceptor(logging)
            .build()

        return Retrofit.Builder()
            .baseUrl(BuildConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
