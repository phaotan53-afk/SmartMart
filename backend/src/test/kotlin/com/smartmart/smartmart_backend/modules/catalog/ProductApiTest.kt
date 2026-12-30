package com.smartmart.smartmart_backend.modules.catalog

import com.smartmart.smartmart_backend.common.controller.HealthController
import com.smartmart.smartmart_backend.config.JwtAuthenticationFilter
import com.smartmart.smartmart_backend.config.JwtTokenProvider
import com.smartmart.smartmart_backend.modules.catalog.controller.ProductController
import com.smartmart.smartmart_backend.modules.catalog.controller.ProductControllerNhan
import com.smartmart.smartmart_backend.modules.catalog.entity.Product
import com.smartmart.smartmart_backend.modules.catalog.entity.ProductNhan
import com.smartmart.smartmart_backend.modules.catalog.repository.ProductRepository
import com.smartmart.smartmart_backend.modules.catalog.repository.ProductRepositoryNhan
import com.smartmart.smartmart_backend.modules.catalog.service.ProductService
import com.smartmart.smartmart_backend.modules.catalog.service.ProductServiceNhan
import java.math.BigDecimal
import java.util.Optional
import org.junit.jupiter.api.Test
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

/**
 * Kiểm tra hợp đồng HTTP của hai nhóm API sản phẩm (SWA-35, SWA-17, SWA-36).
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Tấn Phao
 */
@WebMvcTest(controllers = [ProductController::class, ProductControllerNhan::class, HealthController::class])
@Import(ProductService::class, ProductServiceNhan::class)
@AutoConfigureMockMvc(addFilters = false)
class ProductApiTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean
    lateinit var productRepository: ProductRepository

    @MockitoBean
    lateinit var jwtTokenProvider: JwtTokenProvider

    @MockitoBean
    lateinit var jwtAuthenticationFilter: JwtAuthenticationFilter

    @MockitoBean
    lateinit var compatibilityRepository: ProductRepositoryNhan

    @Test
    fun a1GetProductsReturnsListWithFields() {
        val sampleProduct = Product(
            productId = 1L,
            categoryId = 1,
            sku = "TEST001",
            productName = "Nước suối 500ml",
            unit = "chai",
            price = BigDecimal("5000.00"),
            isActive = true
        )

        `when`(productRepository.findAllActive()).thenReturn(listOf(sampleProduct))

        mockMvc.perform(get("/api/products"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$[0].productId").value(1))
            .andExpect(jsonPath("$[0].productName").value("Nước suối 500ml"))
            .andExpect(jsonPath("$[0].price").exists())
            .andExpect(jsonPath("$[0].isActive").value(true))
    }

    @Test
    fun a2GetProductsEmptyReturnsEmptyArray() {
        `when`(productRepository.findAllActive()).thenReturn(emptyList())

        mockMvc.perform(get("/api/products"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$").isEmpty)
    }

    @Test
    fun a3GetProductsSqlFiltersActiveOnly() {
        `when`(productRepository.findAllActive()).thenReturn(emptyList())

        mockMvc.perform(get("/api/products"))
            .andExpect(status().isOk)

        verify(productRepository).findAllActive()
    }

    @Test
    fun a4HealthReturnsUp() {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("UP"))
    }

    @Test
    fun searchMapsAndroidQueryParametersAndImage() {
        val request = PageRequest.of(1, 8)
        val product = Product(productId = 7L, productName = "Cam", sku = "CAM")
        `when`(productRepository.searchAndFilter("Cam", 2, 10.0.toBigDecimal(), 40.0.toBigDecimal(), request))
            .thenReturn(PageImpl(listOf(product), request, 9))
        `when`(productRepository.findPrimaryImageUrlByProductId(7L)).thenReturn("cam.jpg")

        mockMvc.perform(
            get("/api/products/search")
                .param("tuKhoa", " Cam ")
                .param("maDanhMuc", "2")
                .param("giaToiThieu", "10")
                .param("giaToiDa", "40")
                .param("trang", "1")
                .param("kichThuoc", "8")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content[0].productId").value(7))
            .andExpect(jsonPath("$.content[0].imageUrl").value("cam.jpg"))
            .andExpect(jsonPath("$.number").value(1))
            .andExpect(jsonPath("$.totalPages").value(2))
            .andExpect(jsonPath("$.size").value(8))
    }

    @Test
    fun compatibilitySearchKeepsVietnameseFieldsAndPageArguments() {
        val request = PageRequest.of(0, 2)
        val product = ProductNhan(maSanPham = 7L, tenSanPham = "Cam")
        `when`(compatibilityRepository.timKiemVaLoc("Cam", null, 5.0.toBigDecimal(), 25.0.toBigDecimal(), request))
            .thenReturn(PageImpl(listOf(product), request, 1))

        mockMvc.perform(
            get("/api/nhan/products/search")
                .param("tuKhoa", "Cam")
                .param("giaMin", "5")
                .param("giaMax", "25")
                .param("page", "0")
                .param("size", "2")
        )
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.content[0].tenSanPham").value("Cam"))
            .andExpect(jsonPath("$.content[0].maSanPham").value(7))
            .andExpect(jsonPath("$.content[0].productId").doesNotExist())
            .andExpect(jsonPath("$.size").value(2))
    }

    @Test
    fun inactiveProductVisibilityDependsOnEndpoint() {
        val inactive = ProductNhan(maSanPham = 9L, tenSanPham = "Táo", isActive = false)
        `when`(compatibilityRepository.findById(9L)).thenReturn(Optional.of(inactive))

        mockMvc.perform(get("/api/products/9")).andExpect(status().isNotFound)
        verify(productRepository).findByProductIdAndIsActiveTrue(9L)
        mockMvc.perform(get("/api/nhan/products/9"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.tenSanPham").value("Táo"))
    }

    @Test
    fun invalidPagePreservesEachErrorResponse() {
        mockMvc.perform(get("/api/products/search").param("trang", "-1"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.message").value("Tham số phân trang không hợp lệ"))
        mockMvc.perform(get("/api/nhan/products/search").param("page", "-1"))
            .andExpect(status().isBadRequest)
            .andExpect { check(it.response.contentAsByteArray.isEmpty()) }
    }

    @Test
    fun invalidPriceRangeKeepsTheOriginalEnvelope() {
        mockMvc.perform(get("/api/products/search").param("giaToiThieu", "-1"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.message").value("Khoảng giá không hợp lệ"))
            .andExpect(jsonPath("$.success").doesNotExist())
        mockMvc.perform(get("/api/nhan/products/search").param("giaMin", "-1"))
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.success").value(false))
    }
}
