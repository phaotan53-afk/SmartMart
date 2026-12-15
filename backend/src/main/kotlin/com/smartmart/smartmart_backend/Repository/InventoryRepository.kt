package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.Inventory
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface InventoryRepository : JpaRepository<Inventory, Long> {
    fun findByProduct_ProductId(productId: Long): Inventory?
}
