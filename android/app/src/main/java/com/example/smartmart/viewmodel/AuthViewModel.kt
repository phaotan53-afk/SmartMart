
package com.example.smartmart.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.local.TokenManager
import com.example.smartmart.model.LoginRequest
import com.example.smartmart.model.RegisterRequest
import com.example.smartmart.repository.AuthRepository
import com.example.smartmart.utils.ApiErrorHandler
import com.example.smartmart.utils.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class AuthViewModel(
    private val repository: AuthRepository,
    private val tokenManager: TokenManager
) : ViewModel() {

    private val _loginState =
        MutableStateFlow<UiState<Boolean>>(UiState.Idle)
    val loginState: StateFlow<UiState<Boolean>> = _loginState

    private val _registerState =
        MutableStateFlow<UiState<Boolean>>(UiState.Idle)
    val registerState: StateFlow<UiState<Boolean>> = _registerState

    private val _logoutState =
        MutableStateFlow<UiState<Boolean>>(UiState.Idle)
    val logoutState: StateFlow<UiState<Boolean>> = _logoutState

    // ==========================================
    // ĐĂNG NHẬP
    // ==========================================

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
                    tokenManager.saveToken(loginData.token)
                    _loginState.value = UiState.Success(true)
                } else {
                    _loginState.value =
                        UiState.Error(response.message)
                }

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

    // ==========================================
    // ĐĂNG KÝ
    // ==========================================

    fun register(
        fullName: String,
        email: String,
        phone: String,
        password: String,
        confirmPassword: String
    ) {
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

    // ==========================================
    // ĐĂNG XUẤT
    // ==========================================

    fun logout() {
        viewModelScope.launch {
            _logoutState.value = UiState.Loading

            try {
                val response = repository.logout()

                if (response.success) {
                    tokenManager.clearToken()
                    _logoutState.value = UiState.Success(true)
                } else {
                    _logoutState.value =
                        UiState.Error(response.message)
                }

            } catch (e: Exception) {
                _logoutState.value = UiState.Error(
                    ApiErrorHandler.getMessage(
                        e,
                        "Đăng xuất thất bại"
                    )
                )
            }
        }
    }

    // ==========================================
    // RESET TRẠNG THÁI
    // ==========================================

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
