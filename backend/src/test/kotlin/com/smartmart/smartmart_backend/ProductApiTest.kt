package com.smartmart.smartmart_backend

import com.smartmart.smartmart_backend.Controller.ProductController
import com.smartmart.smartmart_backend.Entity.Product
import com.smartmart.smartmart_backend.Repository.ProductRepository
import com.smartmart.smartmart_backend.Service.ProductService
import org.junit.jupiter.api.Test
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.context.TestPropertySource
import org.springframework.test.context.bean.override.mockito.MockitoBean
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status
import java.math.BigDecimal

@WebMvcTest(controllers = [ProductController::class, HealthController::class])
@TestPropertySource(properties = ["DB_USERNAME=test", "DB_PASSWORD=test"])
@Import(ProductService::class)
@org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc(addFilters = false)
class ProductApiTest {

    @Autowired
    lateinit var mockMvc: MockMvc

    @MockitoBean
    lateinit var productRepository: ProductRepository

    @MockitoBean
    lateinit var jwtTokenProvider: com.smartmart.smartmart_backend.Config.JwtTokenProvider

    @MockitoBean
    lateinit var jwtAuthenticationFilter: com.smartmart.smartmart_backend.Config.JwtAuthenticationFilter

    @Test
    fun A1_getProducts_returnsListWithFields() {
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
    fun A2_getProducts_empty_returnsEmptyArray() {
        `when`(productRepository.findAllActive()).thenReturn(emptyList())

        mockMvc.perform(get("/api/products"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$").isEmpty)
    }

    @Test
    fun A3_getProducts_sqlFiltersActiveOnly() {
        `when`(productRepository.findAllActive()).thenReturn(emptyList())

        mockMvc.perform(get("/api/products"))
            .andExpect(status().isOk)

        verify(productRepository).findAllActive()
    }

    @Test
    fun A4_health_returnsUp() {
        mockMvc.perform(get("/api/health"))
            .andExpect(status().isOk)
            .andExpect(jsonPath("$.status").value("UP"))
    }
}
