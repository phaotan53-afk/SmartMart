package com.smartmart.smartmart_backend.Service

import com.smartmart.smartmart_backend.Entity.*
import com.smartmart.smartmart_backend.Repository.*
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.*
import java.math.BigDecimal
import java.time.LocalDateTime

class VoucherServiceTest {
    private val vouchers = mock(VoucherRepository::class.java)
    private val redemptions = mock(VoucherRedemptionRepository::class.java)
    private val users = mock(UserRepository::class.java)
    private val carts = mock(CartRepository::class.java)
    private val items = mock(CartItemRepository::class.java)
    private val service = VoucherService(vouchers, redemptions, users, carts, items)
    private val user = User(1L, "Test User", "test@example.com", "0900000000", "hash")
    private val cart = Cart(10L, user)
    private val product = Product(productId = 1L, productName = "Test", price = BigDecimal("100.00"))
    private val cartItem = CartItem(cart = cart, product = product, quantity = 2)
    private val now = LocalDateTime.now()

    @BeforeEach
    fun arrangeCart() {
        `when`(users.findByEmail(user.email)).thenReturn(user)
        `when`(carts.findByUser_Id(user.id!!)).thenReturn(cart)
        `when`(items.findByCart_CartId(cart.cartId!!)).thenReturn(listOf(cartItem))
    }

    private fun voucher(
        type: String = "PERCENT",
        value: String = "10",
        active: Boolean = true,
        start: LocalDateTime = now.minusDays(1),
        end: LocalDateTime = now.plusDays(1),
        minimum: String = "0",
        usageLimit: Int? = null
    ) = Voucher(1L, "SAVE10", null, type, BigDecimal(value), BigDecimal(minimum), start, end, usageLimit, active)

    @Test
    fun `SWA-187 accepts valid voucher`() {
        `when`(vouchers.findByCodeIgnoreCase("SAVE10")).thenReturn(voucher())
        assertTrue(service.validateForCurrentCart(user.email, "SAVE10").valid)
    }

    @Test
    fun `SWA-187 rejects unknown expired inactive minimum and exhausted vouchers`() {
        assertFalse(service.validateForCurrentCart(user.email, "MISSING").valid)
        val expired = voucher(end = now.minusSeconds(1))
        `when`(vouchers.findByCodeIgnoreCase("EXPIRED")).thenReturn(expired)
        assertFalse(service.validateForCurrentCart(user.email, "EXPIRED").valid)
        val inactive = voucher(active = false)
        `when`(vouchers.findByCodeIgnoreCase("OFF")).thenReturn(inactive)
        assertFalse(service.validateForCurrentCart(user.email, "OFF").valid)
        val minimum = voucher(minimum = "500")
        `when`(vouchers.findByCodeIgnoreCase("MIN")).thenReturn(minimum)
        assertFalse(service.validateForCurrentCart(user.email, "MIN").valid)
        val exhausted = voucher(usageLimit = 1)
        `when`(vouchers.findByCodeIgnoreCase("FULL")).thenReturn(exhausted)
        `when`(redemptions.countByVoucher_VoucherId(1L)).thenReturn(1L)
        assertFalse(service.validateForCurrentCart(user.email, "FULL").valid)
    }

    @Test
    fun `SWA-184 calculates percentage amount and caps discount at subtotal`() {
        val tenPercent = voucher()
        assertEquals(BigDecimal("20.00"), service.calculateDiscount(tenPercent, BigDecimal("200.00")))
        assertEquals(BigDecimal("200.00"), service.calculateDiscount(voucher("AMOUNT", "250"), BigDecimal("200.00")))
    }

    @Test
    fun `SWA-184 apply returns current cart quote`() {
        `when`(vouchers.findByCodeIgnoreCase("SAVE10")).thenReturn(voucher())
        val quote = service.quoteForCurrentCart(user.email, "SAVE10")
        assertEquals(BigDecimal("200.00"), quote.subtotal)
        assertEquals(BigDecimal("20.00"), quote.discount)
        assertEquals(BigDecimal("180.00"), quote.total)
    }

    @Test
    fun `SWA-184 refuses invalid voucher apply`() {
        `when`(vouchers.findByCodeIgnoreCase("MISSING")).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.quoteForCurrentCart(user.email, "MISSING") }
    }
}
