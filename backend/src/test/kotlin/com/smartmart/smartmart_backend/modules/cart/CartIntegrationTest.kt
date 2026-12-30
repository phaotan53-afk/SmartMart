package com.smartmart.smartmart_backend.modules.cart

import com.smartmart.smartmart_backend.modules.cart.dto.CartItemRequest
import com.smartmart.smartmart_backend.modules.cart.service.CartService
import com.smartmart.smartmart_backend.testutil.SqlServerIntegrationTest
import java.math.BigDecimal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/**
 * Kiểm tra thao tác thêm và xóa sản phẩm với SQL Server (SWA-18, SWA-21).
 *
 * @author Nguyễn Tấn Phao
 * @author Y Kyly Mlô
 */
class CartIntegrationTest @Autowired constructor(jdbcTemplate: JdbcTemplate, private val cartService: CartService) :
    SqlServerIntegrationTest(jdbcTemplate) {

    @Test
    fun addAndRemoveCartItemOnSqlServer() {
        val customerEmail = createCustomer()
        val productId = inStockProduct()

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
