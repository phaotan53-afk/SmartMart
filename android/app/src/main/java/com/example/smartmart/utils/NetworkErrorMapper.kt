package com.example.smartmart.utils

import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class HttpException(
    val code: Int,
    override val message: String? = null
) : RuntimeException(message)

object NetworkErrorMapper {

    private val httpStatusRegex = Regex("""HTTP\s+(\d{3})""")

    fun toUserMessage(throwable: Throwable): String {
        return when (throwable) {
            is UnknownHostException ->
                "Không có kết nối Internet. Vui lòng kiểm tra Wi-Fi hoặc dữ liệu di động rồi thử lại."
            is ConnectException ->
                "Không thể kết nối đến máy chủ SmartMart. Vui lòng kiểm tra hệ thống và thử lại."
            is SocketTimeoutException ->
                "Kết nối đến máy chủ quá thời gian chờ. Vui lòng thử lại."
            is HttpException -> mapHttpStatusCode(throwable.code)
            is IOException ->
                extractHttpStatusMessage(throwable.message)
                    ?: "Lỗi kết nối mạng. Vui lòng kiểm tra đường truyền và thử lại."
            else -> extractHttpStatusMessage(throwable.message)
                ?: throwable.message?.takeIf { it.isNotBlank() }
                ?: "Đã xảy ra lỗi không xác định. Vui lòng thử lại."
        }
    }

    private fun extractHttpStatusMessage(message: String?): String? {
        val statusCode = message
            ?.let { httpStatusRegex.find(it)?.groupValues?.getOrNull(1)?.toIntOrNull() }
            ?: return null
        return mapHttpStatusCode(statusCode)
    }

    private fun mapHttpStatusCode(code: Int): String {
        return when (code) {
            400 -> "Yêu cầu không hợp lệ."
            401 -> "Phiên đăng nhập đã hết hạn. Vui lòng đăng nhập lại."
            404 -> "Không tìm thấy dữ liệu yêu cầu."
            in 500..599 -> "Máy chủ đang gặp sự cố ($code). Vui lòng thử lại sau."
            else -> "Lỗi hệ thống (HTTP $code)."
        }
    }
}