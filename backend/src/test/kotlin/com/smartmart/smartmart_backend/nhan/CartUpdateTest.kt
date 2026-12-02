
package com.smartmart.smartmart_backend.nhan

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mockito.*
import org.mockito.junit.jupiter.MockitoExtension

@ExtendWith(MockitoExtension::class)
class CartUpdateTest {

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

    private fun prepare(item: CartItemNhan = CartItemNhan(1L, 10L, 1L, 2)) {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 1L)).thenReturn(item)
        `when`(itemRepo.save(item)).thenReturn(item)
    }

    @Test
    fun `TC01 update quantity successfully`() {
        val item = CartItemNhan(1L, 10L, 1L, 2)
        prepare(item)
        assertEquals(5, service.capNhatSoLuong(1L, 1L, 5).soLuong)
    }

    @Test
    fun `TC02 update quantity one`() {
        val item = CartItemNhan(1L, 10L, 1L, 2)
        prepare(item)
        assertEquals(1, service.capNhatSoLuong(1L, 1L, 1).soLuong)
    }

    @Test
    fun `TC03 update quantity zero`() {
        assertThrows<IllegalArgumentException> {
            service.capNhatSoLuong(1L, 1L, 0)
        }
    }

    @Test
    fun `TC04 update quantity negative`() {
        assertThrows<IllegalArgumentException> {
            service.capNhatSoLuong(1L, 1L, -1)
        }
    }

    @Test
    fun `TC05 cart missing`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(null)
        assertThrows<IllegalArgumentException> {
            service.capNhatSoLuong(1L, 1L, 3)
        }
    }

    @Test
    fun `TC06 item missing`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 1L)).thenReturn(null)
        assertThrows<IllegalArgumentException> {
            service.capNhatSoLuong(1L, 1L, 3)
        }
    }

    @Test
    fun `TC07 update quantity three`() {
        val item = CartItemNhan(1L, 10L, 1L, 2)
        prepare(item)
        assertEquals(3, service.capNhatSoLuong(1L, 1L, 3).soLuong)
    }

    @Test
    fun `TC08 update quantity ten`() {
        val item = CartItemNhan(1L, 10L, 1L, 2)
        prepare(item)
        assertEquals(10, service.capNhatSoLuong(1L, 1L, 10).soLuong)
    }

    @Test
    fun `TC09 update quantity hundred`() {
        val item = CartItemNhan(1L, 10L, 1L, 2)
        prepare(item)
        assertEquals(100, service.capNhatSoLuong(1L, 1L, 100).soLuong)
    }

    @Test
    fun `TC10 update quantity maximum`() {
        val item = CartItemNhan(1L, 10L, 1L, 2)
        prepare(item)
        assertEquals(Int.MAX_VALUE, service.capNhatSoLuong(1L, 1L, Int.MAX_VALUE).soLuong)
    }

    @Test
    fun `TC11 invalid customer`() {
        assertThrows<IllegalArgumentException> {
            service.capNhatSoLuong(0L, 1L, 2)
        }
    }

    @Test
    fun `TC12 negative customer`() {
        assertThrows<IllegalArgumentException> {
            service.capNhatSoLuong(-1L, 1L, 2)
        }
    }

    @Test
    fun `TC13 different product`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 2L)).thenReturn(null)
        assertThrows<IllegalArgumentException> {
            service.capNhatSoLuong(1L, 2L, 2)
        }
    }

    @Test
    fun `TC14 product id zero`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 0L)).thenReturn(null)
        assertThrows<IllegalArgumentException> {
            service.capNhatSoLuong(1L, 0L, 2)
        }
    }

    @Test
    fun `TC15 product id negative`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, -1L)).thenReturn(null)
        assertThrows<IllegalArgumentException> {
            service.capNhatSoLuong(1L, -1L, 2)
        }
    }

    @Test
    fun `TC16 update same quantity`() {
        val item = CartItemNhan(1L, 10L, 1L, 2)
        prepare(item)
        assertEquals(2, service.capNhatSoLuong(1L, 1L, 2).soLuong)
    }

    @Test
    fun `TC17 update from one to two`() {
        val item = CartItemNhan(1L, 10L, 1L, 1)
        prepare(item)
        assertEquals(2, service.capNhatSoLuong(1L, 1L, 2).soLuong)
    }

    @Test
    fun `TC18 update from ten to one`() {
        val item = CartItemNhan(1L, 10L, 1L, 10)
        prepare(item)
        assertEquals(1, service.capNhatSoLuong(1L, 1L, 1).soLuong)
    }

    @Test
    fun `TC19 update large quantity`() {
        val item = CartItemNhan(1L, 10L, 1L, 1)
        prepare(item)
        assertEquals(500, service.capNhatSoLuong(1L, 1L, 500).soLuong)
    }

    @Test
    fun `TC20 update negative ten`() {
        assertThrows<IllegalArgumentException> {
            service.capNhatSoLuong(1L, 1L, -10)
        }
    }

    @Test
    fun `TC21 update minimum integer`() {
        assertThrows<IllegalArgumentException> {
            service.capNhatSoLuong(1L, 1L, Int.MIN_VALUE)
        }
    }

    @Test
    fun `TC22 update with missing cart`() {
        `when`(cartRepo.findByMaKhachHang(99L)).thenReturn(null)
        assertThrows<IllegalArgumentException> {
            service.capNhatSoLuong(99L, 1L, 2)
        }
    }

    @Test
    fun `TC23 update with missing item`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 99L)).thenReturn(null)
        assertThrows<IllegalArgumentException> {
            service.capNhatSoLuong(1L, 99L, 2)
        }
    }

    @Test
    fun `TC24 update item quantity`() {
        val item = CartItemNhan(1L, 10L, 1L, 3)
        prepare(item)
        assertEquals(4, service.capNhatSoLuong(1L, 1L, 4).soLuong)
    }

    @Test
    fun `TC25 update quantity two`() {
        val item = CartItemNhan(1L, 10L, 1L, 1)
        prepare(item)
        assertEquals(2, service.capNhatSoLuong(1L, 1L, 2).soLuong)
    }
}
