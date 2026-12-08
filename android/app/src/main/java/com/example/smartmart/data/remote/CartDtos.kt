package com.example.smartmart.data.remote

import com.example.smartmart.data.model.Product
import com.example.smartmart.domain.cart.CartItem
import com.example.smartmart.domain.cart.CartSummary
import org.json.JSONArray
import org.json.JSONObject

data class CartApiResponse<T>(
    val success: Boolean,
    val message: String? = null,
    val data: T? = null
)

data class CartDto(
    val cartId: Int,
    val customerId: Int,
    val items: List<CartItemDto> = emptyList()
)

// Khớp với entity CartItemNhan từ Backend /api/nhan/cart
data class CartItemDto(
    val maChiTietGioHang: Long,
    val maGioHang: Long,
    val maSanPham: Long,
    val soLuong: Int,
    val addedAt: String? = null,
    val productName: String? = null,
    val imageUrl: String? = null,
    val unitPrice: Double? = null,
    val stockQuantity: Int = Int.MAX_VALUE
)

data class AddToCartRequest(val productId: Int, val quantity: Int)
data class UpdateCartQuantityRequest(val quantity: Int)

fun CartDto.toDomain(): CartSummary = CartSummary(
    cartId = cartId,
    customerId = customerId,
    items = items.map { it.toDomain() }
)

fun CartItemDto.toDomain(product: Product? = null): CartItem = CartItem(
    cartItemId = maChiTietGioHang.toInt(),
    productId = maSanPham.toInt(),
    productName = product?.productName ?: productName ?: "Sản phẩm #$maSanPham",
    imageUrl = imageUrl,
    unitPrice = product?.price ?: unitPrice ?: 0.0,
    quantity = soLuong,
    stockQuantity = stockQuantity
)

object CartJsonParser {
    fun parseCartItem(item: JSONObject): CartItemDto {
        return CartItemDto(
            maChiTietGioHang = item.optLong("maChiTietGioHang", item.optLong("cartItemId", 0L)),
            maGioHang = item.optLong("maGioHang", item.optLong("cartId", 0L)),
            maSanPham = item.optLong("maSanPham", item.optLong("productId", 0L)),
            soLuong = item.optInt("soLuong", item.optInt("quantity", 1)),
            addedAt = item.optString("addedAt", "").takeIf { it.isNotBlank() },
            productName = item.optString("productName", "").takeIf { it.isNotBlank() },
            imageUrl = item.optString("imageUrl", "").takeIf { it.isNotBlank() },
            unitPrice = if (item.has("unitPrice") && !item.isNull("unitPrice")) {
                item.optDouble("unitPrice")
            } else {
                null
            },
            stockQuantity = item.optInt("stockQuantity", Int.MAX_VALUE)
        )
    }

    fun parseCartItems(jsonArray: JSONArray): List<CartItemDto> {
        return List(jsonArray.length()) { index ->
            parseCartItem(jsonArray.getJSONObject(index))
        }
    }
}
