package com.example.smartmart.ui.cart

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.data.repository.CartRepository
import com.example.smartmart.data.repository.CartRepositoryImpl
import com.example.smartmart.domain.cart.CartSummary
import com.example.smartmart.domain.cart.CartUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.coroutines.CoroutineContext
import kotlin.coroutines.EmptyCoroutineContext

class CartViewModel(
    private val repository: CartRepository = CartRepositoryImpl(),
    private val coroutineContext: CoroutineContext = EmptyCoroutineContext
) : ViewModel() {

    private val _uiState = MutableStateFlow<CartUiState>(CartUiState.Loading)
    val uiState: StateFlow<CartUiState> = _uiState.asStateFlow()

    private val _isAddingToCart = MutableStateFlow(false)
    val isAddingToCart: StateFlow<Boolean> = _isAddingToCart.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    fun loadCart() {
        viewModelScope.launch(coroutineContext) {
            _uiState.value = CartUiState.Loading
            repository.getCart()
                .onSuccess { cart -> _uiState.value = cart.toUiState() }
                .onFailure { error ->
                    _uiState.value = CartUiState.Error(
                        error.message ?: "Đã xảy ra lỗi khi tải giỏ hàng."
                    )
                }
        }
    }

    fun addToCart(productId: Int, quantity: Int = 1) {
        if (quantity <= 0) {
            _actionMessage.value = "Số lượng phải lớn hơn 0."
            return
        }
        viewModelScope.launch(coroutineContext) {
            _isAddingToCart.value = true
            repository.addToCart(productId, quantity)
                .onSuccess { updatedCart ->
                    _uiState.value = updatedCart.toUiState()
                    _actionMessage.value = "Đã thêm sản phẩm vào giỏ hàng."
                }
                .onFailure { error ->
                    _actionMessage.value = error.message ?: "Không thể thêm vào giỏ hàng."
                }
            _isAddingToCart.value = false
        }
    }

    fun updateQuantity(cartItemId: Int, newQuantity: Int) {
        val currentState = _uiState.value as? CartUiState.Success ?: return
        val targetItem = currentState.cart.items.firstOrNull { it.cartItemId == cartItemId } ?: return

        if (newQuantity < 1) {
            _actionMessage.value = "Số lượng tối thiểu là 1. Hãy dùng nút xóa nếu muốn bỏ sản phẩm."
            return
        }
        if (newQuantity > targetItem.stockQuantity) {
            _actionMessage.value = "Vượt quá số lượng tồn kho (${targetItem.stockQuantity})."
            return
        }

        setItemUpdating(cartItemId, isUpdating = true)
        viewModelScope.launch(coroutineContext) {
            repository.updateQuantity(cartItemId, newQuantity)
                .onSuccess { updatedCart -> _uiState.value = updatedCart.toUiState() }
                .onFailure { error ->
                    setItemUpdating(cartItemId, isUpdating = false)
                    _actionMessage.value = error.message ?: "Cập nhật số lượng thất bại."
                }
        }
    }

    fun removeItem(cartItemId: Int) {
        if (_uiState.value !is CartUiState.Success) return
        setItemUpdating(cartItemId, isUpdating = true)
        viewModelScope.launch(coroutineContext) {
            repository.removeItem(cartItemId)
                .onSuccess { updatedCart ->
                    _uiState.value = updatedCart.toUiState()
                    _actionMessage.value = "Đã xóa sản phẩm khỏi giỏ hàng."
                }
                .onFailure { error ->
                    setItemUpdating(cartItemId, isUpdating = false)
                    _actionMessage.value = error.message ?: "Xóa sản phẩm thất bại."
                }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    private fun setItemUpdating(cartItemId: Int, isUpdating: Boolean) {
        val current = _uiState.value as? CartUiState.Success ?: return
        val updatedSet = if (isUpdating) {
            current.updatingItemIds + cartItemId
        } else {
            current.updatingItemIds - cartItemId
        }
        _uiState.value = current.copy(updatingItemIds = updatedSet)
    }

    private fun CartSummary.toUiState(): CartUiState =
        if (items.isEmpty()) CartUiState.Empty else CartUiState.Success(cart = this)
}
