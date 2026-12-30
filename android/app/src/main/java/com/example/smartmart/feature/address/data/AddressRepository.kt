package com.example.smartmart.feature.address.data

import com.example.smartmart.core.network.ApiErrorHandler
import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.address.domain.AddressGateway
import com.example.smartmart.feature.address.domain.AddressRequest
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Response

/**
 * Đọc và cập nhật sổ địa chỉ theo phiên khách hàng (SWA-24).
 *
 * @author Nguyễn Tấn Phao
 */
class AddressRepository(private val api: AddressApiService) : AddressGateway {
    override suspend fun getAddresses() = execute(
        "Không thể tải danh sách địa chỉ."
    ) {
        api.getAddresses()
    }

    override suspend fun getAddress(addressId: Long) = execute(
        "Không thể tải thông tin địa chỉ."
    ) {
        api.getAddress(addressId)
    }

    override suspend fun createAddress(request: AddressRequest) = execute(
        "Không thể thêm địa chỉ."
    ) {
        api.createAddress(request)
    }

    override suspend fun updateAddress(addressId: Long, request: AddressRequest) = execute(
        "Không thể cập nhật địa chỉ."
    ) {
        api.updateAddress(addressId, request)
    }

    override suspend fun deleteAddress(addressId: Long): Result<Unit> = executeAction("Không thể xóa địa chỉ.") {
        api.deleteAddress(addressId)
    }

    override suspend fun setDefaultAddress(addressId: Long) = execute(
        "Không thể đặt địa chỉ mặc định."
    ) {
        api.setDefaultAddress(addressId)
    }

    private suspend fun <T : Any> execute(
        defaultMessage: String,
        request: suspend () -> Response<ApiResponse<T>>
    ): Result<T> = try {
        val response = request()
        val body = response.body()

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

            body.data == null -> Result.failure(
                IllegalStateException(defaultMessage)
            )

            else -> Result.success(body.data)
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

    private suspend fun executeAction(
        defaultMessage: String,
        request: suspend () -> Response<ApiResponse<Unit>>
    ): Result<Unit> = try {
        val response = request()
        val body = response.body()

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

            else -> Result.success(Unit)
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
