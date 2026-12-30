package com.example.smartmart.feature.catalog.domain

/**
 * Danh sách kết quả và thông tin phân trang do máy chủ trả về (SWA-17).
 *
 * @author Nguyễn Tấn Phao
 */
data class ProductPage(val products: List<Product>, val currentPage: Int, val totalPages: Int, val totalElements: Long)
