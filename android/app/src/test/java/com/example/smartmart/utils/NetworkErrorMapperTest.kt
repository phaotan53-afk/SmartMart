package com.example.smartmart.utils

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

class NetworkErrorMapperTest {

    @Test
    fun unknownHost_returnsInternetMessage() {
        assertTrue(NetworkErrorMapper.toUserMessage(UnknownHostException()).contains("Internet"))
    }

    @Test
    fun connectException_returnsServerUnreachableMessage() {
        assertTrue(NetworkErrorMapper.toUserMessage(ConnectException()).contains("máy chủ"))
    }

    @Test
    fun socketTimeout_returnsTimeoutMessage() {
        assertTrue(NetworkErrorMapper.toUserMessage(SocketTimeoutException()).contains("quá thời gian chờ"))
    }

    @Test
    fun genericIoException_returnsNetworkMessage() {
        assertTrue(NetworkErrorMapper.toUserMessage(IOException("reset")).contains("đường truyền"))
    }

    @Test
    fun httpException404_returnsNotFoundMessage() {
        assertTrue(NetworkErrorMapper.toUserMessage(HttpException(404)).contains("Không tìm thấy"))
    }

    @Test
    fun httpException500_returnsServerErrorMessage() {
        assertTrue(NetworkErrorMapper.toUserMessage(HttpException(500)).contains("500"))
    }

    @Test
    fun runtimeExceptionWithMessage_preservesMessage() {
        assertTrue(NetworkErrorMapper.toUserMessage(IllegalStateException("Lỗi tùy chỉnh")).contains("Lỗi tùy chỉnh"))
    }

    @Test
    fun blankException_returnsFallbackMessage() {
        assertTrue(NetworkErrorMapper.toUserMessage(RuntimeException("")).contains("không xác định"))
    }
}
