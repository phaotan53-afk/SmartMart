package com.smartmart.smartmart_backend.modules.inventory.repository

import com.smartmart.smartmart_backend.modules.inventory.entity.InventoryTransaction
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Truy vấn và lưu giao dịch biến động kho.
 *
 * @author Y Kyly Mlô
 */
@Repository
interface InventoryTransactionRepository : JpaRepository<InventoryTransaction, Long>
