
package com.example.smartmart.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.model.CartResponse
import com.example.smartmart.model.CreateOrderRequest
import com.example.smartmart.model.CreateOrderResponse
import com.example.smartmart.model.VoucherQuoteResponse
import com.example.smartmart.repository.CheckoutGateway
import com.example.smartmart.utils.CheckoutValidator
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.math.BigDecimal

data class CheckoutUiState(
    val cart: CartResponse = CartResponse(),
    val recipientName: String = "",
    val phone: String = "",
    val address: String = "",
    val note: String = "",
    val voucherInput: String = "",
    val voucher: VoucherQuoteResponse? = null,
    val checkingVoucher: Boolean = false,
    val placingOrder: Boolean = false,
    val voucherMessage: String? = null,
    val voucherError: Boolean = false,
    val error: String? = null,
    val order: CreateOrderResponse? = null
) {
    val busy: Boolean
        get() = checkingVoucher || placingOrder

    val discount
        get() = voucher?.discount ?: BigDecimal.ZERO

    val total
        get() = voucher?.total ?: cart.subtotal
}

class CheckoutViewModel(
    private val repository: CheckoutGateway
) : ViewModel() {

    private val _state = MutableStateFlow(CheckoutUiState())

    val state = _state.asStateFlow()

    fun start(cart: CartResponse) {
        if (_state.value.busy) return

        _state.value = CheckoutUiState(cart = cart)
    }

    private fun edit(
        update: (CheckoutUiState) -> CheckoutUiState
    ) {
        val current = _state.value

        if (!current.busy && current.order == null) {
            _state.value = update(current)
        }
    }

    fun setRecipient(value: String) = edit {
        it.copy(
            recipientName = value,
            error = null
        )
    }

    fun setPhone(value: String) = edit {
        it.copy(
            phone = value,
            error = null
        )
    }

    fun setAddress(value: String) = edit {
        it.copy(
            address = value,
            error = null
        )
    }

    fun setNote(value: String) = edit {
        it.copy(
            note = value,
            error = null
        )
    }

    fun setVoucher(value: String) = edit {
        it.copy(
            voucherInput = value,
            voucher = null,
            voucherMessage = null,
            voucherError = false
        )
    }

    fun removeVoucher() = setVoucher("")

    // SWA-71 và SWA-72: Kiểm tra và áp dụng voucher
    fun applyVoucher() {

        val current = _state.value

        if (current.busy || current.order != null) return

        val code = current.voucherInput.trim()

        val problem = CheckoutValidator.validateCart(current.cart)
            ?: if (code.isBlank()) {
                "Vui lòng nhập mã giảm giá."
            } else {
                null
            }

        if (problem != null) {
            _state.value = current.copy(
                voucher = null,
                voucherMessage = problem,
                voucherError = true
            )
            return
        }

        _state.value = current.copy(
            checkingVoucher = true,
            voucher = null,
            voucherMessage = null,
            voucherError = false
        )

        viewModelScope.launch {
            try {
                val validation = repository
                    .validateVoucher(code)
                    .getOrElse {
                        voucherFailure(
                            it.message
                                ?: "Không thể kiểm tra mã giảm giá."
                        )
                        return@launch
                    }

                if (!validation.valid) {
                    voucherFailure(
                        validation.message
                            ?: "Mã giảm giá không hợp lệ hoặc không đủ điều kiện."
                    )
                    return@launch
                }

                val quote = repository
                    .applyVoucher(code)
                    .getOrElse {
                        voucherFailure(
                            it.message
                                ?: "Không thể áp dụng mã giảm giá."
                        )
                        return@launch
                    }

                if (
                    !CheckoutValidator.isValidQuote(
                        quote,
                        current.cart.subtotal
                    )
                ) {
                    voucherFailure(
                        "Giá trị giảm giá hoặc giỏ hàng đã thay đổi. Vui lòng cập nhật giỏ hàng."
                    )
                    return@launch
                }

                _state.value = _state.value.copy(
                    voucher = quote,
                    voucherMessage = "Áp dụng mã giảm giá thành công."
                )

            } finally {
                _state.value = _state.value.copy(
                    checkingVoucher = false
                )
            }
        }
    }

    private fun voucherFailure(message: String) {
        _state.value = _state.value.copy(
            voucher = null,
            voucherMessage = message,
            voucherError = true
        )
    }

    // SWA-24: Kiểm tra trước khi đặt hàng
    fun validateOrder(): Boolean {

        val current = _state.value

        if (current.busy || current.order != null) {
            return false
        }

        val problem =
            CheckoutValidator.validateCart(current.cart)
                ?: CheckoutValidator.validateShipping(
                    orderRequest(current)
                )
                ?: if (
                    current.voucherInput.isNotBlank() &&
                    current.voucher == null
                ) {
                    "Hãy áp dụng hoặc xóa mã giảm giá trước khi đặt hàng."
                } else {
                    null
                }

        _state.value = current.copy(error = problem)

        return problem == null
    }

    private fun orderRequest(
        current: CheckoutUiState
    ) = CreateOrderRequest(
        recipientName = current.recipientName.trim(),
        phone = current.phone.trim(),
        address = current.address.trim(),
        note = current.note.trim(),
        voucherCode = current.voucher?.code
    )

    // SWA-24: Gửi yêu cầu đặt hàng
    fun placeOrder() {

        if (!validateOrder()) return

        val current = _state.value

        _state.value = current.copy(
            placingOrder = true,
            error = null
        )

        viewModelScope.launch {
            try {
                repository.createOrder(
                    orderRequest(current)
                ).fold(

                    onSuccess = { order ->

                        if (
                            order.orderId == null ||
                            order.orderId <= 0 ||
                            order.total == null ||
                            order.total.signum() < 0
                        ) {
                            _state.value = _state.value.copy(
                                error = "Chưa xác nhận được kết quả. Hãy kiểm tra đơn hàng trước khi thử lại."
                            )
                        } else {
                            _state.value = _state.value.copy(
                                order = order
                            )
                        }
                    },

                    onFailure = { error ->
                        _state.value = _state.value.copy(
                            error = (
                                    error.message
                                        ?: "Không thể đặt hàng."
                                    ) + " Kiểm tra đơn hàng trước khi gửi lại nếu chưa rõ kết quả."
                        )
                    }
                )

            } finally {
                _state.value = _state.value.copy(
                    placingOrder = false
                )
            }
        }
    }
}
