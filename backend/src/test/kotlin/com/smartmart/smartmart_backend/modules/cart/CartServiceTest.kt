package com.smartmart.smartmart_backend.modules.cart

import com.smartmart.smartmart_backend.modules.cart.dto.CartItemRequest
import com.smartmart.smartmart_backend.modules.cart.dto.UpdateCartItemRequest
import com.smartmart.smartmart_backend.modules.cart.entity.Cart
import com.smartmart.smartmart_backend.modules.cart.entity.CartItem
import com.smartmart.smartmart_backend.modules.cart.repository.CartItemRepository
import com.smartmart.smartmart_backend.modules.cart.repository.CartRepository
import com.smartmart.smartmart_backend.modules.cart.service.CartService
import com.smartmart.smartmart_backend.modules.catalog.entity.Product
import com.smartmart.smartmart_backend.modules.catalog.repository.CartProductProjection
import com.smartmart.smartmart_backend.modules.catalog.repository.ProductRepository
import com.smartmart.smartmart_backend.modules.user.entity.User
import com.smartmart.smartmart_backend.modules.user.repository.UserRepository
import java.math.BigDecimal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.ExtendWith
import org.mockito.InjectMocks
import org.mockito.Mock
import org.mockito.Mockito.any
import org.mockito.Mockito.anyLong
import org.mockito.Mockito.anyString
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.mockito.junit.jupiter.MockitoExtension

/**
 * Kiểm tra số lượng, tồn kho và tổng tiền giỏ hàng (SWA-18 đến SWA-21).
 *
 * @author Nguyễn Tấn Phao
 */
@ExtendWith(MockitoExtension::class)
class CartServiceTest {

    @Mock
    private lateinit var cartRepository: CartRepository

    @Mock
    private lateinit var cartItemRepository: CartItemRepository

    @Mock
    private lateinit var productRepository: ProductRepository

    @Mock
    private lateinit var userRepository: UserRepository

    @InjectMocks
    private lateinit var cartService: CartService

    private lateinit var sampleUser: User
    private lateinit var sampleCart: Cart
    private lateinit var sampleProduct: Product
    private lateinit var sampleProjection: CartProductProjection

    @BeforeEach
    fun setUp() {
        sampleUser = User(
            id = 1L,
            fullName = "Nguyen Van A",
            email = "nguyenvana@gmail.com",
            phone = "0912345678",
            passwordHash = "encoded_password",
            role = "CUSTOMER",
            isActive = true
        )

        sampleCart = Cart(
            cartId = 10L,
            user = sampleUser
        )

        sampleProduct = Product(
            productId = 100L,
            productName = "Banh quy bo",
            sku = "TEST001",
            unit = "Hop",
            price = BigDecimal("12500.00"),
            isActive = true
        )

        sampleProjection = mock(CartProductProjection::class.java)
    }

    private fun mockCustomer() {
        `when`(userRepository.findByEmail(sampleUser.email))
            .thenReturn(sampleUser)
    }

    private fun mockCartProduct(quantityOnHand: Int = 20) {
        `when`(sampleProjection.productId).thenReturn(100L)
        `when`(sampleProjection.productName).thenReturn("Banh quy bo")
        `when`(sampleProjection.price).thenReturn(BigDecimal("12500.00"))
        `when`(sampleProjection.unit).thenReturn("Hop")
        `when`(sampleProjection.imageUrl)
            .thenReturn("https://example.com/product.jpg")
        `when`(sampleProjection.quantityOnHand).thenReturn(quantityOnHand)

        `when`(productRepository.findCartProductById(100L))
            .thenReturn(sampleProjection)
    }

    private fun mockCartProductForStockCheck(quantityOnHand: Int) {
        `when`(sampleProjection.quantityOnHand).thenReturn(quantityOnHand)

        `when`(productRepository.findCartProductById(100L))
            .thenReturn(sampleProjection)
    }

    @Test
    fun returnEmptyCartForNewCustomer() {
        mockCustomer()

        `when`(cartRepository.findByUserId(1L))
            .thenReturn(null)

        val result = cartService.getCart(sampleUser.email)

        assertTrue(result.items.isEmpty())
        assertEquals(0, result.totalItems)
        assertEquals(BigDecimal.ZERO, result.subtotal)

        verify(cartRepository).findByUserId(1L)
        verify(cartItemRepository, never()).findByCartCartId(anyLong())
    }

    @Test
    fun addNewProductToCart() {
        mockCustomer()
        mockCartProduct()

        `when`(cartRepository.findByUserId(1L))
            .thenReturn(null)

        `when`(cartRepository.save(any(Cart::class.java)))
            .thenAnswer { invocation ->
                val cart = invocation.getArgument<Cart>(0)
                cart.cartId = 10L
                cart
            }

        `when`(
            cartItemRepository.findByCartCartIdAndProductProductId(10L, 100L)
        ).thenReturn(null)

        `when`(productRepository.findByProductIdAndIsActiveTrue(100L))
            .thenReturn(sampleProduct)

        val savedItem = CartItem(
            cart = sampleCart,
            product = sampleProduct,
            quantity = 2
        )

        `when`(cartItemRepository.findByCartCartId(10L))
            .thenReturn(listOf(savedItem))

        val result = cartService.addItem(
            sampleUser.email,
            CartItemRequest(productId = 100L, quantity = 2)
        )

        assertEquals(1, result.items.size)
        assertEquals(2, result.items[0].quantity)
        assertEquals("Banh quy bo", result.items[0].productName)
        assertEquals(BigDecimal("12500.00"), result.items[0].price)
        assertEquals(BigDecimal("25000.00"), result.items[0].lineTotal)
        assertEquals(BigDecimal("25000.00"), result.subtotal)
        assertEquals(2, result.totalItems)
        assertEquals("IN_STOCK", result.items[0].stockStatus)

        verify(cartItemRepository).save(any(CartItem::class.java))
    }

    @Test
    fun rejectQuantityAboveStock() {
        mockCustomer()
        mockCartProductForStockCheck(quantityOnHand = 1)

        `when`(cartRepository.findByUserId(1L))
            .thenReturn(sampleCart)

        assertThrows(IllegalArgumentException::class.java) {
            cartService.addItem(
                sampleUser.email,
                CartItemRequest(productId = 100L, quantity = 2)
            )
        }

        verify(cartItemRepository, never()).save(any(CartItem::class.java))
    }

    @Test
    fun rejectInvalidQuantity() {
        assertThrows(IllegalArgumentException::class.java) {
            cartService.addItem(
                sampleUser.email,
                CartItemRequest(productId = 100L, quantity = 0)
            )
        }

        verify(userRepository, never()).findByEmail(anyString())
    }

    @Test
    fun rejectNonCustomer() {
        val warehouseUser = User(
            id = 2L,
            fullName = "Warehouse User",
            email = "warehouse@gmail.com",
            phone = "0999999999",
            passwordHash = "encoded_password",
            role = "WAREHOUSE",
            isActive = true
        )

        `when`(userRepository.findByEmail(warehouseUser.email))
            .thenReturn(warehouseUser)

        assertThrows(IllegalArgumentException::class.java) {
            cartService.getCart(warehouseUser.email)
        }

        verify(cartRepository, never()).findByUserId(anyLong())
    }

    @Test
    fun updateCartItemQuantity() {
        mockCustomer()
        mockCartProduct()

        val cartItem = CartItem(
            cartItemId = 50L,
            cart = sampleCart,
            product = sampleProduct,
            quantity = 1
        )

        `when`(cartRepository.findByUserId(1L))
            .thenReturn(sampleCart)

        `when`(
            cartItemRepository.findByCartCartIdAndProductProductId(10L, 100L)
        ).thenReturn(cartItem)

        `when`(cartItemRepository.findByCartCartId(10L))
            .thenReturn(listOf(cartItem))

        val result = cartService.updateItem(
            sampleUser.email,
            100L,
            UpdateCartItemRequest(quantity = 3)
        )

        assertEquals(3, result.items[0].quantity)
        assertEquals(BigDecimal("37500.00"), result.items[0].lineTotal)
        assertEquals(BigDecimal("37500.00"), result.subtotal)
        assertEquals(3, result.totalItems)

        verify(cartItemRepository).save(cartItem)
        verify(cartRepository).save(sampleCart)
    }

    @Test
    fun removeCartItem() {
        mockCustomer()

        `when`(cartRepository.findByUserId(1L))
            .thenReturn(sampleCart)

        `when`(
            cartItemRepository.deleteByCartCartIdAndProductProductId(10L, 100L)
        ).thenReturn(1L)

        `when`(cartItemRepository.findByCartCartId(10L))
            .thenReturn(emptyList())

        val result = cartService.removeItem(
            sampleUser.email,
            100L
        )

        assertTrue(result.items.isEmpty())
        assertEquals(0, result.totalItems)
        assertEquals(BigDecimal.ZERO, result.subtotal)

        verify(cartItemRepository)
            .deleteByCartCartIdAndProductProductId(10L, 100L)
    }

    @Test
    fun rejectZeroQuantityOnUpdate() {
        assertThrows(IllegalArgumentException::class.java) {
            cartService.updateItem(
                sampleUser.email,
                100L,
                UpdateCartItemRequest(quantity = 0)
            )
        }

        verify(userRepository, never()).findByEmail(anyString())
    }
}
