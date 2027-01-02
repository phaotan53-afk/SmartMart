package com.smartmart.smartmart_backend.modules.catalog.repository

import com.smartmart.smartmart_backend.modules.catalog.entity.Product
import java.math.BigDecimal
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.data.repository.query.Param
import org.springframework.stereotype.Repository

/**
 * Tra cứu sản phẩm, ảnh đại diện và dữ liệu phục vụ giỏ hàng.
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Tấn Phao
 */
@Repository
interface ProductRepository : JpaRepository<Product, Long> {

    /** Y Kyly Mlô giới hạn truy vấn trong nhóm sản phẩm đang hoạt động. */
    @Query(
        """
        SELECT p FROM Product p
        WHERE p.isActive = true
        ORDER BY p.productId
        """
    )
    fun findAllActive(): List<Product>

    /** Y Kyly Mlô chuyển các điều kiện tìm kiếm sang JPQL. */
    @Query(
        """
        SELECT p FROM Product p
        WHERE p.isActive = true
          AND (
              :tuKhoa IS NULL
              OR LOWER(p.productName) LIKE LOWER(CONCAT('%', :tuKhoa, '%'))
              OR LOWER(p.sku) LIKE LOWER(CONCAT('%', :tuKhoa, '%'))
          )
          AND (:maDanhMuc IS NULL OR p.categoryId = :maDanhMuc)
          AND (:giaMin IS NULL OR p.price >= :giaMin)
          AND (:giaMax IS NULL OR p.price <= :giaMax)
        ORDER BY p.productId
        """
    )
    fun searchAndFilter(
        @Param("tuKhoa") tuKhoa: String?,
        @Param("maDanhMuc") maDanhMuc: Int?,
        @Param("giaMin") giaMin: BigDecimal?,
        @Param("giaMax") giaMax: BigDecimal?,
        pageable: Pageable
    ): Page<Product>

    /** Y Kyly Mlô tra cứu chi tiết của sản phẩm đang kinh doanh. */
    fun findByProductIdAndIsActiveTrue(productId: Long): Product?

    /** Nguyễn Tấn Phao ưu tiên ảnh chính theo thứ tự hiển thị. */
    @Query(
        value = """
            SELECT TOP (1) pi.ImageUrl
            FROM ProductImages pi
            WHERE pi.ProductID = :productId
            ORDER BY
                CASE WHEN pi.IsPrimary = 1 THEN 0 ELSE 1 END,
                pi.DisplayOrder ASC
        """,
        nativeQuery = true
    )
    fun findPrimaryImageUrlByProductId(@Param("productId") productId: Long): String?

    /** Nguyễn Tấn Phao lấy giá và lượng tồn phục vụ giỏ hàng. */
    @Query(
        value = """
            SELECT
                p.ProductID AS productId,
                p.ProductName AS productName,
                CAST(p.Price AS DECIMAL(12, 2)) AS price,
                p.Unit AS unit,
                (
                    SELECT TOP (1) pi.ImageUrl
                    FROM ProductImages pi
                    WHERE pi.ProductID = p.ProductID
                    ORDER BY
                        CASE WHEN pi.IsPrimary = 1 THEN 0 ELSE 1 END,
                        pi.DisplayOrder ASC
                ) AS imageUrl,
                COALESCE(inv.QuantityOnHand, 0) AS quantityOnHand
            FROM Products p
            OUTER APPLY (
                SELECT TOP (1) i.QuantityOnHand
                FROM Inventory i
                WHERE i.ProductID = p.ProductID
                ORDER BY i.InventoryID
            ) inv
            WHERE p.ProductID = :productId
              AND p.IsActive = 1
        """,
        nativeQuery = true
    )
    fun findCartProductById(@Param("productId") productId: Long): CartProductProjection?
}
