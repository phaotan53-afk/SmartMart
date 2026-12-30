package com.example.smartmart.core.common.formatter

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Hiển thị giá sản phẩm bằng đồng Việt Nam (SWA-35).
 *
 * @author Phạm Hồng Phong
 */
fun formatPrice(price: Double): String {
    val symbols = DecimalFormatSymbols(
        Locale.forLanguageTag("vi-VN")
    ).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }

    val formatter = DecimalFormat("#,##0", symbols)

    return "${formatter.format(price)} đ"
}
