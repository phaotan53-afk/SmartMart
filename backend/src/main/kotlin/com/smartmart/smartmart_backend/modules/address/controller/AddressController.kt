package com.smartmart.smartmart_backend.modules.address.controller

import com.smartmart.smartmart_backend.common.dto.ApiResponse
import com.smartmart.smartmart_backend.modules.address.dto.AddressRequest
import com.smartmart.smartmart_backend.modules.address.dto.AddressResponse
import com.smartmart.smartmart_backend.modules.address.service.AddressService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.DeleteMapping
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.PatchMapping
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Quản lý sổ địa chỉ và địa chỉ nhận hàng mặc định.
 *
 * @author Nguyễn Tấn Phao
 */
@RestController
@RequestMapping("/api/addresses")
class AddressController(private val addressService: AddressService) {

    @GetMapping
    fun getAddresses(authentication: Authentication): ResponseEntity<ApiResponse<List<AddressResponse>>> {
        val addresses = addressService.getAddresses(authentication.name)

        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Lấy danh sách địa chỉ thành công",
                data = addresses
            )
        )
    }

    @GetMapping("/{addressId}")
    fun getAddress(
        authentication: Authentication,
        @PathVariable addressId: Long
    ): ResponseEntity<ApiResponse<AddressResponse>> {
        val address = addressService.getAddress(authentication.name, addressId)

        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Lấy thông tin địa chỉ thành công",
                data = address
            )
        )
    }

    @PostMapping
    fun createAddress(
        authentication: Authentication,
        @RequestBody request: AddressRequest
    ): ResponseEntity<ApiResponse<AddressResponse>> {
        val address = addressService.createAddress(authentication.name, request)

        return ResponseEntity.status(HttpStatus.CREATED).body(
            ApiResponse(
                success = true,
                message = "Thêm địa chỉ thành công",
                data = address
            )
        )
    }

    @PutMapping("/{addressId}")
    fun updateAddress(
        authentication: Authentication,
        @PathVariable addressId: Long,
        @RequestBody request: AddressRequest
    ): ResponseEntity<ApiResponse<AddressResponse>> {
        val address = addressService.updateAddress(
            authentication.name,
            addressId,
            request
        )

        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Cập nhật địa chỉ thành công",
                data = address
            )
        )
    }

    @DeleteMapping("/{addressId}")
    fun deleteAddress(
        authentication: Authentication,
        @PathVariable addressId: Long
    ): ResponseEntity<ApiResponse<Nothing>> {
        addressService.deleteAddress(authentication.name, addressId)

        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Xóa địa chỉ thành công"
            )
        )
    }

    @PatchMapping("/{addressId}/default")
    fun setDefaultAddress(
        authentication: Authentication,
        @PathVariable addressId: Long
    ): ResponseEntity<ApiResponse<AddressResponse>> {
        val address = addressService.setDefaultAddress(
            authentication.name,
            addressId
        )

        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Đặt địa chỉ mặc định thành công",
                data = address
            )
        )
    }
}
