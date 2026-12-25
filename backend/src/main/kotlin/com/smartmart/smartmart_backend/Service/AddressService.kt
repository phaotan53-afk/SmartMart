package com.smartmart.smartmart_backend.Service

import com.smartmart.smartmart_backend.Dto.AddressRequest
import com.smartmart.smartmart_backend.Dto.AddressResponse
import com.smartmart.smartmart_backend.Entity.Address
import com.smartmart.smartmart_backend.Exception.DuplicateResourceException
import com.smartmart.smartmart_backend.Exception.ResourceNotFoundException
import com.smartmart.smartmart_backend.Repository.AddressRepository
import com.smartmart.smartmart_backend.Repository.OrderRepository
import com.smartmart.smartmart_backend.Repository.UserRepository
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class AddressService(
    private val addressRepository: AddressRepository,
    private val userRepository: UserRepository,
    private val orderRepository: OrderRepository
) {

    @Transactional(readOnly = true)
    fun getAddresses(userEmail: String): List<AddressResponse> {
        val user = getCustomer(userEmail)

        return addressRepository
            .findAllByUser_IdOrderByIsDefaultDescCreatedAtDesc(user.id!!)
            .map { it.toResponse() }
    }

    @Transactional(readOnly = true)
    fun getAddress(userEmail: String, addressId: Long): AddressResponse {
        val user = getCustomer(userEmail)
        return findOwnedAddress(addressId, user.id!!).toResponse()
    }

    @Transactional
    fun createAddress(
        userEmail: String,
        request: AddressRequest
    ): AddressResponse {
        val user = getCustomer(userEmail)
        validateRequest(request)

        val hasAddress = addressRepository.existsByUser_Id(user.id!!)
        val shouldBeDefault = request.isDefault || !hasAddress

        if (shouldBeDefault) {
            clearDefaultAddresses(user.id!!)
        }

        val address = Address(
            user = user,
            recipientName = request.recipientName.trim(),
            phone = request.phone.trim(),
            addressLine = request.addressLine.trim(),
            ward = request.ward?.trim()?.takeIf { it.isNotBlank() },
            district = request.district.trim(),
            province = request.province.trim(),
            isDefault = shouldBeDefault
        )

        return addressRepository.save(address).toResponse()
    }

    @Transactional
    fun updateAddress(
        userEmail: String,
        addressId: Long,
        request: AddressRequest
    ): AddressResponse {
        val user = getCustomer(userEmail)
        validateRequest(request)

        val address = findOwnedAddress(addressId, user.id!!)

        if (request.isDefault) {
            clearDefaultAddresses(user.id!!)
        }

        address.recipientName = request.recipientName.trim()
        address.phone = request.phone.trim()
        address.addressLine = request.addressLine.trim()
        address.ward = request.ward?.trim()?.takeIf { it.isNotBlank() }
        address.district = request.district.trim()
        address.province = request.province.trim()

        if (request.isDefault) {
            address.isDefault = true
        }

        return addressRepository.save(address).toResponse()
    }

    @Transactional
    fun deleteAddress(userEmail: String, addressId: Long) {
        val user = getCustomer(userEmail)
        val address = findOwnedAddress(addressId, user.id!!)

        if (orderRepository.existsByAddress_AddressId(addressId)) {
            throw DuplicateResourceException(
                "Không thể xóa địa chỉ này vì đã được sử dụng trong đơn hàng"
            )
        }

        val wasDefault = address.isDefault

        addressRepository.delete(address)

        if (wasDefault) {
            val remainingAddresses =
                addressRepository.findAllByUser_IdOrderByIsDefaultDescCreatedAtDesc(user.id!!)

            remainingAddresses.firstOrNull()?.let {
                it.isDefault = true
                addressRepository.save(it)
            }
        }
    }

    @Transactional
    fun setDefaultAddress(
        userEmail: String,
        addressId: Long
    ): AddressResponse {
        val user = getCustomer(userEmail)
        val address = findOwnedAddress(addressId, user.id!!)

        clearDefaultAddresses(user.id!!)

        address.isDefault = true

        return addressRepository.save(address).toResponse()
    }

    private fun getCustomer(userEmail: String) =
        userRepository.findByEmail(userEmail)
            ?.takeIf { it.isActive && it.role == "CUSTOMER" }
            ?: throw ResourceNotFoundException(
                "Không tìm thấy tài khoản khách hàng hợp lệ"
            )

    private fun findOwnedAddress(
        addressId: Long,
        userId: Long
    ): Address =
        addressRepository.findByAddressIdAndUser_Id(addressId, userId)
            ?: throw ResourceNotFoundException(
                "Địa chỉ không tồn tại hoặc không thuộc về bạn"
            )

    private fun clearDefaultAddresses(userId: Long) {
        val addresses =
            addressRepository.findAllByUser_IdOrderByIsDefaultDescCreatedAtDesc(userId)

        addresses
            .filter { it.isDefault }
            .forEach {
                it.isDefault = false
                addressRepository.save(it)
            }
    }

    private fun validateRequest(request: AddressRequest) {
        require(request.recipientName.isNotBlank()) {
            "Tên người nhận không được để trống"
        }

        require(request.recipientName.trim().length <= 100) {
            "Tên người nhận không được vượt quá 100 ký tự"
        }

        require(request.phone.isNotBlank()) {
            "Số điện thoại không được để trống"
        }

        require(request.phone.trim().length <= 20) {
            "Số điện thoại không được vượt quá 20 ký tự"
        }

        require(request.addressLine.isNotBlank()) {
            "Địa chỉ cụ thể không được để trống"
        }

        require(request.addressLine.trim().length <= 255) {
            "Địa chỉ cụ thể không được vượt quá 255 ký tự"
        }

        require(request.ward.isNullOrBlank() || request.ward.trim().length <= 100) {
            "Phường/xã không được vượt quá 100 ký tự"
        }

        require(request.district.isNotBlank() && request.district.trim().length <= 100) {
            "Quận/huyện không hợp lệ"
        }

        require(request.province.isNotBlank() && request.province.trim().length <= 100) {
            "Tỉnh/thành phố không hợp lệ"
        }
    }

    private fun Address.toResponse() = AddressResponse(
        addressId = addressId!!,
        recipientName = recipientName,
        phone = phone,
        addressLine = addressLine,
        ward = ward,
        district = district,
        province = province,
        fullAddress = getFullAddress(),
        isDefault = isDefault
    )
}
