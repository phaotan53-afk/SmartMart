package com.smartmart.smartmart_backend.Controller

import com.smartmart.smartmart_backend.Dto.ApiResponse
import com.smartmart.smartmart_backend.Dto.LoginRequest
import com.smartmart.smartmart_backend.Dto.LoginResponse
import com.smartmart.smartmart_backend.Dto.RegisterRequest
import com.smartmart.smartmart_backend.Dto.UserResponse
import com.smartmart.smartmart_backend.Service.AuthService
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.web.bind.annotation.*

@RestController
@RequestMapping("/api/auth")
class AuthController(
    private val authService: AuthService
) {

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
    fun logout(): ResponseEntity<ApiResponse<Nothing>> {
        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Đăng xuất thành công",
                data = null
            )
        )
    }
}
