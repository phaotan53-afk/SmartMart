package com.smartmart.smartmart_backend.testutil

import java.util.UUID
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.transaction.annotation.Transactional

/**
 * Cấp tài khoản riêng cho từng ca tích hợp và hoàn tác dữ liệu sau khi kiểm tra SQL Server.
 *
 * @author Nguyễn Tấn Phao
 * @author Lê Tuấn Thành
 */
@SpringBootTest
@Transactional
abstract class SqlServerIntegrationTest(protected val jdbcTemplate: JdbcTemplate) {
    companion object {
        private fun requiredSetting(name: String): String = System.getenv(name)
            ?: System.getProperty(name)
            ?: throw IllegalStateException(
                "Missing required test configuration: $name"
            )

        @JvmStatic
        @DynamicPropertySource
        fun configureDatasource(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url") {
                requiredSetting("DB_URL")
            }

            registry.add("spring.datasource.username") {
                requiredSetting("DB_USERNAME")
            }

            registry.add("spring.datasource.password") {
                requiredSetting("DB_PASSWORD")
            }

            registry.add("spring.datasource.driver-class-name") {
                "com.microsoft.sqlserver.jdbc.SQLServerDriver"
            }

            registry.add("spring.jpa.hibernate.ddl-auto") {
                "validate"
            }
        }
    }

    @BeforeEach
    fun verifyTestDatabase() {
        val databaseName = jdbcTemplate.queryForObject(
            "SELECT DB_NAME()",
            String::class.java
        )

        assertTrue(
            databaseName == "SmartMart" ||
                databaseName == "SmartMartMaster_20261105",
            "Cơ sở dữ liệu $databaseName không thuộc môi trường kiểm thử."
        )
    }

    protected fun createCustomer(): String {
        val email = "test-${UUID.randomUUID()}@example.invalid"
        jdbcTemplate.update(
            """
            INSERT INTO Users (FullName, Email, Phone, PasswordHash, Role)
            VALUES (N'Khách kiểm thử', ?, '0900000000', CONVERT(nvarchar(36), NEWID()), 'CUSTOMER')
            """.trimIndent(),
            email
        )
        return email
    }

    protected fun inStockProduct(minimum: Int = 1): Long = requireNotNull(
        jdbcTemplate.queryForObject(
            """
            SELECT TOP (1) p.ProductID
            FROM Products p
            INNER JOIN Inventory i ON i.ProductID = p.ProductID
            WHERE p.IsActive = 1 AND i.QuantityOnHand >= ?
            ORDER BY p.ProductID
            """.trimIndent(),
            Long::class.java,
            minimum
        )
    ) {
        "Cần sản phẩm đang kinh doanh có đủ hàng để kiểm thử."
    }
}
