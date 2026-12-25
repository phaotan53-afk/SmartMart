package com.smartmart.smartmart_backend.Exception

import com.smartmart.smartmart_backend.Dto.ApiResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.AuthenticationException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

class DuplicateResourceException(message: String) : RuntimeException(message)
class UnauthorizedException(message: String) : RuntimeException(message)
class ResourceNotFoundException(message: String) : RuntimeException(message)

@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException::class)
    fun handleNotFound(ex: ResourceNotFoundException): ResponseEntity<ApiResponse<Any>> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(
            ApiResponse(success = false, message = ex.message ?: "Không tìm thấy dữ liệu", data = null)
        )

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleBadRequest(ex: IllegalArgumentException): ResponseEntity<ApiResponse<Any>> {
        return ResponseEntity
            .status(HttpStatus.BAD_REQUEST)
            .body(ApiResponse<Any>(success = false, message = ex.message ?: "Dữ liệu không hợp lệ", data = null))
    }

    @ExceptionHandler(DuplicateResourceException::class)
    fun handleConflict(ex: DuplicateResourceException): ResponseEntity<ApiResponse<Any>> {
        return ResponseEntity
            .status(HttpStatus.CONFLICT)
            .body(ApiResponse<Any>(success = false, message = ex.message ?: "Dữ liệu đã tồn tại", data = null))
    }

    @ExceptionHandler(UnauthorizedException::class)
    fun handleUnauthorized(ex: UnauthorizedException): ResponseEntity<ApiResponse<Any>> {
        return ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(ApiResponse<Any>(success = false, message = ex.message ?: "Bạn cần đăng nhập để thực hiện chức năng này", data = null))
    }

    @ExceptionHandler(AuthenticationException::class)
    fun handleAuthenticationException(ex: AuthenticationException): ResponseEntity<ApiResponse<Any>> {
        return ResponseEntity
            .status(HttpStatus.UNAUTHORIZED)
            .body(ApiResponse<Any>(success = false, message = ex.message ?: "Xác thực thất bại", data = null))
    }
}
