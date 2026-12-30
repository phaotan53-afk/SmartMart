package com.example.smartmart.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val SmartGreen = Color(0xFF16A34A)
private val Background = Color(0xFFF8F9FA)
private val Border = Color(0xFFE5E7EB)
private val DarkText = Color(0xFF111827)
private val GrayText = Color(0xFF64748B)

/**
 * Chọn luồng khách hàng, kho hoặc quản trị đơn hàng.
 *
 * @author Nguyễn Tấn Phao
 * @author Phạm Hồng Phong
 * @author Lê Tuấn Thành
 */
@Composable
internal fun RoleSelectionScreen(
    onCustomerClick: () -> Unit,
    onWarehouseClick: () -> Unit,
    onAdminOrdersClick: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),

        horizontalAlignment = Alignment.CenterHorizontally,

        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .background(
                    Color(0xFFDCFCE7),
                    RoundedCornerShape(20.dp)
                ),

            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "\uD83D\uDED2",
                fontSize = 36.sp
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "SmartMart",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = SmartGreen
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = "Hệ thống quản lý siêu thị thông minh",
            fontSize = 13.sp,
            color = GrayText
        )

        Spacer(Modifier.height(32.dp))

        Text(
            text = "Chọn giao diện trải nghiệm",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Lựa chọn vai trò để trải nghiệm mua sắm hoặc quản trị",
            fontSize = 13.sp,
            color = GrayText
        )

        Spacer(Modifier.height(24.dp))

        DemoRoleCard(
            emoji = "\uD83D\uDECD\uFE0F",
            title = "Khách hàng",
            description = "Mua sắm, xem trạng thái và lịch sử đơn hàng",
            iconBackground = Color(0xFFEFF6FF),
            onClick = onCustomerClick
        )

        Spacer(Modifier.height(14.dp))

        DemoRoleCard(
            emoji = "\uD83C\uDFEC",
            title = "Quản lý kho",
            description = "Xem SKU, giá và trạng thái sản phẩm",
            iconBackground = Color(0xFFF0FDF4),
            onClick = onWarehouseClick
        )

        Spacer(Modifier.height(14.dp))

        DemoRoleCard(
            emoji = "\uD83D\uDCCB",
            title = "Quản trị đơn hàng",
            description = "Xem danh sách, xác nhận và hủy đơn hàng hệ thống",
            iconBackground = Color(0xFFFEF3C7),
            onClick = onAdminOrdersClick
        )

        Spacer(Modifier.height(28.dp))

        Text(
            text = "SMARTMART • SPRINT 3 ORDER TRACKING & ADMIN",
            fontSize = 10.sp,
            color = GrayText
        )
    }
}

@Composable
private fun DemoRoleCard(
    emoji: String,
    title: String,
    description: String,
    iconBackground: Color,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                Border,
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick),

        shape = RoundedCornerShape(16.dp),

        color = Color.White
    ) {
        Row(
            modifier = Modifier.padding(16.dp),

            verticalAlignment = Alignment.CenterVertically,

            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        iconBackground,
                        RoundedCornerShape(12.dp)
                    ),

                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = emoji,
                    fontSize = 26.sp
                )
            }

            Column(
                modifier = Modifier.weight(1f),

                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DarkText
                )

                Text(
                    text = description,
                    fontSize = 12.sp,
                    color = GrayText
                )
            }

            Text(
                text = "›",
                fontSize = 28.sp,
                color = Color(0xFF94A3B8)
            )
        }
    }
}
