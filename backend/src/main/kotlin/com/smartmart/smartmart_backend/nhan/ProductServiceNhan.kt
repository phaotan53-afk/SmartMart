
package com.smartmart.smartmart_backend.nhan

import java.math.BigDecimal
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service

@Service
class ProductServiceNhan(
    private val productRepository: ProductRepositoryNhan
) {
    fun timKiemSanPham(
        tuKhoa: String?,
        maDanhMuc: Int?,
        giaMin: BigDecimal?,
        giaMax: BigDecimal?,
        page: Int,
        size: Int
    ): Page<ProductNhan> {

        // Kiểm tra khoảng giá
        if (
            giaMin != null &&
            giaMax != null &&
            giaMin.compareTo(giaMax) > 0
        ) {
            throw IllegalArgumentException(
                "Giá tối thiểu không được lớn hơn giá tối đa"
            )
        }

        // Chuẩn hóa từ khóa tìm kiếm
        val tuKhoaChuanHoa = tuKhoa?.trim()?.ifEmpty { null }

        // Tạo phân trang
        val pageable = PageRequest.of(page, size)

        // Thực hiện tìm kiếm và lọc
        return productRepository.timKiemVaLoc(
            tuKhoaChuanHoa,
            maDanhMuc,
            giaMin,
            giaMax,
            pageable
        )
    }

    fun layChiTietSanPhamTheoId(maSanPham: Long?): ProductNhan? {
        if (maSanPham == null || maSanPham <= 0) {
            throw IllegalArgumentException(
                "Mã sản phẩm không hợp lệ"
            )
        }

        return productRepository.findById(maSanPham).orElse(null)
    }
}
