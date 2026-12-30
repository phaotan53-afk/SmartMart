package com.example.smartmart.feature.checkout

import com.example.smartmart.feature.checkout.data.CheckoutApiService
import com.example.smartmart.feature.checkout.domain.CreateOrderRequest
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import java.math.BigDecimal
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

/**
 * Kiểm tra dữ liệu Retrofit gửi khi khách đặt hàng bằng địa chỉ đã lưu (SWA-24, SWA-71).
 *
 * @author Lê Tuấn Thành
 */
class CheckoutContractTest {
    private lateinit var captured: Request

    private val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            captured = chain.request()
            val payload = """
                {
                    "success": true,
                    "message": "Đã tạo đơn hàng",
                    "data": {"orderId": 7, "shippingFee": 30000, "totalAmount": 35000}
                }
            """.trimIndent()
            Response.Builder()
                .request(captured)
                .protocol(Protocol.HTTP_1_1)
                .code(201)
                .message("Created")
                .body(payload.toResponseBody("application/json".toMediaType()))
                .build()
        }
        .build()

    private val api = Retrofit.Builder()
        .baseUrl("http://localhost/")
        .addConverterFactory(GsonConverterFactory.create())
        .client(client)
        .build()
        .create(CheckoutApiService::class.java)

    private fun requestJson(): JsonObject {
        val buffer = Buffer()
        requireNotNull(captured.body).writeTo(buffer)
        return JsonParser.parseString(buffer.readUtf8()).asJsonObject
    }

    @Test
    fun addressDetailsRemainOnDeviceAndOrderUsesServerAmounts() = runBlocking {
        val response = api.createOrder(
            CreateOrderRequest(
                recipientName = "Khách thử nghiệm",
                phone = "0900000000",
                address = "01 Đường mẫu",
                shippingAddressId = 42L,
                note = "Giao buổi sáng"
            )
        )

        assertEquals("POST", captured.method)
        assertEquals("/api/orders", captured.url.encodedPath)
        val body = requestJson()
        assertEquals(setOf("shippingAddressId", "paymentMethod", "note"), body.keySet())
        assertEquals(42L, body["shippingAddressId"].asLong)
        assertEquals("COD", body["paymentMethod"].asString)
        assertEquals("Giao buổi sáng", body["note"].asString)
        val order = requireNotNull(response.body()?.data)
        assertEquals(7L, order.orderId)
        assertEquals(BigDecimal("30000"), order.shippingFee)
        assertEquals(BigDecimal("35000"), order.totalAmount)
    }

    @Test
    fun voucherFieldsAreIncludedOnlyWhenProvided() = runBlocking {
        api.createOrder(CreateOrderRequest(shippingAddressId = 42L, voucherId = 4L, voucherCode = "TEST"))
        val body = requestJson()
        assertEquals(setOf("shippingAddressId", "paymentMethod", "note", "voucherId", "voucherCode"), body.keySet())
        assertEquals(4L, body["voucherId"].asLong)
        assertEquals("TEST", body["voucherCode"].asString)
    }
}
