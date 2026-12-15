
package com.example.smartmart.repository

import com.example.smartmart.model.ApiResponse
import com.example.smartmart.model.CreateOrderRequest
import com.example.smartmart.model.CreateOrderResponse
import com.example.smartmart.model.VoucherQuoteResponse
import com.example.smartmart.model.VoucherRequest
import com.example.smartmart.model.VoucherValidationResponse
import com.example.smartmart.service.checkout.CheckoutApiService
import com.example.smartmart.utils.ApiErrorHandler
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Response

interface CheckoutGateway {

    suspend fun validateVoucher(
        code: String
    ): Result<VoucherValidationResponse>

    suspend fun applyVoucher(
        code: String
    ): Result<VoucherQuoteResponse>

    suspend fun createOrder(
        request: CreateOrderRequest
    ): Result<CreateOrderResponse>
}

class CheckoutRepository(
    private val api: CheckoutApiService
) : CheckoutGateway {

    override suspend fun validateVoucher(code: String) = execute(
        "Không thể kiểm tra mã giảm giá."
    ) {
        api.validateVoucher(VoucherRequest(code))
    }

    override suspend fun applyVoucher(code: String) = execute(
        "Không thể áp dụng mã giảm giá."
    ) {
        api.applyVoucher(VoucherRequest(code))
    }

    override suspend fun createOrder(request: CreateOrderRequest) = execute(
        "Không thể xác nhận kết quả đặt hàng. Hãy kiểm tra đơn hàng trước khi thử lại."
    ) {
        api.createOrder(request)
    }

    private suspend fun <T : Any> execute(
        defaultMessage: String,
        request: suspend () -> Response<ApiResponse<T>>
    ): Result<T> {
        return try {
            val response = request()
            val body = response.body()
            val data = body?.data

            when {
                !response.isSuccessful -> Result.failure(
                    IllegalStateException(
                        ApiErrorHandler.getMessage(
                            HttpException(response),
                            defaultMessage
                        )
                    )
                )

                body == null -> Result.failure(
                    IllegalStateException(defaultMessage)
                )

                !body.success -> Result.failure(
                    IllegalStateException(
                        body.message.ifBlank { defaultMessage }
                    )
                )

                data == null -> Result.failure(
                    IllegalStateException(defaultMessage)
                )

                else -> Result.success(data)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(
                IllegalStateException(
                    ApiErrorHandler.getMessage(e, defaultMessage)
                )
            )
        }
    }
}
