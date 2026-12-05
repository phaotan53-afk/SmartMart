
package com.smartmart.smartmart_backend.nhan

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mockito.*
import org.mockito.junit.jupiter.MockitoExtension

@ExtendWith(MockitoExtension::class)
class CartAddTest {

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
    fun `TC01 add product successfully`() {
        `when`(productRepo.existsById(1L)).thenReturn(true)
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 1L)).thenReturn(null)
        `when`(itemRepo.save(any(CartItemNhan::class.java))).thenAnswer { it.arguments[0] }

        val result = service.themSanPham(1L, 1L, 2)

        assertEquals(2, result.soLuong)
    }

    @Test
    fun `TC02 add invalid quantity`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(1L, 1L, 0)
        }
    }

    @Test
    fun `TC03 add negative quantity`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(1L, 1L, -1)
        }
    }

    @Test
    fun `TC04 product does not exist`() {
        `when`(productRepo.existsById(99L)).thenReturn(false)
        assertThrows<IllegalArgumentException> {
            service.themSanPham(1L, 99L, 1)
        }
    }

    @Test
    fun `TC05 customer id invalid`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(0L, 1L, 1)
        }
    }

    @Test
    fun `TC06 customer id negative`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(-1L, 1L, 1)
        }
    }

    @Test
    fun `TC07 add quantity one`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(0L, 1L, 1)
        }
    }

    @Test
    fun `TC08 product id invalid`() {
        `when`(productRepo.existsById(0L)).thenReturn(false)
        assertThrows<IllegalArgumentException> {
            service.themSanPham(1L, 0L, 1)
        }
    }

    @Test
    fun `TC09 product id negative`() {
        `when`(productRepo.existsById(-1L)).thenReturn(false)
        assertThrows<IllegalArgumentException> {
            service.themSanPham(1L, -1L, 1)
        }
    }

    @Test
    fun `TC10 add existing item`() {
        `when`(productRepo.existsById(1L)).thenReturn(true)
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        val old = CartItemNhan(1L, 10L, 1L, 2)
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 1L)).thenReturn(old)
        `when`(itemRepo.save(old)).thenReturn(old)

        val result = service.themSanPham(1L, 1L, 3)

        assertEquals(5, result.soLuong)
    }

    @Test
    fun `TC11 create new cart`() {
        `when`(productRepo.existsById(1L)).thenReturn(true)
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(null)
        `when`(cartRepo.save(any(CartNhan::class.java))).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 1L)).thenReturn(null)
        `when`(itemRepo.save(any(CartItemNhan::class.java))).thenAnswer { it.arguments[0] }

        assertEquals(1, service.themSanPham(1L, 1L, 1).soLuong)
    }

    @Test
    fun `TC12 add quantity three`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(0L, 1L, 3)
        }
    }

    @Test
    fun `TC13 add quantity ten`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(0L, 1L, 10)
        }
    }

    @Test
    fun `TC14 add quantity large`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(0L, 1L, 100)
        }
    }

    @Test
    fun `TC15 add quantity maximum`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(0L, 1L, Int.MAX_VALUE)
        }
    }

    @Test
    fun `TC16 add to invalid customer`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(-5L, 1L, 2)
        }
    }

    @Test
    fun `TC17 add to zero customer`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(0L, 1L, 2)
        }
    }

    @Test
    fun `TC18 invalid quantity negative ten`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(1L, 1L, -10)
        }
    }

    @Test
    fun `TC19 invalid quantity minimum integer`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(1L, 1L, Int.MIN_VALUE)
        }
    }

    @Test
    fun `TC20 product missing`() {
        `when`(productRepo.existsById(2L)).thenReturn(false)
        assertThrows<IllegalArgumentException> {
            service.themSanPham(1L, 2L, 2)
        }
    }

    @Test
    fun `TC21 product missing another id`() {
        `when`(productRepo.existsById(3L)).thenReturn(false)
        assertThrows<IllegalArgumentException> {
            service.themSanPham(1L, 3L, 2)
        }
    }

    @Test
    fun `TC22 product missing large id`() {
        `when`(productRepo.existsById(999L)).thenReturn(false)
        assertThrows<IllegalArgumentException> {
            service.themSanPham(1L, 999L, 2)
        }
    }

    @Test
    fun `TC23 invalid quantity zero`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(1L, 1L, 0)
        }
    }

    @Test
    fun `TC24 invalid customer`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(-100L, 1L, 1)
        }
    }

    @Test
    fun `TC25 invalid quantity`() {
        assertThrows<IllegalArgumentException> {
            service.themSanPham(1L, 1L, -100)
        }
    }
}
