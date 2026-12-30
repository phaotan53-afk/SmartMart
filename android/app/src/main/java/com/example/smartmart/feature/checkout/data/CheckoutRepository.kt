package com.example.smartmart.feature.checkout.data

import com.example.smartmart.core.network.ApiErrorHandler
import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.checkout.domain.CheckoutGateway
import com.example.smartmart.feature.checkout.domain.CreateOrderRequest
import com.example.smartmart.feature.checkout.domain.VoucherRequest
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Response

/**
 * Chuyển kết quả áp dụng voucher và tạo đơn về luồng thanh toán (SWA-24, SWA-71, SWA-72).
 *
 * @author Phạm Hồng Phong
 */
class CheckoutRepository(private val api: CheckoutApiService) : CheckoutGateway {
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
    ): Result<T> = try {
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
