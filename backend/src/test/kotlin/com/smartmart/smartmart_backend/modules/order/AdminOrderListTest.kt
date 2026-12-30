package com.smartmart.smartmart_backend.modules.order

import com.smartmart.smartmart_backend.modules.order.dto.AdminOrderSummaryResponse
import com.smartmart.smartmart_backend.modules.order.entity.Order
import com.smartmart.smartmart_backend.modules.order.entity.Payment
import com.smartmart.smartmart_backend.testutil.AdminOrderTestFixture
import java.math.BigDecimal
import java.util.stream.Stream
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`
import org.springframework.data.domain.PageImpl

/**
 * Kiểm tra phân trang và lọc danh sách đơn quản trị (SWA-199).
 *
 * @author Nguyễn Thanh Nhân
 * @author Nguyễn Tấn Phao
 */
class AdminOrderListTest {
    private fun singleSummary(result: Map<String, Any>): AdminOrderSummaryResponse {
        val content = result.getValue("content") as List<*>
        return content.single() as AdminOrderSummaryResponse
    }

    private fun stubList(
        f: AdminOrderTestFixture,
        page: Int,
        size: Int,
        status: String?,
        rows: List<Order>,
        total: Long = rows.size.toLong()
    ) {
        val pageable = f.pageable(page, size)
        val result = PageImpl(rows, pageable, total)

        if (status.isNullOrBlank()) {
            `when`(f.orderRepository.findAllByOrderByCreatedAtDesc(pageable))
                .thenReturn(result)
        } else {
            `when`(
                f.orderRepository.findByOrderStatusOrderByCreatedAtDesc(
                    status.trim().uppercase(),
                    pageable
                )
            ).thenReturn(result)
        }
    }

    @TestFactory
    fun swa199AdminOrderListScenarios(): Stream<DynamicTest> = Stream.of(

        dynamicTest("CONFIRMED status filter selects the status repository method") {
            val f = AdminOrderTestFixture()
            val order = f.order("CONFIRMED")

            stubList(f, 0, 10, "CONFIRMED", listOf(order))

            assertEquals(
                1L,
                f.service.getAdminOrders(0, 10, "CONFIRMED")["totalElements"]
            )

            verify(f.orderRepository).findByOrderStatusOrderByCreatedAtDesc(
                "CONFIRMED",
                f.pageable()
            )
        },

        dynamicTest("PREPARING status filter returns matching order") {
            val f = AdminOrderTestFixture()
            val order = f.order("PREPARING")

            stubList(f, 0, 10, "PREPARING", listOf(order))

            val content = f.service.getAdminOrders(0, 10, "PREPARING")["content"] as List<*>
            val summary = content[0] as AdminOrderSummaryResponse

            assertEquals("PREPARING", summary.orderStatus)
        },

        dynamicTest("SHIPPING status filter returns matching order") {
            val f = AdminOrderTestFixture()
            val order = f.order("SHIPPING")

            stubList(f, 0, 10, "SHIPPING", listOf(order))

            assertEquals(
                1L,
                f.service.getAdminOrders(0, 10, "SHIPPING")["totalElements"]
            )
        },

        dynamicTest("DELIVERED status filter returns matching order") {
            val f = AdminOrderTestFixture()
            val order = f.order("DELIVERED")

            stubList(f, 0, 10, "DELIVERED", listOf(order))

            val summary = singleSummary(f.service.getAdminOrders(0, 10, "DELIVERED"))

            assertEquals("DELIVERED", summary.orderStatus)
        },

        dynamicTest("CANCELLED status filter returns matching order") {
            val f = AdminOrderTestFixture()
            val order = f.order("CANCELLED")

            stubList(f, 0, 10, "CANCELLED", listOf(order))

            assertEquals(
                1L,
                f.service.getAdminOrders(0, 10, "CANCELLED")["totalElements"]
            )
        },

        dynamicTest("REFUNDED status filter returns matching order") {
            val f = AdminOrderTestFixture()
            val order = f.order("REFUNDED")

            stubList(f, 0, 10, "REFUNDED", listOf(order))

            val summary = singleSummary(f.service.getAdminOrders(0, 10, "REFUNDED"))

            assertEquals("REFUNDED", summary.orderStatus)
        },

        dynamicTest("page index is reflected in paged response") {
            val f = AdminOrderTestFixture()

            stubList(f, 1, 5, null, emptyList(), 12)

            val response = f.service.getAdminOrders(1, 5, null)

            assertEquals(1, response["currentPage"])
            assertEquals(3, response["totalPages"])

            verify(f.orderRepository).findAllByOrderByCreatedAtDesc(
                f.pageable(1, 5)
            )
        },

        dynamicTest("page size one is accepted and returned") {
            val f = AdminOrderTestFixture()

            stubList(f, 0, 1, null, emptyList(), 4)

            assertEquals(1, f.service.getAdminOrders(0, 1, null)["size"])
        },

        dynamicTest("maximum supported page size is accepted") {
            val f = AdminOrderTestFixture()

            stubList(f, 0, 100, null, emptyList(), 0)

            assertEquals(100, f.service.getAdminOrders(0, 100, null)["size"])
        },

        dynamicTest("negative page index is rejected before repository access") {
            val f = AdminOrderTestFixture()

            assertThrows<IllegalArgumentException> {
                f.service.getAdminOrders(-1, 10, null)
            }

            verifyNoInteractions(f.orderRepository)
        },

        dynamicTest("zero page size is rejected") {
            val f = AdminOrderTestFixture()

            assertThrows<IllegalArgumentException> {
                f.service.getAdminOrders(0, 0, null)
            }

            verifyNoInteractions(f.orderRepository)
        },

        dynamicTest("page size greater than one hundred is rejected") {
            val f = AdminOrderTestFixture()

            assertThrows<IllegalArgumentException> {
                f.service.getAdminOrders(0, 101, null)
            }

            verifyNoInteractions(f.orderRepository)
        },

        dynamicTest("unknown status is rejected") {
            val f = AdminOrderTestFixture()

            assertThrows<IllegalArgumentException> {
                f.service.getAdminOrders(0, 10, "ARCHIVED")
            }

            verifyNoInteractions(f.orderRepository)
        },

        dynamicTest("empty status string uses unfiltered query") {
            val f = AdminOrderTestFixture()

            stubList(f, 0, 10, null, emptyList())

            assertTrue(f.service.getAdminOrders(0, 10, "")["empty"] as Boolean)

            verify(f.orderRepository).findAllByOrderByCreatedAtDesc(
                f.pageable()
            )
        },

        dynamicTest("whitespace status string uses unfiltered query") {
            val f = AdminOrderTestFixture()

            stubList(f, 0, 10, null, emptyList())

            assertTrue(f.service.getAdminOrders(0, 10, "   ")["empty"] as Boolean)

            verify(f.orderRepository).findAllByOrderByCreatedAtDesc(
                f.pageable()
            )
        },

        dynamicTest("list summary includes customer identity") {
            val f = AdminOrderTestFixture()
            val order = f.order()

            stubList(f, 0, 10, null, listOf(order))

            val summary = singleSummary(f.service.getAdminOrders(0, 10, null))

            assertEquals(f.customer.id, summary.customerId)
            assertEquals(f.customer.fullName, summary.customerName)
            assertEquals(f.customer.email, summary.customerEmail)
        },

        dynamicTest("list summary falls back to order payment status") {
            val f = AdminOrderTestFixture()
            val order = f.order().apply {
                paymentStatus = "PAID"
            }

            stubList(f, 0, 10, null, listOf(order))

            val summary = singleSummary(f.service.getAdminOrders(0, 10, null))

            assertEquals("PAID", summary.paymentStatus)
        },

        dynamicTest("list summary uses payment record status when available") {
            val f = AdminOrderTestFixture()
            val order = f.order()

            stubList(f, 0, 10, null, listOf(order))

            `when`(f.paymentRepository.findByOrderOrderId(order.orderId!!))
                .thenReturn(
                    Payment(
                        order = order,
                        amount = BigDecimal("100"),
                        paymentStatus = "PAID"
                    )
                )

            val summary = singleSummary(f.service.getAdminOrders(0, 10, null))

            assertEquals("PAID", summary.paymentStatus)
        },

        dynamicTest("list summary includes all order amount fields") {
            val f = AdminOrderTestFixture()
            val order = f.order().apply {
                subtotal = BigDecimal("220.00")
                discountAmount = BigDecimal("20.00")
                shippingFee = BigDecimal("15.00")
                totalAmount = BigDecimal("215.00")
            }

            stubList(f, 0, 10, null, listOf(order))

            val summary = singleSummary(f.service.getAdminOrders(0, 10, null))

            assertEquals(BigDecimal("220.00"), summary.subtotal)
            assertEquals(BigDecimal("20.00"), summary.discountAmount)
            assertEquals(BigDecimal("15.00"), summary.shippingFee)
            assertEquals(BigDecimal("215.00"), summary.totalAmount)
        },

        dynamicTest("repository query orders results by newest creation time") {
            val f = AdminOrderTestFixture()

            stubList(f, 0, 10, null, emptyList())

            f.service.getAdminOrders(0, 10, null)

            verify(f.orderRepository).findAllByOrderByCreatedAtDesc(
                f.pageable()
            )

            assertTrue(f.pageable().sort.isUnsorted)
        },

        dynamicTest("unfiltered page reports total pages") {
            val f = AdminOrderTestFixture()

            stubList(f, 0, 10, null, emptyList(), 25)

            assertEquals(
                3,
                f.service.getAdminOrders(0, 10, null)["totalPages"]
            )
        },

        dynamicTest("page metadata marks the first page") {
            val f = AdminOrderTestFixture()

            stubList(f, 0, 10, null, emptyList(), 15)

            val response = f.service.getAdminOrders(0, 10, null)

            assertEquals(true, response["first"])
            assertEquals(false, response["last"])
        },

        dynamicTest("filtered status with no rows returns empty page") {
            val f = AdminOrderTestFixture()

            stubList(f, 0, 10, "DELIVERED", emptyList())

            val response = f.service.getAdminOrders(0, 10, "DELIVERED")

            assertEquals(true, response["empty"])
            assertEquals(0L, response["totalElements"])
        }
    )
}
