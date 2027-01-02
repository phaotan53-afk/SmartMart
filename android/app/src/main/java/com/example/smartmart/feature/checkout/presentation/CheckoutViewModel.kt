package com.example.smartmart.feature.checkout.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.feature.address.domain.AddressGateway
import com.example.smartmart.feature.address.domain.AddressResponse
import com.example.smartmart.feature.cart.domain.CartResponse
import com.example.smartmart.feature.checkout.domain.CheckoutGateway
import com.example.smartmart.feature.checkout.domain.CheckoutValidator
import com.example.smartmart.feature.checkout.domain.CreateOrderRequest
import com.example.smartmart.feature.checkout.domain.CreateOrderResponse
import com.example.smartmart.feature.checkout.domain.VoucherQuoteResponse
import java.math.BigDecimal
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private val DEFAULT_SHIPPING_FEE = BigDecimal("30000")

/**
 * Quản lý địa chỉ giao hàng, giảm giá và kết quả đặt hàng (SWA-24, SWA-71, SWA-72).
 *
 * @author Phạm Hồng Phong
 * @author Nguyễn Tấn Phao
 */
data class CheckoutUiState(
    val cart: CartResponse = CartResponse(),
    val addresses: List<AddressResponse> = emptyList(),
    val selectedAddressId: Long? = null,
    val loadingAddresses: Boolean = false,
    val addressError: String? = null,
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
    val order: CreateOrderResponse? = null,
    val shippingFee: BigDecimal = DEFAULT_SHIPPING_FEE
) {
    val busy: Boolean
        get() = checkingVoucher || placingOrder

    val discount: BigDecimal
        get() = voucher?.discount ?: BigDecimal.ZERO

    /** Giá trị do API voucher trả về chưa bao gồm phí giao hàng. */
    val discountedSubtotal: BigDecimal
        get() = voucher?.total ?: cart.subtotal

    val total: BigDecimal
        get() = discountedSubtotal

    /** Số tiền hiển thị trước khi máy chủ xác nhận đơn. */
    val grandTotal: BigDecimal
        get() = discountedSubtotal.add(shippingFee)

    val selectedAddress: AddressResponse?
        get() = addresses.firstOrNull {
            it.addressId == selectedAddressId
        }
}

class CheckoutViewModel(
    private val repository: CheckoutGateway,
    private val addressRepository: AddressGateway? = null
) : ViewModel() {
    private val _state = MutableStateFlow(CheckoutUiState())
    val state = _state.asStateFlow()

    private var addressLoad: Job? = null

    fun start(cart: CartResponse) {
        if (_state.value.busy) return

        addressLoad?.cancel()
        _state.value = CheckoutUiState(
            cart = cart,
            loadingAddresses = addressRepository != null
        )
        loadAddresses()
    }

    private fun loadAddresses() {
        val gateway = addressRepository ?: return

        addressLoad = viewModelScope.launch {
            val result = gateway.getAddresses()
            ensureActive()
            result.fold(
                onSuccess = { addresses ->
                    val current = _state.value
                    val selected = addresses.firstOrNull {
                        it.isDefault
                    } ?: addresses.firstOrNull()

                    _state.value = current.copy(
                        addresses = addresses,
                        selectedAddressId = selected?.addressId,
                        recipientName = selected?.recipientName.orEmpty(),
                        phone = selected?.phone.orEmpty(),
                        address = selected?.fullAddress.orEmpty(),
                        loadingAddresses = false,
                        addressError = if (addresses.isEmpty()) {
                            "Bạn chưa có địa chỉ nhận hàng. Hãy thêm địa chỉ trong mục Sổ địa chỉ."
                        } else {
                            null
                        },
                        error = null
                    )
                },
                onFailure = { error ->
                    _state.value = _state.value.copy(
                        addresses = emptyList(),
                        selectedAddressId = null,
                        loadingAddresses = false,
                        addressError = error.message
                            ?: "Không thể tải danh sách địa chỉ."
                    )
                }
            )
        }
    }

    fun selectAddress(addressId: Long) {
        edit { current ->
            val selected = current.addresses.firstOrNull {
                it.addressId == addressId
            } ?: return@edit current

            current.copy(
                selectedAddressId = selected.addressId,
                recipientName = selected.recipientName,
                phone = selected.phone,
                address = selected.fullAddress,
                error = null
            )
        }
    }

    private fun edit(update: (CheckoutUiState) -> CheckoutUiState) {
        val current = _state.value
        if (!current.busy && current.order == null) {
            _state.value = update(current)
        }
    }

    fun setRecipient(value: String) = edit {
        it.copy(recipientName = value, error = null)
    }

    fun setPhone(value: String) = edit {
        it.copy(phone = value, error = null)
    }

    fun setAddress(value: String) = edit {
        it.copy(address = value, error = null)
    }

    fun setNote(value: String) = edit {
        it.copy(note = value, error = null)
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
                            it.message ?: "Không thể kiểm tra mã giảm giá."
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
                            it.message ?: "Không thể áp dụng mã giảm giá."
                        )
                        return@launch
                    }

                if (!CheckoutValidator.isValidQuote(quote, current.cart.subtotal)) {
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
                _state.value = _state.value.copy(checkingVoucher = false)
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

    fun validateOrder(): Boolean {
        val current = _state.value
        if (current.busy || current.order != null) return false

        val addressProblem = if (addressRepository != null) {
            when {
                current.loadingAddresses ->
                    "Đang tải danh sách địa chỉ. Vui lòng chờ."
                current.addresses.isEmpty() ->
                    current.addressError ?: "Bạn cần thêm địa chỉ nhận hàng."
                current.selectedAddressId == null ->
                    "Vui lòng chọn địa chỉ nhận hàng."
                current.selectedAddress == null ->
                    "Địa chỉ nhận hàng không còn hợp lệ. Vui lòng chọn lại."
                else -> null
            }
        } else {
            null
        }

        val problem = CheckoutValidator.validateCart(current.cart)
            ?: addressProblem
            ?: CheckoutValidator.validateShipping(orderRequest(current))
            ?: if (current.voucherInput.isNotBlank() && current.voucher == null) {
                "Hãy áp dụng hoặc xóa mã giảm giá trước khi đặt hàng."
            } else {
                null
            }

        _state.value = current.copy(error = problem)
        return problem == null
    }

    private fun orderRequest(current: CheckoutUiState) = CreateOrderRequest(
        recipientName = current.recipientName.trim(),
        phone = current.phone.trim(),
        address = current.address.trim(),
        note = current.note.trim(),
        voucherCode = current.voucher?.code,
        shippingAddressId = current.selectedAddressId ?: 0L,
        paymentMethod = "COD"
    )

    fun placeOrder() {
        if (!validateOrder()) return

        val current = _state.value
        _state.value = current.copy(
            placingOrder = true,
            error = null
        )

        viewModelScope.launch {
            try {
                repository.createOrder(orderRequest(current)).fold(
                    onSuccess = { order ->
                        if (
                            order.orderId == null ||
                            order.orderId <= 0 ||
                            order.totalAmount == null ||
                            order.totalAmount.signum() < 0
                        ) {
                            _state.value = _state.value.copy(
                                error = "Chưa xác nhận được kết quả. Hãy kiểm tra đơn hàng trước khi thử lại."
                            )
                        } else {
                            _state.value = _state.value.copy(order = order)
                        }
                    },
                    onFailure = { error ->
                        _state.value = _state.value.copy(
                            error = (
                                error.message ?: "Không thể đặt hàng."
                                ) + " Kiểm tra đơn hàng trước khi gửi lại nếu chưa rõ kết quả."
                        )
                    }
                )
            } finally {
                _state.value = _state.value.copy(placingOrder = false)
            }
        }
    }
}
