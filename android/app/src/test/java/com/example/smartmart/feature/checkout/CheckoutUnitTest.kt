package com.example.smartmart.feature.checkout

import androidx.lifecycle.viewModelScope
import com.example.smartmart.feature.cart.domain.CartItemResponse
import com.example.smartmart.feature.cart.domain.CartResponse
import com.example.smartmart.feature.checkout.domain.CheckoutGateway
import com.example.smartmart.feature.checkout.domain.CheckoutValidator
import com.example.smartmart.feature.checkout.domain.CreateOrderRequest
import com.example.smartmart.feature.checkout.domain.CreateOrderResponse
import com.example.smartmart.feature.checkout.domain.VoucherQuoteResponse
import com.example.smartmart.feature.checkout.domain.VoucherValidationResponse
import com.example.smartmart.feature.checkout.presentation.CheckoutViewModel
import java.math.BigDecimal
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/**
 * Kiểm tra tạo đơn, tính giảm giá và kiểm tra voucher (SWA-24, SWA-182, SWA-71, SWA-72).
 *
 * @author Phạm Hồng Phong
 * @author Nguyễn Tấn Phao
 */
@OptIn(ExperimentalCoroutinesApi::class)
class CheckoutUnitTest {
    private val dispatcher = StandardTestDispatcher()

    private lateinit var viewModel: CheckoutViewModel
    private lateinit var repository: FakeRepository

    @Before
    fun setup() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        if (::viewModel.isInitialized) {
            viewModel.viewModelScope.cancel()
        }

        Dispatchers.resetMain()
    }

    // DỮ LIỆU KIỂM THỬ

    private fun money(value: String) = BigDecimal(value)

    private fun sampleItem(quantity: Int = 4, stock: Int = 60) = CartItemResponse(
        productId = 2L,
        productName = "Sữa tươi 1 lít",
        price = money("32000"),
        quantity = quantity,
        quantityOnHand = stock,
        lineTotal = money("32000")
            .multiply(BigDecimal(quantity)),
        stockStatus = "IN_STOCK"
    )

    private fun sampleCart(item: CartItemResponse = sampleItem()) = CartResponse(
        items = listOf(item),
        totalItems = item.quantity,
        subtotal = item.lineTotal
    )

    private fun shippingRequest() = CreateOrderRequest(
        recipientName = "Nguyễn Văn A",
        phone = "0901234567",
        address = "An Nhơn, Gia Lai",
        note = "",
        voucherCode = null
    )

    private fun sampleQuote() = VoucherQuoteResponse(
        code = "WELCOME10",
        subtotal = money("128000"),
        discount = money("12800"),
        total = money("115200")
    )

    private fun assertMoney(expected: String, actual: BigDecimal) {
        assertEquals(
            0,
            money(expected).compareTo(actual)
        )
    }

    private fun prepareViewModel(cart: CartResponse = sampleCart()) {
        repository = FakeRepository(cart.subtotal)

        viewModel = CheckoutViewModel(repository)

        viewModel.start(cart)
        viewModel.setRecipient("Nguyễn Văn A")
        viewModel.setPhone("0901234567")
        viewModel.setAddress("An Nhơn, Gia Lai")
    }

    private fun applyVoucher(code: String) {
        viewModel.setVoucher(code)
        viewModel.applyVoucher()

        dispatcher.scheduler.advanceUntilIdle()
    }

    private fun placeOrder() {
        viewModel.placeOrder()

        dispatcher.scheduler.advanceUntilIdle()
    }

    // SWA-24 / SWA-181
    // GIỎ HÀNG VÀ TỒN KHO

    // TEST 01: Giỏ hàng hợp lệ

    @Test
    fun test01ValidCart() {
        assertNull(
            CheckoutValidator.validateCart(sampleCart())
        )
    }

    // TEST 02: Giỏ hàng trống

    @Test
    fun test02EmptyCart() {
        assertEquals(
            "Giỏ hàng đang trống.",
            CheckoutValidator.validateCart(CartResponse())
        )
    }

    // TEST 03: Tổng tiền âm

    @Test
    fun test03NegativeSubtotal() {
        val cart = sampleCart().copy(
            subtotal = money("-10000")
        )

        assertEquals(
            "Tổng tiền giỏ hàng không hợp lệ.",
            CheckoutValidator.validateCart(cart)
        )
    }

    // TEST 04: Số lượng bằng 0

    @Test
    fun test04ZeroQuantity() {
        val cart = sampleCart(
            sampleItem(quantity = 0)
        )

        assertEquals(
            "Thông tin sản phẩm trong giỏ không hợp lệ.",
            CheckoutValidator.validateCart(cart)
        )
    }

    // TEST 05: Số lượng âm

    @Test
    fun test05NegativeQuantity() {
        val cart = sampleCart(
            sampleItem(quantity = -1)
        ).copy(
            subtotal = money("0")
        )

        assertEquals(
            "Thông tin sản phẩm trong giỏ không hợp lệ.",
            CheckoutValidator.validateCart(cart)
        )
    }

    // TEST 06: Giá sản phẩm âm

    @Test
    fun test06NegativeProductPrice() {
        val item = sampleItem().copy(
            price = money("-1000")
        )

        assertEquals(
            "Thông tin sản phẩm trong giỏ không hợp lệ.",
            CheckoutValidator.validateCart(sampleCart(item))
        )
    }

    // TEST 07: Số lượng vượt tồn kho

    @Test
    fun test07QuantityExceedsStock() {
        val cart = sampleCart(
            sampleItem(quantity = 61, stock = 60)
        )

        assertEquals(
            "Có sản phẩm hết hàng hoặc vượt tồn kho. Vui lòng cập nhật giỏ hàng.",
            CheckoutValidator.validateCart(cart)
        )
    }

    // TEST 08: Số lượng bằng tồn kho

    @Test
    fun test08QuantityEqualsStock() {
        val cart = sampleCart(
            sampleItem(quantity = 60, stock = 60)
        )

        assertNull(
            CheckoutValidator.validateCart(cart)
        )
    }

    // TEST 09: Trạng thái hết hàng

    @Test
    fun test09OutOfStock() {
        val item = sampleItem().copy(
            stockStatus = "OUT_OF_STOCK"
        )

        assertNotNull(
            CheckoutValidator.validateCart(sampleCart(item))
        )
    }

    // TEST 10: Sản phẩm có giá bằng 0

    @Test
    fun test10ZeroProductPrice() {
        val item = sampleItem().copy(
            price = money("0"),
            lineTotal = money("0")
        )

        assertNull(
            CheckoutValidator.validateCart(sampleCart(item))
        )
    }

    // SWA-24 / SWA-181
    // THÔNG TIN NHẬN HÀNG

    // TEST 11: Thông tin hợp lệ

    @Test
    fun test11ValidShippingInformation() {
        assertNull(
            CheckoutValidator.validateShipping(shippingRequest())
        )
    }

    // TEST 12: Họ tên trống

    @Test
    fun test12EmptyRecipientName() {
        val request = shippingRequest().copy(
            recipientName = ""
        )

        assertEquals(
            "Vui lòng nhập họ tên người nhận.",
            CheckoutValidator.validateShipping(request)
        )
    }

    // TEST 13: Họ tên chỉ có khoảng trắng

    @Test
    fun test13BlankRecipientName() {
        val request = shippingRequest().copy(
            recipientName = "    "
        )

        assertEquals(
            "Vui lòng nhập họ tên người nhận.",
            CheckoutValidator.validateShipping(request)
        )
    }

    // TEST 14: Số điện thoại quá ngắn

    @Test
    fun test14ShortPhoneNumber() {
        val request = shippingRequest().copy(
            phone = "12345"
        )

        assertEquals(
            "Số điện thoại nhận hàng không hợp lệ.",
            CheckoutValidator.validateShipping(request)
        )
    }

    // TEST 15: Số điện thoại quá dài

    @Test
    fun test15LongPhoneNumber() {
        val request = shippingRequest().copy(
            phone = "09012345678999"
        )

        assertNotNull(
            CheckoutValidator.validateShipping(request)
        )
    }

    // TEST 16: Số điện thoại chứa chữ

    @Test
    fun test16PhoneContainsLetters() {
        val request = shippingRequest().copy(
            phone = "090ABC4567"
        )

        assertNotNull(
            CheckoutValidator.validateShipping(request)
        )
    }

    // TEST 17: Số điện thoại có mã quốc gia +84

    @Test
    fun test17InternationalPhoneNumber() {
        val request = shippingRequest().copy(
            phone = "+84901234567"
        )

        assertNull(
            CheckoutValidator.validateShipping(request)
        )
    }

    // TEST 18: Địa chỉ trống

    @Test
    fun test18EmptyAddress() {
        val request = shippingRequest().copy(
            address = ""
        )

        assertEquals(
            "Vui lòng nhập địa chỉ nhận hàng.",
            CheckoutValidator.validateShipping(request)
        )
    }

    // TEST 19: Địa chỉ chỉ có khoảng trắng

    @Test
    fun test19BlankAddress() {
        val request = shippingRequest().copy(
            address = "    "
        )

        assertEquals(
            "Vui lòng nhập địa chỉ nhận hàng.",
            CheckoutValidator.validateShipping(request)
        )
    }

    // TEST 20: Không nhập ghi chú vẫn hợp lệ

    @Test
    fun test20OptionalNote() {
        val request = shippingRequest().copy(
            note = ""
        )

        assertNull(
            CheckoutValidator.validateShipping(request)
        )
    }

    // SWA-71 / SWA-72
    // KIỂM TRA GIÁ TRỊ VOUCHER

    // TEST 21: Kết quả giảm giá hợp lệ

    @Test
    fun test21ValidVoucherQuote() {
        assertTrue(
            CheckoutValidator.isValidQuote(
                sampleQuote(),
                money("128000")
            )
        )
    }

    // TEST 22: Mã voucher trống

    @Test
    fun test22EmptyVoucherCode() {
        val quote = sampleQuote().copy(
            code = ""
        )

        assertFalse(
            CheckoutValidator.isValidQuote(
                quote,
                money("128000")
            )
        )
    }

    // TEST 23: Mã voucher null

    @Test
    fun test23NullVoucherCode() {
        val quote = sampleQuote().copy(
            code = null
        )

        assertFalse(
            CheckoutValidator.isValidQuote(
                quote,
                money("128000")
            )
        )
    }

    // TEST 24: Thiếu giá trị tạm tính

    @Test
    fun test24NullSubtotal() {
        val quote = sampleQuote().copy(
            subtotal = null
        )

        assertFalse(
            CheckoutValidator.isValidQuote(
                quote,
                money("128000")
            )
        )
    }

    // TEST 25: Thiếu số tiền giảm

    @Test
    fun test25NullDiscount() {
        val quote = sampleQuote().copy(
            discount = null
        )

        assertFalse(
            CheckoutValidator.isValidQuote(
                quote,
                money("128000")
            )
        )
    }

    // TEST 26: Thiếu tổng tiền sau giảm

    @Test
    fun test26NullTotal() {
        val quote = sampleQuote().copy(
            total = null
        )

        assertFalse(
            CheckoutValidator.isValidQuote(
                quote,
                money("128000")
            )
        )
    }

    // TEST 27: Tạm tính không khớp giỏ hàng

    @Test
    fun test27IncorrectSubtotal() {
        val quote = sampleQuote().copy(
            subtotal = money("100000")
        )

        assertFalse(
            CheckoutValidator.isValidQuote(
                quote,
                money("128000")
            )
        )
    }

    // TEST 28: Giá trị giảm giá âm

    @Test
    fun test28NegativeDiscount() {
        val quote = sampleQuote().copy(
            discount = money("-1000")
        )

        assertFalse(
            CheckoutValidator.isValidQuote(
                quote,
                money("128000")
            )
        )
    }

    // TEST 29: Giảm giá vượt tổng tiền

    @Test
    fun test29DiscountExceedsSubtotal() {
        val quote = sampleQuote().copy(
            discount = money("150000")
        )

        assertFalse(
            CheckoutValidator.isValidQuote(
                quote,
                money("128000")
            )
        )
    }

    // TEST 30: Tổng tiền sau giảm không chính xác

    @Test
    fun test30IncorrectTotalAfterDiscount() {
        val quote = sampleQuote().copy(
            total = money("100000")
        )

        assertFalse(
            CheckoutValidator.isValidQuote(
                quote,
                money("128000")
            )
        )
    }

    // SWA-71 / SWA-185
    // SWA-72 / SWA-188
    // KIỂM TRA VÀ ÁP DỤNG VOUCHER

    // TEST 31: Chưa nhập voucher

    @Test
    fun test31EmptyVoucherInput() {
        prepareViewModel()
        applyVoucher("")

        val state = viewModel.state.value

        assertTrue(state.voucherError)

        assertEquals(
            "Vui lòng nhập mã giảm giá.",
            state.voucherMessage
        )

        assertEquals(0, repository.validateCalls)
        assertEquals(0, repository.applyCalls)
        assertNull(state.voucher)
    }

    // TEST 32: Voucher giảm 10%

    @Test
    fun test32ApplyPercentVoucher() {
        prepareViewModel()
        applyVoucher("WELCOME10")

        val state = viewModel.state.value

        assertNotNull(state.voucher)
        assertFalse(state.voucherError)

        assertMoney("12800", state.discount)
        assertMoney("115200", state.total)

        assertEquals(1, repository.validateCalls)
        assertEquals(1, repository.applyCalls)

        assertFalse(state.checkingVoucher)
    }

    // TEST 33: Voucher giảm 20.000 đồng

    @Test
    fun test33ApplyFixedAmountVoucher() {
        prepareViewModel()
        applyVoucher("SAVE20000")

        val state = viewModel.state.value

        assertNotNull(state.voucher)

        assertMoney("20000", state.discount)
        assertMoney("108000", state.total)
        assertMoney("138000", state.grandTotal)

        assertEquals(1, repository.applyCalls)
    }

    // TEST 34: Voucher không tồn tại

    @Test
    fun test34InvalidVoucher() {
        prepareViewModel()
        applyVoucher("ABC123")

        val state = viewModel.state.value

        assertTrue(state.voucherError)
        assertNull(state.voucher)

        assertEquals(
            "Mã giảm giá không tồn tại.",
            state.voucherMessage
        )

        assertEquals(0, repository.applyCalls)
        assertMoney("128000", state.total)
    }

    // TEST 35: Voucher hết hạn

    @Test
    fun test35ExpiredVoucher() {
        prepareViewModel()
        applyVoucher("EXPIRED")

        val state = viewModel.state.value

        assertTrue(state.voucherError)

        assertEquals(
            "Mã giảm giá đã hết hạn.",
            state.voucherMessage
        )

        assertNull(state.voucher)
        assertEquals(0, repository.applyCalls)
    }

    // TEST 36: Không đủ giá trị đơn tối thiểu

    @Test
    fun test36MinimumOrderNotReached() {
        prepareViewModel(
            cart = sampleCart(
                sampleItem(quantity = 1)
            )
        )

        applyVoucher("WELCOME10")

        val state = viewModel.state.value

        assertTrue(state.voucherError)

        assertEquals(
            "Đơn hàng chưa đủ giá trị tối thiểu.",
            state.voucherMessage
        )

        assertNull(state.voucher)
        assertEquals(0, repository.applyCalls)
        assertMoney("32000", state.total)
    }

    // TEST 37: Xóa voucher đã áp dụng

    @Test
    fun test37RemoveVoucher() {
        prepareViewModel()
        applyVoucher("WELCOME10")

        assertMoney(
            "115200",
            viewModel.state.value.total
        )

        viewModel.removeVoucher()

        val state = viewModel.state.value

        assertNull(state.voucher)
        assertEquals("", state.voucherInput)
        assertNull(state.voucherMessage)

        assertMoney("0", state.discount)
        assertMoney("128000", state.total)
    }

    // TEST 38: Thay đổi mã voucher

    @Test
    fun test38ChangeAppliedVoucher() {
        prepareViewModel()
        applyVoucher("WELCOME10")

        viewModel.setVoucher("SAVE20000")

        assertNull(viewModel.state.value.voucher)

        assertMoney(
            "128000",
            viewModel.state.value.total
        )

        viewModel.applyVoucher()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(
            "SAVE20000",
            viewModel.state.value.voucher?.code
        )

        assertMoney(
            "108000",
            viewModel.state.value.total
        )
    }

    // TEST 39: Backend trả kết quả giảm giá sai

    @Test
    fun test39RejectInvalidVoucherQuote() {
        prepareViewModel()
        repository.badQuote = true

        applyVoucher("WELCOME10")

        val state = viewModel.state.value

        assertTrue(state.voucherError)
        assertNull(state.voucher)

        assertMoney("128000", state.total)
        assertFalse(state.checkingVoucher)
    }

    // TEST 40: Lỗi khi gọi kiểm tra voucher

    @Test
    fun test40ValidateVoucherFailure() {
        prepareViewModel()
        repository.failValidation = true

        applyVoucher("WELCOME10")

        val state = viewModel.state.value

        assertTrue(state.voucherError)

        assertEquals(
            "Không thể kiểm tra mã giảm giá.",
            state.voucherMessage
        )

        assertNull(state.voucher)
        assertEquals(0, repository.applyCalls)
        assertFalse(state.checkingVoucher)
    }

    // TEST 41: Lỗi khi gọi áp dụng voucher

    @Test
    fun test41ApplyVoucherFailure() {
        prepareViewModel()
        repository.failApply = true

        applyVoucher("WELCOME10")

        val state = viewModel.state.value

        assertTrue(state.voucherError)

        assertEquals(
            "Không thể áp dụng mã giảm giá.",
            state.voucherMessage
        )

        assertEquals(1, repository.validateCalls)
        assertEquals(1, repository.applyCalls)

        assertNull(state.voucher)
        assertMoney("128000", state.total)
    }

    // TEST 42: Không gọi voucher hai lần liên tiếp

    @Test
    fun test42PreventDuplicateVoucherRequest() {
        prepareViewModel()

        viewModel.setVoucher("WELCOME10")
        viewModel.applyVoucher()

        assertTrue(
            viewModel.state.value.checkingVoucher
        )

        viewModel.applyVoucher()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, repository.validateCalls)
        assertEquals(1, repository.applyCalls)

        assertFalse(
            viewModel.state.value.checkingVoucher
        )

        assertMoney(
            "115200",
            viewModel.state.value.total
        )
    }

    // SWA-24 / SWA-182
    // XÁC NHẬN VÀ XỬ LÝ ĐẶT HÀNG

    // TEST 43: Thông tin sai không được đặt hàng

    @Test
    fun test43InvalidShippingBlocksOrder() {
        prepareViewModel()
        viewModel.setPhone("12345")

        placeOrder()

        assertEquals(
            "Số điện thoại nhận hàng không hợp lệ.",
            viewModel.state.value.error
        )

        assertTrue(repository.orders.isEmpty())
        assertNull(viewModel.state.value.order)
    }

    // TEST 44: Voucher chưa áp dụng

    @Test
    fun test44UnappliedVoucherBlocksOrder() {
        prepareViewModel()
        viewModel.setVoucher("WELCOME10")

        placeOrder()

        assertEquals(
            "Hãy áp dụng hoặc xóa mã giảm giá trước khi đặt hàng.",
            viewModel.state.value.error
        )

        assertTrue(repository.orders.isEmpty())
        assertNull(viewModel.state.value.order)
    }

    // TEST 45: Đặt hàng không voucher

    @Test
    fun test45OrderSuccessWithoutVoucher() {
        prepareViewModel()

        viewModel.setRecipient(" Nguyễn Văn A ")
        viewModel.setPhone(" 0901234567 ")
        viewModel.setAddress(" An Nhơn, Gia Lai ")
        viewModel.setNote(" Giao hàng buổi sáng ")

        placeOrder()

        val state = viewModel.state.value

        assertNotNull(state.order)

        assertEquals(
            1001L,
            requireNotNull(state.order?.orderId)
        )

        assertMoney("128000", state.discountedSubtotal)
        assertMoney("30000", state.shippingFee)
        assertMoney("158000", state.grandTotal)
        assertMoney("158000", state.order!!.totalAmount!!)

        assertEquals(1, repository.orders.size)

        val request = repository.orders.first()

        assertNull(request.voucherCode)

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
            "Giao hàng buổi sáng",
            request.note
        )

        assertFalse(state.placingOrder)
    }

    // TEST 46: Đặt hàng có voucher

    @Test
    fun test46OrderSuccessWithVoucher() {
        prepareViewModel()

        applyVoucher("WELCOME10")
        placeOrder()

        val state = viewModel.state.value

        assertNotNull(state.order)

        assertMoney("115200", state.discountedSubtotal)
        assertMoney("30000", state.shippingFee)
        assertMoney("145200", state.grandTotal)
        assertMoney("145200", state.order!!.totalAmount!!)

        assertEquals(1, repository.orders.size)

        assertEquals(
            "WELCOME10",
            repository.orders.first().voucherCode
        )

        assertFalse(state.placingOrder)
    }

    // TEST 47: Backend đặt hàng thất bại

    @Test
    fun test47OrderFailure() {
        prepareViewModel()
        repository.failOrder = true

        placeOrder()

        val state = viewModel.state.value

        assertNull(state.order)
        assertNotNull(state.error)

        assertTrue(
            state.error!!.contains(
                "Không thể tạo đơn hàng."
            )
        )

        assertFalse(state.placingOrder)
        assertEquals(1, repository.orders.size)
    }

    // TEST 48: Backend trả đơn hàng thiếu ID

    @Test
    fun test48InvalidOrderResponse() {
        prepareViewModel()
        repository.invalidOrder = true

        placeOrder()

        val state = viewModel.state.value

        assertNull(state.order)
        assertNotNull(state.error)

        assertTrue(
            state.error!!.contains(
                "Chưa xác nhận được kết quả"
            )
        )

        assertFalse(state.placingOrder)
    }

    // TEST 49: Không đặt hàng hai lần liên tiếp

    @Test
    fun test49PreventDuplicateOrder() {
        prepareViewModel()

        viewModel.placeOrder()

        assertTrue(
            viewModel.state.value.placingOrder
        )

        viewModel.placeOrder()
        dispatcher.scheduler.advanceUntilIdle()

        assertEquals(1, repository.orders.size)
        assertNotNull(viewModel.state.value.order)

        assertFalse(
            viewModel.state.value.placingOrder
        )
    }

    // TEST 50: Không tạo lại đơn đã thành công

    @Test
    fun test50CompletedOrderCannotSubmitAgain() {
        prepareViewModel()

        placeOrder()

        assertNotNull(
            viewModel.state.value.order
        )

        placeOrder()

        assertEquals(1, repository.orders.size)

        assertNotNull(
            viewModel.state.value.order
        )
    }

    // BACKEND GIẢ LẬP DÀNH RIÊNG CHO UNIT TEST

    private class FakeRepository(private val subtotal: BigDecimal) : CheckoutGateway {
        var validateCalls = 0
        var applyCalls = 0

        var failValidation = false
        var failApply = false
        var failOrder = false
        var badQuote = false
        var invalidOrder = false

        val orders = mutableListOf<CreateOrderRequest>()

        override suspend fun validateVoucher(code: String): Result<VoucherValidationResponse> {
            validateCalls++

            if (failValidation) {
                return Result.failure(
                    IllegalStateException(
                        "Không thể kiểm tra mã giảm giá."
                    )
                )
            }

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

        override suspend fun applyVoucher(code: String): Result<VoucherQuoteResponse> {
            applyCalls++

            if (failApply) {
                return Result.failure(
                    IllegalStateException(
                        "Không thể áp dụng mã giảm giá."
                    )
                )
            }

            val discount = when {
                badQuote ->
                    subtotal + BigDecimal("1000")

                code.equals("WELCOME10", ignoreCase = true) ->
                    subtotal.multiply(BigDecimal("0.10"))

                code.equals("SAVE20000", ignoreCase = true) ->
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

        override suspend fun createOrder(request: CreateOrderRequest): Result<CreateOrderResponse> {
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
                    orderId = if (invalidOrder) {
                        null
                    } else {
                        1001L
                    },
                    orderStatus = "PENDING",
                    shippingFee = BigDecimal("30000"),
                    totalAmount = subtotal.subtract(discount).add(BigDecimal("30000"))
                )
            )
        }
    }
}
