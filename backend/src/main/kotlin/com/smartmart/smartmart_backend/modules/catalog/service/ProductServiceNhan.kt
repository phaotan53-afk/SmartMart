package com.smartmart.smartmart_backend.modules.catalog.service

import com.smartmart.smartmart_backend.modules.catalog.entity.ProductNhan
import com.smartmart.smartmart_backend.modules.catalog.repository.ProductRepositoryNhan
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageRequest
import org.springframework.stereotype.Service

/**
 * Kiểm tra khoảng giá, phân trang và mã sản phẩm cho API tương thích (SWA-17, SWA-36).
 *
 * @author Nguyễn Thanh Nhân
 * @author Nguyễn Tấn Phao
 */
@Service
class ProductServiceNhan(private val productRepository: ProductRepositoryNhan) {
    /** Nguyễn Thanh Nhân xử lý bộ lọc, Nguyễn Tấn Phao đồng bộ kiểu giá với SQL Server (SWA-17). */
    fun timKiemSanPham(
        tuKhoa: String?,
        maDanhMuc: Int?,
        giaMin: Double?,
        giaMax: Double?,
        page: Int,
        size: Int
    ): Page<ProductNhan> {
        if (page < 0 || size !in 1..100) {
            throw IllegalArgumentException("Tham số phân trang không hợp lệ")
        }

        if (
            (giaMin != null && (!giaMin.isFinite() || giaMin < 0)) ||
            (giaMax != null && (!giaMax.isFinite() || giaMax < 0)) ||
            (giaMin != null && giaMax != null && giaMin > giaMax)
        ) {
            throw IllegalArgumentException(
                "Giá tối thiểu không được lớn hơn giá tối đa hoặc khoảng giá không hợp lệ"
            )
        }

        val tuKhoaChuanHoa = tuKhoa?.trim()?.ifEmpty { null }
        val pageable = PageRequest.of(page, size)

        return productRepository.timKiemVaLoc(
            tuKhoaChuanHoa,
            maDanhMuc,
            giaMin?.toBigDecimal(),
            giaMax?.toBigDecimal(),
            pageable
        )
    }

    /** Nguyễn Thanh Nhân kiểm tra mã trước khi tra cứu sản phẩm (SWA-36). */
    fun layChiTietSanPhamTheoId(maSanPham: Long?): ProductNhan? {
        if (maSanPham == null || maSanPham <= 0) {
            throw IllegalArgumentException("Mã sản phẩm không hợp lệ")
        }

        return productRepository.findById(maSanPham).orElse(null)
    }
}
