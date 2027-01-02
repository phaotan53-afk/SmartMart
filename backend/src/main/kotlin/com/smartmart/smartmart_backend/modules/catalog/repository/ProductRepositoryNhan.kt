package com.smartmart.smartmart_backend.modules.catalog.repository

import com.smartmart.smartmart_backend.modules.catalog.entity.ProductNhan
import java.math.BigDecimal
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

/**
 * Tìm sản phẩm theo tên, danh mục và giá cho API tương thích (SWA-17).
 *
 * @author Nguyễn Thanh Nhân
 * @author Nguyễn Tấn Phao
 */
@Repository
interface ProductRepositoryNhan : JpaRepository<ProductNhan, Long> {

    @Query(
        """
        SELECT p FROM ProductNhan p
        WHERE (:tuKhoa IS NULL OR LOWER(p.tenSanPham) LIKE LOWER(CONCAT('%', :tuKhoa, '%')))
          AND (:maDanhMuc IS NULL OR p.maDanhMuc = :maDanhMuc)
          AND (:giaMin IS NULL OR p.giaBan >= :giaMin)
          AND (:giaMax IS NULL OR p.giaBan <= :giaMax)
        ORDER BY p.maSanPham
        """
    )
    fun timKiemVaLoc(
        @Param("tuKhoa") tuKhoa: String?,
        @Param("maDanhMuc") maDanhMuc: Int?,
        @Param("giaMin") giaMin: BigDecimal?,
        @Param("giaMax") giaMax: BigDecimal?,
        pageable: Pageable
    ): Page<ProductNhan>
}
