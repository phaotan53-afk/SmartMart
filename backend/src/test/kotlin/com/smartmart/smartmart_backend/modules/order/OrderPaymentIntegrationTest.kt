package com.smartmart.smartmart_backend.modules.order

import com.smartmart.smartmart_backend.modules.address.dto.AddressRequest
import com.smartmart.smartmart_backend.modules.address.service.AddressService
import com.smartmart.smartmart_backend.modules.cart.dto.CartItemRequest
import com.smartmart.smartmart_backend.modules.cart.service.CartService
import com.smartmart.smartmart_backend.modules.order.dto.CreateOrderRequest
import com.smartmart.smartmart_backend.modules.order.service.OrderService
import com.smartmart.smartmart_backend.testutil.SqlServerIntegrationTest
import jakarta.persistence.EntityManager
import java.math.BigDecimal
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.jdbc.core.JdbcTemplate

/**
 * Kiểm tra hai lần đặt hàng liên tiếp trên cùng cơ sở dữ liệu SQL Server (SWA-24).
 *
 * @author Lê Tuấn Thành
 */
class OrderPaymentIntegrationTest @Autowired constructor(
    jdbcTemplate: JdbcTemplate,
    private val addresses: AddressService,
    private val carts: CartService,
    private val orders: OrderService,
    private val entityManager: EntityManager
) : SqlServerIntegrationTest(jdbcTemplate) {
    @Test
    fun consecutiveOrdersKeepDistinctPaymentReferences() {
        val email = createCustomer()
        val productId = inStockProduct(minimum = 2)
        val address = addresses.createAddress(
            email,
            AddressRequest(
                recipientName = "Khách kiểm thử",
                phone = "0900000000",
                addressLine = "01 Đường mẫu",
                district = "Quy Nhơn",
                province = "Gia Lai"
            )
        )

        val orderIds = List(2) {
            carts.addItem(email, CartItemRequest(productId, 1))
            val order = orders.createOrder(email, CreateOrderRequest(shippingAddressId = address.addressId))
            entityManager.flush()
            entityManager.clear()
            assertEquals("PENDING", order.orderStatus)
            assertEquals(0, BigDecimal("30000").compareTo(order.shippingFee))
            assertEquals(0, (order.subtotal + order.shippingFee).compareTo(order.totalAmount))
            assertEquals(0, carts.getCart(email).totalItems)
            order.orderId
        }
        val references = jdbcTemplate.queryForList(
            "SELECT TransactionRef FROM Payments WHERE OrderID IN (?, ?) AND PaymentStatus = 'PENDING'",
            String::class.java,
            orderIds.first(),
            orderIds.last()
        )
        assertEquals(2, references.size)
        assertEquals(2, references.filterNotNull().filter { it.isNotBlank() }.distinct().size)
    }
}
