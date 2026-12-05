
package com.smartmart.smartmart_backend.nhan

import jakarta.persistence.*
import org.hibernate.annotations.JdbcTypeCode
import org.hibernate.annotations.Nationalized
import org.hibernate.type.SqlTypes
import java.math.BigDecimal
import java.time.LocalDateTime

@Entity
@Table(name = "Products")
data class ProductNhan(

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ProductID")
    var maSanPham: Long? = null,

    @JdbcTypeCode(SqlTypes.VARCHAR)
    @Column(name = "SKU", nullable = false, length = 40, unique = true)
    var sku: String = "",

    @Nationalized
    @Column(name = "ProductName", nullable = false, length = 180)
    var tenSanPham: String = "",

    @Column(name = "Price", nullable = false, precision = 12, scale = 2)
    var giaBan: BigDecimal = BigDecimal.ZERO,

    @Column(name = "CategoryID", nullable = false)
    var maDanhMuc: Int = 0,

    @Nationalized
    @Column(name = "Description", columnDefinition = "nvarchar(max)")
    var moTa: String? = null,

    @Nationalized
    @Column(name = "Unit", nullable = false, length = 30)
    var donVi: String = "",

    @Column(name = "IsActive", nullable = false)
    var isActive: Boolean = true,

    @Column(name = "CostPrice", precision = 12, scale = 2)
    var giaVon: BigDecimal? = null,

    @Column(name = "CreatedAt", nullable = false)
    var createdAt: LocalDateTime = LocalDateTime.now(),

    @Column(name = "UpdatedAt", nullable = false)
    var updatedAt: LocalDateTime = LocalDateTime.now()
) {

    @PrePersist
    fun truocKhiThem() {
        val now = LocalDateTime.now()
        createdAt = now
        updatedAt = now
    }

    @PreUpdate
    fun truocKhiCapNhat() {
        updatedAt = LocalDateTime.now()
    }
}
