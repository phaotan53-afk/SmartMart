package com.example.smartmart.feature.auth.presentation

import android.util.Patterns
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.smartmart.core.common.UiState

/**
 * Hiển thị biểu mẫu đăng nhập và lỗi xác thực (SWA-10).
 *
 * @author Phạm Hồng Phong
 */
@Composable
fun LoginScreen(
    loginState: UiState<Boolean> = UiState.Idle,
    onLogin: (String, String) -> Unit,
    onNavigateToRegister: () -> Unit
) {
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    // Kiểm soát thời điểm hiển thị lỗi
    var submitted by remember { mutableStateOf(false) }
    var showServerMessage by remember { mutableStateOf(true) }

    val isLoading = loginState is UiState.Loading

    // KIỂM TRA DỮ LIỆU NHẬP

    val emailError = when {
        submitted && email.isBlank() ->
            "Vui lòng nhập email."

        submitted &&
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
            "Email không hợp lệ."

        else -> null
    }

    val passwordError = when {
        submitted && password.isBlank() ->
            "Vui lòng nhập mật khẩu."

        else -> null
    }

    // GIAO DIỆN ĐĂNG NHẬP

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Đăng nhập",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text("Chào mừng bạn đến với SmartMart")

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = email,
            onValueChange = {
                email = it
                showServerMessage = false
            },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !isLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            isError = emailError != null,
            supportingText = if (emailError != null) {
                { Text(emailError) }
            } else {
                null
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // MẬT KHẨU

        OutlinedTextField(
            value = password,
            onValueChange = {
                password = it
                showServerMessage = false
            },
            label = { Text("Mật khẩu") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !isLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),
            isError = passwordError != null,
            supportingText = if (passwordError != null) {
                { Text(passwordError) }
            } else {
                null
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // THÔNG BÁO TỪ BACKEND

        if (showServerMessage) {
            when (loginState) {
                is UiState.Error -> {
                    Text(
                        text = loginState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                is UiState.Success -> {
                    Text(
                        text = "Đăng nhập thành công!",
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                else -> Unit
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // NÚT ĐĂNG NHẬP

        Button(
            onClick = {
                submitted = true

                val isValid =
                    email.isNotBlank() &&
                        Patterns.EMAIL_ADDRESS
                            .matcher(email.trim()).matches() &&
                        password.isNotBlank()

                if (!isValid) {
                    showServerMessage = false
                    return@Button
                }

                showServerMessage = true

                onLogin(
                    email.trim(),
                    password
                )
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        ) {
            if (isLoading) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            } else {
                Text("Đăng nhập")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // CHUYỂN SANG ĐĂNG KÝ

        TextButton(
            onClick = onNavigateToRegister,
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        ) {
            Text("Chưa có tài khoản? Đăng ký")
        }
    }
}
