package com.example.smartmart.data.repository

import com.example.smartmart.data.model.Product
import com.example.smartmart.data.remote.CartApiClient
import com.example.smartmart.data.remote.CartApiService
import com.example.smartmart.data.remote.CartItemDto
import com.example.smartmart.data.remote.ProductApi
import com.example.smartmart.data.remote.toDomain
import com.example.smartmart.domain.cart.CartSummary
import com.example.smartmart.utils.NetworkErrorMapper
import kotlinx.coroutines.CancellationException

interface CartRepository {
    suspend fun getCart(): Result<CartSummary>
    suspend fun addToCart(productId: Int, quantity: Int): Result<CartSummary>
    suspend fun updateQuantity(cartItemId: Int, quantity: Int): Result<CartSummary>
    suspend fun removeItem(cartItemId: Int): Result<CartSummary>
}

class CartRepositoryImpl(
    private val apiService: CartApiService = CartApiClient,
    // TODO: thay bằng userId thực tế từ phiên đăng nhập khi ghép Auth
    private val customerId: Long = DEFAULT_CUSTOMER_ID,
    private val loadProducts: suspend () -> List<Product> = { ProductApi.getProducts() }
) : CartRepository {

    private val cartItemToProductId = mutableMapOf<Int, Long>()

    override suspend fun getCart(): Result<CartSummary> = executeCall {
        fetchCartSummary()
    }

    override suspend fun addToCart(productId: Int, quantity: Int): Result<CartSummary> = executeCall {
        apiService.addToCart(customerId, productId.toLong(), quantity)
        fetchCartSummary()
    }

    override suspend fun updateQuantity(cartItemId: Int, quantity: Int): Result<CartSummary> = executeCall {
        val productId = resolveProductId(cartItemId)
        apiService.updateItemQuantity(customerId, productId, quantity)
        fetchCartSummary()
    }

    override suspend fun removeItem(cartItemId: Int): Result<CartSummary> = executeCall {
        val productId = resolveProductId(cartItemId)
        apiService.removeCartItem(customerId, productId)
        fetchCartSummary()
    }

    private suspend fun fetchCartSummary(): CartSummary {
        val rawItems = apiService.getCart(customerId)
        updateItemMapping(rawItems)
        val productsById = runCatching { loadProducts() }
            .getOrDefault(emptyList())
            .associateBy { it.productId }

        val cartId = rawItems.firstOrNull()?.maGioHang?.toInt() ?: 0
        val domainItems = rawItems.map { dto ->
            dto.toDomain(productsById[dto.maSanPham])
        }
        return CartSummary(
            cartId = cartId,
            customerId = customerId.toInt(),
            items = domainItems
        )
    }

    private suspend fun resolveProductId(cartItemId: Int): Long {
        cartItemToProductId[cartItemId]?.let { return it }
        val rawItems = apiService.getCart(customerId)
        updateItemMapping(rawItems)
        return cartItemToProductId[cartItemId]
            ?: throw IllegalStateException("Không tìm thấy sản phẩm trong giỏ hàng.")
    }

    private fun updateItemMapping(rawItems: List<CartItemDto>) {
        cartItemToProductId.clear()
        rawItems.forEach { dto ->
            cartItemToProductId[dto.maChiTietGioHang.toInt()] = dto.maSanPham
        }
    }

    private suspend fun <T> executeCall(block: suspend () -> T): Result<T> = try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (t: Throwable) {
        Result.failure(IllegalStateException(NetworkErrorMapper.toUserMessage(t), t))
    }

    companion object {
        // TODO: verify with Backend Cart API & Auth session
        const val DEFAULT_CUSTOMER_ID = 1L
    }
}
