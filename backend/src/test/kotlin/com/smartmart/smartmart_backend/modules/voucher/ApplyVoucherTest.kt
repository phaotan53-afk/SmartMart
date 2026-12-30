package com.smartmart.smartmart_backend.modules.voucher

import com.smartmart.smartmart_backend.modules.cart.entity.CartItem
import com.smartmart.smartmart_backend.modules.catalog.entity.Product
import com.smartmart.smartmart_backend.modules.voucher.entity.Voucher
import com.smartmart.smartmart_backend.testutil.VoucherTestFixture
import java.math.BigDecimal
import java.util.stream.Stream
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.`when`

/**
 * Kiểm tra áp dụng mã giảm giá vào giỏ hàng (SWA-184).
 *
 * @author Nguyễn Thanh Nhân
 */
class ApplyVoucherTest {
    private fun expectRejected(code: String, voucher: Voucher?) {
        val fixture = VoucherTestFixture()
        fixture.stubCart()
        fixture.stubVoucher(code.trim(), voucher)
        assertThrows<IllegalArgumentException> {
            fixture.service.quoteForCurrentCart(fixture.user.email, code)
        }
    }

    @TestFactory
    fun swa184ApplyVoucherScenarios(): Stream<DynamicTest> = Stream.of(
        dynamicTest("percentage discount uses current cart subtotal") {
            val f = VoucherTestFixture()
            f.stubCart()
            f.stubVoucher("PCT", f.voucher(code = "PCT", value = "25"))
            val q = f.service.quoteForCurrentCart(f.user.email, "PCT")
            assertEquals(BigDecimal("200.00"), q.subtotal)
            assertEquals(BigDecimal("50.00"), q.discount)
            assertEquals(BigDecimal("150.00"), q.total)
        },
        dynamicTest("fixed amount discount is applied") {
            val f = VoucherTestFixture()
            f.stubCart()
            f.stubVoucher("AMT", f.voucher(code = "AMT", type = "AMOUNT", value = "35"))
            assertEquals(BigDecimal("165.00"), f.service.quoteForCurrentCart(f.user.email, "AMT").total)
        },
        dynamicTest("percentage calculation rounds half up to cents") {
            val f = VoucherTestFixture()
            f.stubCart()
            f.stubVoucher("ROUND", f.voucher(code = "ROUND", value = "12.345"))
            assertEquals(BigDecimal("24.69"), f.service.quoteForCurrentCart(f.user.email, "ROUND").discount)
        },
        dynamicTest("amount discount equal to subtotal produces zero total") {
            val f = VoucherTestFixture()
            f.stubCart()
            f.stubVoucher("EQUAL", f.voucher(code = "EQUAL", type = "AMOUNT", value = "200"))
            val q = f.service.quoteForCurrentCart(f.user.email, "EQUAL")
            assertEquals(BigDecimal("200.00"), q.discount)
            assertEquals(BigDecimal("0.00"), q.total)
        },
        dynamicTest("fixed discount applies against subtotal across multiple cart lines") {
            val f = VoucherTestFixture()
            val otherProduct = Product(productId = 2L, productName = "Other", price = BigDecimal("50.00"))
            f.stubCart(listOf(f.item, CartItem(cart = f.cart, product = otherProduct, quantity = 2)))
            f.stubVoucher("MULTI", f.voucher(code = "MULTI", type = "AMOUNT", value = "40"))
            val q = f.service.quoteForCurrentCart(f.user.email, "MULTI")
            assertEquals(BigDecimal("300.00"), q.subtotal)
            assertEquals(BigDecimal("40.00"), q.discount)
            assertEquals(BigDecimal("260.00"), q.total)
        },
        dynamicTest("one hundred percent discount produces zero total") {
            val f = VoucherTestFixture()
            f.stubCart()
            f.stubVoucher("FULL", f.voucher(code = "FULL", value = "100"))
            assertEquals(BigDecimal("0.00"), f.service.quoteForCurrentCart(f.user.email, "FULL").total)
        },
        dynamicTest("zero subtotal remains zero with a valid percent voucher") {
            val f = VoucherTestFixture()
            f.product.price = BigDecimal.ZERO
            f.stubCart()
            f.stubVoucher("ZERO", f.voucher(code = "ZERO"))
            val q = f.service.quoteForCurrentCart(f.user.email, "ZERO")
            assertEquals(BigDecimal("0.00"), q.subtotal)
            assertEquals(BigDecimal("0.00"), q.discount)
        },
        dynamicTest("minimum order exact boundary is accepted") {
            val f = VoucherTestFixture()
            f.stubCart()
            f.stubVoucher("BOUND", f.voucher(code = "BOUND", minimum = "200"))
            assertEquals(BigDecimal("20.00"), f.service.quoteForCurrentCart(f.user.email, "BOUND").discount)
        },
        dynamicTest("voucher code is trimmed before lookup") {
            val f = VoucherTestFixture()
            f.stubCart()
            f.stubVoucher("TRIM", f.voucher(code = "TRIM", value = "5"))
            assertEquals("TRIM", f.service.quoteForCurrentCart(f.user.email, "  TRIM  ").code)
        },
        dynamicTest("blank code is rejected") { expectRejected("", null) },
        dynamicTest("inactive voucher cannot be applied") {
            val f = VoucherTestFixture()
            expectRejected("OFF", f.voucher(code = "OFF", active = false))
        },
        dynamicTest("not-yet-started voucher cannot be applied") {
            val f = VoucherTestFixture()
            expectRejected("FUTURE", f.voucher(code = "FUTURE", startAt = f.now.plusDays(1)))
        },
        dynamicTest("expired voucher cannot be applied") {
            val f = VoucherTestFixture()
            expectRejected("OLD", f.voucher(code = "OLD", endAt = f.now.minusDays(1)))
        },
        dynamicTest("subtotal below minimum is rejected") {
            val f = VoucherTestFixture()
            expectRejected("MIN", f.voucher(code = "MIN", minimum = "200.01"))
        },
        dynamicTest("exhausted usage limit is rejected") {
            val f = VoucherTestFixture()
            f.stubCart()
            f.stubVoucher("LIMIT", f.voucher(code = "LIMIT", usageLimit = 1))
            `when`(f.redemptionRepository.countByVoucherVoucherId(1L)).thenReturn(1L)
            assertThrows<IllegalArgumentException> { f.service.quoteForCurrentCart(f.user.email, "LIMIT") }
        },
        dynamicTest("missing customer cannot receive a quote") {
            val f = VoucherTestFixture()
            `when`(f.userRepository.findByEmail(f.user.email)).thenReturn(null)
            assertThrows<IllegalArgumentException> { f.service.quoteForCurrentCart(f.user.email, "SAVE") }
        },
        dynamicTest("inactive customer cannot receive a quote") {
            val f = VoucherTestFixture()
            val inactive = f.user.apply { isActive = false }
            `when`(f.userRepository.findByEmail(f.user.email)).thenReturn(inactive)
            assertThrows<IllegalArgumentException> { f.service.quoteForCurrentCart(f.user.email, "SAVE") }
        },
        dynamicTest("customer without a cart cannot apply voucher") {
            val f = VoucherTestFixture()
            `when`(f.userRepository.findByEmail(f.user.email)).thenReturn(f.user)
            `when`(f.cartRepository.findByUserId(f.user.id!!)).thenReturn(null)
            assertThrows<IllegalArgumentException> { f.service.quoteForCurrentCart(f.user.email, "SAVE") }
        },
        dynamicTest("empty cart cannot apply voucher") {
            val f = VoucherTestFixture()
            f.stubCart(emptyList())
            assertThrows<IllegalArgumentException> { f.service.quoteForCurrentCart(f.user.email, "SAVE") }
        },
        dynamicTest("unsupported discount type is rejected") {
            val f = VoucherTestFixture()
            expectRejected("OTHER", f.voucher(code = "OTHER", type = "BOGO"))
        },
        dynamicTest("amount with fractional cents rounds to two decimal places") {
            val f = VoucherTestFixture()
            f.stubCart()
            f.stubVoucher("FRACTION", f.voucher(code = "FRACTION", type = "AMOUNT", value = "2.255"))
            assertEquals(BigDecimal("2.26"), f.service.quoteForCurrentCart(f.user.email, "FRACTION").discount)
        },
        dynamicTest("percentage below half a cent rounds down to zero") {
            val f = VoucherTestFixture()
            f.stubCart()
            f.stubVoucher("TINY", f.voucher(code = "TINY", value = "0.001"))
            assertEquals(BigDecimal("0.00"), f.service.quoteForCurrentCart(f.user.email, "TINY").discount)
        }
    )
}
