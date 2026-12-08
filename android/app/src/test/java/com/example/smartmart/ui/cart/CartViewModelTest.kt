package com.example.smartmart.ui.cart

import com.example.smartmart.data.repository.CartRepository
import com.example.smartmart.domain.cart.CartItem
import com.example.smartmart.domain.cart.CartSummary
import com.example.smartmart.domain.cart.CartUiState
import kotlinx.coroutines.Dispatchers
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CartViewModelTest {

    @Test
    fun loadCart_whenHasItems_emitsSuccessAndCalculatesTotal() {
        val vm = CartViewModel(
            repository = FakeCartRepository(listOf(sampleItem(1, 2, 10_000.0), sampleItem(2, 1, 25_000.0))),
            coroutineContext = Dispatchers.Unconfined
        )
        vm.loadCart()
        val state = vm.uiState.value as CartUiState.Success
        assertEquals(3, state.cart.totalQuantity)
        assertEquals(45_000.0, state.cart.totalAmount, 0.01)
    }

    @Test
    fun loadCart_whenEmpty_emitsEmptyState() {
        val vm = CartViewModel(
            repository = FakeCartRepository(emptyList()),
            coroutineContext = Dispatchers.Unconfined
        )
        vm.loadCart()
        assertEquals(CartUiState.Empty, vm.uiState.value)
    }

    @Test
    fun loadCart_whenRepositoryFails_emitsErrorState() {
        val vm = CartViewModel(
            repository = FakeCartRepository(shouldFail = true),
            coroutineContext = Dispatchers.Unconfined
        )
        vm.loadCart()
        assertTrue(vm.uiState.value is CartUiState.Error)
    }

    @Test
    fun addToCart_validQuantity_updatesCartAndMessage() {
        val vm = CartViewModel(
            repository = FakeCartRepository(emptyList()),
            coroutineContext = Dispatchers.Unconfined
        )
        vm.addToCart(productId = 101, quantity = 3)
        val state = vm.uiState.value as CartUiState.Success
        assertEquals(3, state.cart.totalQuantity)
        assertEquals("Đã thêm sản phẩm vào giỏ hàng.", vm.actionMessage.value)
    }

    @Test
    fun addToCart_nonPositiveQuantity_rejectsWithoutCallingRepo() {
        val vm = CartViewModel(
            repository = FakeCartRepository(emptyList()),
            coroutineContext = Dispatchers.Unconfined
        )
        vm.addToCart(productId = 101, quantity = 0)
        assertEquals("Số lượng phải lớn hơn 0.", vm.actionMessage.value)
    }

    @Test
    fun updateQuantity_validValue_updatesSubtotal() {
        val vm = CartViewModel(
            repository = FakeCartRepository(listOf(sampleItem(1, 2, 10_000.0, stock = 10))),
            coroutineContext = Dispatchers.Unconfined
        )
        vm.loadCart()
        vm.updateQuantity(cartItemId = 1, newQuantity = 4)
        val state = vm.uiState.value as CartUiState.Success
        assertEquals(4, state.cart.items.first().quantity)
        assertEquals(40_000.0, state.cart.totalAmount, 0.01)
    }

    @Test
    fun updateQuantity_belowOne_showsWarning() {
        val vm = CartViewModel(
            repository = FakeCartRepository(listOf(sampleItem(1, 1, 10_000.0))),
            coroutineContext = Dispatchers.Unconfined
        )
        vm.loadCart()
        vm.updateQuantity(cartItemId = 1, newQuantity = 0)
        assertTrue(vm.actionMessage.value!!.contains("tối thiểu là 1"))
    }

    @Test
    fun updateQuantity_exceedsStock_showsStockWarning() {
        val vm = CartViewModel(
            repository = FakeCartRepository(listOf(sampleItem(1, 2, 10_000.0, stock = 5))),
            coroutineContext = Dispatchers.Unconfined
        )
        vm.loadCart()
        vm.updateQuantity(cartItemId = 1, newQuantity = 6)
        assertEquals("Vượt quá số lượng tồn kho (5).", vm.actionMessage.value)
    }

    @Test
    fun removeItem_lastItem_transitionsToEmptyState() {
        val vm = CartViewModel(
            repository = FakeCartRepository(listOf(sampleItem(1, 1, 10_000.0))),
            coroutineContext = Dispatchers.Unconfined
        )
        vm.loadCart()
        vm.removeItem(cartItemId = 1)
        assertEquals(CartUiState.Empty, vm.uiState.value)
        assertEquals("Đã xóa sản phẩm khỏi giỏ hàng.", vm.actionMessage.value)
    }

    @Test
    fun clearActionMessage_resetsToNull() {
        val vm = CartViewModel(
            repository = FakeCartRepository(emptyList()),
            coroutineContext = Dispatchers.Unconfined
        )
        vm.addToCart(101, 0)
        vm.clearActionMessage()
        assertNull(vm.actionMessage.value)
    }

    private fun sampleItem(id: Int, qty: Int, price: Double, stock: Int = 10) = CartItem(
        cartItemId = id,
        productId = 100 + id,
        productName = "SP #$id",
        unitPrice = price,
        quantity = qty,
        stockQuantity = stock
    )

    private class FakeCartRepository(
        initialItems: List<CartItem> = emptyList(),
        private val shouldFail: Boolean = false
    ) : CartRepository {
        private val items = initialItems.toMutableList()
        override suspend fun getCart() = wrap { summary() }
        override suspend fun addToCart(productId: Int, quantity: Int) = wrap {
            items.add(CartItem(items.size + 1, productId, "SP #$productId", null, 10_000.0, quantity, 10))
            summary()
        }
        override suspend fun updateQuantity(cartItemId: Int, quantity: Int) = wrap {
            val idx = items.indexOfFirst { it.cartItemId == cartItemId }
            if (idx >= 0) items[idx] = items[idx].copy(quantity = quantity)
            summary()
        }
        override suspend fun removeItem(cartItemId: Int) = wrap {
            items.removeAll { it.cartItemId == cartItemId }
            summary()
        }
        private fun summary() = CartSummary(1, 1, items.toList())
        private fun <T> wrap(block: () -> T): Result<T> =
            if (shouldFail) Result.failure(IllegalStateException("Lỗi mạng")) else Result.success(block())
    }
}
