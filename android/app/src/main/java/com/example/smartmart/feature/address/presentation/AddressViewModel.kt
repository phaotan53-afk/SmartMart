package com.example.smartmart.feature.address.presentation

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.feature.address.domain.AddressGateway
import com.example.smartmart.feature.address.domain.AddressRequest
import com.example.smartmart.feature.address.domain.AddressResponse
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Quản lý danh sách địa chỉ và trạng thái lưu biểu mẫu (SWA-24).
 *
 * @author Nguyễn Tấn Phao
 */
data class AddressUiState(
    val addresses: List<AddressResponse> = emptyList(),
    val loading: Boolean = false,
    val submitting: Boolean = false,
    val error: String? = null,
    val message: String? = null
)

class AddressViewModel(private val repository: AddressGateway) : ViewModel() {
    private val _state = MutableStateFlow(AddressUiState())
    val state: StateFlow<AddressUiState> = _state

    fun loadAddresses(clearFeedback: Boolean = true) {
        if (_state.value.loading) return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                loading = true,
                error = if (clearFeedback) null else _state.value.error,
                message = if (clearFeedback) null else _state.value.message
            )

            try {
                repository.getAddresses()
                    .onSuccess { addresses ->
                        _state.value = _state.value.copy(
                            addresses = addresses,
                            loading = false
                        )
                    }
                    .onFailure { exception ->
                        _state.value = _state.value.copy(
                            loading = false,
                            error = exception.message
                                ?: "Không thể tải danh sách địa chỉ."
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    loading = false,
                    error = e.message
                        ?: "Không thể tải danh sách địa chỉ."
                )
            }
        }
    }

    fun createAddress(request: AddressRequest) {
        if (_state.value.submitting) return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                submitting = true,
                error = null,
                message = null
            )

            try {
                repository.createAddress(request)
                    .onSuccess {
                        _state.value = _state.value.copy(
                            submitting = false,
                            message = "Thêm địa chỉ thành công."
                        )
                        loadAddresses(clearFeedback = false)
                    }
                    .onFailure { exception ->
                        _state.value = _state.value.copy(
                            submitting = false,
                            error = exception.message
                                ?: "Không thể thêm địa chỉ."
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    submitting = false,
                    error = e.message ?: "Không thể thêm địa chỉ."
                )
            }
        }
    }

    fun updateAddress(addressId: Long, request: AddressRequest) {
        if (_state.value.submitting) return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                submitting = true,
                error = null,
                message = null
            )

            try {
                repository.updateAddress(addressId, request)
                    .onSuccess {
                        _state.value = _state.value.copy(
                            submitting = false,
                            message = "Cập nhật địa chỉ thành công."
                        )
                        loadAddresses(clearFeedback = false)
                    }
                    .onFailure { exception ->
                        _state.value = _state.value.copy(
                            submitting = false,
                            error = exception.message
                                ?: "Không thể cập nhật địa chỉ."
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    submitting = false,
                    error = e.message
                        ?: "Không thể cập nhật địa chỉ."
                )
            }
        }
    }

    fun deleteAddress(addressId: Long) {
        if (_state.value.submitting) return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                submitting = true,
                error = null,
                message = null
            )

            try {
                repository.deleteAddress(addressId)
                    .onSuccess {
                        _state.value = _state.value.copy(
                            addresses = _state.value.addresses.filterNot {
                                it.addressId == addressId
                            },
                            submitting = false,
                            message = "Xóa địa chỉ thành công."
                        )
                    }
                    .onFailure { exception ->
                        _state.value = _state.value.copy(
                            submitting = false,
                            error = exception.message
                                ?: "Không thể xóa địa chỉ."
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    submitting = false,
                    error = e.message ?: "Không thể xóa địa chỉ."
                )
            }
        }
    }

    fun setDefaultAddress(addressId: Long) {
        if (_state.value.submitting) return

        viewModelScope.launch {
            _state.value = _state.value.copy(
                submitting = true,
                error = null,
                message = null
            )

            try {
                repository.setDefaultAddress(addressId)
                    .onSuccess {
                        _state.value = _state.value.copy(
                            submitting = false,
                            message = "Đã đặt địa chỉ mặc định."
                        )
                        loadAddresses(clearFeedback = false)
                    }
                    .onFailure { exception ->
                        _state.value = _state.value.copy(
                            submitting = false,
                            error = exception.message
                                ?: "Không thể đặt địa chỉ mặc định."
                        )
                    }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    submitting = false,
                    error = e.message
                        ?: "Không thể đặt địa chỉ mặc định."
                )
            }
        }
    }

    fun clearMessage() {
        _state.value = _state.value.copy(message = null)
    }

    fun clearError() {
        _state.value = _state.value.copy(error = null)
    }
}
