package com.smartmart.smartmart_backend.Repository

import com.smartmart.smartmart_backend.Entity.Product
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

@Repository
interface ProductRepository : JpaRepository<Product, Long> {

    @Query("SELECT p FROM Product p WHERE p.isActive = true ORDER BY p.productId")
    fun findAllActive(): List<Product>

    @Query(
        """
        SELECT p FROM Product p 
        WHERE p.isActive = true
          AND (:tuKhoa IS NULL OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :tuKhoa, '%')) OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :tuKhoa, '%')))
          AND (:maDanhMuc IS NULL OR p.categoryId = :maDanhMuc)
          AND (:giaMin IS NULL OR p.price >= :giaMin)
          AND (:giaMax IS NULL OR p.price <= :giaMax)
        """
    )
    fun searchAndFilter(
        @Param("tuKhoa") tuKhoa: String?,
        @Param("maDanhMuc") maDanhMuc: Long?,
        @Param("giaMin") giaMin: Double?,
        @Param("giaMax") giaMax: Double?,
        pageable: Pageable
    ): Page<Product>

    fun findByProductIdAndIsActiveTrue(productId: Long): Product?
}
