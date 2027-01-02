package com.example.smartmart.feature.catalog.data

import com.example.smartmart.BuildConfig
import com.example.smartmart.feature.catalog.domain.CatalogGateway
import com.example.smartmart.feature.catalog.domain.Product
import com.example.smartmart.feature.catalog.domain.ProductPage
import java.io.IOException
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/**
 * Truy vấn danh sách, tìm kiếm và đọc chi tiết sản phẩm (SWA-35, SWA-17, SWA-36).
 *
 * @author Phạm Hồng Phong
 * @author Nguyễn Tấn Phao
 * @author Y Kyly Mlô
 * @author Lê Tuấn Thành
 */
class ProductApiService(
    private val connectionFactory: (URL, Proxy?) -> HttpURLConnection = { url, proxy ->
        val connection = if (proxy == null) url.openConnection() else url.openConnection(proxy)
        connection as HttpURLConnection
    }
) : CatalogGateway {
    private companion object {
        const val PRODUCTS_URL = BuildConfig.BASE_URL + "api/products"
        const val TIMEOUT_MS = 10_000
    }

    /** Danh sách cho màn hình kho, có thông tin danh mục, mô tả và ảnh (Nguyễn Tấn Phao). */
    override suspend fun getProducts(): List<Product> = withContext(Dispatchers.IO) {
        val response = request(PRODUCTS_URL)
        parseProducts(JSONArray(response))
    }

    /** Danh sách sáu trường cho màn hình của Phạm Hồng Phong (SWA-35). */
    suspend fun getProductList(): List<Product> = withContext(Dispatchers.IO) {
        val items = JSONArray(request(PRODUCTS_URL, compact = true))
        List(items.length()) { index -> parseSummary(items.getJSONObject(index)) }
    }

    /** Lọc theo từ khóa và danh mục, giữ thông tin phân trang của Nguyễn Tấn Phao (SWA-17). */
    override suspend fun searchProductPage(keyword: String, categoryId: Int?, page: Int, pageSize: Int): ProductPage =
        withContext(Dispatchers.IO) {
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

    /** Tìm sản phẩm trong khoảng giá cho bộ lọc của Phạm Hồng Phong (SWA-17). */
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

    /** Dữ liệu cho màn hình chi tiết do Lê Tuấn Thành phụ trách (SWA-36). */
    override suspend fun getProductById(productId: Long): Product = withContext(Dispatchers.IO) {
        val response = request("$PRODUCTS_URL/$productId")
        parseProduct(JSONObject(response))
    }

    private fun request(url: String, compact: Boolean = false): String {
        val connection = connectionFactory(URL(url), if (compact) null else Proxy.NO_PROXY)

        try {
            connection.requestMethod = "GET"
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS

            val statusCode = connection.responseCode

            if (statusCode !in 200..299) {
                val errorBody = connection.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }

                if (compact) {
                    throw IOException("Server trả về HTTP $statusCode: ${errorBody.orEmpty()}")
                }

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

    private fun parseProducts(jsonArray: JSONArray): List<Product> = List(jsonArray.length()) { index ->
        parseProduct(jsonArray.getJSONObject(index))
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

        return parseSummary(item).copy(
            categoryId = if (item.isNull("categoryId")) {
                null
            } else {
                item.optLong("categoryId")
            },
            description = item.optString("description", ""),
            imageUrl = imageUrl
        )
    }

    private fun parseSummary(item: JSONObject): Product = Product(
        productId = item.getLong("productId"),
        productName = item.optString("productName", "Chưa có tên"),
        sku = item.optString("sku", ""),
        unit = item.optString("unit", ""),
        price = item.optDouble("price", 0.0),
        isActive = item.optBoolean("isActive", true)
    )
}
