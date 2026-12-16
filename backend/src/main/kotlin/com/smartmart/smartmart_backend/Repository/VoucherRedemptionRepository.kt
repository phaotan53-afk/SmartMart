package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.VoucherRedemption
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

@Repository
interface VoucherRedemptionRepository : JpaRepository<VoucherRedemption, Long> {
    fun countByVoucher_VoucherId(voucherId: Long): Long
}
