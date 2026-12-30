package com.smartmart.smartmart_backend.modules.catalog.controller

import com.smartmart.smartmart_backend.modules.catalog.repository.CategoryRepository
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

/**
 * Liệt kê danh mục đang hoạt động để lọc sản phẩm (SWA-17).
 *
 * @author Nguyễn Tấn Phao
 */
@RestController
@RequestMapping("/api/categories")
class CategoryController(private val categoryRepository: CategoryRepository) {

    @GetMapping
    fun getActiveCategories(): List<Map<String, Any?>> = categoryRepository
        .findByIsActiveTrueOrderByCategoryNameAsc()
        .map { category ->
            mapOf(
                "categoryId" to category.categoryId,
                "categoryName" to category.categoryName,
                "description" to category.description
            )
        }
}
