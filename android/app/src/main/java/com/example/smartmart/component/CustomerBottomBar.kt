package com.example.smartmart.component

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val SmartGreen = Color(0xFF16A34A)
private val Gray = Color(0xFF94A3B8)

/**
 * Thanh điều hướng dưới cùng dành cho Khách hàng.
 *
 * Bổ sung trong Sprint 3 (Thành - SWA-29, SWA-31, SWA-32):
 * - Thêm tab "Đơn hàng" (chỉ số 3) giúp khách hàng mở nhanh Lịch sử & Theo dõi đơn hàng từ mọi màn hình.
 * - Giữ nguyên tham số mặc định cho `onOrdersClick` và `onHomeClick` để tương thích ngược 100%
 *   với các màn hình Giỏ hàng / Checkout của các thành viên khác (chỉ số `selectedIndex = 2` vẫn là Giỏ hàng).
 */
@Composable
fun CustomerBottomBar(
    onAccountClick: () -> Unit,
    onCartClick: () -> Unit = {},
    onOrdersClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    selectedIndex: Int = 0
) {
    val tabs = listOf(
        "⌂" to "Sản phẩm",
        "▦" to "Danh mục",
        "🛒" to "Giỏ hàng",
        "📦" to "Đơn hàng",
        "♙" to "Tài khoản"
    )

    NavigationBar(
        modifier = Modifier.fillMaxWidth(),
        containerColor = Color.White
    ) {
        tabs.forEachIndexed { index, tab ->
            NavigationBarItem(
                selected = index == selectedIndex,
                onClick = {
                    when (index) {
                        0, 1 -> onHomeClick()
                        2 -> onCartClick()
                        3 -> onOrdersClick()
                        4 -> onAccountClick()
                    }
                },
                icon = {
                    Text(
                        text = tab.first,
                        fontSize = 22.sp,
                        color = if (index == selectedIndex) {
                            SmartGreen
                        } else {
                            Gray
                        }
                    )
                },
                label = {
                    Text(
                        text = tab.second,
                        fontSize = 10.sp,
                        fontWeight = if (index == selectedIndex) {
                            FontWeight.SemiBold
                        } else {
                            FontWeight.Normal
                        }
                    )
                }
            )
        }
    }
}
