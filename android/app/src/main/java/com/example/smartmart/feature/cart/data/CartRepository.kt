package com.example.smartmart.feature.cart.data

import com.example.smartmart.core.network.ApiErrorHandler
import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.cart.domain.CartGateway
import com.example.smartmart.feature.cart.domain.CartItemRequest
import com.example.smartmart.feature.cart.domain.CartResponse
import com.example.smartmart.feature.cart.domain.UpdateCartItemRequest
import kotlinx.coroutines.CancellationException
import retrofit2.Response

/**
 * Kiểm tra mã sản phẩm, số lượng và gửi thay đổi giỏ hàng (SWA-18, SWA-19, SWA-20, SWA-21).
 *
 * @author Nguyễn Tấn Phao
 */
class CartRepository(private val api: CartApiService) : CartGateway {
    override suspend fun getCart(): Result<CartResponse> = execute { api.getCart() }

    override suspend fun addItem(productId: Long, quantity: Int): Result<CartResponse> {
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

    override suspend fun updateItem(productId: Long, quantity: Int): Result<CartResponse> {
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

    override suspend fun removeItem(productId: Long): Result<CartResponse> {
        if (productId <= 0L) {
            return Result.failure(
                IllegalArgumentException("Mã sản phẩm không hợp lệ.")
            )
        }

        return execute {
            api.removeItem(productId)
        }
    }

    private suspend fun execute(request: suspend () -> Response<ApiResponse<CartResponse>>): Result<CartResponse> =
        try {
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
                    Exception(
                        body.message.ifBlank {
                            "Không thể thực hiện thao tác giỏ hàng."
                        }
                    )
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
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (exception: Exception) {
            val message = ApiErrorHandler.getMessage(exception, "Không thể cập nhật giỏ hàng.")
            Result.failure(IllegalStateException(message, exception))
        }
}
