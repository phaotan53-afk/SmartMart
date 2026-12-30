package com.example.smartmart.feature.admin.order.data

import com.example.smartmart.core.common.formatter.OrderFormatters
import com.example.smartmart.core.network.ApiErrorHandler
import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.admin.order.domain.AdminOrderDetailDto
import com.example.smartmart.feature.admin.order.domain.AdminOrderGateway
import com.example.smartmart.feature.admin.order.domain.AdminOrderMutationResult
import com.example.smartmart.feature.admin.order.domain.AdminOrderSummaryDto
import com.example.smartmart.feature.order.domain.OrderPageDto
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Response

/**
 * Kiểm tra bộ lọc và gửi thao tác xác nhận hoặc hủy đơn (SWA-54, SWA-55, SWA-56, SWA-57).
 *
 * @author Lê Tuấn Thành
 */
class AdminOrderRepository(private val api: AdminOrderApiService) : AdminOrderGateway {
    companion object {
        const val MIN_PAGE_SIZE = 1
        const val MAX_PAGE_SIZE = 100
    }

    override suspend fun getAdminOrders(
        page: Int,
        size: Int,
        status: String?
    ): Result<OrderPageDto<AdminOrderSummaryDto>> {
        if (page < 0) {
            return Result.failure(IllegalArgumentException("Số trang không hợp lệ."))
        }
        if (size !in MIN_PAGE_SIZE..MAX_PAGE_SIZE) {
            return Result.failure(
                IllegalArgumentException("Kích thước trang phải từ 1 đến 100.")
            )
        }
        if (!OrderFormatters.isValidStatusFilter(status)) {
            return Result.failure(
                IllegalArgumentException("Trạng thái đơn hàng không hợp lệ.")
            )
        }

        val normalizedStatus = OrderFormatters.normalizeStatusFilter(status)

        return executeDataRequest(
            defaultErrorMessage = "Không thể tải danh sách đơn hàng quản trị."
        ) {
            api.getAdminOrders(
                page = page,
                size = size,
                status = normalizedStatus
            )
        }
    }

    override suspend fun getAdminOrderDetail(orderId: Long): Result<AdminOrderDetailDto> {
        if (orderId <= 0L) {
            return Result.failure(IllegalArgumentException("Mã đơn hàng không hợp lệ."))
        }

        return executeDataRequest(
            defaultErrorMessage = "Không thể tải chi tiết đơn hàng cần xử lý."
        ) {
            api.getAdminOrderDetail(orderId)
        }
    }

    override suspend fun confirmOrder(orderId: Long): Result<AdminOrderMutationResult> {
        if (orderId <= 0L) {
            return Result.failure(IllegalArgumentException("Mã đơn hàng không hợp lệ."))
        }

        return executeMutationRequest(
            defaultSuccessMessage = "Đã xác nhận đơn hàng thành công.",
            defaultErrorMessage = "Không thể xác nhận đơn hàng."
        ) {
            api.confirmOrder(orderId)
        }
    }

    override suspend fun cancelOrder(orderId: Long): Result<AdminOrderMutationResult> {
        if (orderId <= 0L) {
            return Result.failure(IllegalArgumentException("Mã đơn hàng không hợp lệ."))
        }

        return executeMutationRequest(
            defaultSuccessMessage = "Đã hủy đơn hàng và hoàn kho.",
            defaultErrorMessage = "Không thể hủy đơn hàng."
        ) {
            api.cancelOrder(orderId)
        }
    }

    /**
     * Xử lý yêu cầu đọc dữ liệu (GET) chuẩn hóa qua `ApiResponse<T>`.
     */
    private suspend fun <T : Any> executeDataRequest(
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

    /**
     * Xử lý yêu cầu thay đổi trạng thái đơn hàng (POST confirm / cancel),
     * giữ lại cả dữ liệu đơn hàng mới lẫn câu thông báo từ Backend (ví dụ: "Đã hủy đơn hàng và hoàn kho").
     */
    private suspend fun executeMutationRequest(
        defaultSuccessMessage: String,
        defaultErrorMessage: String,
        call: suspend () -> Response<ApiResponse<AdminOrderDetailDto>>
    ): Result<AdminOrderMutationResult> = try {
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

            else -> Result.success(
                AdminOrderMutationResult(
                    order = payload,
                    message = body.message.ifBlank { defaultSuccessMessage }
                )
            )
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
