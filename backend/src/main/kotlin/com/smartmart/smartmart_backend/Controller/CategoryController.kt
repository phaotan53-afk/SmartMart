
package com.smartmart.smartmart_backend.Controller

import com.smartmart.smartmart_backend.Repository.CategoryRepository
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/categories")
class CategoryController(
    private val categoryRepository: CategoryRepository
) {

    @GetMapping
    fun getActiveCategories(): List<Map<String, Any?>> {
        return categoryRepository
            .findByIsActiveTrueOrderByCategoryNameAsc()
            .map { category ->
                mapOf(
                    "categoryId" to category.categoryId,
                    "categoryName" to category.categoryName,
                    "description" to category.description
                )
            }
    }
}
