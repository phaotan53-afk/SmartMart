
package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.Category
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface CategoryRepository : JpaRepository<Category, Int> {

    fun findByIsActiveTrueOrderByCategoryNameAsc(): List<Category>
}
