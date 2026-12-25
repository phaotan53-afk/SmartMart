package com.smartmart.smartmart_backend.Controller

import com.smartmart.smartmart_backend.Dto.ApiResponse
import com.smartmart.smartmart_backend.Dto.VoucherQuoteResponse
import com.smartmart.smartmart_backend.Dto.VoucherRequest
import com.smartmart.smartmart_backend.Dto.VoucherValidationResponse
import com.smartmart.smartmart_backend.Service.VoucherService
import org.springframework.http.ResponseEntity
import org.springframework.security.core.Authentication
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/vouchers")
class VoucherController(private val voucherService: VoucherService) {
    @PostMapping("/validate")
    fun validate(authentication: Authentication, @RequestBody request: VoucherRequest): ResponseEntity<ApiResponse<VoucherValidationResponse>> =
        ResponseEntity.ok(ApiResponse(true, "Đã kiểm tra mã giảm giá", voucherService.validateForCurrentCart(authentication.name, request.code)))

    @PostMapping("/apply")
    fun apply(authentication: Authentication, @RequestBody request: VoucherRequest): ResponseEntity<ApiResponse<VoucherQuoteResponse>> =
        ResponseEntity.ok(ApiResponse(true, "Đã áp dụng mã giảm giá", voucherService.quoteForCurrentCart(authentication.name, request.code)))
}
