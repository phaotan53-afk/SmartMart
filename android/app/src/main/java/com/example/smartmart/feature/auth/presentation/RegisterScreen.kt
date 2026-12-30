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
 * Nhập thông tin tài khoản và xác nhận mật khẩu (SWA-9).
 *
 * @author Phạm Hồng Phong
 * @author Y Kyly Mlô
 * @author Nguyễn Tấn Phao
 */
@Composable
fun RegisterScreen(
    registerState: UiState<Boolean> = UiState.Idle,
    onRegister: (String, String, String, String, String) -> Unit,
    onNavigateToLogin: () -> Unit
) {
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    // Kiểm soát thời điểm hiển thị lỗi
    var submitted by remember { mutableStateOf(false) }
    var showServerMessage by remember { mutableStateOf(true) }

    val isLoading = registerState is UiState.Loading

    // KIỂM TRA DỮ LIỆU NHẬP

    val fullNameError = when {
        submitted && fullName.isBlank() ->
            "Vui lòng nhập họ và tên."

        else -> null
    }

    val emailError = when {
        submitted && email.isBlank() ->
            "Vui lòng nhập email."

        submitted &&
            !Patterns.EMAIL_ADDRESS.matcher(email.trim()).matches() ->
            "Email không hợp lệ."

        else -> null
    }

    val phoneError = when {
        submitted && phone.isBlank() ->
            "Vui lòng nhập số điện thoại."

        submitted && !phone.trim().matches(Regex("^0[0-9]{9}$")) ->
            "Số điện thoại phải gồm 10 chữ số và bắt đầu bằng số 0."

        else -> null
    }

    val passwordError = when {
        submitted && password.isBlank() ->
            "Vui lòng nhập mật khẩu."

        else -> null
    }

    val confirmPasswordError = when {
        submitted && confirmPassword.isBlank() ->
            "Vui lòng xác nhận mật khẩu."

        (submitted || confirmPassword.isNotEmpty()) &&
            password.trim() != confirmPassword.trim() ->
            "Mật khẩu xác nhận không khớp."

        else -> null
    }

    // GIAO DIỆN ĐĂNG KÝ

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Tạo tài khoản",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Đăng ký tài khoản SmartMart",
            style = MaterialTheme.typography.bodyMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        // HỌ VÀ TÊN

        OutlinedTextField(
            value = fullName,
            onValueChange = {
                fullName = it
                showServerMessage = false
            },
            label = { Text("Họ và tên") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !isLoading,
            isError = fullNameError != null,
            supportingText = if (fullNameError != null) {
                { Text(fullNameError) }
            } else {
                null
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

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

        Spacer(modifier = Modifier.height(12.dp))

        // SỐ ĐIỆN THOẠI

        OutlinedTextField(
            value = phone,
            onValueChange = {
                phone = it
                showServerMessage = false
            },
            label = { Text("Số điện thoại") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !isLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Phone
            ),
            isError = phoneError != null,
            supportingText = if (phoneError != null) {
                { Text(phoneError) }
            } else {
                null
            }
        )

        Spacer(modifier = Modifier.height(12.dp))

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

        Spacer(modifier = Modifier.height(12.dp))

        // XÁC NHẬN MẬT KHẨU

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                showServerMessage = false
            },
            label = { Text("Xác nhận mật khẩu") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            enabled = !isLoading,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password
            ),
            isError = confirmPasswordError != null,
            supportingText = if (confirmPasswordError != null) {
                { Text(confirmPasswordError) }
            } else {
                null
            }
        )

        Spacer(modifier = Modifier.height(16.dp))

        // THÔNG BÁO TỪ BACKEND

        if (showServerMessage) {
            when (registerState) {
                is UiState.Error -> {
                    Text(
                        text = registerState.message,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                is UiState.Success -> {
                    Text(
                        text = "Đăng ký thành công!",
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                else -> Unit
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // NÚT ĐĂNG KÝ

        Button(
            onClick = {
                submitted = true

                val isValid =
                    fullName.isNotBlank() &&
                        email.isNotBlank() &&
                        Patterns.EMAIL_ADDRESS
                            .matcher(email.trim()).matches() &&
                        phone.trim().matches(Regex("^0[0-9]{9}$")) &&
                        password.isNotBlank() &&
                        confirmPassword.isNotBlank() &&
                        password.trim() == confirmPassword.trim()

                if (!isValid) {
                    showServerMessage = false
                    return@Button
                }

                showServerMessage = true

                onRegister(
                    fullName.trim(),
                    email.trim(),
                    phone.trim(),
                    password,
                    confirmPassword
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
                Text("Đăng ký")
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // CHUYỂN SANG ĐĂNG NHẬP

        TextButton(
            onClick = onNavigateToLogin,
            modifier = Modifier.fillMaxWidth(),
            enabled = !isLoading
        ) {
            Text("Đã có tài khoản? Đăng nhập")
        }
    }
}
