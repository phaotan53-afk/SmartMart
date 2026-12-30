package com.smartmart.smartmart_backend.common.dto

/**
 * Chuẩn hóa trạng thái, thông báo và dữ liệu trả về từ các API.
 *
 * @author Y Kyly Mlô
 */
data class ApiResponse<T>(val success: Boolean, val message: String, val data: T? = null)
