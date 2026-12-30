package com.example.smartmart.feature.auth.presentation

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.core.common.UiState
import com.example.smartmart.core.local.TokenManager
import com.example.smartmart.core.network.ApiErrorHandler
import com.example.smartmart.feature.auth.domain.AuthGateway
import com.example.smartmart.feature.auth.domain.LoginRequest
import com.example.smartmart.feature.auth.domain.RegisterRequest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Kiểm tra dữ liệu đăng ký và điều khiển phiên đăng nhập (SWA-9, SWA-10, SWA-11).
 *
 * @author Phạm Hồng Phong
 * @author Nguyễn Tấn Phao
 */
class AuthViewModel(private val repository: AuthGateway, private val tokenManager: TokenManager) : ViewModel() {
    private val _loginState =
        MutableStateFlow<UiState<Boolean>>(UiState.Idle)
    val loginState: StateFlow<UiState<Boolean>> = _loginState

    private val _registerState =
        MutableStateFlow<UiState<Boolean>>(UiState.Idle)
    val registerState: StateFlow<UiState<Boolean>> = _registerState

    private val _logoutState =
        MutableStateFlow<UiState<Boolean>>(UiState.Idle)
    val logoutState: StateFlow<UiState<Boolean>> = _logoutState

    // ĐĂNG NHẬP

    fun login(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _loginState.value =
                UiState.Error("Vui lòng nhập đầy đủ thông tin")
            return
        }

        viewModelScope.launch {
            _loginState.value = UiState.Loading

            try {
                val response = repository.login(
                    LoginRequest(
                        email = email.trim(),
                        password = password
                    )
                )

                val loginData = response.data

                if (response.success && loginData != null) {
                    if (loginData.token.isBlank()) {
                        _loginState.value = UiState.Error(
                            "Máy chủ không trả về token đăng nhập hợp lệ."
                        )
                        return@launch
                    }

                    tokenManager.saveToken(loginData.token)
                    _loginState.value = UiState.Success(true)
                } else {
                    _loginState.value =
                        UiState.Error(response.message)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _loginState.value = UiState.Error(
                    ApiErrorHandler.getMessage(
                        e,
                        "Đăng nhập thất bại"
                    )
                )
            }
        }
    }

    // ĐĂNG KÝ

    fun register(fullName: String, email: String, phone: String, password: String, confirmPassword: String) {
        if (
            fullName.isBlank() ||
            email.isBlank() ||
            phone.isBlank() ||
            password.isBlank() ||
            confirmPassword.isBlank()
        ) {
            _registerState.value =
                UiState.Error("Vui lòng nhập đầy đủ thông tin")
            return
        }

        viewModelScope.launch {
            _registerState.value = UiState.Loading

            try {
                val response = repository.register(
                    RegisterRequest(
                        fullName = fullName.trim(),
                        email = email.trim(),
                        phone = phone.trim(),
                        password = password,
                        confirmPassword = confirmPassword
                    )
                )

                if (response.success && response.data != null) {
                    _registerState.value = UiState.Success(true)
                } else {
                    _registerState.value =
                        UiState.Error(response.message)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _registerState.value = UiState.Error(
                    ApiErrorHandler.getMessage(
                        e,
                        "Đăng ký thất bại"
                    )
                )
            }
        }
    }

    // ĐĂNG XUẤT

    fun logout() {
        viewModelScope.launch {
            _logoutState.value = UiState.Loading

            // Gọi API logout để thông báo cho Backend.
            // API hiện tại chưa thực hiện thu hồi JWT phía máy chủ.
            try {
                val response = repository.logout()

                if (!response.success) {
                    Log.w(
                        "AuthViewModel",
                        "Backend logout không thành công: ${response.message}"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(
                    "AuthViewModel",
                    "Không thể gọi API logout; vẫn tiếp tục đăng xuất cục bộ.",
                    e
                )
            }

            // Luôn xóa JWT cục bộ, kể cả khi API logout thất bại.
            try {
                tokenManager.clearToken()
                _logoutState.value = UiState.Success(true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _logoutState.value = UiState.Error(
                    ApiErrorHandler.getMessage(
                        e,
                        "Không thể xóa thông tin đăng nhập trên thiết bị"
                    )
                )
            }
        }
    }

    // RESET TRẠNG THÁI

    fun resetLoginState() {
        _loginState.value = UiState.Idle
    }

    fun resetRegisterState() {
        _registerState.value = UiState.Idle
    }

    fun resetLogoutState() {
        _logoutState.value = UiState.Idle
    }
}
