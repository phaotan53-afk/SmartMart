package com.example.smartmart.domain.cart

data class CartItem(
    val cartItemId: Int,
    val productId: Int,
    val productName: String,
    val imageUrl: String? = null,
    val unitPrice: Double,
    val quantity: Int,
    val stockQuantity: Int
) {
    val subtotal: Double get() = unitPrice * quantity
}

data class CartSummary(
    val cartId: Int,
    val customerId: Int,
    val items: List<CartItem>
) {
    val totalQuantity: Int get() = items.sumOf { it.quantity }
    val totalAmount: Double get() = items.sumOf { it.subtotal }
}

sealed interface CartUiState {
    data object Loading : CartUiState
    data object Empty : CartUiState
    data class Success(
        val cart: CartSummary,
        val updatingItemIds: Set<Int> = emptySet()
    ) : CartUiState
    data class Error(val message: String) : CartUiState
}
