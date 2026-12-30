package com.smartmart.smartmart_backend.modules.voucher

import com.smartmart.smartmart_backend.modules.cart.entity.Cart
import com.smartmart.smartmart_backend.modules.cart.entity.CartItem
import com.smartmart.smartmart_backend.modules.cart.repository.CartItemRepository
import com.smartmart.smartmart_backend.modules.cart.repository.CartRepository
import com.smartmart.smartmart_backend.modules.catalog.entity.Product
import com.smartmart.smartmart_backend.modules.user.entity.User
import com.smartmart.smartmart_backend.modules.user.repository.UserRepository
import com.smartmart.smartmart_backend.modules.voucher.entity.Voucher
import com.smartmart.smartmart_backend.modules.voucher.repository.VoucherRedemptionRepository
import com.smartmart.smartmart_backend.modules.voucher.repository.VoucherRepository
import com.smartmart.smartmart_backend.modules.voucher.service.VoucherService
import java.math.BigDecimal
import java.time.LocalDateTime
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`

/**
 * Kiểm tra điều kiện và mức giảm của voucher (SWA-184, SWA-187).
 *
 * @author Nguyễn Thanh Nhân
 */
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
        `when`(carts.findByUserId(user.id!!)).thenReturn(cart)
        `when`(items.findByCartCartId(cart.cartId!!)).thenReturn(listOf(cartItem))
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
    fun swa187AcceptValidVoucher() {
        `when`(vouchers.findByCodeIgnoreCase("SAVE10")).thenReturn(voucher())
        assertTrue(service.validateForCurrentCart(user.email, "SAVE10").valid)
    }

    @Test
    fun swa187RejectUnavailableOrIneligibleVouchers() {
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
        `when`(redemptions.countByVoucherVoucherId(1L)).thenReturn(1L)
        assertFalse(service.validateForCurrentCart(user.email, "FULL").valid)
    }

    @Test
    fun swa184CapDiscountAtSubtotal() {
        val tenPercent = voucher()
        assertEquals(BigDecimal("20.00"), service.calculateDiscount(tenPercent, BigDecimal("200.00")))
        assertEquals(BigDecimal("200.00"), service.calculateDiscount(voucher("AMOUNT", "250"), BigDecimal("200.00")))
    }

    @Test
    fun swa184CalculateCurrentCartQuote() {
        `when`(vouchers.findByCodeIgnoreCase("SAVE10")).thenReturn(voucher())
        val quote = service.quoteForCurrentCart(user.email, "SAVE10")
        assertEquals(BigDecimal("200.00"), quote.subtotal)
        assertEquals(BigDecimal("20.00"), quote.discount)
        assertEquals(BigDecimal("180.00"), quote.total)
    }

    @Test
    fun swa184RejectInvalidVoucher() {
        `when`(vouchers.findByCodeIgnoreCase("MISSING")).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.quoteForCurrentCart(user.email, "MISSING") }
    }
}
