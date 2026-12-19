
package com.example.smartmart.utils

import com.example.smartmart.model.CartResponse
import com.example.smartmart.model.CreateOrderRequest
import com.example.smartmart.model.VoucherQuoteResponse
import java.math.BigDecimal

object CheckoutValidator {

    fun validateCart(cart: CartResponse): String? = when {

        cart.items.isEmpty() ->
            "Giỏ hàng đang trống."

        cart.subtotal.signum() < 0 ->
            "Tổng tiền giỏ hàng không hợp lệ."

        cart.items.any {
            it.quantity <= 0 || it.price.signum() < 0
        } ->
            "Thông tin sản phẩm trong giỏ không hợp lệ."

        cart.items.any {
            it.quantity > it.quantityOnHand ||
                    it.stockStatus == "OUT_OF_STOCK"
        } ->
            "Có sản phẩm hết hàng hoặc vượt tồn kho. Vui lòng cập nhật giỏ hàng."

        else -> null
    }

    fun validateShipping(
        request: CreateOrderRequest
    ): String? = when {

        request.recipientName.isBlank() ->
            "Vui lòng nhập họ tên người nhận."

        !Regex("^(0[35789]\\d{8}|\\+84[35789]\\d{8})$")
            .matches(request.phone.trim()) ->
            "Số điện thoại nhận hàng không hợp lệ."

        request.address.isBlank() ->
            "Vui lòng nhập địa chỉ nhận hàng."

        else -> null
    }

    fun isValidQuote(
        quote: VoucherQuoteResponse,
        subtotal: BigDecimal
    ): Boolean {

        val quotedSubtotal = quote.subtotal ?: return false
        val discount = quote.discount ?: return false
        val total = quote.total ?: return false

        return !quote.code.isNullOrBlank() &&
                quotedSubtotal.compareTo(subtotal) == 0 &&
                discount.signum() >= 0 &&
                discount <= subtotal &&
                total.compareTo(
                    subtotal.subtract(discount)
                ) == 0
    }
}
