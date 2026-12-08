package com.example.smartmart.data.remote

import com.example.smartmart.utils.HttpException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URL

// Khớp với Backend CartControllerNhan (/api/nhan/cart)
interface CartApiService {
    suspend fun getCart(customerId: Long): List<CartItemDto>

    suspend fun addToCart(
        customerId: Long,
        productId: Long,
        quantity: Int
    ): CartItemDto

    suspend fun updateItemQuantity(
        customerId: Long,
        productId: Long,
        quantity: Int
    ): CartItemDto

    suspend fun removeCartItem(
        customerId: Long,
        productId: Long
    ): String
}

object CartApiClient : CartApiService {

    // TODO: verify base URL / customerId session when Auth is merged
    private const val CART_BASE_URL = "http://10.0.2.2:8080/api/nhan/cart"

    override suspend fun getCart(customerId: Long): List<CartItemDto> =
        withContext(Dispatchers.IO) {
            val response = request(
                url = "$CART_BASE_URL/$customerId",
                method = "GET"
            )
            CartJsonParser.parseCartItems(JSONArray(response))
        }

    override suspend fun addToCart(
        customerId: Long,
        productId: Long,
        quantity: Int
    ): CartItemDto = withContext(Dispatchers.IO) {
        val url = "$CART_BASE_URL/$customerId/items?maSanPham=$productId&soLuong=$quantity"
        val response = request(
            url = url,
            method = "POST"
        )
        CartJsonParser.parseCartItem(JSONObject(response))
    }

    override suspend fun updateItemQuantity(
        customerId: Long,
        productId: Long,
        quantity: Int
    ): CartItemDto = withContext(Dispatchers.IO) {
        val url = "$CART_BASE_URL/$customerId/items/$productId?soLuong=$quantity"
        val response = request(
            url = url,
            method = "PUT"
        )
        CartJsonParser.parseCartItem(JSONObject(response))
    }

    override suspend fun removeCartItem(
        customerId: Long,
        productId: Long
    ): String = withContext(Dispatchers.IO) {
        val url = "$CART_BASE_URL/$customerId/items/$productId"
        val response = request(
            url = url,
            method = "DELETE"
        )
        runCatching { JSONObject(response).optString("message", "") }
            .getOrDefault("")
            .ifBlank { "Đã xóa sản phẩm khỏi giỏ hàng" }
    }

    private fun request(url: String, method: String): String {
        val connection = URL(url)
            .openConnection(Proxy.NO_PROXY) as HttpURLConnection

        try {
            connection.requestMethod = method
            connection.connectTimeout = 10000
            connection.readTimeout = 10000
            connection.setRequestProperty("Accept", "application/json")
            if (method == "POST" || method == "PUT") {
                connection.doOutput = true
                connection.setFixedLengthStreamingMode(0)
            }

            val statusCode = connection.responseCode
            if (statusCode !in 200..299) {
                val errorBody = connection.errorStream
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
                val serverMessage = runCatching {
                    JSONObject(errorBody).optString("message", "")
                }.getOrDefault("").takeIf { it.isNotBlank() }

                if (statusCode == 400 && serverMessage != null) {
                    throw IllegalStateException(serverMessage)
                }
                throw HttpException(statusCode, serverMessage)
            }

            return connection.inputStream
                .bufferedReader()
                .use { it.readText() }
        } finally {
            connection.disconnect()
        }
    }
}
