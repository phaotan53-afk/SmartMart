package com.smartmart.smartmart_backend.modules.user.controller

import com.smartmart.smartmart_backend.common.dto.ApiResponse
import com.smartmart.smartmart_backend.common.exception.UnauthorizedException
import com.smartmart.smartmart_backend.modules.user.dto.UserResponse
import com.smartmart.smartmart_backend.modules.user.repository.UserRepository
import org.springframework.http.ResponseEntity
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Trả hồ sơ của người dùng đang đăng nhập (SWA-13).
 *
 * @author Y Kyly Mlô
 */
@RestController
@RequestMapping("/api/users")
class UserController(private val userRepository: UserRepository) {

    @GetMapping("/me")
    fun getCurrentUserProfile(): ResponseEntity<ApiResponse<UserResponse>> {
        val authentication = SecurityContextHolder.getContext().authentication
        val email = authentication?.name ?: throw UnauthorizedException("Không tìm thấy thông tin xác thực")

        val user = userRepository.findByEmail(email)
            ?: throw UnauthorizedException("Người dùng không tồn tại")

        val userResponse = UserResponse(
            userId = user.id!!,
            fullName = user.fullName,
            email = user.email,
            phone = user.phone,
            role = user.role
        )

        return ResponseEntity.ok(
            ApiResponse(
                success = true,
                message = "Lấy thông tin cá nhân thành công",
                data = userResponse
            )
        )
    }
}
