package com.example.smartmart.feature.order.data

import com.example.smartmart.core.common.formatter.OrderFormatters
import com.example.smartmart.core.network.ApiErrorHandler
import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.order.domain.CustomerOrderDto
import com.example.smartmart.feature.order.domain.CustomerOrderGateway
import com.example.smartmart.feature.order.domain.OrderPageDto
import com.example.smartmart.feature.order.domain.OrderStatusDto
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Response

/**
 * Kiểm tra bộ lọc và tải đơn hàng của khách (SWA-29, SWA-31, SWA-32).
 *
 * @author Lê Tuấn Thành
 */
class OrderRepository(private val api: OrderApiService) : CustomerOrderGateway {
    companion object {
        const val MIN_PAGE_SIZE = 1
        const val MAX_PAGE_SIZE = 100
    }

    override suspend fun getCustomerOrders(
        page: Int,
        size: Int,
        status: String?
    ): Result<OrderPageDto<CustomerOrderDto>> {
        if (page < 0) {
            return Result.failure(IllegalArgumentException("Số trang không hợp lệ."))
        }
        if (size !in MIN_PAGE_SIZE..MAX_PAGE_SIZE) {
            return Result.failure(
                IllegalArgumentException("Kích thước trang phải nằm trong khoảng 1 đến 100.")
            )
        }
        if (!OrderFormatters.isValidStatusFilter(status)) {
            return Result.failure(
                IllegalArgumentException("Trạng thái lọc đơn hàng không hợp lệ.")
            )
        }

        val normalizedStatus = OrderFormatters.normalizeStatusFilter(status)

        return executeRequest(
            defaultErrorMessage = "Không thể tải lịch sử mua hàng."
        ) {
            api.getCustomerOrders(
                page = page,
                size = size,
                status = normalizedStatus
            )
        }
    }

    override suspend fun getCustomerOrderDetail(orderId: Long): Result<CustomerOrderDto> {
        if (orderId <= 0L) {
            return Result.failure(IllegalArgumentException("Mã đơn hàng không hợp lệ."))
        }

        return executeRequest(
            defaultErrorMessage = "Không thể tải chi tiết đơn hàng."
        ) {
            api.getCustomerOrderDetail(orderId)
        }
    }

    override suspend fun getCustomerOrderStatus(orderId: Long): Result<OrderStatusDto> {
        if (orderId <= 0L) {
            return Result.failure(IllegalArgumentException("Mã đơn hàng không hợp lệ."))
        }

        return executeRequest(
            defaultErrorMessage = "Không thể tải trạng thái đơn hàng."
        ) {
            api.getCustomerOrderStatus(orderId)
        }
    }

    /**
     * Hàm dùng chung để thực thi lời gọi API Retrofit và giải bọc `ApiResponse<T>`.
     * Tuân thủ nghiêm ngặt quy tắc xử lý ngoại lệ của dự án:
     * - Không bao giờ nuốt `CancellationException` của Coroutine.
     * - Dùng `ApiErrorHandler` ánh xạ `IOException`, `SocketTimeoutException` và `HttpException`
     *   sang thông điệp thân thiện, tuyệt đối không lộ stack trace kỹ thuật lên UI.
     */
    private suspend fun <T : Any> executeRequest(
        defaultErrorMessage: String,
        call: suspend () -> Response<ApiResponse<T>>
    ): Result<T> = try {
        val response = call()
        val body = response.body()
        val payload = body?.data

        when {
            !response.isSuccessful -> {
                val friendlyMessage = ApiErrorHandler.getMessage(
                    HttpException(response),
                    defaultErrorMessage
                )
                Result.failure(IllegalStateException(friendlyMessage))
            }

            body == null -> {
                Result.failure(IllegalStateException(defaultErrorMessage))
            }

            !body.success -> {
                Result.failure(
                    IllegalStateException(
                        body.message.ifBlank { defaultErrorMessage }
                    )
                )
            }

            payload == null -> {
                Result.failure(IllegalStateException(defaultErrorMessage))
            }

            else -> Result.success(payload)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(
            IllegalStateException(
                ApiErrorHandler.getMessage(e, defaultErrorMessage)
            )
        )
    }
}
