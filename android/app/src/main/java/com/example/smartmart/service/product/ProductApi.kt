
package com.example.smartmart.service.product

import com.example.smartmart.model.Product
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URL
import java.net.URLEncoder

data class ProductPage(
    val products: List<Product>,
    val currentPage: Int,
    val totalPages: Int,
    val totalElements: Long
)

object ProductApi {

    private const val PRODUCTS_URL =
        "http://10.0.2.2:8080/api/products"

    // Giữ lại API cũ để không làm hỏng các màn hình khác.
    suspend fun getProducts(): List<Product> =
        withContext(Dispatchers.IO) {
            val response = request(PRODUCTS_URL)
            parseProducts(JSONArray(response))
        }

    // Tìm kiếm và phân trang theo dữ liệu thật từ Backend.
    suspend fun searchProductPage(
        keyword: String = "",
        categoryId: Int? = null,
        page: Int = 0,
        pageSize: Int = 8
    ): ProductPage = withContext(Dispatchers.IO) {

        require(page >= 0) {
            "Trang không hợp lệ"
        }

        require(pageSize in 1..100) {
            "Kích thước trang không hợp lệ"
        }

        val parameters = mutableListOf<String>()

        if (keyword.isNotBlank()) {
            val encoded = URLEncoder.encode(
                keyword.trim(),
                "UTF-8"
            )
            parameters.add("tuKhoa=$encoded")
        }

        categoryId?.let {
            parameters.add("maDanhMuc=$it")
        }

        parameters.add("trang=$page")
        parameters.add("kichThuoc=$pageSize")

        val url = "$PRODUCTS_URL/search?${parameters.joinToString("&")}"

        val response = request(url)
        val json = JSONObject(response)

        ProductPage(
            products = parseProducts(json.getJSONArray("content")),
            currentPage = json.optInt("number", page),
            totalPages = json.optInt("totalPages", 0),
            totalElements = json.optLong("totalElements", 0L)
        )
    }

    // Giữ tương thích với những nơi đang gọi searchProducts().
    suspend fun searchProducts(
        keyword: String = "",
        categoryId: Long? = null,
        minPrice: Double? = null,
        maxPrice: Double? = null,
        page: Int = 0,
        pageSize: Int = 10
    ): List<Product> = withContext(Dispatchers.IO) {

        val parameters = mutableListOf<String>()

        if (keyword.isNotBlank()) {
            val encoded = URLEncoder.encode(keyword.trim(), "UTF-8")
            parameters.add("tuKhoa=$encoded")
        }

        categoryId?.let {
            parameters.add("maDanhMuc=$it")
        }

        minPrice?.let {
            parameters.add("giaToiThieu=$it")
        }

        maxPrice?.let {
            parameters.add("giaToiDa=$it")
        }

        parameters.add("trang=$page")
        parameters.add("kichThuoc=$pageSize")

        val url = "$PRODUCTS_URL/search?" +
                parameters.joinToString("&")

        val response = request(url)
        val json = JSONObject(response)

        parseProducts(json.getJSONArray("content"))
    }

    suspend fun getProductById(productId: Long): Product =
        withContext(Dispatchers.IO) {
            val response = request("$PRODUCTS_URL/$productId")
            parseProduct(JSONObject(response))
        }

    private fun request(url: String): String {
        val connection = URL(url)
            .openConnection(Proxy.NO_PROXY) as HttpURLConnection

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = 10000
            connection.readTimeout = 10000

            val statusCode = connection.responseCode

            if (statusCode !in 200..299) {
                val errorBody = connection.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }

                throw IllegalStateException(
                    errorBody?.takeIf { it.isNotBlank() }
                        ?: "Server trả về mã lỗi HTTP $statusCode"
                )
            }

            return connection.inputStream
                .bufferedReader()
                .use { it.readText() }

        } finally {
            connection.disconnect()
        }
    }

    private fun parseProducts(jsonArray: JSONArray): List<Product> {
        return List(jsonArray.length()) { index ->
            parseProduct(jsonArray.getJSONObject(index))
        }
    }

    private fun parseProduct(item: JSONObject): Product {
        val imageUrl = if (
            item.isNull("imageUrl") || !item.has("imageUrl")
        ) {
            null
        } else {
            item.optString("imageUrl")
                .takeIf { it.isNotBlank() && it != "null" }
        }

        return Product(
            productId = item.getLong("productId"),
            productName = item.optString("productName", "Chưa có tên"),
            sku = item.optString("sku", ""),
            unit = item.optString("unit", ""),
            price = item.optDouble("price", 0.0),
            isActive = item.optBoolean("isActive", true),
            categoryId = if (item.isNull("categoryId")) {
                null
            } else {
                item.optLong("categoryId")
            },
            description = item.optString("description", ""),
            imageUrl = imageUrl
        )
    }
}
