package com.example.smartmart.feature.address.domain

/**
 * Quản lý sổ địa chỉ và địa chỉ giao hàng mặc định (SWA-24).
 *
 * @author Nguyễn Tấn Phao
 */
interface AddressGateway {
    suspend fun getAddresses(): Result<List<AddressResponse>>

    suspend fun getAddress(addressId: Long): Result<AddressResponse>

    suspend fun createAddress(request: AddressRequest): Result<AddressResponse>

    suspend fun updateAddress(addressId: Long, request: AddressRequest): Result<AddressResponse>

    suspend fun deleteAddress(addressId: Long): Result<Unit>

    suspend fun setDefaultAddress(addressId: Long): Result<AddressResponse>
}
