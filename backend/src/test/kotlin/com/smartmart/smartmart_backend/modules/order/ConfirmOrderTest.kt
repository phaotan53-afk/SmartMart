package com.smartmart.smartmart_backend.modules.order

import com.smartmart.smartmart_backend.modules.order.entity.Order
import com.smartmart.smartmart_backend.modules.order.entity.OrderStatusHistory
import com.smartmart.smartmart_backend.testutil.AdminOrderTestFixture
import java.util.stream.Stream
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.any
import org.mockito.Mockito.never
import org.mockito.Mockito.same
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`

/**
 * Kiểm tra xác nhận đơn và ghi nhận lịch sử (SWA-205).
 *
 * @author Nguyễn Thanh Nhân
 */
class ConfirmOrderTest {
    private fun confirm(orderStatus: String = "PENDING", actorEmail: String? = null): AdminOrderTestFixture {
        val f = AdminOrderTestFixture()
        f.stubAdmin()
        val order = f.order(status = orderStatus)
        f.stubOrder(order)
        if (actorEmail != null &&
            actorEmail == f.customer.email
        ) {
            `when`(f.userRepository.findByEmail(actorEmail)).thenReturn(f.customer)
        }
        if (actorEmail != null &&
            actorEmail == "unknown@example.com"
        ) {
            `when`(f.userRepository.findByEmail(actorEmail)).thenReturn(null)
        }
        return f
    }

    private fun captureHistory(f: AdminOrderTestFixture): OrderStatusHistory {
        val captor = ArgumentCaptor.forClass(OrderStatusHistory::class.java)
        verify(f.historyRepository).save(captor.capture())
        return captor.value
    }

    @TestFactory
    fun swa205ConfirmOrderScenarios(): Stream<DynamicTest> = Stream.of(
        dynamicTest("CANCELLED order cannot be confirmed") {
            val f = confirm("CANCELLED")
            assertThrows<IllegalArgumentException> { f.service.confirmOrder(20L, f.admin.email) }
            verify(f.historyRepository, never()).save(any(OrderStatusHistory::class.java))
        },
        dynamicTest("PREPARING order cannot be confirmed") {
            val f = confirm("PREPARING")
            assertThrows<IllegalArgumentException> { f.service.confirmOrder(20L, f.admin.email) }
        },
        dynamicTest("SHIPPING order cannot be confirmed") {
            val f = confirm("SHIPPING")
            assertThrows<IllegalArgumentException> { f.service.confirmOrder(20L, f.admin.email) }
        },
        dynamicTest("DELIVERED order cannot be confirmed") {
            val f = confirm("DELIVERED")
            assertThrows<IllegalArgumentException> { f.service.confirmOrder(20L, f.admin.email) }
        },
        dynamicTest("REFUNDED order cannot be confirmed") {
            val f = confirm("REFUNDED")
            assertThrows<IllegalArgumentException> { f.service.confirmOrder(20L, f.admin.email) }
        },
        dynamicTest("unknown order status cannot be confirmed") {
            val f = confirm("UNKNOWN")
            assertThrows<IllegalArgumentException> { f.service.confirmOrder(20L, f.admin.email) }
        },
        dynamicTest("empty order status cannot be confirmed") {
            val f = confirm("")
            assertThrows<IllegalArgumentException> { f.service.confirmOrder(20L, f.admin.email) }
        },
        dynamicTest("inactive admin cannot confirm order") {
            val f = AdminOrderTestFixture()
            val inactive = f.admin.apply { isActive = false }
            `when`(f.userRepository.findByEmail(inactive.email)).thenReturn(inactive)
            f.stubOrder(f.order())
            assertThrows<IllegalArgumentException> { f.service.confirmOrder(20L, inactive.email) }
            verify(f.orderRepository, never()).findByOrderIdForUpdate(20L)
        },
        dynamicTest("customer role cannot confirm order") {
            val f = confirm(actorEmail = "customer@example.com")
            assertThrows<IllegalArgumentException> { f.service.confirmOrder(20L, f.customer.email) }
            verify(f.orderRepository, never()).save(any(Order::class.java))
        },
        dynamicTest("unknown actor cannot confirm order") {
            val f = confirm(actorEmail = "unknown@example.com")
            assertThrows<IllegalArgumentException> { f.service.confirmOrder(20L, "unknown@example.com") }
        },
        dynamicTest("history captures PENDING as old status") {
            val f = confirm()
            f.service.confirmOrder(20L, f.admin.email)
            assertEquals("PENDING", captureHistory(f).oldStatus)
        },
        dynamicTest("history captures CONFIRMED as new status") {
            val f = confirm()
            f.service.confirmOrder(20L, f.admin.email)
            assertEquals("CONFIRMED", captureHistory(f).newStatus)
        },
        dynamicTest("history records the authenticated admin") {
            val f = confirm()
            f.service.confirmOrder(20L, f.admin.email)
            assertEquals(f.admin.id, captureHistory(f).changedByUser?.id)
        },
        dynamicTest("history includes confirmation reason") {
            val f = confirm()
            f.service.confirmOrder(20L, f.admin.email)
            assertTrue(captureHistory(f).note!!.contains("xác nhận"))
        },
        dynamicTest("confirmed status is persisted through repository") {
            val f = confirm()
            val order = f.service.confirmOrder(20L, f.admin.email)
            assertEquals("CONFIRMED", order.orderStatus)
            val captor = ArgumentCaptor.forClass(Order::class.java)
            verify(f.orderRepository).save(captor.capture())
            assertEquals("CONFIRMED", captor.value.orderStatus)
        },
        dynamicTest("confirmation obtains a write-locked order") {
            val f = confirm()
            f.service.confirmOrder(20L, f.admin.email)
            verify(f.orderRepository).findByOrderIdForUpdate(20L)
        },
        dynamicTest("confirmation returns the detail for the same order") {
            val f = confirm()
            val result = f.service.confirmOrder(20L, f.admin.email)
            assertEquals(20L, result.orderId)
            assertEquals("ORD-20", result.orderCode)
        },
        dynamicTest("confirmation leaves payment state unchanged") {
            val f = confirm()
            val result = f.service.confirmOrder(20L, f.admin.email)
            assertEquals("UNPAID", result.paymentStatus)
        },
        dynamicTest("confirmation preserves customer identity") {
            val f = confirm()
            val result = f.service.confirmOrder(20L, f.admin.email)
            assertEquals(f.customer.id, result.customerId)
            assertEquals(f.customer.email, result.customerEmail)
        },
        dynamicTest("confirmation writes exactly one status history record") {
            val f = confirm()
            f.service.confirmOrder(20L, f.admin.email)
            verify(f.historyRepository, times(1)).save(any(OrderStatusHistory::class.java))
        },
        dynamicTest("invalid state does not persist order") {
            val f = confirm("SHIPPING")
            assertThrows<IllegalArgumentException> { f.service.confirmOrder(20L, f.admin.email) }
            verify(f.orderRepository, never()).save(any(Order::class.java))
        },
        dynamicTest("invalid state does not create history") {
            val f = confirm("DELIVERED")
            assertThrows<IllegalArgumentException> { f.service.confirmOrder(20L, f.admin.email) }
            verifyNoInteractions(f.historyRepository)
        },
        dynamicTest("admin actor lookup uses authentication email") {
            val f = confirm()
            f.service.confirmOrder(20L, f.admin.email)
            verify(f.userRepository).findByEmail(f.admin.email)
        }
    )
}
