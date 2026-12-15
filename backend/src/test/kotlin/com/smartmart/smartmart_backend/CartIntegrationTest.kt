
package com.smartmart.smartmart_backend

import com.smartmart.smartmart_backend.Dto.CartItemRequest
import com.smartmart.smartmart_backend.Dto.UpdateCartItemRequest
import com.smartmart.smartmart_backend.Service.CartService
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.test.context.DynamicPropertyRegistry
import org.springframework.test.context.DynamicPropertySource
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal

@SpringBootTest
@Transactional
class CartIntegrationTest @Autowired constructor(
    private val jdbcTemplate: JdbcTemplate,
    private val cartService: CartService
) {

    companion object {
        @JvmStatic
        @DynamicPropertySource
        fun configureDatasource(registry: DynamicPropertyRegistry) {
            registry.add("spring.datasource.url") {
                requireNotNull(System.getenv("DB_URL")) {
                    "Missing environment variable DB_URL"
                }.also {
                    require(it.startsWith("jdbc:sqlserver://", ignoreCase = true)) {
                        "DB_URL must be a SQL Server JDBC URL"
                    }
                }
            }

            registry.add("spring.datasource.username") {
                requireNotNull(System.getenv("DB_USERNAME")) {
                    "Missing environment variable DB_USERNAME"
                }
            }

            registry.add("spring.datasource.password") {
                requireNotNull(System.getenv("DB_PASSWORD")) {
                    "Missing environment variable DB_PASSWORD"
                }
            }

            registry.add("spring.jpa.hibernate.ddl-auto") {
                "validate"
            }
        }
    }

    @Test
    fun `add and remove cart item should work with SQL Server`() {
        val databaseName = jdbcTemplate.queryForObject(
            "SELECT DB_NAME()",
            String::class.java
        )

        assertEquals(
            "SmartMartMaster_20261105",
            databaseName,
            "Không đúng database kiểm thử."
        )

        val customerEmail = requireNotNull(
            jdbcTemplate.queryForObject(
                """
                SELECT TOP (1) u.Email
                FROM Users u
                WHERE u.IsActive = 1
                  AND u.Role = 'CUSTOMER'
                  AND NOT EXISTS (
                      SELECT 1
                      FROM Carts c
                      WHERE c.UserID = u.UserID
                  )
                ORDER BY u.UserID
                """.trimIndent(),
                String::class.java
            )
        ) {
            "Không tìm thấy CUSTOMER phù hợp."
        }

        val productId = requireNotNull(
            jdbcTemplate.queryForObject(
                """
                SELECT TOP (1) p.ProductID
                FROM Products p
                INNER JOIN Inventory i
                    ON i.ProductID = p.ProductID
                WHERE p.IsActive = 1
                  AND i.QuantityOnHand > 0
                ORDER BY p.ProductID
                """.trimIndent(),
                Long::class.java
            )
        ) {
            "Không tìm thấy sản phẩm còn hàng."
        }

        val addedCart = cartService.addItem(
            customerEmail,
            CartItemRequest(productId, 1)
        )

        assertEquals(1, addedCart.totalItems)
        assertEquals(1, addedCart.items.size)
        assertEquals(productId, addedCart.items.first().productId)
        assertEquals(1, addedCart.items.first().quantity)
        assertEquals(
            addedCart.items.first().lineTotal,
            addedCart.subtotal
        )

        val loadedCart = cartService.getCart(customerEmail)

        assertEquals(1, loadedCart.items.size)
        assertEquals(productId, loadedCart.items.first().productId)

        val removedCart = cartService.removeItem(
            customerEmail,
            productId
        )

        assertTrue(removedCart.items.isEmpty())
        assertEquals(0, removedCart.totalItems)
        assertEquals(BigDecimal.ZERO, removedCart.subtotal)
    }
}
