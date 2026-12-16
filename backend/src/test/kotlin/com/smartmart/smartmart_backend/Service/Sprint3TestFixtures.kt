package com.smartmart.smartmart_backend.Service

import com.smartmart.smartmart_backend.Entity.*
import com.smartmart.smartmart_backend.Repository.*
import org.mockito.Mockito.*
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.Optional

internal class VoucherTestFixture {
    val voucherRepository = mock(VoucherRepository::class.java)
    val redemptionRepository = mock(VoucherRedemptionRepository::class.java)
    val userRepository = mock(UserRepository::class.java)
    val cartRepository = mock(CartRepository::class.java)
    val cartItemRepository = mock(CartItemRepository::class.java)
    val service = VoucherService(voucherRepository, redemptionRepository, userRepository, cartRepository, cartItemRepository)

    val user = User(1L, "Test User", "test@example.com", "0900000000", "hash")
    val cart = Cart(10L, user)
    val product = Product(productId = 1L, productName = "Test", price = BigDecimal("100.00"))
    val item = CartItem(cart = cart, product = product, quantity = 2)
    val now = LocalDateTime.now()

    fun voucher(
        code: String = "SAVE",
        type: String = "PERCENT",
        value: String = "10",
        active: Boolean = true,
        startAt: LocalDateTime = now.minusDays(1),
        endAt: LocalDateTime = now.plusDays(1),
        minimum: String = "0",
        usageLimit: Int? = null,
        id: Long = 1L
    ) = Voucher(id, code, null, type, BigDecimal(value), BigDecimal(minimum), startAt, endAt, usageLimit, active)

    fun stubCart(items: List<CartItem> = listOf(item), activeUser: User = user) {
        `when`(userRepository.findByEmail(activeUser.email)).thenReturn(activeUser)
        `when`(cartRepository.findByUser_Id(activeUser.id!!)).thenReturn(cart)
        `when`(cartItemRepository.findByCart_CartId(cart.cartId!!)).thenReturn(items)
    }

    fun stubVoucher(code: String, voucher: Voucher?) {
        `when`(voucherRepository.findByCodeIgnoreCase(code)).thenReturn(voucher)
    }
}

internal class AdminOrderTestFixture {
    val userRepository = mock(UserRepository::class.java)
    val addressRepository = mock(AddressRepository::class.java)
    val cartRepository = mock(CartRepository::class.java)
    val cartItemRepository = mock(CartItemRepository::class.java)
    val inventoryRepository = mock(InventoryRepository::class.java)
    val inventoryTransactionRepository = mock(InventoryTransactionRepository::class.java)
    val orderRepository = mock(OrderRepository::class.java)
    val orderItemRepository = mock(OrderItemRepository::class.java)
    val paymentRepository = mock(PaymentRepository::class.java)
    val historyRepository = mock(OrderStatusHistoryRepository::class.java)
    val voucherRepository = mock(VoucherRepository::class.java)
    val redemptionRepository = mock(VoucherRedemptionRepository::class.java)
    val voucherService = mock(VoucherService::class.java)
    val service = OrderService(
        userRepository, addressRepository, cartRepository, cartItemRepository, inventoryRepository,
        inventoryTransactionRepository, orderRepository, orderItemRepository, paymentRepository,
        historyRepository, voucherRepository, redemptionRepository, voucherService
    )

    val admin = User(7L, "Admin", "admin@example.com", "0900000000", "hash", role = "ADMIN")
    val customer = User(8L, "Customer", "customer@example.com", "0900000001", "hash")
    val address = Address(
        addressId = 9L, user = customer, recipientName = "Customer", phone = "0900000001",
        addressLine = "1 Main St", district = "District 1", province = "HCMC"
    )
    val product = Product(productId = 11L, productName = "Rice", price = BigDecimal("100.00"))

    fun order(
        status: String = "PENDING",
        voucherId: Long? = null,
        items: MutableList<OrderItem> = mutableListOf(),
        id: Long = 20L
    ) = Order(
        id, "ORD-$id", customer, address, voucherId, status, "UNPAID", BigDecimal("100.00"),
        BigDecimal("0.00"), BigDecimal("0.00"), BigDecimal("100.00"), "Customer note",
        items = items
    )

    fun stubAdmin() {
        `when`(userRepository.findByEmail(admin.email)).thenReturn(admin)
    }

    fun stubOrder(order: Order) {
        `when`(orderRepository.findById(order.orderId!!)).thenReturn(Optional.of(order))
        `when`(orderRepository.findByOrderIdForUpdate(order.orderId!!)).thenReturn(order)
        `when`(paymentRepository.findByOrder_OrderId(order.orderId!!)).thenReturn(null)
    }

    fun pageable(page: Int = 0, size: Int = 10) = PageRequest.of(
        page, size, Sort.by(Sort.Direction.DESC, "createdAt")
    )
}
