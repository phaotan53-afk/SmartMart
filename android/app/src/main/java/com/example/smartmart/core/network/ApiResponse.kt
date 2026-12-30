package com.example.smartmart.core.network

/**
 * Đọc phản hồi chung của các API trả về thông điệp và dữ liệu.
 *
 * @author Phạm Hồng Phong
 */
data class ApiResponse<T>(val success: Boolean, val message: String, val data: T?)
