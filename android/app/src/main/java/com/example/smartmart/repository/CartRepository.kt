
package com.example.smartmart.repository

import com.example.smartmart.model.ApiResponse
import com.example.smartmart.model.CartItemRequest
import com.example.smartmart.model.CartResponse
import com.example.smartmart.model.UpdateCartItemRequest
import com.example.smartmart.service.cart.CartApiService
import retrofit2.Response

class CartRepository(
    private val api: CartApiService
) {

    suspend fun getCart(): Result<CartResponse> {
        return execute { api.getCart() }
    }

    suspend fun addItem(
        productId: Long,
        quantity: Int = 1
    ): Result<CartResponse> {
        if (productId <= 0L) {
            return Result.failure(
                IllegalArgumentException("Mã sản phẩm không hợp lệ.")
            )
        }

        if (quantity <= 0) {
            return Result.failure(
                IllegalArgumentException("Số lượng phải lớn hơn 0.")
            )
        }

        return execute {
            api.addItem(
                CartItemRequest(
                    productId = productId,
                    quantity = quantity
                )
            )
        }
    }

    suspend fun updateItem(
        productId: Long,
        quantity: Int
    ): Result<CartResponse> {
        if (productId <= 0L || quantity <= 0) {
            return Result.failure(
                IllegalArgumentException("Thông tin cập nhật không hợp lệ.")
            )
        }

        return execute {
            api.updateItem(
                productId = productId,
                request = UpdateCartItemRequest(quantity)
            )
        }
    }

    suspend fun removeItem(
        productId: Long
    ): Result<CartResponse> {
        if (productId <= 0L) {
            return Result.failure(
                IllegalArgumentException("Mã sản phẩm không hợp lệ.")
            )
        }

        return execute {
            api.removeItem(productId)
        }
    }

    private suspend fun execute(
        request: suspend () -> Response<ApiResponse<CartResponse>>
    ): Result<CartResponse> {
        return try {
            val response = request()
            val body = response.body()

            if (!response.isSuccessful) {
                Result.failure(
                    Exception(
                        body?.message
                            ?: "Yêu cầu thất bại. Mã lỗi: ${response.code()}"
                    )
                )
            } else if (body == null) {
                Result.failure(
                    Exception("Backend không trả về dữ liệu.")
                )
            } else if (!body.success) {
                Result.failure(
                    Exception(body.message.ifBlank {
                        "Không thể thực hiện thao tác giỏ hàng."
                    })
                )
            } else {
                val data = body.data

                if (data == null) {
                    Result.failure(
                        Exception("Dữ liệu giỏ hàng không hợp lệ.")
                    )
                } else {
                    Result.success(data)
                }
            }
        } catch (exception: Exception) {
            Result.failure(exception)
        }
    }
}
