package com.smartmart.smartmart_backend.modules.auth.controller

import com.smartmart.smartmart_backend.common.dto.ApiResponse
import com.smartmart.smartmart_backend.modules.auth.dto.LoginRequest
import com.smartmart.smartmart_backend.modules.auth.dto.LoginResponse
import com.smartmart.smartmart_backend.modules.auth.dto.RegisterRequest
import com.smartmart.smartmart_backend.modules.auth.service.AuthService
import com.smartmart.smartmart_backend.modules.user.dto.UserResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Tiếp nhận đăng ký, đăng nhập và đăng xuất (SWA-9, SWA-10, SWA-11).
 *
 * @author Y Kyly Mlô
 */
@RestController
@RequestMapping("/api/auth")
class AuthController(private val authService: AuthService) {

    @PostMapping("/register")
    fun register(@RequestBody request: RegisterRequest): ResponseEntity<ApiResponse<UserResponse>> {
        val createdUser = authService.register(request)
        return ResponseEntity
            .status(HttpStatus.CREATED)
            .body(
                ApiResponse(
                    success = true,
                    message = "Đăng ký tài khoản thành công",
                    data = createdUser
                )
            )
    }

    @PostMapping("/login")
    fun login(@RequestBody request: LoginRequest): ResponseEntity<ApiResponse<LoginResponse>> {
        val response = authService.login(request)
        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Đăng nhập thành công",
                data = response
            )
        )
    }

    @PostMapping("/logout")
    fun logout(): ResponseEntity<ApiResponse<Nothing>> = ResponseEntity.ok(
        ApiResponse(
            success = true,
            message = "Đăng xuất thành công",
            data = null
        )
    )
}
