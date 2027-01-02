package com.smartmart.smartmart_backend.modules.cart

import com.smartmart.smartmart_backend.modules.cart.dto.CartItemRequest
import com.smartmart.smartmart_backend.modules.cart.dto.UpdateCartItemRequest
import com.smartmart.smartmart_backend.modules.cart.service.CartService
import com.smartmart.smartmart_backend.testutil.SqlServerIntegrationTest
import java.math.BigDecimal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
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

    @Test
    fun repeatedAddsAndUpdatesRecalculateTotals() {
        val email = createCustomer()
        val id = inStockProduct(minimum = 3)
        val price = cartService.addItem(email, CartItemRequest(id, 1)).items.single().price
        val merged = cartService.addItem(email, CartItemRequest(id, 2))
        assertEquals(3, merged.totalItems)
        assertEquals(0, (price * BigDecimal(3)).compareTo(merged.items.single().lineTotal))
        val updated = cartService.updateItem(email, id, UpdateCartItemRequest(2))
        assertEquals(2, updated.totalItems)
        assertEquals(0, (price * BigDecimal(2)).compareTo(cartService.getCart(email).subtotal))
    }

    @Test
    fun overflowingQuantityCannotBypassStockLimit() {
        val email = createCustomer()
        val id = inStockProduct()
        cartService.addItem(email, CartItemRequest(id, 1))
        assertThrows(IllegalArgumentException::class.java) {
            cartService.addItem(email, CartItemRequest(id, Int.MAX_VALUE))
        }
        assertEquals(1, cartService.getCart(email).totalItems)
    }

    @Test
    fun customerCanRemoveDiscontinuedItem() {
        val email = createCustomer()
        val id = inStockProduct()
        cartService.addItem(email, CartItemRequest(id, 1))
        jdbcTemplate.update("UPDATE Products SET IsActive = 0 WHERE ProductID = ?", id)
        val item = cartService.getCart(email).items.single()
        assertEquals("OUT_OF_STOCK", item.stockStatus)
        assertEquals(0, item.quantityOnHand)
        assertTrue(cartService.removeItem(email, id).items.isEmpty())
    }
}
