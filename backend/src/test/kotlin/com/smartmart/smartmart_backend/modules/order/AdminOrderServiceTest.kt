package com.smartmart.smartmart_backend.modules.order

import com.smartmart.smartmart_backend.common.exception.ResourceNotFoundException
import com.smartmart.smartmart_backend.modules.address.entity.Address
import com.smartmart.smartmart_backend.modules.address.repository.AddressRepository
import com.smartmart.smartmart_backend.modules.cart.repository.CartItemRepository
import com.smartmart.smartmart_backend.modules.cart.repository.CartRepository
import com.smartmart.smartmart_backend.modules.catalog.entity.Product
import com.smartmart.smartmart_backend.modules.inventory.entity.Inventory
import com.smartmart.smartmart_backend.modules.inventory.entity.InventoryTransaction
import com.smartmart.smartmart_backend.modules.inventory.repository.InventoryRepository
import com.smartmart.smartmart_backend.modules.inventory.repository.InventoryTransactionRepository
import com.smartmart.smartmart_backend.modules.order.entity.Order
import com.smartmart.smartmart_backend.modules.order.entity.OrderItem
import com.smartmart.smartmart_backend.modules.order.entity.OrderStatusHistory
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
import java.util.Optional
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.any
import org.mockito.Mockito.mock
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.`when`
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest

/**
 * Kiểm tra tra cứu, xác nhận và hủy đơn quản trị (SWA-199, SWA-202, SWA-205, SWA-208).
 *
 * @author Nguyễn Thanh Nhân
 * @author Nguyễn Tấn Phao
 */
class AdminOrderServiceTest {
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
        users, addresses, carts, cartItems, inventory, inventoryTransactions,
        orders, orderItems, payments, histories, vouchers, redemptions, voucherService
    )

    private val admin = User(7L, "Admin", "admin@example.com", "0900000000", "hash", role = "ADMIN")
    private val customer = User(8L, "Customer", "customer@example.com", "0900000001", "hash")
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
    private lateinit var order: Order

    private fun expectedPageRequest() = PageRequest.of(0, 10)

    @BeforeEach
    fun setup() {
        order = Order(
            20L,
            "ORD-20",
            customer,
            address,
            null,
            "PENDING",
            "UNPAID",
            BigDecimal("100.00"),
            BigDecimal.ZERO,
            BigDecimal.ZERO,
            BigDecimal("100.00"),
            items = mutableListOf()
        )

        `when`(users.findByEmail(admin.email)).thenReturn(admin)
        `when`(orders.findById(20L)).thenReturn(Optional.of(order))
        `when`(orders.findByOrderIdForUpdate(20L)).thenReturn(order)
        `when`(payments.findByOrderOrderId(20L)).thenReturn(null)
    }

    @Test
    fun swa199FilterOrdersByStatusAndPage() {
        val pageable = expectedPageRequest()

        `when`(orders.findByOrderStatusOrderByCreatedAtDesc("PENDING", pageable))
            .thenReturn(PageImpl(listOf(order), pageable, 1))

        val result = service.getAdminOrders(0, 10, "pending")

        assertEquals(1L, result["totalElements"])
        verify(orders).findByOrderStatusOrderByCreatedAtDesc("PENDING", pageable)
    }

    @Test
    fun swa199ReturnEmptyPage() {
        val pageable = expectedPageRequest()

        `when`(orders.findAllByOrderByCreatedAtDesc(pageable))
            .thenReturn(PageImpl(emptyList<Order>(), pageable, 0))

        assertEquals(true, service.getAdminOrders(0, 10, null)["empty"])
    }

    @Test
    fun swa202ReportMissingOrder() {
        `when`(orders.findById(404L)).thenReturn(Optional.empty())

        assertThrows<ResourceNotFoundException> {
            service.getAdminOrder(404L)
        }
    }

    @Test
    fun swa202ReturnCustomerItemsAndDelivery() {
        order.items.add(
            OrderItem(
                order = order,
                product = product,
                quantity = 2,
                unitPrice = BigDecimal("100.00")
            )
        )

        val response = service.getAdminOrder(20L)

        assertEquals("Customer", response.customerName)
        assertEquals("Rice", response.items.single().productName)
        assertEquals(2, response.items.single().quantity)
        assertEquals("1 Main St, District 1, HCMC", response.shippingAddress)
        assertEquals("PENDING", response.orderStatus)
    }

    @Test
    fun swa205ConfirmPendingOrderOnceAndRecordHistory() {
        val response = service.confirmOrder(20L, admin.email)

        assertEquals("CONFIRMED", response.orderStatus)
        verify(histories).save(any(OrderStatusHistory::class.java))

        assertThrows<IllegalArgumentException> {
            service.confirmOrder(20L, admin.email)
        }
    }

    @Test
    fun swa205RejectMissingOrderAndNonAdmin() {
        `when`(orders.findByOrderIdForUpdate(404L)).thenReturn(null)

        assertThrows<ResourceNotFoundException> {
            service.confirmOrder(404L, admin.email)
        }

        `when`(users.findByEmail("customer@example.com")).thenReturn(customer)

        assertThrows<IllegalArgumentException> {
            service.confirmOrder(20L, customer.email)
        }
    }

    @Test
    fun swa208CancelRestockOnceAndRecordHistory() {
        val line = OrderItem(
            order = order,
            product = product,
            quantity = 3,
            unitPrice = BigDecimal("100.00")
        )
        order.items.add(line)

        val stock = Inventory(
            inventoryId = 30L,
            product = product,
            quantityOnHand = 4
        )

        `when`(inventory.findByProductProductId(product.productId!!)).thenReturn(stock)

        val response = service.cancelOrder(20L, admin.email)

        assertEquals("CANCELLED", response.orderStatus)
        assertEquals(7, stock.quantityOnHand)

        val transactionCaptor = ArgumentCaptor.forClass(InventoryTransaction::class.java)
        verify(inventoryTransactions).save(transactionCaptor.capture())

        assertEquals("RETURN", transactionCaptor.value.transactionType)
        assertEquals(3, transactionCaptor.value.quantityChange)

        verify(histories).save(any(OrderStatusHistory::class.java))

        assertThrows<IllegalArgumentException> {
            service.cancelOrder(20L, admin.email)
        }

        verify(inventory, times(1)).save(stock)
    }

    @Test
    fun swa208RejectMissingOrderAndNonAdmin() {
        `when`(orders.findByOrderIdForUpdate(404L)).thenReturn(null)

        assertThrows<ResourceNotFoundException> {
            service.cancelOrder(404L, admin.email)
        }

        `when`(users.findByEmail("customer@example.com")).thenReturn(customer)

        assertThrows<IllegalArgumentException> {
            service.cancelOrder(20L, customer.email)
        }
    }
}
