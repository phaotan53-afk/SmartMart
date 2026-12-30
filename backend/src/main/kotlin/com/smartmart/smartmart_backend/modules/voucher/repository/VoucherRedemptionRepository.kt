package com.smartmart.smartmart_backend.modules.voucher.repository

import com.smartmart.smartmart_backend.modules.voucher.entity.VoucherRedemption
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository

/**
 * Truy vấn và lưu lượt sử dụng mã giảm giá.
 *
 * @author Nguyễn Thanh Nhân
 */
@Repository
interface VoucherRedemptionRepository : JpaRepository<VoucherRedemption, Long> {
    fun countByVoucherVoucherId(voucherId: Long): Long
}
