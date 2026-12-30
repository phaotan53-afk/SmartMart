package com.example.smartmart.feature.profile.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.smartmart.core.common.UiState
import com.example.smartmart.feature.profile.domain.UserProfile

private val ProfileBrandGreen = Color(0xFF16A34A)

/**
 * Hiển thị thông tin tài khoản và các thao tác với hồ sơ (SWA-13).
 *
 * @author Phạm Hồng Phong
 * @author Lê Tuấn Thành
 * @author Nguyễn Tấn Phao
 */
@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile>,
    onLoadProfile: () -> Unit,
    onLogout: () -> Unit,
    onBackClick: () -> Unit = {},
    onCustomerOrdersClick: (() -> Unit)? = null,
    onAdminOrdersClick: (() -> Unit)? = null,
    onAddressesClick: (() -> Unit)? = null
) {
    LaunchedEffect(Unit) {
        onLoadProfile()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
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
                val profile = profileState.data

                ProfileInformation(profile = profile)

                Spacer(modifier = Modifier.height(20.dp))

                if (profile.role.equals("ADMIN", ignoreCase = true)) {
                    if (onAdminOrdersClick != null) {
                        Button(
                            onClick = onAdminOrdersClick,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ProfileBrandGreen
                            )
                        ) {
                            Text("Quản lý đơn hàng hệ thống")
                        }
                    }
                } else if (profile.role.equals("CUSTOMER", ignoreCase = true)) {
                    if (onCustomerOrdersClick != null) {
                        Button(
                            onClick = onCustomerOrdersClick,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ProfileBrandGreen
                            )
                        ) {
                            Text("Lịch sử mua hàng của tôi")
                        }
                    }

                    if (onAddressesClick != null) {
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = onAddressesClick,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Sổ địa chỉ")
                        }
                    }
                }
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
private fun ProfileItem(label: String, value: String) {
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
