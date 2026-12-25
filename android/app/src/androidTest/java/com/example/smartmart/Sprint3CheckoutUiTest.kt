
package com.example.smartmart

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.espresso.Espresso.closeSoftKeyboard
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.smartmart.component.CheckoutScreen
import com.example.smartmart.model.CartItemResponse
import com.example.smartmart.model.CartResponse
import com.example.smartmart.model.CreateOrderRequest
import com.example.smartmart.model.CreateOrderResponse
import com.example.smartmart.model.VoucherQuoteResponse
import com.example.smartmart.model.VoucherValidationResponse
import com.example.smartmart.repository.CheckoutGateway
import com.example.smartmart.ui.theme.SmartMartTheme
import com.example.smartmart.viewmodel.CheckoutViewModel
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class Sprint3CheckoutUiTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private lateinit var checkoutViewModel: CheckoutViewModel
    private lateinit var repository: FakeCheckoutRepository

    // ==========================================
    // DỮ LIỆU GIỎ HÀNG MẪU
    // ==========================================

    private fun sampleCart(): CartResponse {

        return CartResponse(
            items = listOf(
                CartItemResponse(
                    productId = 1L,
                    productName = "Nước suối 500ml",
                    price = BigDecimal("5000"),
                    quantity = 2,
                    quantityOnHand = 100,
                    lineTotal = BigDecimal("10000"),
                    stockStatus = "IN_STOCK"
                ),

                CartItemResponse(
                    productId = 2L,
                    productName = "Sữa tươi 1 lít",
                    price = BigDecimal("32000"),
                    quantity = 2,
                    quantityOnHand = 60,
                    lineTotal = BigDecimal("64000"),
                    stockStatus = "IN_STOCK"
                ),

                CartItemResponse(
                    productId = 3L,
                    productName = "Nước cam",
                    price = BigDecimal("15000"),
                    quantity = 2,
                    quantityOnHand = 200,
                    lineTotal = BigDecimal("30000"),
                    stockStatus = "IN_STOCK"
                )
            ),

            totalItems = 6,
            subtotal = BigDecimal("104000")
        )
    }

    // ==========================================
    // KHỞI TẠO MÀN HÌNH KIỂM THỬ
    // ==========================================

    private fun showCheckout(
        cart: CartResponse = sampleCart(),
        recipientName: String = "",
        phone: String = "",
        address: String = "",
        failOrder: Boolean = false,
        badQuote: Boolean = false,
        onOrderFinished: () -> Unit = {}
    ) {

        repository = FakeCheckoutRepository(
            subtotal = cart.subtotal,
            failOrder = failOrder,
            badQuote = badQuote
        )

        checkoutViewModel = CheckoutViewModel(repository)

        checkoutViewModel.start(cart)
        checkoutViewModel.setRecipient(recipientName)
        checkoutViewModel.setPhone(phone)
        checkoutViewModel.setAddress(address)

        composeTestRule.setContent {

            SmartMartTheme(
                darkTheme = false,
                dynamicColor = false
            ) {
                CheckoutScreen(
                    viewModel = checkoutViewModel,
                    onBackClick = {},
                    onOrderFinished = onOrderFinished
                )
            }
        }
    }

    private fun showReadyCheckout(
        failOrder: Boolean = false,
        badQuote: Boolean = false,
        onOrderFinished: () -> Unit = {}
    ) {
        showCheckout(
            recipientName = "Nguyễn Văn A",
            phone = "0901234567",
            address = "An Nhơn, Gia Lai",
            failOrder = failOrder,
            badQuote = badQuote,
            onOrderFinished = onOrderFinished
        )
    }

    // ==========================================
    // HÀM HỖ TRỢ UI TEST
    // ==========================================

    private fun enterText(
        label: String,
        value: String
    ) {
        composeTestRule
            .onNode(
                hasText(label) and hasSetTextAction()
            )
            .performScrollTo()
            .performTextReplacement(value)

        closeSoftKeyboard()

        composeTestRule.waitForIdle()
    }

    private fun clickButton(
        label: String,
        scroll: Boolean = false
    ) {
        val node = composeTestRule.onNode(
            hasText(label) and hasClickAction()
        )

        if (scroll) {
            node.performScrollTo()
        }

        node.performClick()
        composeTestRule.waitForIdle()
    }

    private fun enterVoucher(code: String) {
        enterText(
            label = "Nhập mã giảm giá",
            value = code
        )
    }

    private fun applyVoucher(code: String) {
        enterVoucher(code)

        clickButton(
            label = "Áp dụng",
            scroll = true
        )
    }

    private fun assertMessage(message: String) {
        composeTestRule
            .onNodeWithText(message)
            .assertExists()
    }

    private fun assertMoney(amount: String) {

        val formatted = NumberFormat
            .getNumberInstance(
                Locale.forLanguageTag("vi-VN")
            )
            .format(BigDecimal(amount)) + " đ"

        composeTestRule
            .onAllNodesWithText(formatted)
            .onFirst()
            .assertExists()
    }

    private fun confirmOrder() {
        clickButton("Xác nhận đặt hàng")
        clickButton("Xác nhận")
    }

    // ==========================================
    // SWA-24 / SWA-181
    // GIAO DIỆN THANH TOÁN
    // ==========================================

    // TEST 01: Hiển thị màn hình thanh toán

    @Test
    fun test01_checkoutTitleDisplayed() {

        showCheckout()

        composeTestRule
            .onNodeWithText("Thanh toán")
            .assertIsDisplayed()
    }

    // TEST 02: Hiển thị danh sách sản phẩm

    @Test
    fun test02_productsDisplayed() {

        showCheckout()

        composeTestRule
            .onNodeWithText("Nước suối 500ml")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Sữa tươi 1 lít")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Nước cam")
            .performScrollTo()
            .assertIsDisplayed()

        assertMoney("104000")
    }

    // TEST 03: Nhập thông tin nhận hàng

    @Test
    fun test03_shippingInformationInput() {

        showCheckout()

        enterText(
            "Họ và tên người nhận",
            "Nguyễn Văn A"
        )

        enterText(
            "Số điện thoại",
            "0901234567"
        )

        enterText(
            "Địa chỉ nhận hàng",
            "An Nhơn, Gia Lai"
        )

        enterText(
            "Ghi chú (không bắt buộc)",
            "Giao hàng buổi sáng"
        )

        composeTestRule.runOnIdle {

            val state = checkoutViewModel.state.value

            assertEquals(
                "Nguyễn Văn A",
                state.recipientName
            )

            assertEquals(
                "0901234567",
                state.phone
            )

            assertEquals(
                "An Nhơn, Gia Lai",
                state.address
            )

            assertEquals(
                "Giao hàng buổi sáng",
                state.note
            )
        }
    }

    // TEST 04: Giỏ hàng trống

    @Test
    fun test04_emptyCartCannotCheckout() {

        showCheckout(cart = CartResponse())

        composeTestRule
            .onNodeWithText("Giỏ hàng đang trống")
            .performScrollTo()
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithText("Xác nhận đặt hàng")
            .assertIsNotEnabled()

        composeTestRule
            .onNodeWithText("Áp dụng")
            .performScrollTo()
            .assertIsNotEnabled()
    }

    // TEST 05: Sản phẩm vượt tồn kho

    @Test
    fun test05_insufficientStock() {

        val original = sampleCart()

        val invalidItem = original.items.first().copy(
            quantityOnHand = 1
        )

        val cart = original.copy(
            items = listOf(invalidItem) +
                    original.items.drop(1)
        )

        showCheckout(cart = cart)

        composeTestRule
            .onNodeWithText("Không đủ tồn kho")
            .performScrollTo()
            .assertIsDisplayed()

        clickButton("Xác nhận đặt hàng")

        assertMessage(
            "Có sản phẩm hết hàng hoặc vượt tồn kho. Vui lòng cập nhật giỏ hàng."
        )

        composeTestRule.runOnIdle {
            assertTrue(repository.orders.isEmpty())
        }
    }

    // TEST 06: Bỏ trống họ tên

    @Test
    fun test06_emptyRecipientName() {

        showCheckout(
            phone = "0901234567",
            address = "An Nhơn, Gia Lai"
        )

        clickButton("Xác nhận đặt hàng")

        assertMessage(
            "Vui lòng nhập họ tên người nhận."
        )

        composeTestRule.runOnIdle {
            assertTrue(repository.orders.isEmpty())
        }
    }

    // TEST 07: Số điện thoại không hợp lệ

    @Test
    fun test07_invalidPhoneNumber() {

        showCheckout(
            recipientName = "Nguyễn Văn A",
            phone = "12345",
            address = "An Nhơn, Gia Lai"
        )

        clickButton("Xác nhận đặt hàng")

        assertMessage(
            "Số điện thoại nhận hàng không hợp lệ."
        )

        composeTestRule.runOnIdle {
            assertTrue(repository.orders.isEmpty())
        }
    }

    // TEST 08: Bỏ trống địa chỉ

    @Test
    fun test08_emptyAddress() {

        showCheckout(
            recipientName = "Nguyễn Văn A",
            phone = "0901234567"
        )

        clickButton("Xác nhận đặt hàng")

        assertMessage(
            "Vui lòng nhập địa chỉ nhận hàng."
        )

        composeTestRule.runOnIdle {
            assertTrue(repository.orders.isEmpty())
        }
    }

    // ==========================================
    // SWA-71 / SWA-72
    // ÁP DỤNG VÀ KIỂM TRA VOUCHER
    // ==========================================

    // TEST 09: Mã giảm giá trống

    @Test
    fun test09_emptyVoucher() {

        showCheckout()

        clickButton(
            label = "Áp dụng",
            scroll = true
        )

        assertMessage(
            "Vui lòng nhập mã giảm giá."
        )

        composeTestRule.runOnIdle {
            assertEquals(0, repository.validateCalls)
        }
    }

    // TEST 10: Voucher giảm 10% hợp lệ

    @Test
    fun test10_validPercentVoucher() {

        showCheckout()

        applyVoucher("WELCOME10")

        assertMessage(
            "Áp dụng mã giảm giá thành công."
        )

        assertMoney("-10400")
        assertMoney("93600")

        composeTestRule.runOnIdle {

            assertEquals(
                0,
                BigDecimal("10400").compareTo(
                    checkoutViewModel.state.value.discount
                )
            )

            assertEquals(1, repository.validateCalls)
            assertEquals(1, repository.applyCalls)
        }
    }

    // TEST 11: Voucher giảm tiền cố định

    @Test
    fun test11_fixedAmountVoucher() {

        showCheckout()

        applyVoucher("SAVE20000")

        assertMessage(
            "Áp dụng mã giảm giá thành công."
        )

        assertMoney("-20000")
        assertMoney("84000")
    }

    // TEST 12: Voucher không tồn tại

    @Test
    fun test12_invalidVoucher() {

        showCheckout()

        applyVoucher("ABC123")

        assertMessage(
            "Mã giảm giá không tồn tại."
        )

        assertMoney("104000")

        composeTestRule.runOnIdle {

            assertNull(
                checkoutViewModel.state.value.voucher
            )

            assertEquals(0, repository.applyCalls)
        }
    }

    // TEST 13: Voucher hết hạn

    @Test
    fun test13_expiredVoucher() {

        showCheckout()

        applyVoucher("EXPIRED")

        assertMessage(
            "Mã giảm giá đã hết hạn."
        )

        assertMoney("104000")

        composeTestRule.runOnIdle {
            assertEquals(0, repository.applyCalls)
        }
    }

    // TEST 14: Không đủ giá trị đơn tối thiểu

    @Test
    fun test14_voucherMinimumOrderNotReached() {

        val item = sampleCart().items[1].copy(
            quantity = 1,
            lineTotal = BigDecimal("32000")
        )

        val cart = CartResponse(
            items = listOf(item),
            totalItems = 1,
            subtotal = BigDecimal("32000")
        )

        showCheckout(cart = cart)

        applyVoucher("WELCOME10")

        assertMessage(
            "Đơn hàng chưa đủ giá trị tối thiểu."
        )

        assertMoney("32000")

        composeTestRule.runOnIdle {
            assertEquals(0, repository.applyCalls)
        }
    }

    // TEST 15: Xóa voucher đã áp dụng

    @Test
    fun test15_removeVoucher() {

        showCheckout()

        applyVoucher("WELCOME10")

        assertMoney("93600")

        clickButton(
            label = "Xóa mã",
            scroll = true
        )

        assertMoney("104000")

        composeTestRule
            .onNodeWithText("Xóa mã")
            .assertDoesNotExist()

        composeTestRule.runOnIdle {

            assertNull(
                checkoutViewModel.state.value.voucher
            )

            assertEquals(
                "",
                checkoutViewModel.state.value.voucherInput
            )
        }
    }

    // TEST 16: Thay đổi mã giảm giá

    @Test
    fun test16_changeAppliedVoucher() {

        showCheckout()

        applyVoucher("WELCOME10")

        enterVoucher("SAVE20000")

        assertMoney("104000")

        composeTestRule.runOnIdle {

            assertNull(
                checkoutViewModel.state.value.voucher
            )
        }

        clickButton(
            label = "Áp dụng",
            scroll = true
        )

        assertMoney("84000")

        composeTestRule.runOnIdle {

            assertEquals(
                "SAVE20000",
                checkoutViewModel.state.value.voucher?.code
            )
        }
    }

    // TEST 17: Tiền giảm không hợp lệ

    @Test
    fun test17_rejectIncorrectDiscount() {

        showCheckout(badQuote = true)

        applyVoucher("WELCOME10")

        assertMessage(
            "Giá trị giảm giá hoặc giỏ hàng đã thay đổi. Vui lòng cập nhật giỏ hàng."
        )

        assertMoney("104000")

        composeTestRule.runOnIdle {

            assertNull(
                checkoutViewModel.state.value.voucher
            )
        }
    }

    // ==========================================
    // SWA-24 / SWA-182
    // XÁC NHẬN VÀ TẠO ĐƠN HÀNG
    // ==========================================

    // TEST 18: Voucher chưa được áp dụng

    @Test
    fun test18_unappliedVoucherBlocksOrder() {

        showReadyCheckout()

        enterVoucher("WELCOME10")

        clickButton("Xác nhận đặt hàng")

        assertMessage(
            "Hãy áp dụng hoặc xóa mã giảm giá trước khi đặt hàng."
        )

        composeTestRule.runOnIdle {
            assertTrue(repository.orders.isEmpty())
        }
    }

    // TEST 19: Hủy hộp thoại xác nhận

    @Test
    fun test19_cancelConfirmationDialog() {

        showReadyCheckout()

        clickButton("Xác nhận đặt hàng")

        composeTestRule
            .onNodeWithText(
                "Bạn có muốn đặt hàng không?",
                substring = true
            )
            .assertIsDisplayed()

        clickButton("Quay lại")

        composeTestRule
            .onNodeWithText(
                "Bạn có muốn đặt hàng không?",
                substring = true
            )
            .assertDoesNotExist()

        composeTestRule.runOnIdle {
            assertTrue(repository.orders.isEmpty())
        }
    }

    // TEST 20: Đặt hàng thành công không voucher

    @Test
    fun test20_orderSuccessWithoutVoucher() {

        var finished = false

        showReadyCheckout(
            onOrderFinished = {
                finished = true
            }
        )

        confirmOrder()

        composeTestRule
            .onNodeWithText("Đặt hàng thành công")
            .assertIsDisplayed()

        assertMessage("Mã đơn hàng: 1001")

        assertMessage("Tổng tiền: 104.000 đ")

        composeTestRule.runOnIdle {

            assertEquals(1, repository.orders.size)

            assertNull(
                repository.orders.first().voucherCode
            )
        }

        clickButton("Tiếp tục mua sắm")

        composeTestRule.runOnIdle {
            assertTrue(finished)
        }
    }

    // TEST 21: Đặt hàng thành công có voucher

    @Test
    fun test21_orderSuccessWithVoucher() {

        showReadyCheckout()

        applyVoucher("WELCOME10")

        confirmOrder()

        composeTestRule
            .onNodeWithText("Đặt hàng thành công")
            .assertIsDisplayed()

        assertMessage("Mã đơn hàng: 1001")

        assertMessage("Tổng tiền: 93.600 đ")

        composeTestRule.runOnIdle {

            assertEquals(1, repository.orders.size)

            val request = repository.orders.first()

            assertEquals(
                "Nguyễn Văn A",
                request.recipientName
            )

            assertEquals(
                "0901234567",
                request.phone
            )

            assertEquals(
                "An Nhơn, Gia Lai",
                request.address
            )

            assertEquals(
                "WELCOME10",
                request.voucherCode
            )
        }
    }

    // TEST 22: Đặt hàng thất bại

    @Test
    fun test22_orderFailure() {

        showReadyCheckout(failOrder = true)

        confirmOrder()

        composeTestRule
            .onNodeWithText(
                "Không thể tạo đơn hàng.",
                substring = true
            )
            .assertExists()

        composeTestRule
            .onNodeWithText("Đặt hàng thành công")
            .assertDoesNotExist()

        composeTestRule.runOnIdle {

            assertNull(
                checkoutViewModel.state.value.order
            )

            assertFalse(
                checkoutViewModel.state.value.placingOrder
            )
        }
    }

    // ==========================================
    // BACKEND GIẢ LẬP CHỈ DÙNG CHO UI TEST
    // ==========================================

    private class FakeCheckoutRepository(
        private val subtotal: BigDecimal,
        private val failOrder: Boolean = false,
        private val badQuote: Boolean = false
    ) : CheckoutGateway {

        var validateCalls = 0
        var applyCalls = 0

        val orders = mutableListOf<CreateOrderRequest>()

        override suspend fun validateVoucher(
            code: String
        ): Result<VoucherValidationResponse> {

            validateCalls++

            val response = when (code.uppercase()) {

                "WELCOME10" -> {

                    if (subtotal >= BigDecimal("50000")) {

                        VoucherValidationResponse(
                            valid = true,
                            message = "Mã giảm giá hợp lệ."
                        )

                    } else {

                        VoucherValidationResponse(
                            valid = false,
                            message = "Đơn hàng chưa đủ giá trị tối thiểu."
                        )
                    }
                }

                "SAVE20000" -> {

                    if (subtotal >= BigDecimal("100000")) {

                        VoucherValidationResponse(
                            valid = true,
                            message = "Mã giảm giá hợp lệ."
                        )

                    } else {

                        VoucherValidationResponse(
                            valid = false,
                            message = "Đơn hàng chưa đủ giá trị tối thiểu."
                        )
                    }
                }

                "EXPIRED" -> {

                    VoucherValidationResponse(
                        valid = false,
                        message = "Mã giảm giá đã hết hạn."
                    )
                }

                else -> {

                    VoucherValidationResponse(
                        valid = false,
                        message = "Mã giảm giá không tồn tại."
                    )
                }
            }

            return Result.success(response)
        }

        override suspend fun applyVoucher(
            code: String
        ): Result<VoucherQuoteResponse> {

            applyCalls++

            val discount = when {

                badQuote ->
                    subtotal + BigDecimal("1000")

                code.equals(
                    "WELCOME10",
                    ignoreCase = true
                ) ->
                    subtotal.multiply(BigDecimal("0.10"))

                code.equals(
                    "SAVE20000",
                    ignoreCase = true
                ) ->
                    BigDecimal("20000")

                else ->
                    return Result.failure(
                        IllegalArgumentException(
                            "Mã giảm giá không hợp lệ."
                        )
                    )
            }

            return Result.success(
                VoucherQuoteResponse(
                    code = code.uppercase(),
                    subtotal = subtotal,
                    discount = discount,
                    total = subtotal.subtract(discount)
                )
            )
        }

        override suspend fun createOrder(
            request: CreateOrderRequest
        ): Result<CreateOrderResponse> {

            orders.add(request)

            if (failOrder) {

                return Result.failure(
                    IllegalStateException(
                        "Không thể tạo đơn hàng."
                    )
                )
            }

            val discount = when (request.voucherCode) {

                "WELCOME10" ->
                    subtotal.multiply(BigDecimal("0.10"))

                "SAVE20000" ->
                    BigDecimal("20000")

                else ->
                    BigDecimal.ZERO
            }

            return Result.success(
                CreateOrderResponse(
                    orderId = 1001L,
                    status = "PENDING",
                    total = subtotal.subtract(discount)
                )
            )
        }
    }
}