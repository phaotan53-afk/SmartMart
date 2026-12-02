
package com.smartmart.smartmart_backend.nhan

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mockito.*
import org.mockito.junit.jupiter.MockitoExtension

@ExtendWith(MockitoExtension::class)
class CartGetTest {

    private lateinit var cartRepo: CartRepositoryNhan
    private lateinit var itemRepo: CartItemRepositoryNhan
    private lateinit var productRepo: ProductRepositoryNhan
    private lateinit var service: CartServiceNhan

    @BeforeEach
    fun setup() {
        cartRepo = mock(CartRepositoryNhan::class.java)
        itemRepo = mock(CartItemRepositoryNhan::class.java)
        productRepo = mock(ProductRepositoryNhan::class.java)
        service = CartServiceNhan(cartRepo, itemRepo, productRepo)
    }

    @Test
    fun `TC01 get cart with items`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHang(10L)).thenReturn(
            listOf(CartItemNhan(1L, 10L, 1L, 2))
        )
        assertEquals(1, service.xemGioHang(1L).size)
    }

    @Test
    fun `TC02 get empty cart when cart missing`() {
        `when`(cartRepo.findByMaKhachHang(2L)).thenReturn(null)
        assertTrue(service.xemGioHang(2L).isEmpty())
    }

    @Test
    fun `TC03 get cart with two items`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHang(10L)).thenReturn(
            listOf(CartItemNhan(1L, 10L, 1L, 1), CartItemNhan(2L, 10L, 2L, 3))
        )
        assertEquals(2, service.xemGioHang(1L).size)
    }

    @Test
    fun `TC04 get cart no items`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHang(10L)).thenReturn(emptyList())
        assertTrue(service.xemGioHang(1L).isEmpty())
    }

    @Test
    fun `TC05 cart with one item`() {
        `when`(cartRepo.findByMaKhachHang(5L)).thenReturn(CartNhan(15L, 5L))
        `when`(itemRepo.findByMaGioHang(15L)).thenReturn(
            listOf(CartItemNhan(1L, 15L, 9L, 1))
        )
        assertEquals(1, service.xemGioHang(5L).size)
    }

    @Test
    fun `TC06 cart with quantity`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHang(10L)).thenReturn(
            listOf(CartItemNhan(1L, 10L, 1L, 5))
        )
        assertEquals(5, service.xemGioHang(1L)[0].soLuong)
    }

    @Test
    fun `TC07 missing cart`() {
        `when`(cartRepo.findByMaKhachHang(7L)).thenReturn(null)
        assertEquals(0, service.xemGioHang(7L).size)
    }

    @Test
    fun `TC08 get another customer cart`() {
        `when`(cartRepo.findByMaKhachHang(8L)).thenReturn(CartNhan(18L, 8L))
        `when`(itemRepo.findByMaGioHang(18L)).thenReturn(emptyList())
        assertTrue(service.xemGioHang(8L).isEmpty())
    }

    @Test
    fun `TC09 cart multiple products`() {
        `when`(cartRepo.findByMaKhachHang(9L)).thenReturn(CartNhan(19L, 9L))
        `when`(itemRepo.findByMaGioHang(19L)).thenReturn(
            (1L..5L).map { CartItemNhan(it, 19L, it, 1) }
        )
        assertEquals(5, service.xemGioHang(9L).size)
    }

    @Test
    fun `TC10 cart many products`() {
        `when`(cartRepo.findByMaKhachHang(10L)).thenReturn(CartNhan(20L, 10L))
        `when`(itemRepo.findByMaGioHang(20L)).thenReturn(
            (1L..10L).map { CartItemNhan(it, 20L, it, 1) }
        )
        assertEquals(10, service.xemGioHang(10L).size)
    }

    @Test
    fun `TC11 customer id zero`() {
        `when`(cartRepo.findByMaKhachHang(0L)).thenReturn(null)
        assertTrue(service.xemGioHang(0L).isEmpty())
    }

    @Test
    fun `TC12 customer id negative`() {
        `when`(cartRepo.findByMaKhachHang(-1L)).thenReturn(null)
        assertTrue(service.xemGioHang(-1L).isEmpty())
    }

    @Test
    fun `TC13 customer id large`() {
        `when`(cartRepo.findByMaKhachHang(999999L)).thenReturn(null)
        assertTrue(service.xemGioHang(999999L).isEmpty())
    }

    @Test
    fun `TC14 cart with product id one`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHang(10L)).thenReturn(listOf(CartItemNhan(1L, 10L, 1L, 1)))
        assertEquals(1L, service.xemGioHang(1L)[0].maSanPham)
    }

    @Test
    fun `TC15 cart with product id large`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHang(10L)).thenReturn(listOf(CartItemNhan(1L, 10L, 999L, 1)))
        assertEquals(999L, service.xemGioHang(1L)[0].maSanPham)
    }

    @Test
    fun `TC16 empty list remains empty`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHang(10L)).thenReturn(emptyList())
        assertEquals(emptyList<CartItemNhan>(), service.xemGioHang(1L))
    }

    @Test
    fun `TC17 cart quantity ten`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHang(10L)).thenReturn(listOf(CartItemNhan(1L, 10L, 1L, 10)))
        assertEquals(10, service.xemGioHang(1L)[0].soLuong)
    }

    @Test
    fun `TC18 cart quantity hundred`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHang(10L)).thenReturn(listOf(CartItemNhan(1L, 10L, 1L, 100)))
        assertEquals(100, service.xemGioHang(1L)[0].soLuong)
    }

    @Test
    fun `TC19 multiple quantity items`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHang(10L)).thenReturn(
            listOf(CartItemNhan(1L, 10L, 1L, 2), CartItemNhan(2L, 10L, 2L, 4))
        )
        assertEquals(6, service.xemGioHang(1L).sumOf { it.soLuong })
    }

    @Test
    fun `TC20 cart belongs to customer`() {
        `when`(cartRepo.findByMaKhachHang(4L)).thenReturn(CartNhan(14L, 4L))
        `when`(itemRepo.findByMaGioHang(14L)).thenReturn(emptyList())
        assertTrue(service.xemGioHang(4L).isEmpty())
    }

    @Test
    fun `TC21 no cart for another customer`() {
        `when`(cartRepo.findByMaKhachHang(100L)).thenReturn(null)
        assertTrue(service.xemGioHang(100L).isEmpty())
    }

    @Test
    fun `TC22 item list returned`() {
        val items = listOf(CartItemNhan(1L, 10L, 1L, 1))
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHang(10L)).thenReturn(items)
        assertEquals(items, service.xemGioHang(1L))
    }

    @Test
    fun `TC23 item quantity zero returned from existing data`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHang(10L)).thenReturn(listOf(CartItemNhan(1L, 10L, 1L, 0)))
        assertEquals(0, service.xemGioHang(1L)[0].soLuong)
    }

    @Test
    fun `TC24 customer id max`() {
        `when`(cartRepo.findByMaKhachHang(Long.MAX_VALUE)).thenReturn(null)
        assertTrue(service.xemGioHang(Long.MAX_VALUE).isEmpty())
    }

    @Test
    fun `TC25 customer id min`() {
        `when`(cartRepo.findByMaKhachHang(Long.MIN_VALUE)).thenReturn(null)
        assertTrue(service.xemGioHang(Long.MIN_VALUE).isEmpty())
    }
}
