
package com.example.smartmart.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.model.UserProfile
import com.example.smartmart.repository.UserRepository
import com.example.smartmart.utils.ApiErrorHandler
import com.example.smartmart.utils.UiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ProfileViewModel(
    private val repository: UserRepository
) : ViewModel() {

    private val _profileState =
        MutableStateFlow<UiState<UserProfile>>(UiState.Idle)

    val profileState: StateFlow<UiState<UserProfile>> =
        _profileState

    // ==========================================
    // TẢI THÔNG TIN CÁ NHÂN
    // ==========================================

    fun loadProfile() {
        viewModelScope.launch {
            _profileState.value = UiState.Loading

            try {
                val response = repository.getMyProfile()

                if (response.success && response.data != null) {
                    _profileState.value =
                        UiState.Success(response.data)
                } else {
                    _profileState.value =
                        UiState.Error(response.message)
                }

            } catch (e: Exception) {
                _profileState.value = UiState.Error(
                    ApiErrorHandler.getMessage(
                        e,
                        "Không thể tải thông tin cá nhân"
                    )
                )
            }
        }
    }

    // ==========================================
    // RESET TRẠNG THÁI
    // ==========================================

    fun resetProfileState() {
        _profileState.value = UiState.Idle
    }
}
