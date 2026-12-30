package com.example.smartmart.core.common

/**
 * Biểu diễn trạng thái chờ, tải, thành công và lỗi của một thao tác bất đồng bộ.
 *
 * @author Phạm Hồng Phong
 */
sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>

    data object Loading : UiState<Nothing>

    data class Success<T>(val data: T) : UiState<T>

    data class Error(val message: String) : UiState<Nothing>
}
