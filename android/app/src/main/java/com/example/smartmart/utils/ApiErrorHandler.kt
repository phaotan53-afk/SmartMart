
package com.example.smartmart.utils

import com.example.smartmart.model.ApiResponse
import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.CancellationException

object ApiErrorHandler {

    private val gson = Gson()

    fun getMessage(
        exception: Exception,
        defaultMessage: String
    ): String {

        return when (exception) {

            is CancellationException -> throw exception

            is HttpException -> {
                parseHttpError(exception, defaultMessage)
            }

            is SocketTimeoutException -> {
                "Kết nối quá thời gian. Vui lòng thử lại."
            }

            is IOException -> {
                "Không thể kết nối máy chủ. Vui lòng kiểm tra mạng."
            }

            else -> defaultMessage
        }
    }

    private fun parseHttpError(
        exception: HttpException,
        defaultMessage: String
    ): String {

        // Không hiển thị lỗi nội bộ máy chủ.
        if (exception.code() in 500..599) {
            return "Máy chủ đang gặp sự cố. Vui lòng thử lại sau."
        }

        val message = try {
            val errorJson = exception.response()
                ?.errorBody()
                ?.string()

            gson.fromJson(
                errorJson,
                ApiResponse::class.java
            )?.message

        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }

        if (!message.isNullOrBlank()) {
            return message.trim()
        }

        return when (exception.code()) {
            400 -> defaultMessage
            401 -> "Thông tin xác thực không hợp lệ hoặc phiên đăng nhập đã hết hạn."
            403 -> "Bạn không có quyền thực hiện thao tác này."
            404 -> "Không tìm thấy dữ liệu."
            429 -> "Bạn thao tác quá nhiều. Vui lòng thử lại sau."
            else -> defaultMessage
        }
    }
}
