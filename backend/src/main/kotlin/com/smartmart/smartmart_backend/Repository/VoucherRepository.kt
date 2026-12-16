package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.Voucher
import jakarta.persistence.LockModeType
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Lock
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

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
