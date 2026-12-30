package com.smartmart.smartmart_backend.modules.voucher.repository

import com.smartmart.smartmart_backend.modules.voucher.entity.Voucher
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

/**
 * Truy vấn và lưu mã giảm giá.
 *
 * @author Nguyễn Thanh Nhân
 */
@Repository
interface VoucherRepository : JpaRepository<Voucher, Long> {
    fun findByCodeIgnoreCase(code: String): Voucher?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Voucher v where upper(v.code) = upper(:code)")
    fun findByCodeForUpdate(@Param("code") code: String): Voucher?

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select v from Voucher v where v.voucherId = :id")
    fun findByIdForUpdate(@Param("id") id: Long): Voucher?
}
