package com.example.smartmart.core.designsystem.component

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
 * Điều hướng giữa sản phẩm, giỏ hàng, đơn hàng và tài khoản khách hàng.
 *
 * @author Nguyễn Tấn Phao
 * @author Phạm Hồng Phong
 * @author Lê Tuấn Thành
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
        "\uD83D\uDED2" to "Giỏ hàng",
        "\uD83D\uDCE6" to "Đơn hàng",
        "\u2659" to "Tài khoản"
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
