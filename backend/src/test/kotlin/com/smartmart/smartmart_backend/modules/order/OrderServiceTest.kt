package com.smartmart.smartmart_backend.modules.order

import com.smartmart.smartmart_backend.modules.address.entity.Address
import com.smartmart.smartmart_backend.modules.address.repository.AddressRepository
import com.smartmart.smartmart_backend.modules.cart.entity.Cart
import com.smartmart.smartmart_backend.modules.cart.entity.CartItem
import com.smartmart.smartmart_backend.modules.cart.repository.CartItemRepository
import com.smartmart.smartmart_backend.modules.cart.repository.CartRepository
import com.smartmart.smartmart_backend.modules.catalog.entity.Product
import com.smartmart.smartmart_backend.modules.inventory.entity.Inventory
import com.smartmart.smartmart_backend.modules.inventory.entity.InventoryTransaction
import com.smartmart.smartmart_backend.modules.inventory.repository.InventoryRepository
import com.smartmart.smartmart_backend.modules.inventory.repository.InventoryTransactionRepository
import com.smartmart.smartmart_backend.modules.order.dto.CreateOrderRequest
import com.smartmart.smartmart_backend.modules.order.entity.Order
import com.smartmart.smartmart_backend.modules.order.entity.OrderItem
import com.smartmart.smartmart_backend.modules.order.entity.OrderStatusHistory
import com.smartmart.smartmart_backend.modules.order.entity.Payment
import com.smartmart.smartmart_backend.modules.order.repository.OrderItemRepository
import com.smartmart.smartmart_backend.modules.order.repository.OrderRepository
import com.smartmart.smartmart_backend.modules.order.repository.OrderStatusHistoryRepository
import com.smartmart.smartmart_backend.modules.order.repository.PaymentRepository
import com.smartmart.smartmart_backend.modules.order.service.OrderService
import com.smartmart.smartmart_backend.modules.user.entity.User
import com.smartmart.smartmart_backend.modules.user.repository.UserRepository
import com.smartmart.smartmart_backend.modules.voucher.repository.VoucherRedemptionRepository
import com.smartmart.smartmart_backend.modules.voucher.repository.VoucherRepository
import com.smartmart.smartmart_backend.modules.voucher.service.VoucherService
import java.math.BigDecimal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.never
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`

/**
 * Kiểm tra tạo đơn và các điều kiện từ chối đặt hàng (SWA-24).
 *
 * @author Nguyễn Tấn Phao
 */
class OrderServiceTest {

    private val users = mock(UserRepository::class.java)
    private val addresses = mock(AddressRepository::class.java)
    private val carts = mock(CartRepository::class.java)
    private val cartItems = mock(CartItemRepository::class.java)
    private val inventory = mock(InventoryRepository::class.java)
    private val inventoryTransactions = mock(InventoryTransactionRepository::class.java)
    private val orders = mock(OrderRepository::class.java)
    private val orderItems = mock(OrderItemRepository::class.java)
    private val payments = mock(PaymentRepository::class.java)
    private val histories = mock(OrderStatusHistoryRepository::class.java)
    private val vouchers = mock(VoucherRepository::class.java)
    private val redemptions = mock(VoucherRedemptionRepository::class.java)
    private val voucherService = mock(VoucherService::class.java)

    private val service = OrderService(
        users,
        addresses,
        carts,
        cartItems,
        inventory,
        inventoryTransactions,
        orders,
        orderItems,
        payments,
        histories,
        vouchers,
        redemptions,
        voucherService
    )

    private val customer = User(
        8L,
        "Customer",
        "customer@example.com",
        "0900000001",
        "hash"
    )

    private val address = Address(
        addressId = 9L,
        user = customer,
        recipientName = "Customer",
        phone = "0900000001",
        addressLine = "1 Main St",
        district = "District 1",
        province = "HCMC"
    )

    private val product = Product(
        productId = 11L,
        productName = "Rice",
        price = BigDecimal("100.00")
    )

    private val cart = Cart(
        cartId = 12L,
        user = customer
    )

    private val cartItem = CartItem(
        cartItemId = 13L,
        cart = cart,
        product = product,
        quantity = 2
    )

    private val stock = Inventory(
        inventoryId = 14L,
        product = product,
        quantityOnHand = 10
    )

    @BeforeEach
    fun setup() {
        `when`(users.findByEmail(customer.email)).thenReturn(customer)

        `when`(
            addresses.findByAddressIdAndUserId(9L, customer.id!!)
        ).thenReturn(address)

        `when`(carts.findByUserId(customer.id!!)).thenReturn(cart)

        `when`(cartItems.findByCartCartId(cart.cartId!!))
            .thenReturn(listOf(cartItem))

        `when`(
            inventory.findByProductProductId(product.productId!!)
        ).thenReturn(stock)

        `when`(orders.save(any(Order::class.java))).thenAnswer { invocation ->
            val savedOrder = invocation.getArgument<Order>(0)
            savedOrder.orderId = 20L
            savedOrder
        }

        `when`(orderItems.save(any(OrderItem::class.java))).thenAnswer { invocation ->
            invocation.getArgument<OrderItem>(0)
        }
    }

    @Test
    fun createCodOrderWithItemsAndTotals() {
        val request = CreateOrderRequest(
            shippingAddressId = 9L,
            paymentMethod = "COD",
            note = "Please deliver carefully"
        )

        val response = service.createOrder(customer.email, request)

        assertEquals(20L, response.orderId)
        assertEquals("PENDING", response.orderStatus)
        assertEquals("UNPAID", response.paymentStatus)
        assertEquals("COD", response.paymentMethod)

        assertEquals(BigDecimal("200.00"), response.subtotal)
        assertEquals(BigDecimal.ZERO, response.discountAmount)
        assertEquals(BigDecimal("30000"), response.shippingFee)
        assertEquals(BigDecimal("30200.00"), response.totalAmount)

        assertEquals("Please deliver carefully", response.customerNote)

        assertEquals(1, response.items.size)

        val responseItem = response.items.single()

        assertEquals(11L, responseItem.productId)
        assertEquals("Rice", responseItem.productName)
        assertEquals(BigDecimal("100.00"), responseItem.unitPrice)
        assertEquals(2, responseItem.quantity)
        assertEquals(BigDecimal("200.00"), responseItem.lineTotal)

        assertEquals(8, stock.quantityOnHand)

        verify(orders).save(any(Order::class.java))
        verify(orderItems).save(any(OrderItem::class.java))
        verify(inventory).save(stock)
        verify(inventoryTransactions).save(any(InventoryTransaction::class.java))
        verify(payments).save(any(Payment::class.java))
        verify(histories).save(any(OrderStatusHistory::class.java))
        verify(cartItems).deleteAll(listOf(cartItem))
    }

    @Test
    fun rejectAnotherCustomerAddress() {
        `when`(
            addresses.findByAddressIdAndUserId(999L, customer.id!!)
        ).thenReturn(null)

        val request = CreateOrderRequest(
            shippingAddressId = 999L,
            paymentMethod = "COD"
        )

        assertThrows<IllegalArgumentException> {
            service.createOrder(customer.email, request)
        }

        verify(orders, never()).save(any(Order::class.java))
        verify(payments, never()).save(any(Payment::class.java))
    }

    @Test
    fun rejectEmptyCart() {
        `when`(cartItems.findByCartCartId(cart.cartId!!))
            .thenReturn(emptyList())

        val request = CreateOrderRequest(
            shippingAddressId = 9L,
            paymentMethod = "COD"
        )

        assertThrows<IllegalArgumentException> {
            service.createOrder(customer.email, request)
        }

        verify(orders, never()).save(any(Order::class.java))
        verify(payments, never()).save(any(Payment::class.java))
    }

    @Test
    fun rejectInsufficientStock() {
        stock.quantityOnHand = 1

        val request = CreateOrderRequest(
            shippingAddressId = 9L,
            paymentMethod = "COD"
        )

        assertThrows<IllegalArgumentException> {
            service.createOrder(customer.email, request)
        }

        verify(orders, never()).save(any(Order::class.java))
        verify(inventory, never()).save(any(Inventory::class.java))
    }

    @Test
    fun rejectInactiveCustomer() {
        customer.isActive = false

        val request = CreateOrderRequest(
            shippingAddressId = 9L,
            paymentMethod = "COD"
        )

        assertThrows<IllegalArgumentException> {
            service.createOrder(customer.email, request)
        }

        verify(orders, never()).save(any(Order::class.java))
    }
}
