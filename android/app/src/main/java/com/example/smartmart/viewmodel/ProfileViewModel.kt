
package com.example.smartmart.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.smartmart.model.UserProfile
import com.example.smartmart.repository.UserRepository
import com.example.smartmart.utils.ApiErrorHandler
import com.example.smartmart.utils.UiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

sealed class SessionValidationResult {
    object Valid : SessionValidationResult()
    object Unauthorized : SessionValidationResult()
    data class Failed(val message: String) : SessionValidationResult()
}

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
                    _profileState.value = UiState.Error(
                        response.message.ifBlank {
                            "Không thể tải thông tin cá nhân."
                        }
                    )
                }

            } catch (e: CancellationException) {
                throw e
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

    suspend fun validateSession(): SessionValidationResult {
        return try {
            val response = repository.getMyProfile()

            if (response.success && response.data != null) {
                SessionValidationResult.Valid
            } else {
                SessionValidationResult.Failed(
                    response.message.ifBlank {
                        "Không thể xác thực phiên đăng nhập."
                    }
                )
            }

        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            if (e.code() == 401) {
                SessionValidationResult.Unauthorized
            } else {
                SessionValidationResult.Failed(
                    ApiErrorHandler.getMessage(
                        e,
                        "Không thể xác thực phiên đăng nhập."
                    )
                )
            }
        } catch (e: Exception) {
            SessionValidationResult.Failed(
                ApiErrorHandler.getMessage(
                    e,
                    "Không thể xác thực phiên đăng nhập."
                )
            )
        }
    }

    fun resetProfileState() {
        _profileState.value = UiState.Idle
    }
}
