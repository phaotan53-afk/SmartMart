package com.example.smartmart.core.designsystem.component

import androidx.compose.foundation.layout.size
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val SmartGreen = Color(0xFF16A34A)

/**
 * Trở về màn hình trước từ thanh tiêu đề.
 *
 * @author Nguyễn Tấn Phao
 * @author Phạm Hồng Phong
 */
@Composable
fun SmartMartBackButton(onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp),
        colors = IconButtonDefaults.iconButtonColors(
            contentColor = SmartGreen
        )
    ) {
        // Dùng ký tự mũi tên để không cần
        // cài thêm thư viện Material Icons.
        androidx.compose.material3.Text(
            text = "←",
            color = SmartGreen,
            style = androidx.compose.material3.MaterialTheme
                .typography.headlineMedium
        )
    }
}
