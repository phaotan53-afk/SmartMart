package com.smartmart.smartmart_backend.common.exception

import com.smartmart.smartmart_backend.common.dto.ApiResponse
import org.springframework.http.HttpStatus
import org.springframework.http.ResponseEntity
import org.springframework.security.core.AuthenticationException
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

/**
 * Báo dữ liệu đã tồn tại khi tạo mới hoặc cập nhật.
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Thanh Nhân
 */
class DuplicateResourceException(message: String) : RuntimeException(message)

/**
 * Báo yêu cầu thiếu thông tin xác thực hợp lệ.
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Thanh Nhân
 */
class UnauthorizedException(message: String) : RuntimeException(message)

/**
 * Báo không tìm thấy tài nguyên được yêu cầu.
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Thanh Nhân
 */
class ResourceNotFoundException(message: String) : RuntimeException(message)

/**
 * Ánh xạ ngoại lệ nghiệp vụ sang mã HTTP và thông báo cho ứng dụng.
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Thanh Nhân
 */
@RestControllerAdvice
class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException::class)
    fun handleNotFound(ex: ResourceNotFoundException): ResponseEntity<ApiResponse<Any>> =
        ResponseEntity.status(HttpStatus.NOT_FOUND).body(
            ApiResponse(success = false, message = ex.message ?: "Không tìm thấy dữ liệu", data = null)
        )

    @ExceptionHandler(IllegalArgumentException::class)
    fun handleBadRequest(ex: IllegalArgumentException): ResponseEntity<ApiResponse<Any>> = ResponseEntity
        .status(HttpStatus.BAD_REQUEST)
        .body(ApiResponse<Any>(success = false, message = ex.message ?: "Dữ liệu không hợp lệ", data = null))

    @ExceptionHandler(DuplicateResourceException::class)
    fun handleConflict(ex: DuplicateResourceException): ResponseEntity<ApiResponse<Any>> = ResponseEntity
        .status(HttpStatus.CONFLICT)
        .body(ApiResponse<Any>(success = false, message = ex.message ?: "Dữ liệu đã tồn tại", data = null))

    @ExceptionHandler(UnauthorizedException::class)
    fun handleUnauthorized(ex: UnauthorizedException): ResponseEntity<ApiResponse<Any>> = ResponseEntity
        .status(HttpStatus.UNAUTHORIZED)
        .body(
            ApiResponse<Any>(
                success = false,
                message =
                ex.message ?: "Bạn cần đăng nhập để thực hiện chức năng này",
                data = null
            )
        )

    @ExceptionHandler(AuthenticationException::class)
    fun handleAuthenticationException(ex: AuthenticationException): ResponseEntity<ApiResponse<Any>> = ResponseEntity
        .status(HttpStatus.UNAUTHORIZED)
        .body(ApiResponse<Any>(success = false, message = ex.message ?: "Xác thực thất bại", data = null))
}
