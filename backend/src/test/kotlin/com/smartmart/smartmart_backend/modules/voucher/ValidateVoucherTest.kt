package com.smartmart.smartmart_backend.modules.voucher

import com.smartmart.smartmart_backend.modules.cart.entity.CartItem
import com.smartmart.smartmart_backend.modules.catalog.entity.Product
import com.smartmart.smartmart_backend.modules.voucher.dto.VoucherValidationResponse
import com.smartmart.smartmart_backend.modules.voucher.entity.Voucher
import com.smartmart.smartmart_backend.testutil.VoucherTestFixture
import java.math.BigDecimal
import java.util.stream.Stream
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.`when`

/**
 * Kiểm tra hiệu lực và điều kiện sử dụng mã giảm giá (SWA-187).
 *
 * @author Nguyễn Thanh Nhân
 */
class ValidateVoucherTest {
    private fun validation(code: String, voucher: Voucher?): Pair<VoucherTestFixture, VoucherValidationResponse> {
        val f = VoucherTestFixture()
        f.stubCart()
        f.stubVoucher(code.trim(), voucher)
        return f to f.service.validateForCurrentCart(f.user.email, code)
    }

    @TestFactory
    fun swa187ValidateVoucherScenarios(): Stream<DynamicTest> = Stream.of(
        dynamicTest("active fixed amount voucher validates") {
            val (f, result) = validation("CASH", fVoucher("CASH", type = "AMOUNT"))
            assertTrue(result.valid)
            assertEquals("Mã giảm giá hợp lệ", result.message)
        },
        dynamicTest("unknown code returns invalid response") {
            val (_, result) = validation("MISSING", null)
            assertFalse(result.valid)
            assertEquals("Mã giảm giá không tồn tại", result.message)
        },
        dynamicTest("blank code returns invalid response") {
            val (_, result) = validation("", null)
            assertFalse(result.valid)
        },
        dynamicTest("whitespace code returns invalid response") {
            val (_, result) = validation("   ", null)
            assertFalse(result.valid)
            assertEquals("Mã giảm giá không tồn tại", result.message)
        },
        dynamicTest("lookup trims voucher code") {
            val (_, result) = validation("  TRIM  ", fVoucher("TRIM"))
            assertTrue(result.valid)
        },
        dynamicTest("lowercase code is passed to case-insensitive repository lookup") {
            val (_, result) = validation("save", fVoucher("SAVE"))
            assertTrue(result.valid)
        },
        dynamicTest("inactive voucher is invalid") {
            val (_, result) = validation("OFF", fVoucher("OFF", active = false))
            assertFalse(result.valid)
            assertEquals("Mã giảm giá đã ngừng hoạt động", result.message)
        },
        dynamicTest("voucher ended in the past is invalid") {
            val f = VoucherTestFixture()
            val (_, result) = validation("OLD", f.voucher(code = "OLD", endAt = f.now.minusDays(1)))
            assertFalse(result.valid)
            assertTrue(result.message.contains("hết hạn"))
        },
        dynamicTest("voucher starting in the future is invalid") {
            val f = VoucherTestFixture()
            val (_, result) = validation("FUTURE", f.voucher(code = "FUTURE", startAt = f.now.plusDays(1)))
            assertFalse(result.valid)
            assertTrue(result.message.contains("chưa đến"))
        },
        dynamicTest("subtotal below minimum is invalid") {
            val (_, result) = validation("MIN", fVoucher("MIN", minimum = "200.01"))
            assertFalse(result.valid)
            assertEquals("Đơn hàng chưa đạt giá trị tối thiểu", result.message)
        },
        dynamicTest("subtotal equal to minimum is valid") {
            val (_, result) = validation("MIN", fVoucher("MIN", minimum = "200"))
            assertTrue(result.valid)
        },
        dynamicTest("subtotal above minimum is valid") {
            val (_, result) = validation("MIN", fVoucher("MIN", minimum = "199.99"))
            assertTrue(result.valid)
        },
        dynamicTest("usage limit at count is invalid") {
            val f = VoucherTestFixture()
            f.stubCart()
            f.stubVoucher("FULL", f.voucher(code = "FULL", usageLimit = 2))
            `when`(f.redemptionRepository.countByVoucherVoucherId(1L)).thenReturn(2L)
            val result = f.service.validateForCurrentCart(f.user.email, "FULL")
            assertFalse(result.valid)
            assertEquals("Mã giảm giá đã hết lượt sử dụng", result.message)
        },
        dynamicTest("usage below limit remains valid") {
            val f = VoucherTestFixture()
            f.stubCart()
            f.stubVoucher("OPEN", f.voucher(code = "OPEN", usageLimit = 2))
            `when`(f.redemptionRepository.countByVoucherVoucherId(1L)).thenReturn(1L)
            assertTrue(f.service.validateForCurrentCart(f.user.email, "OPEN").valid)
        },
        dynamicTest("null usage limit means no usage cap") {
            val f = VoucherTestFixture()
            f.stubCart()
            f.stubVoucher("UNLIMITED", f.voucher(code = "UNLIMITED"))
            assertTrue(f.service.validateForCurrentCart(f.user.email, "UNLIMITED").valid)
            verifyNoCountCall(f)
        },
        dynamicTest("unsupported discount type is invalid") {
            val (_, result) = validation("BADTYPE", fVoucher("BADTYPE", type = "BOGO"))
            assertFalse(result.valid)
            assertEquals("Loại giảm giá không hợp lệ", result.message)
        },
        dynamicTest("missing user is an input access error") {
            val f = VoucherTestFixture()
            `when`(f.userRepository.findByEmail(f.user.email)).thenReturn(null)
            assertThrows<IllegalArgumentException> { f.service.validateForCurrentCart(f.user.email, "SAVE") }
        },
        dynamicTest("inactive user is not allowed to validate a voucher") {
            val f = VoucherTestFixture()
            val inactive = f.user.apply { isActive = false }
            `when`(f.userRepository.findByEmail(f.user.email)).thenReturn(inactive)
            assertThrows<IllegalArgumentException> { f.service.validateForCurrentCart(f.user.email, "SAVE") }
        },
        dynamicTest("missing cart is reported rather than treated as valid") {
            val f = VoucherTestFixture()
            `when`(f.userRepository.findByEmail(f.user.email)).thenReturn(f.user)
            `when`(f.cartRepository.findByUserId(f.user.id!!)).thenReturn(null)
            assertThrows<IllegalArgumentException> { f.service.validateForCurrentCart(f.user.email, "SAVE") }
        },
        dynamicTest("empty cart is reported rather than treated as valid") {
            val f = VoucherTestFixture()
            f.stubCart(emptyList())
            assertThrows<IllegalArgumentException> { f.service.validateForCurrentCart(f.user.email, "SAVE") }
        },
        dynamicTest("subtotal is computed across all cart lines") {
            val f = VoucherTestFixture()
            val secondProduct = Product(
                productId = 2L,
                productName = "Other",
                price = BigDecimal("50.00")
            )
            f.stubCart(listOf(f.item, CartItem(cart = f.cart, product = secondProduct, quantity = 2)))
            f.stubVoucher("TOTAL", f.voucher(code = "TOTAL", minimum = "300"))
            assertTrue(f.service.validateForCurrentCart(f.user.email, "TOTAL").valid)
        },
        dynamicTest("active dates and minimum together produce valid result") {
            val (_, result) = validation("ALL", fVoucher("ALL", minimum = "200"))
            assertTrue(result.valid)
        },
        dynamicTest("active date window is checked independently from usage") {
            val (_, result) = validation(
                "WINDOW",
                fVoucher(
                    "WINDOW",
                    startAt = java.time.LocalDateTime.now().minusHours(1),
                    endAt = java.time.LocalDateTime.now().plusHours(1)
                )
            )
            assertTrue(result.valid)
        }
    )

    private fun fVoucher(
        code: String,
        type: String = "PERCENT",
        active: Boolean = true,
        minimum: String = "0",
        startAt: java.time.LocalDateTime? = null,
        endAt: java.time.LocalDateTime? = null,
        usageLimit: Int? = null
    ): Voucher {
        val f = VoucherTestFixture()
        return f.voucher(
            code = code,
            type = type,
            active = active,
            minimum = minimum,
            startAt = startAt ?: f.now.minusDays(1),
            endAt = endAt ?: f.now.plusDays(1),
            usageLimit = usageLimit
        )
    }

    private fun verifyNoCountCall(f: VoucherTestFixture) {
        org.mockito.Mockito.verifyNoInteractions(f.redemptionRepository)
    }
}
