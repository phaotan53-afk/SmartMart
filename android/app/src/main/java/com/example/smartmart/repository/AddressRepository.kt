package com.example.smartmart.repository

import com.example.smartmart.model.AddressRequest
import com.example.smartmart.model.AddressResponse
import com.example.smartmart.model.ApiResponse
import com.example.smartmart.service.address.AddressApiService
import com.example.smartmart.utils.ApiErrorHandler
import kotlinx.coroutines.CancellationException
import retrofit2.HttpException
import retrofit2.Response

interface AddressGateway {

    suspend fun getAddresses(): Result<List<AddressResponse>>

    suspend fun getAddress(addressId: Long): Result<AddressResponse>

    suspend fun createAddress(
        request: AddressRequest
    ): Result<AddressResponse>

    suspend fun updateAddress(
        addressId: Long,
        request: AddressRequest
    ): Result<AddressResponse>

    suspend fun deleteAddress(addressId: Long): Result<Unit>

    suspend fun setDefaultAddress(addressId: Long): Result<AddressResponse>
}

class AddressRepository(
    private val api: AddressApiService
) : AddressGateway {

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

    override suspend fun updateAddress(
        addressId: Long,
        request: AddressRequest
    ) = execute(
        "Không thể cập nhật địa chỉ."
    ) {
        api.updateAddress(addressId, request)
    }

    override suspend fun deleteAddress(addressId: Long): Result<Unit> =
        executeAction("Không thể xóa địa chỉ.") {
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
    ): Result<T> {
        return try {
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
    }

    private suspend fun executeAction(
        defaultMessage: String,
        request: suspend () -> Response<ApiResponse<Unit>>
    ): Result<Unit> {
        return try {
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
}
