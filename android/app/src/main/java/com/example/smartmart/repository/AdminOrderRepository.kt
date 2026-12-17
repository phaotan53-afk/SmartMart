package com.example.smartmart.repository

import com.example.smartmart.model.AdminOrderDetailDto
import com.example.smartmart.model.AdminOrderSummaryDto
import com.example.smartmart.model.ApiResponse
import com.example.smartmart.model.OrderPageDto
import com.example.smartmart.service.order.AdminOrderApiService
import com.example.smartmart.utils.ApiErrorHandler
import com.example.smartmart.utils.OrderFormatters
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Response

/**
 * Kết quả trả về kèm thông điệp phản hồi từ Backend khi Quản trị viên thực hiện thao tác
 * cập nhật đơn hàng (Xác nhận SWA-56 hoặc Hủy đơn SWA-57).
 */
data class AdminOrderMutationResult(
    val order: AdminOrderDetailDto,
    val message: String
)

/**
 * Cổng giao tiếp trừu tượng (Gateway Interface) cho nhóm chức năng Quản lý đơn hàng phía Quản trị (Nhóm C).
 */
interface AdminOrderGateway {

    suspend fun getAdminOrders(
        page: Int = 0,
        size: Int = 10,
        status: String? = null
    ): Result<OrderPageDto<AdminOrderSummaryDto>>

    suspend fun getAdminOrderDetail(
        orderId: Long
    ): Result<AdminOrderDetailDto>

    suspend fun confirmOrder(
        orderId: Long
    ): Result<AdminOrderMutationResult>

    suspend fun cancelOrder(
        orderId: Long
    ): Result<AdminOrderMutationResult>
}

/**
 * Lớp Repository thực thi các nghiệp vụ quản lý đơn hàng phía Quản trị viên thông qua [AdminOrderApiService].
 * Kiểm tra chặt chẽ tham số phân trang, bộ lọc trạng thái và mã đơn hàng trước khi gửi yêu cầu HTTP.
 */
class AdminOrderRepository(
    private val api: AdminOrderApiService
) : AdminOrderGateway {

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

    override suspend fun getAdminOrderDetail(
        orderId: Long
    ): Result<AdminOrderDetailDto> {
        if (orderId <= 0L) {
            return Result.failure(IllegalArgumentException("Mã đơn hàng không hợp lệ."))
        }

        return executeDataRequest(
            defaultErrorMessage = "Không thể tải chi tiết đơn hàng cần xử lý."
        ) {
            api.getAdminOrderDetail(orderId)
        }
    }

    override suspend fun confirmOrder(
        orderId: Long
    ): Result<AdminOrderMutationResult> {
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

    override suspend fun cancelOrder(
        orderId: Long
    ): Result<AdminOrderMutationResult> {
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
    ): Result<T> {
        return try {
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

    /**
     * Xử lý yêu cầu thay đổi trạng thái đơn hàng (POST confirm / cancel),
     * giữ lại cả dữ liệu đơn hàng mới lẫn câu thông báo từ Backend (ví dụ: "Đã hủy đơn hàng và hoàn kho").
     */
    private suspend fun executeMutationRequest(
        defaultSuccessMessage: String,
        defaultErrorMessage: String,
        call: suspend () -> Response<ApiResponse<AdminOrderDetailDto>>
    ): Result<AdminOrderMutationResult> {
        return try {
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
}
