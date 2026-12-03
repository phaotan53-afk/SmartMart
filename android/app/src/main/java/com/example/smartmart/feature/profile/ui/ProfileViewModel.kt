package com.example.smartmart.feature.profile.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.core.state.UiState
import com.example.smartmart.feature.profile.data.UserProfile
import com.example.smartmart.feature.profile.data.UserRepository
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
                    e.message ?: "Không thể tải thông tin cá nhân"
                )
            }
        }
    }

    fun resetProfileState() {
        _profileState.value = UiState.Idle
    }
}
