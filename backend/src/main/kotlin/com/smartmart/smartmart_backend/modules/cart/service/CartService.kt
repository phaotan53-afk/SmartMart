package com.smartmart.smartmart_backend.modules.cart.service

import com.smartmart.smartmart_backend.modules.cart.dto.CartItemRequest
import com.smartmart.smartmart_backend.modules.cart.dto.CartItemResponse
import com.smartmart.smartmart_backend.modules.cart.dto.CartResponse
import com.smartmart.smartmart_backend.modules.cart.dto.UpdateCartItemRequest
import com.smartmart.smartmart_backend.modules.cart.entity.Cart
import com.smartmart.smartmart_backend.modules.cart.entity.CartItem
import com.smartmart.smartmart_backend.modules.cart.repository.CartItemRepository
import com.smartmart.smartmart_backend.modules.cart.repository.CartRepository
import com.smartmart.smartmart_backend.modules.catalog.repository.ProductRepository
import com.smartmart.smartmart_backend.modules.user.repository.UserRepository
import java.math.BigDecimal
import java.time.LocalDateTime
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Kiểm tra sản phẩm và tồn kho khi cập nhật giỏ hàng (SWA-18 đến SWA-21).
 *
 * @author Nguyễn Tấn Phao
 */
@Service
class CartService(
    private val cartRepository: CartRepository,
    private val cartItemRepository: CartItemRepository,
    private val productRepository: ProductRepository,
    private val userRepository: UserRepository
) {

    @Transactional(readOnly = true)
    fun getCart(email: String): CartResponse {
        val user = getCustomer(email)
        val cart = cartRepository.findByUserId(user.id!!)
            ?: return emptyCart()

        return buildCartResponse(cart.cartId!!)
    }

    @Transactional
    fun addItem(email: String, request: CartItemRequest): CartResponse {
        require(request.productId > 0) {
            "ProductID không hợp lệ"
        }
        require(request.quantity > 0) {
            "Số lượng phải lớn hơn 0"
        }

        val user = getCustomer(email)
        val product = getActiveCartProduct(request.productId)

        val cart = cartRepository.findByUserId(user.id!!)
            ?: cartRepository.save(Cart(user = user))

        val existingItem = cartItemRepository
            .findByCartCartIdAndProductProductId(
                cart.cartId!!,
                request.productId
            )

        val newQuantity = (existingItem?.quantity ?: 0).toLong() + request.quantity

        require(product.quantityOnHand > 0) {
            "Sản phẩm đã hết hàng"
        }
        require(newQuantity <= product.quantityOnHand) {
            "Số lượng yêu cầu vượt quá tồn kho hiện tại"
        }

        if (existingItem != null) {
            existingItem.quantity = newQuantity.toInt()
            cartItemRepository.save(existingItem)
        } else {
            val productEntity = productRepository
                .findByProductIdAndIsActiveTrue(request.productId)
                ?: throw IllegalArgumentException(
                    "Sản phẩm không tồn tại hoặc đã ngừng kinh doanh"
                )

            cartItemRepository.save(
                CartItem(
                    cart = cart,
                    product = productEntity,
                    quantity = newQuantity.toInt()
                )
            )
        }

        cart.updatedAt = LocalDateTime.now()
        cartRepository.save(cart)

        return buildCartResponse(cart.cartId!!)
    }

    @Transactional
    fun updateItem(email: String, productId: Long, request: UpdateCartItemRequest): CartResponse {
        require(productId > 0) {
            "ProductID không hợp lệ"
        }
        require(request.quantity > 0) {
            "Số lượng phải lớn hơn 0"
        }

        val user = getCustomer(email)
        val cart = cartRepository.findByUserId(user.id!!)
            ?: throw IllegalArgumentException("Giỏ hàng không tồn tại")

        val item = cartItemRepository
            .findByCartCartIdAndProductProductId(
                cart.cartId!!,
                productId
            )
            ?: throw IllegalArgumentException(
                "Sản phẩm không có trong giỏ hàng"
            )

        val product = getActiveCartProduct(productId)

        require(product.quantityOnHand > 0) {
            "Sản phẩm đã hết hàng"
        }
        require(request.quantity <= product.quantityOnHand) {
            "Số lượng yêu cầu vượt quá tồn kho hiện tại"
        }

        item.quantity = request.quantity
        cartItemRepository.save(item)

        cart.updatedAt = LocalDateTime.now()
        cartRepository.save(cart)

        return buildCartResponse(cart.cartId!!)
    }

    @Transactional
    fun removeItem(email: String, productId: Long): CartResponse {
        require(productId > 0) {
            "ProductID không hợp lệ"
        }

        val user = getCustomer(email)
        val cart = cartRepository.findByUserId(user.id!!)
            ?: return emptyCart()

        cartItemRepository.deleteByCartCartIdAndProductProductId(
            cart.cartId!!,
            productId
        )

        cart.updatedAt = LocalDateTime.now()
        cartRepository.save(cart)

        return buildCartResponse(cart.cartId!!)
    }

    private fun getCustomer(email: String) = userRepository.findByEmail(email)
        ?.takeIf { it.isActive && it.role.equals("CUSTOMER", ignoreCase = true) }
        ?: throw IllegalArgumentException(
            "Tài khoản không hợp lệ hoặc không có quyền sử dụng giỏ hàng"
        )

    private fun getActiveCartProduct(productId: Long) = productRepository.findCartProductById(productId)
        ?: throw IllegalArgumentException(
            "Sản phẩm không tồn tại hoặc đã ngừng kinh doanh"
        )

    private fun buildCartResponse(cartId: Long): CartResponse {
        val items = cartItemRepository.findByCartCartId(cartId)

        val responseItems = items.map { item ->
            val productId = item.product.productId
                ?: throw IllegalStateException("ProductID không hợp lệ")

            // Giữ dòng đã ngừng bán để khách có thể xóa khỏi giỏ.
            val product = productRepository.findCartProductById(productId)
            val price = product?.price ?: item.product.price
            val available = product?.quantityOnHand ?: 0

            val lineTotal = price.multiply(
                BigDecimal.valueOf(item.quantity.toLong())
            )

            val stockStatus = when {
                available <= 0 -> "OUT_OF_STOCK"
                available < item.quantity -> "LOW_STOCK"
                else -> "IN_STOCK"
            }

            CartItemResponse(
                productId = productId,
                productName = product?.productName ?: item.product.productName,
                price = price,
                unit = product?.unit ?: item.product.unit,
                imageUrl = product?.imageUrl,
                quantity = item.quantity,
                quantityOnHand = available,
                lineTotal = lineTotal,
                stockStatus = stockStatus
            )
        }

        val subtotal = responseItems.fold(BigDecimal.ZERO) { total, item ->
            total.add(item.lineTotal)
        }

        val totalItems = responseItems.sumOf { it.quantity }

        return CartResponse(
            items = responseItems,
            totalItems = totalItems,
            subtotal = subtotal
        )
    }

    private fun emptyCart() = CartResponse(
        items = emptyList(),
        totalItems = 0,
        subtotal = BigDecimal.ZERO
    )
}
