package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.InventoryTransaction
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface InventoryTransactionRepository : JpaRepository<InventoryTransaction, Long>
