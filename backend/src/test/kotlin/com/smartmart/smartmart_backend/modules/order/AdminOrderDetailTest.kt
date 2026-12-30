package com.smartmart.smartmart_backend.modules.order

import com.smartmart.smartmart_backend.modules.catalog.entity.Product
import com.smartmart.smartmart_backend.modules.order.dto.AdminOrderDetailResponse
import com.smartmart.smartmart_backend.modules.order.entity.Order
import com.smartmart.smartmart_backend.modules.order.entity.OrderItem
import com.smartmart.smartmart_backend.modules.order.entity.Payment
import com.smartmart.smartmart_backend.testutil.AdminOrderTestFixture
import java.math.BigDecimal
import java.time.LocalDateTime
import java.util.stream.Stream
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import org.mockito.Mockito.`when`

/**
 * Kiểm tra chi tiết đơn hàng phía quản trị (SWA-202).
 *
 * @author Nguyễn Thanh Nhân
 */
class AdminOrderDetailTest {
    private fun detail(
        order: Order = AdminOrderTestFixture().order(),
        payment: Payment? = null
    ): Pair<AdminOrderTestFixture, AdminOrderDetailResponse> {
        val f = AdminOrderTestFixture()
        f.stubOrder(order)
        `when`(f.orderRepository.findById(order.orderId!!)).thenReturn(java.util.Optional.of(order))
        `when`(f.paymentRepository.findByOrderOrderId(order.orderId!!)).thenReturn(payment)
        return f to f.service.getAdminOrder(order.orderId!!)
    }

    @TestFactory
    fun swa202AdminOrderDetailScenarios(): Stream<DynamicTest> = Stream.of(
        dynamicTest("detail includes primary key and order code") {
            val order = AdminOrderTestFixture().order(id = 41L)
            val (_, d) = detail(order)
            assertEquals(41L, d.orderId)
            assertEquals("ORD-41", d.orderCode)
        },
        dynamicTest("detail includes customer's display name") {
            val (_, d) = detail()
            assertEquals("Customer", d.customerName)
        },
        dynamicTest("detail includes customer email and id") {
            val f = AdminOrderTestFixture()
            val (_, d) = detail(f.order())
            assertEquals(f.customer.id, d.customerId)
            assertEquals(f.customer.email, d.customerEmail)
        },
        dynamicTest("detail includes customer's phone") {
            val (_, d) = detail()
            assertEquals("0900000001", d.customerPhone)
        },
        dynamicTest("detail includes full delivery address") {
            val f = AdminOrderTestFixture()
            val order = f.order()
            val (_, d) = detail(order)
            assertEquals("1 Main St, District 1, HCMC", d.shippingAddress)
        },
        dynamicTest("detail includes delivery recipient name") {
            val f = AdminOrderTestFixture()
            f.address.recipientName = "Receiver Name"
            val (_, d) = detail(f.order())
            assertEquals("Receiver Name", d.recipientName)
        },
        dynamicTest("detail includes delivery recipient phone") {
            val f = AdminOrderTestFixture()
            f.address.phone = "0987654321"
            val (_, d) = detail(f.order())
            assertEquals("0987654321", d.recipientPhone)
        },
        dynamicTest("detail includes order line product name and id") {
            val f = AdminOrderTestFixture()
            val order = f.order()
            order.items.add(
                OrderItem(order = order, product = f.product, quantity = 2, unitPrice = BigDecimal("75.00"))
            )
            val (_, d) = detail(order)
            assertEquals(f.product.productId, d.items.single().productId)
            assertEquals("Rice", d.items.single().productName)
        },
        dynamicTest("detail calculates line total from unit price and quantity") {
            val f = AdminOrderTestFixture()
            val order = f.order()
            order.items.add(
                OrderItem(order = order, product = f.product, quantity = 3, unitPrice = BigDecimal("12.50"))
            )
            assertEquals(BigDecimal("37.50"), detail(order).second.items.single().lineTotal)
        },
        dynamicTest("detail returns multiple product lines in order") {
            val f = AdminOrderTestFixture()
            val order = f.order()
            val secondProduct = Product(productId = 12L, productName = "Tea", price = BigDecimal("20"))
            order.items.add(OrderItem(order = order, product = f.product, quantity = 1, unitPrice = BigDecimal("100")))
            order.items.add(
                OrderItem(order = order, product = secondProduct, quantity = 2, unitPrice = BigDecimal("20"))
            )
            val (_, d) = detail(order)
            assertEquals(2, d.items.size)
            assertEquals("Tea", d.items[1].productName)
        },
        dynamicTest("detail preserves an empty item collection") {
            assertTrue(detail().second.items.isEmpty())
        },
        dynamicTest("detail exposes voucher id when the order has one") {
            assertEquals(55L, detail(AdminOrderTestFixture().order(voucherId = 55L)).second.voucherId)
        },
        dynamicTest("detail exposes null voucher when no voucher was used") {
            assertNull(detail(AdminOrderTestFixture().order(voucherId = null)).second.voucherId)
        },
        dynamicTest("detail includes discount and subtotal") {
            val order = AdminOrderTestFixture().order().apply {
                subtotal = BigDecimal("250.00")
                discountAmount =
                    BigDecimal("25.00")
            }
            val d = detail(order).second
            assertEquals(BigDecimal("25.00"), d.discountAmount)
            assertEquals(BigDecimal("250.00"), d.subtotal)
        },
        dynamicTest("detail includes shipping fee and total amount") {
            val order = AdminOrderTestFixture().order().apply {
                shippingFee = BigDecimal("15.00")
                totalAmount =
                    BigDecimal("190.00")
            }
            val d = detail(order).second
            assertEquals(BigDecimal("15.00"), d.shippingFee)
            assertEquals(BigDecimal("190.00"), d.totalAmount)
        },
        dynamicTest("detail returns stored order status") {
            assertEquals("CONFIRMED", detail(AdminOrderTestFixture().order(status = "CONFIRMED")).second.orderStatus)
        },
        dynamicTest("detail falls back to order payment status without payment row") {
            val order = AdminOrderTestFixture().order().apply { paymentStatus = "PAID" }
            assertEquals("PAID", detail(order).second.paymentStatus)
        },
        dynamicTest("detail uses payment row status when present") {
            val f = AdminOrderTestFixture()
            val order = f.order()
            val payment = Payment(order = order, amount = BigDecimal("100"), paymentStatus = "FAILED")
            assertEquals("FAILED", detail(order, payment).second.paymentStatus)
        },
        dynamicTest("detail uses COD when no payment row exists") {
            assertEquals("COD", detail().second.paymentMethod)
        },
        dynamicTest("detail uses stored payment method") {
            val f = AdminOrderTestFixture()
            val order = f.order()
            val payment = Payment(order = order, paymentMethod = "CARD", amount = BigDecimal("100"))
            assertEquals("CARD", detail(order, payment).second.paymentMethod)
        },
        dynamicTest("detail includes customer note") {
            val order = AdminOrderTestFixture().order().apply { customerNote = "Leave at reception" }
            assertEquals("Leave at reception", detail(order).second.customerNote)
        },
        dynamicTest("detail includes creation timestamp") {
            val timestamp = LocalDateTime.of(2026, 5, 4, 13, 20)
            val order = AdminOrderTestFixture().order().apply { createdAt = timestamp }
            assertEquals(timestamp, detail(order).second.createdAt)
        },
        dynamicTest("lookup uses requested order id") {
            val order = AdminOrderTestFixture().order(id = 77L)
            val (f, d) = detail(order)
            assertEquals(77L, d.orderId)
            org.mockito.Mockito.verify(f.orderRepository).findById(77L)
        }
    )
}
