package com.smartmart.smartmart_backend.Service

import org.springframework.http.ResponseEntity
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.stereotype.Service

@Service
class ProductService(
    private val jdbcTemplate: JdbcTemplate
) {

    private val productColumns = """
        ProductID AS productId,
        CategoryID AS categoryId,
        SKU AS sku,
        ProductName AS productName,
        Description AS description,
        Unit AS unit,
        Price AS price,
        IsActive AS isActive
    """.trimIndent()

    // SWA-35: Danh sách sản phẩm (Chỉ lấy sản phẩm đang kinh doanh IsActive = 1)
    fun getAllProducts(): List<Map<String, Any?>> {
        val sql = """
            SELECT $productColumns
            FROM dbo.Products
            WHERE IsActive = 1
            ORDER BY ProductID
        """.trimIndent()

        return jdbcTemplate.queryForList(sql)
    }

    // SWA-17: Tìm kiếm, lọc và phân trang (Chỉ lấy sản phẩm đang kinh doanh IsActive = 1)
    fun searchProducts(
        tuKhoa: String?,
        maDanhMuc: Long?,
        giaToiThieu: Double?,
        giaToiDa: Double?,
        trang: Int,
        kichThuoc: Int
    ): ResponseEntity<Any> {

        if (trang < 0 || kichThuoc !in 1..100) {
            return ResponseEntity.badRequest().body(
                mapOf(
                    "message" to "Tham số phân trang không hợp lệ"
                )
            )
        }

        if (
            (giaToiThieu != null && (!giaToiThieu.isFinite() || giaToiThieu < 0)) ||
            (giaToiDa != null && (!giaToiDa.isFinite() || giaToiDa < 0)) ||
            (giaToiThieu != null && giaToiDa != null && giaToiThieu > giaToiDa)
        ) {
            return ResponseEntity.badRequest().body(
                mapOf(
                    "message" to "Khoảng giá không hợp lệ"
                )
            )
        }

        val conditions = mutableListOf<String>("IsActive = 1")
        val params = mutableListOf<Any>()

        if (!tuKhoa.isNullOrBlank()) {
            val escapedKeyword = tuKhoa.trim()
                .replace("\\", "\\\\")
                .replace("%", "\\%")
                .replace("_", "\\_")
                .replace("[", "\\[")

            conditions.add(
                "(ProductName LIKE ? ESCAPE '\\' " +
                        "OR SKU LIKE ? ESCAPE '\\')"
            )

            val keyword = "%$escapedKeyword%"
            params.add(keyword)
            params.add(keyword)
        }

        if (maDanhMuc != null) {
            conditions.add("CategoryID = ?")
            params.add(maDanhMuc)
        }

        if (giaToiThieu != null) {
            conditions.add("Price >= ?")
            params.add(giaToiThieu)
        }

        if (giaToiDa != null) {
            conditions.add("Price <= ?")
            params.add(giaToiDa)
        }

        val whereClause = "WHERE " + conditions.joinToString(" AND ")

        val countSql = """
            SELECT COUNT(*)
            FROM dbo.Products
            $whereClause
        """.trimIndent()

        val totalElements = jdbcTemplate.queryForObject(
            countSql,
            Long::class.java,
            *params.toTypedArray()
        ) ?: 0L

        val offset = trang.toLong() * kichThuoc

        val searchSql = """
            SELECT $productColumns
            FROM dbo.Products
            $whereClause
            ORDER BY ProductID
            OFFSET ? ROWS FETCH NEXT ? ROWS ONLY
        """.trimIndent()

        val queryParams = params.toMutableList()
        queryParams.add(offset)
        queryParams.add(kichThuoc)

        val products = jdbcTemplate.queryForList(
            searchSql,
            *queryParams.toTypedArray()
        )

        val totalPages = if (totalElements == 0L) {
            0L
        } else {
            (totalElements - 1) / kichThuoc + 1
        }

        val result = mapOf(
            "content" to products,
            "totalElements" to totalElements,
            "totalPages" to totalPages,
            "number" to trang,
            "size" to kichThuoc,
            "numberOfElements" to products.size,
            "first" to (trang == 0),
            "last" to (trang.toLong() + 1 >= totalPages),
            "empty" to products.isEmpty()
        )

        return ResponseEntity.ok(result)
    }

    // SWA-36: Chi tiết sản phẩm
    fun getProductById(id: Long): ResponseEntity<Map<String, Any?>> {
        val sql = """
            SELECT $productColumns
            FROM dbo.Products
            WHERE ProductID = ?
        """.trimIndent()

        val products = jdbcTemplate.queryForList(sql, id)

        return if (products.isEmpty()) {
            ResponseEntity.notFound().build()
        } else {
            ResponseEntity.ok(products.first())
        }
    }
}
