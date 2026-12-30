package com.smartmart.smartmart_backend.modules.voucher.service

import com.smartmart.smartmart_backend.modules.cart.repository.CartItemRepository
import com.smartmart.smartmart_backend.modules.cart.repository.CartRepository
import com.smartmart.smartmart_backend.modules.user.repository.UserRepository
import com.smartmart.smartmart_backend.modules.voucher.dto.VoucherQuoteResponse
import com.smartmart.smartmart_backend.modules.voucher.dto.VoucherValidationResponse
import com.smartmart.smartmart_backend.modules.voucher.entity.Voucher
import com.smartmart.smartmart_backend.modules.voucher.repository.VoucherRedemptionRepository
import com.smartmart.smartmart_backend.modules.voucher.repository.VoucherRepository
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDateTime
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Đánh giá điều kiện sử dụng và tính mức giảm của voucher (SWA-184, SWA-187).
 *
 * @author Nguyễn Thanh Nhân
 */
@Service
class VoucherService(
    private val voucherRepository: VoucherRepository,
    private val redemptionRepository: VoucherRedemptionRepository,
    private val userRepository: UserRepository,
    private val cartRepository: CartRepository,
    private val cartItemRepository: CartItemRepository
) {
    @Transactional(readOnly = true)
    fun validateForCurrentCart(email: String, code: String): VoucherValidationResponse {
        val user = userRepository.findByEmail(email)?.takeIf { it.isActive }
            ?: throw IllegalArgumentException("Tài khoản không hợp lệ hoặc đã bị khóa")
        val subtotal = getCartSubtotal(user.id!!)
        val voucher = voucherRepository.findByCodeIgnoreCase(code.trim())
        val reason = voucher?.let { rejectionReason(it, subtotal) }
            ?: if (voucher == null) "Mã giảm giá không tồn tại" else null
        return VoucherValidationResponse(reason == null, reason ?: "Mã giảm giá hợp lệ")
    }

    @Transactional(readOnly = true)
    fun quoteForCurrentCart(email: String, code: String): VoucherQuoteResponse {
        val user = userRepository.findByEmail(email)?.takeIf { it.isActive }
            ?: throw IllegalArgumentException("Tài khoản không hợp lệ hoặc đã bị khóa")
        val subtotal = getCartSubtotal(user.id!!)
        val voucher = voucherRepository.findByCodeIgnoreCase(code.trim())
            ?: throw IllegalArgumentException("Mã giảm giá không tồn tại")
        rejectionReason(voucher, subtotal)?.let { throw IllegalArgumentException(it) }
        val discount = calculateDiscount(voucher, subtotal)
        return VoucherQuoteResponse(voucher.code, subtotal, discount, subtotal.subtract(discount))
    }

    internal fun rejectionReason(voucher: Voucher, subtotal: BigDecimal): String? {
        val now = LocalDateTime.now()
        if (!voucher.isActive) return "Mã giảm giá đã ngừng hoạt động"
        if (now.isBefore(voucher.startAt) ||
            now.isAfter(voucher.endAt)
        ) {
            return "Mã giảm giá đã hết hạn hoặc chưa đến thời gian sử dụng"
        }
        if (subtotal < voucher.minOrderValue) return "Đơn hàng chưa đạt giá trị tối thiểu"
        if (voucher.usageLimit != null && voucher.voucherId != null &&
            redemptionRepository.countByVoucherVoucherId(voucher.voucherId!!) >= voucher.usageLimit!!
        ) {
            return "Mã giảm giá đã hết lượt sử dụng"
        }
        if (voucher.discountType !in setOf("PERCENT", "AMOUNT")) return "Loại giảm giá không hợp lệ"
        return null
    }

    internal fun calculateDiscount(voucher: Voucher, subtotal: BigDecimal): BigDecimal {
        val raw = when (voucher.discountType) {
            "PERCENT" -> subtotal.multiply(voucher.discountValue)
                .divide(BigDecimal("100"), 2, RoundingMode.HALF_UP)
            else -> voucher.discountValue.setScale(2, RoundingMode.HALF_UP)
        }
        return raw.min(subtotal).max(BigDecimal.ZERO).setScale(2, RoundingMode.HALF_UP)
    }

    private fun getCartSubtotal(userId: Long): BigDecimal {
        val cart = cartRepository.findByUserId(userId)
            ?: throw IllegalArgumentException("Giỏ hàng đang trống")
        val items = cartItemRepository.findByCartCartId(cart.cartId!!)
        if (items.isEmpty()) throw IllegalArgumentException("Giỏ hàng đang trống")
        return items.fold(BigDecimal.ZERO) { total, item ->
            total.add(item.product.price.multiply(BigDecimal.valueOf(item.quantity.toLong())))
        }.setScale(2, RoundingMode.HALF_UP)
    }
}
