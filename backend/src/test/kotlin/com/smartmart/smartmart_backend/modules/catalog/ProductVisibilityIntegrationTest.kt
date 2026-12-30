package com.smartmart.smartmart_backend.modules.catalog

import com.smartmart.smartmart_backend.modules.catalog.service.ProductService
import com.smartmart.smartmart_backend.modules.catalog.service.ProductServiceNhan
import com.smartmart.smartmart_backend.testutil.SqlServerIntegrationTest
import java.util.UUID
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.http.HttpStatus
import org.springframework.jdbc.core.JdbcTemplate

/**
 * Đối chiếu hai API khi sản phẩm còn trong cơ sở dữ liệu nhưng đã ngừng bán (SWA-35, SWA-17, SWA-36).
 *
 * @author Lê Tuấn Thành
 */
class ProductVisibilityIntegrationTest @Autowired constructor(
    jdbcTemplate: JdbcTemplate,
    private val catalog: ProductService,
    private val legacy: ProductServiceNhan
) : SqlServerIntegrationTest(jdbcTemplate) {
    @Test
    fun inactiveItemRemainsAvailableOnlyThroughCompatibilityApi() {
        val sku = "QA-" + UUID.randomUUID()
        val id = requireNotNull(
            jdbcTemplate.queryForObject(
                """
                INSERT INTO Products (CategoryID, SKU, ProductName, Price, IsActive)
                OUTPUT INSERTED.ProductID
                SELECT TOP (1) CategoryID, ?, ?, 5000, 0 FROM Categories ORDER BY CategoryID
                """.trimIndent(),
                Long::class.java,
                sku,
                sku
            )
        )

        assertTrue(catalog.getAllProducts().none { it["sku"] == sku })
        val page = catalog.searchProducts(sku, null, null, null, 0, 8)
        assertEquals(HttpStatus.OK, page.statusCode)
        assertEquals(0L, (page.body as Map<*, *>)["totalElements"])
        assertEquals(HttpStatus.NOT_FOUND, catalog.getProductById(id).statusCode)

        assertEquals(false, legacy.layChiTietSanPhamTheoId(id)?.isActive)
        val matches = legacy.timKiemSanPham(sku, null, null, null, 0, 8)
        assertEquals(id, matches.content.single().maSanPham)
    }
}
