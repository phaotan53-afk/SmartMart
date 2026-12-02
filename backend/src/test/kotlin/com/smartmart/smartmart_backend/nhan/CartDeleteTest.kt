
package com.smartmart.smartmart_backend.nhan

import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.Mockito.*
import org.mockito.junit.jupiter.MockitoExtension

@ExtendWith(MockitoExtension::class)
class CartDeleteTest {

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

    private fun prepare() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 1L))
            .thenReturn(CartItemNhan(1L, 10L, 1L, 2))
    }

    @Test
    fun `TC01 delete product successfully`() {
        prepare()
        assertDoesNotThrow { service.xoaSanPham(1L, 1L) }
        verify(itemRepo).delete(any(CartItemNhan::class.java))
    }

    @Test
    fun `TC02 cart does not exist`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(1L, 1L) }
    }

    @Test
    fun `TC03 item does not exist`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 1L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(1L, 1L) }
    }

    @Test
    fun `TC04 invalid customer`() {
        `when`(cartRepo.findByMaKhachHang(0L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(0L, 1L) }
    }

    @Test
    fun `TC05 negative customer`() {
        `when`(cartRepo.findByMaKhachHang(-1L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(-1L, 1L) }
    }

    @Test
    fun `TC06 invalid product`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 0L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(1L, 0L) }
    }

    @Test
    fun `TC07 negative product`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, -1L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(1L, -1L) }
    }

    @Test
    fun `TC08 delete another product`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 2L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(1L, 2L) }
    }

    @Test
    fun `TC09 customer cart missing`() {
        `when`(cartRepo.findByMaKhachHang(9L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(9L, 1L) }
    }

    @Test
    fun `TC10 product missing`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 99L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(1L, 99L) }
    }

    @Test
    fun `TC11 delete with large customer`() {
        `when`(cartRepo.findByMaKhachHang(999L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(999L, 1L) }
    }

    @Test
    fun `TC12 delete with large product`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 999L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(1L, 999L) }
    }

    @Test
    fun `TC13 delete item in customer cart`() {
        prepare()
        service.xoaSanPham(1L, 1L)
        verify(itemRepo, times(1)).delete(any(CartItemNhan::class.java))
    }

    @Test
    fun `TC14 delete does not delete cart`() {
        prepare()
        service.xoaSanPham(1L, 1L)
        verify(cartRepo, never()).delete(any(CartNhan::class.java))
    }

    @Test
    fun `TC15 delete only once`() {
        prepare()
        service.xoaSanPham(1L, 1L)
        verify(itemRepo, times(1)).delete(any(CartItemNhan::class.java))
    }

    @Test
    fun `TC16 delete with customer id zero`() {
        `when`(cartRepo.findByMaKhachHang(0L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(0L, 1L) }
    }

    @Test
    fun `TC17 delete with product id zero`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, 0L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(1L, 0L) }
    }

    @Test
    fun `TC18 delete with negative customer`() {
        `when`(cartRepo.findByMaKhachHang(-5L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(-5L, 1L) }
    }

    @Test
    fun `TC19 delete with negative product`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, -5L)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(1L, -5L) }
    }

    @Test
    fun `TC20 delete with max customer`() {
        `when`(cartRepo.findByMaKhachHang(Long.MAX_VALUE)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(Long.MAX_VALUE, 1L) }
    }

    @Test
    fun `TC21 delete with max product`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, Long.MAX_VALUE)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(1L, Long.MAX_VALUE) }
    }

    @Test
    fun `TC22 delete with min customer`() {
        `when`(cartRepo.findByMaKhachHang(Long.MIN_VALUE)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(Long.MIN_VALUE, 1L) }
    }

    @Test
    fun `TC23 delete with min product`() {
        `when`(cartRepo.findByMaKhachHang(1L)).thenReturn(CartNhan(10L, 1L))
        `when`(itemRepo.findByMaGioHangAndMaSanPham(10L, Long.MIN_VALUE)).thenReturn(null)
        assertThrows<IllegalArgumentException> { service.xoaSanPham(1L, Long.MIN_VALUE) }
    }

    @Test
    fun `TC24 delete item does not delete other customer cart`() {
        prepare()
        service.xoaSanPham(1L, 1L)
        verify(itemRepo).findByMaGioHangAndMaSanPham(10L, 1L)
    }

    @Test
    fun `TC25 delete item does not call product repository`() {
        prepare()
        service.xoaSanPham(1L, 1L)
        verifyNoInteractions(productRepo)
    }
}
