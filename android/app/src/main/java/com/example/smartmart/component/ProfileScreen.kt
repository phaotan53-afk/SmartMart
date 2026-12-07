
package com.example.smartmart.component

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.smartmart.utils.UiState
import com.example.smartmart.model.UserProfile

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile>,
    onLoadProfile: () -> Unit,
    onLogout: () -> Unit,
    onBackClick: () -> Unit = {}
) {
    LaunchedEffect(Unit) {
        onLoadProfile()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {

        // Quay về trang chủ, không đăng xuất
        TextButton(
            onClick = onBackClick,
            contentPadding = PaddingValues(0.dp)
        ) {
            Text("← Quay lại")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Thông tin cá nhân",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        when (profileState) {
            is UiState.Idle -> {
                Text("Đang chờ tải thông tin...")
            }

            is UiState.Loading -> {
                CircularProgressIndicator()
            }

            is UiState.Success -> {
                ProfileInformation(profile = profileState.data)
            }

            is UiState.Error -> {
                Text(
                    text = profileState.message,
                    color = MaterialTheme.colorScheme.error
                )

                Spacer(modifier = Modifier.height(12.dp))

                Button(onClick = onLoadProfile) {
                    Text("Thử lại")
                }
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = onLogout,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error
            )
        ) {
            Text("Đăng xuất")
        }
    }
}

@Composable
private fun ProfileInformation(profile: UserProfile) {
    Column(
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        ProfileItem("Mã người dùng", profile.userId.toString())
        ProfileItem("Họ và tên", profile.fullName)
        ProfileItem("Email", profile.email)
        ProfileItem("Số điện thoại", profile.phone)
        ProfileItem("Vai trò", profile.role)
    }
}

@Composable
private fun ProfileItem(
    label: String,
    value: String
) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.secondary
        )

        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
