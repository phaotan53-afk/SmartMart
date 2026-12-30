package com.smartmart.smartmart_backend.modules.inventory.repository

import com.smartmart.smartmart_backend.modules.inventory.entity.Inventory
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Truy vấn và lưu số lượng tồn kho.
 *
 * @author Y Kyly Mlô
 */
@Repository
interface InventoryRepository : JpaRepository<Inventory, Long> {
    fun findByProductProductId(productId: Long): Inventory?
}
