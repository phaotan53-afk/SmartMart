
package com.smartmart.smartmart_backend.Service

import com.smartmart.smartmart_backend.Entity.CartItemNhan
import com.smartmart.smartmart_backend.Entity.CartNhan
import com.smartmart.smartmart_backend.Repository.CartItemRepositoryNhan
import com.smartmart.smartmart_backend.Repository.CartRepositoryNhan
import com.smartmart.smartmart_backend.nhan.ProductRepositoryNhan

import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

@Service
class CartServiceNhan(
    private val cartRepository: CartRepositoryNhan,
    private val cartItemRepository: CartItemRepositoryNhan,
    private val productRepository: ProductRepositoryNhan
) {

    // Lấy hoặc tạo giỏ hàng cho khách hàng
    private fun layHoacTaoGioHang(maKhachHang: Long): CartNhan {
        require(maKhachHang > 0) { "Mã khách hàng không hợp lệ" }

        return cartRepository.findByMaKhachHang(maKhachHang)
            ?: cartRepository.save(CartNhan(maKhachHang = maKhachHang))
    }

    // SWA-167: Thêm sản phẩm vào giỏ
    @Transactional
    fun themSanPham(
        maKhachHang: Long,
        maSanPham: Long,
        soLuong: Int
    ): CartItemNhan {
        require(soLuong > 0) { "Số lượng phải lớn hơn 0" }

        require(productRepository.existsById(maSanPham)) {
            "Sản phẩm không tồn tại"
        }

        val gioHang = layHoacTaoGioHang(maKhachHang)
        val idGioHang = gioHang.maGioHang!!

        val item = cartItemRepository.findByMaGioHangAndMaSanPham(
            idGioHang, maSanPham
        )

        if (item != null) {
            item.soLuong += soLuong
            return cartItemRepository.save(item)
        }

        return cartItemRepository.save(
            CartItemNhan(
                maGioHang = idGioHang,
                maSanPham = maSanPham,
                soLuong = soLuong
            )
        )
    }

    // SWA-170: Xem giỏ hàng
    fun xemGioHang(maKhachHang: Long): List<CartItemNhan> {
        val gioHang = cartRepository.findByMaKhachHang(maKhachHang)
            ?: return emptyList()

        return cartItemRepository.findByMaGioHang(gioHang.maGioHang!!)
    }

    // SWA-173: Cập nhật số lượng
    @Transactional
    fun capNhatSoLuong(
        maKhachHang: Long,
        maSanPham: Long,
        soLuong: Int
    ): CartItemNhan {
        require(soLuong > 0) { "Số lượng phải lớn hơn 0" }

        val gioHang = cartRepository.findByMaKhachHang(maKhachHang)
            ?: throw IllegalArgumentException("Giỏ hàng không tồn tại")

        val item = cartItemRepository.findByMaGioHangAndMaSanPham(
            gioHang.maGioHang!!, maSanPham
        ) ?: throw IllegalArgumentException("Sản phẩm không có trong giỏ")

        item.soLuong = soLuong
        return cartItemRepository.save(item)
    }

    // SWA-176: Xóa sản phẩm khỏi giỏ
    @Transactional
    fun xoaSanPham(maKhachHang: Long, maSanPham: Long) {
        val gioHang = cartRepository.findByMaKhachHang(maKhachHang)
            ?: throw IllegalArgumentException("Giỏ hàng không tồn tại")

        val item = cartItemRepository.findByMaGioHangAndMaSanPham(
            gioHang.maGioHang!!, maSanPham
        ) ?: throw IllegalArgumentException("Sản phẩm không có trong giỏ")

        cartItemRepository.delete(item)
    }
}
