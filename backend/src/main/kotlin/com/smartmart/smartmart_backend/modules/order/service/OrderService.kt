package com.smartmart.smartmart_backend.modules.order.service

import com.smartmart.smartmart_backend.common.exception.ResourceNotFoundException
import com.smartmart.smartmart_backend.modules.address.repository.AddressRepository
import com.smartmart.smartmart_backend.modules.cart.repository.CartItemRepository
import com.smartmart.smartmart_backend.modules.cart.repository.CartRepository
import com.smartmart.smartmart_backend.modules.inventory.entity.Inventory
import com.smartmart.smartmart_backend.modules.inventory.entity.InventoryTransaction
import com.smartmart.smartmart_backend.modules.inventory.repository.InventoryRepository
import com.smartmart.smartmart_backend.modules.inventory.repository.InventoryTransactionRepository
import com.smartmart.smartmart_backend.modules.order.dto.AdminOrderDetailResponse
import com.smartmart.smartmart_backend.modules.order.dto.AdminOrderSummaryResponse
import com.smartmart.smartmart_backend.modules.order.dto.CreateOrderRequest
import com.smartmart.smartmart_backend.modules.order.dto.OrderItemResponse
import com.smartmart.smartmart_backend.modules.order.dto.OrderResponse
import com.smartmart.smartmart_backend.modules.order.dto.OrderStatusHistoryDto
import com.smartmart.smartmart_backend.modules.order.dto.OrderStatusResponse
import com.smartmart.smartmart_backend.modules.order.entity.Order
import com.smartmart.smartmart_backend.modules.order.entity.OrderItem
import com.smartmart.smartmart_backend.modules.order.entity.OrderStatusHistory
import com.smartmart.smartmart_backend.modules.order.entity.Payment
import com.smartmart.smartmart_backend.modules.order.repository.OrderItemRepository
import com.smartmart.smartmart_backend.modules.order.repository.OrderRepository
import com.smartmart.smartmart_backend.modules.order.repository.OrderStatusHistoryRepository
import com.smartmart.smartmart_backend.modules.order.repository.PaymentRepository
import com.smartmart.smartmart_backend.modules.user.repository.UserRepository
import com.smartmart.smartmart_backend.modules.voucher.entity.VoucherRedemption
import com.smartmart.smartmart_backend.modules.voucher.repository.VoucherRedemptionRepository
import com.smartmart.smartmart_backend.modules.voucher.repository.VoucherRepository
import com.smartmart.smartmart_backend.modules.voucher.service.VoucherService
import java.math.BigDecimal
import java.time.LocalDateTime
import org.springframework.data.domain.PageRequest
import org.springframework.data.domain.Sort
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional

/**
 * Xử lý đặt hàng, theo dõi đơn và thay đổi tồn kho khi quản trị đơn.
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Thanh Nhân
 * @author Nguyễn Tấn Phao
 */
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
    private val orderStatusHistoryRepository: OrderStatusHistoryRepository,
    private val voucherRepository: VoucherRepository,
    private val voucherRedemptionRepository: VoucherRedemptionRepository,
    private val voucherService: VoucherService
) {

    private val allowedPaymentMethods = setOf("COD", "EWALLET", "CARD", "BANK_TRANSFER")

    /** Y Kyly Mlô tạo đơn từ giỏ hàng (SWA-24). Nguyễn Tấn Phao đồng bộ các dòng hàng đã lưu. */
    @Transactional
    fun createOrder(userEmail: String, request: CreateOrderRequest): OrderResponse {
        val user = userRepository.findByEmail(userEmail)
            ?.takeIf { it.isActive }
            ?: throw IllegalArgumentException("Tài khoản không hợp lệ hoặc đã bị khóa")

        val method = request.paymentMethod.uppercase().trim()
        require(method in allowedPaymentMethods) { "Phương thức thanh toán không hợp lệ" }

        val address = addressRepository.findByAddressIdAndUserId(request.shippingAddressId, user.id!!)
            ?: throw IllegalArgumentException("Địa chỉ giao hàng không tồn tại hoặc không thuộc về bạn")

        val cart = cartRepository.findByUserId(user.id!!)
            ?: throw IllegalArgumentException("Giỏ hàng đang trống, không thể đặt hàng")

        val cartItems = cartItemRepository.findByCartCartId(cart.cartId!!)
        require(cartItems.isNotEmpty()) { "Giỏ hàng đang trống, không thể đặt hàng" }

        var subtotal = BigDecimal.ZERO
        val orderItemsToSave = mutableListOf<OrderItem>()
        val inventoryUpdates = mutableListOf<Pair<Inventory, Int>>()

        val tempOrder = Order(
            orderCode = "",
            customer = user,
            address = address,
            voucherId = null,
            subtotal = BigDecimal.ZERO,
            totalAmount = BigDecimal.ZERO,
            customerNote = request.note
        )

        // Đặt và hủy đơn khóa các dòng tồn kho theo cùng thứ tự.
        for (cartItem in cartItems.sortedBy { it.product.productId }) {
            require(cartItem.quantity > 0) { "Số lượng sản phẩm không hợp lệ" }
            val product = cartItem.product
            if (!product.isActive) {
                throw IllegalArgumentException("Sản phẩm '${product.productName}' đã ngừng kinh doanh")
            }

            val inventory = inventoryRepository.findByProductProductId(product.productId!!)
                ?: throw IllegalArgumentException("Sản phẩm '${product.productName}' không tìm thấy thông tin tồn kho")

            if (inventory.quantityOnHand < cartItem.quantity) {
                throw IllegalArgumentException(
                    "Sản phẩm '${product.productName}' chỉ còn lại ${inventory.quantityOnHand} trong kho"
                )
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

        // Khóa dòng voucher và kiểm tra lại hạn mức trước khi ghi nhận lượt dùng.
        val voucher = when {
            !request.voucherCode.isNullOrBlank() -> voucherRepository.findByCodeForUpdate(request.voucherCode.trim())
                ?: throw IllegalArgumentException("Mã giảm giá không tồn tại")
            request.voucherId != null -> voucherRepository.findByIdForUpdate(request.voucherId)
                ?: throw IllegalArgumentException("Mã giảm giá không tồn tại")
            else -> null
        }
        if (voucher != null) {
            voucherService.rejectionReason(voucher, subtotal)?.let { throw IllegalArgumentException(it) }
            if (request.voucherId != null && !request.voucherCode.isNullOrBlank() &&
                voucher.voucherId != request.voucherId
            ) {
                throw IllegalArgumentException("Mã giảm giá không khớp")
            }
        }
        val discountAmount = voucher?.let { voucherService.calculateDiscount(it, subtotal) } ?: BigDecimal.ZERO
        val shippingFee = BigDecimal.valueOf(30000)
        val totalAmount = subtotal.subtract(discountAmount).add(shippingFee)

        val orderCode = "ORD-" + System.currentTimeMillis() + "-" + (100..999).random()

        tempOrder.orderCode = orderCode
        tempOrder.subtotal = subtotal
        tempOrder.discountAmount = discountAmount
        tempOrder.shippingFee = shippingFee
        tempOrder.totalAmount = totalAmount
        tempOrder.voucherId = voucher?.voucherId

        val savedOrder = orderRepository.save(tempOrder)

        if (voucher != null) {
            voucherRedemptionRepository.save(VoucherRedemption(voucher = voucher, customer = user, order = savedOrder))
        }

        for ((index, orderItem) in orderItemsToSave.withIndex()) {
            orderItem.order = savedOrder

            val savedItem = orderItemRepository.save(orderItem)
            savedOrder.items.add(savedItem)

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

        val payment = Payment(
            order = savedOrder,
            paymentMethod = method,
            amount = totalAmount,
            paymentStatus = "PENDING",
            // SQL Server chỉ cho phép một giá trị NULL trong cột TransactionRef có ràng buộc UNIQUE.
            transactionRef = "SM-ORDER-${checkNotNull(savedOrder.orderId)}"
        )
        paymentRepository.save(payment)

        val history = OrderStatusHistory(
            order = savedOrder,
            changedByUser = user,
            oldStatus = null,
            newStatus = "PENDING",
            note = "Khởi tạo đơn hàng mới từ giỏ hàng"
        )
        orderStatusHistoryRepository.save(history)

        cartItemRepository.deleteAll(cartItems)

        return mapToOrderResponse(savedOrder)
    }

    /** Y Kyly Mlô phân trang lịch sử mua hàng của khách (SWA-31). */
    @Transactional(readOnly = true)
    fun getOrders(userEmail: String, page: Int, size: Int, status: String?): Map<String, Any> {
        val user = userRepository.findByEmail(userEmail)
            ?.takeIf { it.isActive }
            ?: throw IllegalArgumentException("Tài khoản không hợp lệ hoặc đã bị khóa")

        val pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"))
        val orderPage = if (!status.isNullOrBlank()) {
            orderRepository.findByCustomerIdAndOrderStatus(user.id!!, status.trim().uppercase(), pageable)
        } else {
            orderRepository.findByCustomerId(user.id!!, pageable)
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

    /** Y Kyly Mlô kiểm tra quyền xem chi tiết đơn của khách (SWA-32). */
    @Transactional(readOnly = true)
    fun getOrderById(userEmail: String, orderId: Long): OrderResponse {
        val user = userRepository.findByEmail(userEmail)
            ?.takeIf { it.isActive }
            ?: throw IllegalArgumentException("Tài khoản không hợp lệ hoặc đã bị khóa")

        val order = orderRepository.findByOrderIdAndCustomerId(orderId, user.id!!)
            ?: throw IllegalArgumentException("Đơn hàng không tồn tại hoặc không thuộc về bạn")

        return mapToOrderResponse(order)
    }

    /** Y Kyly Mlô trả về các mốc thay đổi trạng thái (SWA-29). */
    @Transactional(readOnly = true)
    fun getOrderStatus(userEmail: String, orderId: Long): OrderStatusResponse {
        val user = userRepository.findByEmail(userEmail)
            ?.takeIf { it.isActive }
            ?: throw IllegalArgumentException("Tài khoản không hợp lệ hoặc đã bị khóa")

        val order = orderRepository.findByOrderIdAndCustomerId(orderId, user.id!!)
            ?: throw IllegalArgumentException("Đơn hàng không tồn tại hoặc không thuộc về bạn")

        val payment = paymentRepository.findByOrderOrderId(orderId)
        val paymentStatus = payment?.paymentStatus ?: order.paymentStatus

        val histories = orderStatusHistoryRepository.findByOrderOrderIdOrderByChangedAtAsc(orderId)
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

    /** Nguyễn Thanh Nhân lọc đơn quản trị, Nguyễn Tấn Phao tích hợp truy vấn theo trang (SWA-199). */
    @Transactional(readOnly = true)
    fun getAdminOrders(page: Int, size: Int, status: String?): Map<String, Any> {
        require(page >= 0) { "Số trang không hợp lệ" }
        require(size in 1..100) { "Kích thước trang phải từ 1 đến 100" }
        if (!status.isNullOrBlank()) {
            require(
                status.trim().uppercase() in
                    setOf("PENDING", "CONFIRMED", "PREPARING", "SHIPPING", "DELIVERED", "CANCELLED", "REFUNDED")
            ) {
                "Trạng thái đơn hàng không hợp lệ"
            }
        }
        val pageable = PageRequest.of(page, size)
        val pageResult = if (status.isNullOrBlank()) {
            orderRepository.findAllByOrderByCreatedAtDesc(pageable)
        } else {
            orderRepository.findByOrderStatusOrderByCreatedAtDesc(status.trim().uppercase(), pageable)
        }
        return mapOf(
            "content" to pageResult.content.map { order ->
                AdminOrderSummaryResponse(
                    orderId = order.orderId!!,
                    orderCode = order.orderCode,
                    customerId = order.customer.id!!,
                    customerName = order.customer.fullName,
                    customerEmail = order.customer.email,
                    orderStatus = order.orderStatus,
                    paymentStatus = paymentRepository.findByOrderOrderId(order.orderId!!)
                        ?.paymentStatus ?: order.paymentStatus,
                    subtotal = order.subtotal,
                    discountAmount = order.discountAmount,
                    shippingFee = order.shippingFee,
                    totalAmount = order.totalAmount,
                    createdAt = order.createdAt
                )
            },
            "currentPage" to pageResult.number,
            "totalPages" to pageResult.totalPages,
            "totalElements" to pageResult.totalElements,
            "size" to pageResult.size,
            "first" to pageResult.isFirst,
            "last" to pageResult.isLast,
            "empty" to pageResult.isEmpty
        )
    }

    /** Nguyễn Thanh Nhân lấy chi tiết đơn, Nguyễn Tấn Phao bổ sung xử lý số điện thoại (SWA-202). */
    @Transactional(readOnly = true)
    fun getAdminOrder(orderId: Long): AdminOrderDetailResponse {
        val order = orderRepository.findById(orderId).orElseThrow {
            ResourceNotFoundException("Đơn hàng không tồn tại")
        }
        val payment = paymentRepository.findByOrderOrderId(orderId)
        val customerPhone: String? = order.customer.phone
        return AdminOrderDetailResponse(
            orderId = order.orderId!!,
            orderCode = order.orderCode,
            customerId = order.customer.id!!,
            customerName = order.customer.fullName,
            customerEmail = order.customer.email,
            customerPhone = customerPhone ?: "Chưa cập nhật",
            items = order.items.map { item ->
                OrderItemResponse(
                    item.product.productId!!,
                    item.product.productName,
                    item.unitPrice,
                    item.quantity,
                    item.unitPrice.multiply(BigDecimal.valueOf(item.quantity.toLong()))
                )
            },
            shippingAddress = order.address.getFullAddress(),
            recipientName = order.address.recipientName,
            recipientPhone = order.address.phone,
            voucherId = order.voucherId,
            discountAmount = order.discountAmount,
            subtotal = order.subtotal,
            shippingFee = order.shippingFee,
            totalAmount = order.totalAmount,
            orderStatus = order.orderStatus,
            paymentStatus = payment?.paymentStatus ?: order.paymentStatus,
            paymentMethod = payment?.paymentMethod ?: "COD",
            customerNote = order.customerNote,
            createdAt = order.createdAt
        )
    }

    /** Nguyễn Thanh Nhân xác nhận đơn đang chờ xử lý (SWA-205). */
    @Transactional
    fun confirmOrder(orderId: Long, adminEmail: String): AdminOrderDetailResponse {
        val admin = userRepository.findByEmail(adminEmail)?.takeIf { it.isActive && it.role == "ADMIN" }
            ?: throw IllegalArgumentException("Tài khoản quản trị không hợp lệ")
        val order =
            orderRepository.findByOrderIdForUpdate(orderId) ?: throw ResourceNotFoundException("Đơn hàng không tồn tại")
        require(order.orderStatus == "PENDING") { "Chỉ đơn hàng PENDING mới được xác nhận" }
        order.orderStatus = "CONFIRMED"
        orderStatusHistoryRepository.save(
            OrderStatusHistory(
                order = order,
                changedByUser = admin,
                oldStatus = "PENDING",
                newStatus = "CONFIRMED",
                note = "Đơn hàng được quản trị viên xác nhận"
            )
        )
        orderRepository.save(order)
        return getAdminOrder(orderId)
    }

    /** Nguyễn Thanh Nhân hủy đơn và hoàn lại tồn kho (SWA-208). */
    @Transactional
    fun cancelOrder(orderId: Long, adminEmail: String): AdminOrderDetailResponse {
        val admin = userRepository.findByEmail(adminEmail)?.takeIf { it.isActive && it.role == "ADMIN" }
            ?: throw IllegalArgumentException("Tài khoản quản trị không hợp lệ")
        val order =
            orderRepository.findByOrderIdForUpdate(orderId) ?: throw ResourceNotFoundException("Đơn hàng không tồn tại")
        require(order.orderStatus == "PENDING") { "Chỉ đơn hàng PENDING mới được hủy và hoàn kho" }
        order.items.sortedBy { it.product.productId }.forEach { item ->
            val inventory = inventoryRepository.findByProductProductId(item.product.productId!!)
                ?: throw IllegalArgumentException("Không tìm thấy tồn kho cho sản phẩm ${item.product.productId}")
            inventory.quantityOnHand += item.quantity
            inventory.updatedAt = LocalDateTime.now()
            inventoryRepository.save(inventory)
            inventoryTransactionRepository.save(
                InventoryTransaction(
                    inventory = inventory,
                    user = admin,
                    transactionType = "RETURN",
                    quantityChange = item.quantity,
                    note = "Hoàn kho khi hủy đơn hàng #${order.orderCode}"
                )
            )
        }
        order.orderStatus = "CANCELLED"
        orderStatusHistoryRepository.save(
            OrderStatusHistory(
                order = order,
                changedByUser = admin,
                oldStatus = "PENDING",
                newStatus = "CANCELLED",
                note = "Đơn hàng được quản trị viên hủy"
            )
        )
        orderRepository.save(order)
        return getAdminOrder(orderId)
    }

    private fun mapToOrderResponse(order: Order): OrderResponse {
        val payment = paymentRepository.findByOrderOrderId(order.orderId!!)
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
