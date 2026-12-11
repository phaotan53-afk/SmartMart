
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

@Composable
fun CustomerBottomBar(
    onAccountClick: () -> Unit,
    onCartClick: () -> Unit = {},
    selectedIndex: Int = 0
) {
    val tabs = listOf(
        "⌂" to "Sản phẩm",
        "▦" to "Danh mục",
        "🛒" to "Giỏ hàng",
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
                        2 -> onCartClick()
                        3 -> onAccountClick()
                        else -> Unit
                    }
                },
                icon = {
                    Text(
                        text = tab.first,
                        fontSize = 23.sp,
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
