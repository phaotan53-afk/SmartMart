package com.example.smartmart.feature.catalog.presentation

import androidx.compose.ui.graphics.Color

/**
 * Chọn biểu tượng và màu nền khi sản phẩm chưa có ảnh (SWA-35).
 *
 * @author Nguyễn Tấn Phao
 * @author Phạm Hồng Phong
 */
fun getProductEmoji(productName: String): String {
    val name = productName.lowercase()

    return when {
        "sữa" in name || "sua" in name -> "\uD83E\uDD5B"
        "mì" in name || "mi " in name -> "\uD83C\uDF5C"
        "nước" in name || "nuoc" in name -> "\uD83D\uDCA7"
        "gạo" in name || "gao" in name -> "\uD83C\uDF5A"
        "bánh quy" in name -> "\uD83C\uDF6A"
        "bánh mì" in name -> "\uD83C\uDF5E"
        "trứng" in name -> "\uD83E\uDD5A"
        "dầu ăn" in name -> "\uD83E\uDED2"
        "đường" in name -> "\uD83C\uDF6C"
        "cà phê" in name -> "\u2615"
        "trà" in name -> "\uD83C\uDF75"
        "rau" in name -> "\uD83E\uDD6C"
        "thịt" in name -> "\uD83E\uDD69"
        "cá" in name -> "\uD83D\uDC1F"
        "táo" in name -> "\uD83C\uDF4E"
        "chuối" in name -> "\uD83C\uDF4C"
        else -> "\uD83D\uDECD\uFE0F"
    }
}

fun getProductIconBackground(productName: String): Color = when (getProductEmoji(productName)) {
    "\uD83E\uDD5B", "\uD83D\uDCA7" -> Color(0xFFEFF6FF)
    "\uD83C\uDF5C", "\uD83C\uDF5E" -> Color(0xFFFFF7ED)
    "\uD83C\uDF5A", "\uD83E\uDD6C" -> Color(0xFFF0FDF4)
    "\uD83C\uDF6A", "\uD83C\uDF6C" -> Color(0xFFFFFBEB)
    "\u2615", "\uD83C\uDF75" -> Color(0xFFFEF3C7)
    else -> Color(0xFFF3F4F6)
}
