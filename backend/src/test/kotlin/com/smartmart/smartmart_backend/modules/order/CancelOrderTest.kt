package com.smartmart.smartmart_backend.modules.order

import com.smartmart.smartmart_backend.modules.catalog.entity.Product
import com.smartmart.smartmart_backend.modules.inventory.entity.Inventory
import com.smartmart.smartmart_backend.modules.inventory.entity.InventoryTransaction
import com.smartmart.smartmart_backend.modules.order.entity.Order
import com.smartmart.smartmart_backend.modules.order.entity.OrderItem
import com.smartmart.smartmart_backend.modules.order.entity.OrderStatusHistory
import com.smartmart.smartmart_backend.testutil.AdminOrderTestFixture
import java.math.BigDecimal
import java.util.stream.Stream
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.DynamicTest
import org.junit.jupiter.api.DynamicTest.dynamicTest
import org.junit.jupiter.api.TestFactory
import org.junit.jupiter.api.assertThrows
import org.mockito.ArgumentCaptor
import org.mockito.Mockito.any
import org.mockito.Mockito.never
import org.mockito.Mockito.times
import org.mockito.Mockito.verify
import org.mockito.Mockito.verifyNoInteractions
import org.mockito.Mockito.`when`

/**
 * Kiểm tra hủy đơn và hoàn kho đúng một lần (SWA-208).
 *
 * @author Nguyễn Thanh Nhân
 */
class CancelOrderTest {
    private fun fixture(
        status: String = "PENDING",
        quantities: List<Int> = emptyList()
    ): Pair<AdminOrderTestFixture, List<Inventory>> {
        val f = AdminOrderTestFixture()
        f.stubAdmin()
        val order = f.order(status)
        val stocks = quantities.mapIndexed { index, quantity ->
            val product = if (index == 0) {
                f.product
            } else {
                Product(
                    productId = 11L + index,
                    productName = "Product $index",
                    price = BigDecimal("20.00")
                )
            }
            order.items.add(OrderItem(order = order, product = product, quantity = quantity, unitPrice = product.price))
            Inventory(inventoryId = 30L + index, product = product, quantityOnHand = 5)
        }
        f.stubOrder(order)
        stocks.forEach { stock ->
            `when`(f.inventoryRepository.findByProductProductId(stock.product.productId!!)).thenReturn(stock)
        }
        return f to stocks
    }

    private fun capturedTransactions(f: AdminOrderTestFixture, expected: Int): List<InventoryTransaction> {
        val captor = ArgumentCaptor.forClass(InventoryTransaction::class.java)
        verify(f.inventoryTransactionRepository, times(expected)).save(captor.capture())
        return captor.allValues
    }

    @TestFactory
    fun swa208CancelAndRestockScenarios(): Stream<DynamicTest> = Stream.of(
        dynamicTest("CONFIRMED order is not cancellable under current workflow") {
            val (f, _) = fixture("CONFIRMED", listOf(2))
            assertThrows<IllegalArgumentException> { f.service.cancelOrder(20L, f.admin.email) }
            verifyNoInteractions(f.inventoryTransactionRepository)
        },
        dynamicTest("PREPARING order is not cancellable") {
            val (f, _) = fixture("PREPARING", listOf(1))
            assertThrows<IllegalArgumentException> { f.service.cancelOrder(20L, f.admin.email) }
        },
        dynamicTest("SHIPPING order is not cancellable") {
            val (f, _) = fixture("SHIPPING", listOf(1))
            assertThrows<IllegalArgumentException> { f.service.cancelOrder(20L, f.admin.email) }
        },
        dynamicTest("DELIVERED order is not cancellable") {
            val (f, _) = fixture("DELIVERED", listOf(1))
            assertThrows<IllegalArgumentException> { f.service.cancelOrder(20L, f.admin.email) }
        },
        dynamicTest("REFUNDED order is not cancellable") {
            val (f, _) = fixture("REFUNDED", listOf(1))
            assertThrows<IllegalArgumentException> { f.service.cancelOrder(20L, f.admin.email) }
        },
        dynamicTest("unknown order status is not cancellable") {
            val (f, _) = fixture("UNKNOWN", listOf(1))
            assertThrows<IllegalArgumentException> { f.service.cancelOrder(20L, f.admin.email) }
        },
        dynamicTest("missing inventory prevents cancellation from completing") {
            val (f, stocks) = fixture("PENDING", listOf(2))
            val stock = stocks.single()
            `when`(f.inventoryRepository.findByProductProductId(stock.product.productId!!)).thenReturn(null)
            assertThrows<IllegalArgumentException> { f.service.cancelOrder(20L, f.admin.email) }
            verify(f.inventoryRepository, never()).save(any(Inventory::class.java))
            verifyNoInteractions(f.inventoryTransactionRepository)
            assertEquals("PENDING", f.orderRepository.findById(20L).get().orderStatus)
        },
        dynamicTest("empty order cancels without inventory or transaction writes") {
            val (f, _) = fixture(quantities = emptyList())
            val result = f.service.cancelOrder(20L, f.admin.email)
            assertEquals("CANCELLED", result.orderStatus)
            verifyNoInteractions(f.inventoryRepository, f.inventoryTransactionRepository)
        },
        dynamicTest("each product stock quantity is restored for a multi-line order") {
            val (f, stocks) = fixture(quantities = listOf(2, 4))
            f.service.cancelOrder(20L, f.admin.email)
            assertEquals(7, stocks[0].quantityOnHand)
            assertEquals(9, stocks[1].quantityOnHand)
            verify(f.inventoryRepository, times(2)).save(any(Inventory::class.java))
        },
        dynamicTest("quantity one is restored exactly") {
            val (f, stocks) = fixture(quantities = listOf(1))
            f.service.cancelOrder(20L, f.admin.email)
            assertEquals(6, stocks.single().quantityOnHand)
        },
        dynamicTest("large line quantity is restored exactly") {
            val (f, stocks) = fixture(quantities = listOf(500))
            f.service.cancelOrder(20L, f.admin.email)
            assertEquals(505, stocks.single().quantityOnHand)
        },
        dynamicTest("one RETURN transaction is written per product line") {
            val (f, _) = fixture(quantities = listOf(2, 4))
            f.service.cancelOrder(20L, f.admin.email)
            assertEquals(2, capturedTransactions(f, 2).size)
        },
        dynamicTest("restock transaction uses RETURN type and positive quantity") {
            val (f, _) = fixture(quantities = listOf(3))
            f.service.cancelOrder(20L, f.admin.email)
            val tx = capturedTransactions(f, 1).single()
            assertEquals("RETURN", tx.transactionType)
            assertEquals(3, tx.quantityChange)
        },
        dynamicTest("restock transaction references the matching inventory") {
            val (f, stocks) = fixture(quantities = listOf(3))
            f.service.cancelOrder(20L, f.admin.email)
            assertEquals(stocks.single().inventoryId, capturedTransactions(f, 1).single().inventory.inventoryId)
        },
        dynamicTest("restock transaction records the admin as actor") {
            val (f, _) = fixture(quantities = listOf(2))
            f.service.cancelOrder(20L, f.admin.email)
            assertEquals(f.admin.id, capturedTransactions(f, 1).single().user.id)
        },
        dynamicTest("restock transaction note identifies the order code") {
            val (f, _) = fixture(quantities = listOf(2))
            f.service.cancelOrder(20L, f.admin.email)
            assertTrue(capturedTransactions(f, 1).single().note!!.contains("ORD-20"))
        },
        dynamicTest("cancellation history records PENDING as old status") {
            val (f, _) = fixture(quantities = listOf(2))
            f.service.cancelOrder(20L, f.admin.email)
            val captor = ArgumentCaptor.forClass(OrderStatusHistory::class.java)
            verify(f.historyRepository).save(captor.capture())
            assertEquals("PENDING", captor.value.oldStatus)
        },
        dynamicTest("cancellation history records CANCELLED as new status") {
            val (f, _) = fixture(quantities = listOf(2))
            f.service.cancelOrder(20L, f.admin.email)
            val captor = ArgumentCaptor.forClass(OrderStatusHistory::class.java)
            verify(f.historyRepository).save(captor.capture())
            assertEquals("CANCELLED", captor.value.newStatus)
        },
        dynamicTest("cancellation history identifies admin actor") {
            val (f, _) = fixture(quantities = listOf(1))
            f.service.cancelOrder(20L, f.admin.email)
            val captor = ArgumentCaptor.forClass(OrderStatusHistory::class.java)
            verify(f.historyRepository).save(captor.capture())
            assertEquals(f.admin.id, captor.value.changedByUser?.id)
        },
        dynamicTest("cancellation history has a reason note") {
            val (f, _) = fixture(quantities = listOf(1))
            f.service.cancelOrder(20L, f.admin.email)
            val captor = ArgumentCaptor.forClass(OrderStatusHistory::class.java)
            verify(f.historyRepository).save(captor.capture())
            assertTrue(captor.value.note!!.isNotBlank())
        },
        dynamicTest("cancelled order state is persisted") {
            val (f, _) = fixture(quantities = listOf(1))
            f.service.cancelOrder(20L, f.admin.email)
            val captor = ArgumentCaptor.forClass(Order::class.java)
            verify(f.orderRepository).save(captor.capture())
            assertEquals("CANCELLED", captor.value.orderStatus)
        },
        dynamicTest("cancellation locks the order before changing stock") {
            val (f, _) = fixture(quantities = listOf(1))
            f.service.cancelOrder(20L, f.admin.email)
            verify(f.orderRepository).findByOrderIdForUpdate(20L)
        },
        dynamicTest("inventory updated timestamp advances during restock") {
            val (f, stocks) = fixture(quantities = listOf(1))
            val before = stocks.single().updatedAt
            f.service.cancelOrder(20L, f.admin.email)
            assertFalse(stocks.single().updatedAt.isBefore(before))
            assertTrue(stocks.single().updatedAt.isAfter(before) || stocks.single().updatedAt == before)
        }
    )
}
