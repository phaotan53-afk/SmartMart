package com.smartmart.smartmart_backend.modules.catalog.repository

import com.smartmart.smartmart_backend.modules.catalog.entity.Category
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Truy vấn và lưu danh mục sản phẩm.
 *
 * @author Nguyễn Tấn Phao
 */
@Repository
interface CategoryRepository : JpaRepository<Category, Int> {

    fun findByIsActiveTrueOrderByCategoryNameAsc(): List<Category>
}
