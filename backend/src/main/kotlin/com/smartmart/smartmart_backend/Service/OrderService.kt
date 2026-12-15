package com.smartmart.smartmart_backend.Service

import com.smartmart.smartmart_backend.Dto.*
import com.smartmart.smartmart_backend.Entity.*
import com.smartmart.smartmart_backend.Repository.*
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import java.math.BigDecimal
import java.time.LocalDateTime

@Service
class OrderService(
    private val userRepository: UserRepository,
    private val addressRepository: AddressRepository,
    private val cartRepository: CartRepository,
    private val cartItemRepository: CartItemRepository,
    private val inventoryRepository: InventoryRepository,
    private val inventoryTransactionRepository: InventoryTransactionRepository,
    private val orderRepository: OrderRepository,
    private val orderItemRepository: OrderItemRepository,
    private val paymentRepository: PaymentRepository,
    private val orderStatusHistoryRepository: OrderStatusHistoryRepository
) {

    private val allowedPaymentMethods = setOf("COD", "EWALLET", "CARD", "BANK_TRANSFER")

    @Transactional
    fun createOrder(userEmail: String, request: CreateOrderRequest): OrderResponse {
        // 1. Lấy thông tin User
        val user = userRepository.findByEmail(userEmail)
            ?.takeIf { it.isActive }
            ?: throw IllegalArgumentException("Tài khoản không hợp lệ hoặc đã bị khóa")

        // 2. Validate phương thức thanh toán
        val method = request.paymentMethod.uppercase().trim()
        require(method in allowedPaymentMethods) { "Phương thức thanh toán không hợp lệ" }

        // 3. Kiểm tra địa chỉ giao hàng
        val address = addressRepository.findByAddressIdAndUser_Id(request.shippingAddressId, user.id!!)
            ?: throw IllegalArgumentException("Địa chỉ giao hàng không tồn tại hoặc không thuộc về bạn")

        // 4. Lấy giỏ hàng của user
        val cart = cartRepository.findByUser_Id(user.id!!)
            ?: throw IllegalArgumentException("Giỏ hàng đang trống, không thể đặt hàng")

        val cartItems = cartItemRepository.findByCart_CartId(cart.cartId!!)
        require(cartItems.isNotEmpty()) { "Giỏ hàng đang trống, không thể đặt hàng" }

        // 5. Kiểm tra sản phẩm và tồn kho, tính subtotal
        var subtotal = BigDecimal.ZERO
        val orderItemsToSave = mutableListOf<OrderItem>()
        val inventoryUpdates = mutableListOf<Pair<Inventory, Int>>()

        val tempOrder = Order(
            orderCode = "",
            customer = user,
            address = address,
            voucherId = request.voucherId,
            subtotal = BigDecimal.ZERO,
            totalAmount = BigDecimal.ZERO,
            customerNote = request.note
        )

        for (cartItem in cartItems) {
            val product = cartItem.product
            if (!product.isActive) {
                throw IllegalArgumentException("Sản phẩm '${product.productName}' đã ngừng kinh doanh")
            }

            val inventory = inventoryRepository.findByProduct_ProductId(product.productId!!)
                ?: throw IllegalArgumentException("Sản phẩm '${product.productName}' không tìm thấy thông tin tồn kho")

            if (inventory.quantityOnHand < cartItem.quantity) {
                throw IllegalArgumentException("Sản phẩm '${product.productName}' chỉ còn lại ${inventory.quantityOnHand} trong kho")
            }

            val unitPrice = product.price
            val lineTotal = unitPrice.multiply(BigDecimal.valueOf(cartItem.quantity.toLong()))
            subtotal = subtotal.add(lineTotal)

            val orderItem = OrderItem(
                order = tempOrder,
                product = product,
                quantity = cartItem.quantity,
                unitPrice = unitPrice
            )
            orderItemsToSave.add(orderItem)
            inventoryUpdates.add(Pair(inventory, cartItem.quantity))
        }

        // 6. Tính toán tổng tiền
        val discountAmount = BigDecimal.ZERO
        val shippingFee = BigDecimal.valueOf(30000)
        val totalAmount = subtotal.subtract(discountAmount).add(shippingFee)

        // 7. Sinh mã đơn hàng duy nhất
        val orderCode = "ORD-" + System.currentTimeMillis() + "-" + (100..999).random()

        tempOrder.orderCode = orderCode
        tempOrder.subtotal = subtotal
        tempOrder.discountAmount = discountAmount
        tempOrder.shippingFee = shippingFee
        tempOrder.totalAmount = totalAmount

        val savedOrder = orderRepository.save(tempOrder)

        // 8. Lưu OrderItems, trừ tồn kho và ghi nhận InventoryTransaction
        for ((index, orderItem) in orderItemsToSave.withIndex()) {
            orderItem.order = savedOrder
            orderItemRepository.save(orderItem)

            val (inventory, qtyChange) = inventoryUpdates[index]
            inventory.quantityOnHand -= qtyChange
            inventory.updatedAt = LocalDateTime.now()
            inventoryRepository.save(inventory)

            val tx = InventoryTransaction(
                inventory = inventory,
                user = user,
                transactionType = "SALE",
                quantityChange = -qtyChange,
                note = "Đơn hàng #${savedOrder.orderCode}"
            )
            inventoryTransactionRepository.save(tx)
        }

        // 9. Lưu Payment bản ghi PENDING
        val payment = Payment(
            order = savedOrder,
            paymentMethod = method,
            amount = totalAmount,
            paymentStatus = "PENDING"
        )
        paymentRepository.save(payment)

        // 10. Lưu OrderStatusHistory
        val history = OrderStatusHistory(
            order = savedOrder,
            changedByUser = user,
            oldStatus = null,
            newStatus = "PENDING",
            note = "Khởi tạo đơn hàng mới từ giỏ hàng"
        )
        orderStatusHistoryRepository.save(history)

        // 11. Xóa giỏ hàng (CartItems)
        cartItemRepository.deleteAll(cartItems)

        return mapToOrderResponse(savedOrder)
    }

    @Transactional(readOnly = true)
    fun getOrders(userEmail: String, page: Int, size: Int, status: String?): Map<String, Any> {
        val user = userRepository.findByEmail(userEmail)
            ?.takeIf { it.isActive }
            ?: throw IllegalArgumentException("Tài khoản không hợp lệ hoặc đã bị khóa")

        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        val orderPage = if (!status.isNullOrBlank()) {
            orderRepository.findByCustomer_IdAndOrderStatus(user.id!!, status.trim().uppercase(), pageable)
        } else {
            orderRepository.findByCustomer_Id(user.id!!, pageable)
        }

        val orderResponses = orderPage.content.map { mapToOrderResponse(it) }

        return mapOf(
            "content" to orderResponses,
            "currentPage" to orderPage.number,
            "totalPages" to orderPage.totalPages,
            "totalElements" to orderPage.totalElements,
            "size" to orderPage.size,
            "first" to orderPage.isFirst,
            "last" to orderPage.isLast,
            "empty" to orderPage.isEmpty
        )
    }

    @Transactional(readOnly = true)
    fun getOrderById(userEmail: String, orderId: Long): OrderResponse {
        val user = userRepository.findByEmail(userEmail)
            ?.takeIf { it.isActive }
            ?: throw IllegalArgumentException("Tài khoản không hợp lệ hoặc đã bị khóa")

        val order = orderRepository.findByOrderIdAndCustomer_Id(orderId, user.id!!)
            ?: throw IllegalArgumentException("Đơn hàng không tồn tại hoặc không thuộc về bạn")

        return mapToOrderResponse(order)
    }

    @Transactional(readOnly = true)
    fun getOrderStatus(userEmail: String, orderId: Long): OrderStatusResponse {
        val user = userRepository.findByEmail(userEmail)
            ?.takeIf { it.isActive }
            ?: throw IllegalArgumentException("Tài khoản không hợp lệ hoặc đã bị khóa")

        val order = orderRepository.findByOrderIdAndCustomer_Id(orderId, user.id!!)
            ?: throw IllegalArgumentException("Đơn hàng không tồn tại hoặc không thuộc về bạn")

        val payment = paymentRepository.findByOrder_OrderId(orderId)
        val paymentStatus = payment?.paymentStatus ?: order.paymentStatus

        val histories = orderStatusHistoryRepository.findByOrder_OrderIdOrderByChangedAtAsc(orderId)
        val historyDtos = histories.map { h ->
            OrderStatusHistoryDto(
                oldStatus = h.oldStatus,
                newStatus = h.newStatus,
                note = h.note,
                changedAt = h.changedAt
            )
        }

        return OrderStatusResponse(
            orderId = order.orderId!!,
            orderCode = order.orderCode,
            orderStatus = order.orderStatus,
            paymentStatus = paymentStatus,
            history = historyDtos
        )
    }

    private fun mapToOrderResponse(order: Order): OrderResponse {
        val payment = paymentRepository.findByOrder_OrderId(order.orderId!!)
        val paymentMethod = payment?.paymentMethod ?: "COD"
        val paymentStatus = payment?.paymentStatus ?: order.paymentStatus

        val itemResponses = order.items.map { item ->
            OrderItemResponse(
                productId = item.product.productId!!,
                productName = item.product.productName,
                unitPrice = item.unitPrice,
                quantity = item.quantity,
                lineTotal = item.unitPrice.multiply(BigDecimal.valueOf(item.quantity.toLong()))
            )
        }

        return OrderResponse(
            orderId = order.orderId!!,
            orderCode = order.orderCode,
            orderStatus = order.orderStatus,
            paymentStatus = paymentStatus,
            paymentMethod = paymentMethod,
            subtotal = order.subtotal,
            discountAmount = order.discountAmount,
            shippingFee = order.shippingFee,
            totalAmount = order.totalAmount,
            shippingAddress = order.address.getFullAddress(),
            customerNote = order.customerNote,
            createdAt = order.createdAt,
            items = itemResponses
        )
    }
}
