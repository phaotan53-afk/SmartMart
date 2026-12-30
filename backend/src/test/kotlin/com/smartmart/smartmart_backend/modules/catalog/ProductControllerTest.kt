package com.smartmart.smartmart_backend.modules.catalog

import com.smartmart.smartmart_backend.modules.catalog.controller.ProductController
import com.smartmart.smartmart_backend.modules.catalog.service.ProductService
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import org.junit.jupiter.api.Test
import org.mockito.Mockito
import org.mockito.Mockito.mock

/**
 * Kiểm tra danh sách sản phẩm qua controller (SWA-35, SWA-143).
 *
 * @author Nguyễn Tấn Phao
 * @author Y Kyly Mlô
 */
class ProductControllerTest {

    private val productService = mock(ProductService::class.java)
    private val controller = ProductController(productService)

    @Test
    fun tc01ReturnAvailableProducts() {
        // Arrange: Giả lập dữ liệu từ ProductService
        val products = listOf(
            mapOf<String, Any>(
                "productId" to 1L,
                "productName" to "But bi"
            ),
            mapOf<String, Any>(
                "productId" to 2L,
                "productName" to "Vo hoc sinh"
            )
        )

        Mockito.`when`(productService.getAllProducts()).thenReturn(products)

        // Act: Gọi phương thức cần kiểm thử
        val result = controller.getAllProducts()

        // Assert: Kiểm tra kết quả
        assertEquals(2, result.size)
        assertEquals("But bi", result[0]["productName"])
        assertEquals("Vo hoc sinh", result[1]["productName"])

        Mockito.verify(productService).getAllProducts()
    }

    @Test
    fun tc02ReturnEmptyList() {
        // Arrange
        Mockito.`when`(productService.getAllProducts()).thenReturn(emptyList())

        // Act
        val result = controller.getAllProducts()

        // Assert
        assertTrue(result.isEmpty())
    }

    @Test
    fun tc03ReturnProductDetails() {
        // Arrange
        val products = listOf(
            mapOf<String, Any>(
                "productId" to 1L,
                "categoryId" to 2L,
                "sku" to "SP001",
                "productName" to "But bi",
                "description" to "But bi mau xanh",
                "unit" to "Cay",
                "price" to 5000.0,
                "isActive" to true
            )
        )

        Mockito.`when`(productService.getAllProducts()).thenReturn(products)

        // Act
        val result = controller.getAllProducts()

        // Assert
        assertEquals(1, result.size)
        assertEquals(1L, result[0]["productId"])
        assertEquals("SP001", result[0]["sku"])
        assertEquals("But bi", result[0]["productName"])
        assertEquals(5000.0, result[0]["price"])
        assertEquals(true, result[0]["isActive"])
    }

    @Test
    fun tc04HandleDatabaseError() {
        // Arrange
        Mockito.`when`(productService.getAllProducts()).thenThrow(
            org.springframework.dao.DataAccessResourceFailureException(
                "Khong the ket noi database"
            )
        )

        // Act & Assert
        kotlin.test.assertFailsWith<
            org.springframework.dao.DataAccessResourceFailureException
            > {
            controller.getAllProducts()
        }
    }
}
