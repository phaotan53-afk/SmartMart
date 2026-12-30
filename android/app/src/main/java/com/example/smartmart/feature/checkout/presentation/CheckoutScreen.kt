package com.example.smartmart.feature.checkout.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartmart.core.designsystem.component.SmartMartBackButton
import com.example.smartmart.core.designsystem.theme.SmartMartTheme
import com.example.smartmart.feature.cart.domain.CartItemResponse
import com.example.smartmart.feature.cart.domain.CartResponse
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

private val CheckoutGreen = Color(0xFF16A34A)
private val CheckoutBackground = Color(0xFFF8FAF9)
private val CheckoutDark = Color(0xFF111827)
private val CheckoutGray = Color(0xFF64748B)

/**
 * Chọn địa chỉ, áp dụng voucher và kiểm tra tổng tiền trước khi đặt hàng (SWA-181, SWA-185, SWA-188).
 *
 * @author Phạm Hồng Phong
 * @author Nguyễn Tấn Phao
 */
@Composable
fun CheckoutScreen(viewModel: CheckoutViewModel, onBackClick: () -> Unit, onOrderFinished: () -> Unit) {
    val state by viewModel.state.collectAsState()

    var confirmOrder by remember {
        mutableStateOf(false)
    }

    BackHandler {
        if (!state.busy) {
            if (state.order != null) {
                onOrderFinished()
            } else {
                onBackClick()
            }
        }
    }

    CheckoutContent(
        state = state,

        onBackClick = {
            if (!state.busy) {
                if (state.order != null) {
                    onOrderFinished()
                } else {
                    onBackClick()
                }
            }
        },

        onRecipientChange = viewModel::setRecipient,
        onPhoneChange = viewModel::setPhone,
        onAddressChange = viewModel::setAddress,
        onAddressSelected = viewModel::selectAddress,
        onNoteChange = viewModel::setNote,
        onVoucherChange = viewModel::setVoucher,
        onApplyVoucher = viewModel::applyVoucher,
        onRemoveVoucher = viewModel::removeVoucher,

        onPlaceOrder = {
            if (viewModel.validateOrder()) {
                confirmOrder = true
            }
        },

        onOrderFinished = onOrderFinished
    )

    if (confirmOrder) {
        AlertDialog(
            onDismissRequest = {
                confirmOrder = false
            },

            title = {
                Text("Xác nhận đặt hàng")
            },

            text = {
                val selectedAddress = state.selectedAddress

                Text(
                    "Người nhận: ${
                        selectedAddress?.recipientName
                            ?: state.recipientName
                    }\n" +
                        "Số điện thoại: ${
                            selectedAddress?.phone
                                ?: state.phone
                        }\n" +
                        "Địa chỉ: ${
                            selectedAddress?.fullAddress
                                ?: state.address
                        }\n" +
                        "Tạm tính: ${checkoutMoney(state.cart.subtotal)}\n" +
                        "Giảm giá: ${checkoutMoney(state.discount.negate())}\n" +
                        "Phí giao hàng: ${checkoutMoney(state.shippingFee)}\n" +
                        "Tổng thanh toán: ${checkoutMoney(state.grandTotal)}\n" +
                        "Bạn có muốn đặt hàng không?"
                )
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        confirmOrder = false
                        viewModel.placeOrder()
                    }
                ) {
                    Text(
                        "Xác nhận",
                        color = CheckoutGreen
                    )
                }
            },

            dismissButton = {
                TextButton(
                    onClick = {
                        confirmOrder = false
                    }
                ) {
                    Text("Quay lại")
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutContent(
    state: CheckoutUiState,
    onBackClick: () -> Unit = {},
    onRecipientChange: (String) -> Unit = {},
    onPhoneChange: (String) -> Unit = {},
    onAddressChange: (String) -> Unit = {},
    onAddressSelected: (Long) -> Unit = {},
    onNoteChange: (String) -> Unit = {},
    onVoucherChange: (String) -> Unit = {},
    onApplyVoucher: () -> Unit = {},
    onRemoveVoucher: () -> Unit = {},
    onPlaceOrder: () -> Unit = {},
    onOrderFinished: () -> Unit = {}
) {
    val order = state.order

    Scaffold(
        containerColor = CheckoutBackground,

        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Thanh toán",
                        fontWeight = FontWeight.Bold,
                        color = CheckoutDark
                    )
                },

                navigationIcon = {
                    if (!state.busy) {
                        SmartMartBackButton(
                            onClick = onBackClick
                        )
                    }
                },

                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },

        bottomBar = {
            if (order == null) {
                Surface(
                    color = Color.White,
                    shadowElevation = 5.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(16.dp),

                        verticalArrangement =
                        Arrangement.spacedBy(8.dp)
                    ) {
                        MoneyRow(
                            label = "Tổng thanh toán",
                            amount = state.grandTotal,
                            emphasized = true
                        )

                        state.error?.let {
                            Text(
                                text = it,
                                color = MaterialTheme.colorScheme.error,
                                fontSize = 13.sp
                            )
                        }

                        Button(
                            onClick = onPlaceOrder,

                            enabled = !state.busy &&
                                state.cart.items.isNotEmpty() &&
                                state.selectedAddressId != null,

                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),

                            shape = RoundedCornerShape(12.dp),

                            colors = ButtonDefaults.buttonColors(
                                containerColor = CheckoutGreen
                            )
                        ) {
                            if (state.placingOrder) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )

                                Spacer(Modifier.width(8.dp))

                                Text("Đang đặt hàng...")
                            } else {
                                Text(
                                    text = "Xác nhận đặt hàng",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->

        if (order != null) {
            // Giao diện đặt hàng thành công

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(24.dp),

                horizontalAlignment =
                Alignment.CenterHorizontally,

                verticalArrangement =
                Arrangement.Center
            ) {
                Text(
                    text = "\u2713",
                    fontSize = 60.sp,
                    color = CheckoutGreen
                )

                Text(
                    text = "Đặt hàng thành công",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = CheckoutDark
                )

                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Mã đơn hàng: ${order.orderId}",
                    color = CheckoutDark
                )

                Text(
                    text = "Tổng tiền: ${
                        checkoutMoney(order.totalAmount ?: state.grandTotal)
                    }",
                    color = CheckoutGreen
                )

                Spacer(Modifier.height(20.dp))

                Button(
                    onClick = onOrderFinished,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CheckoutGreen
                    )
                ) {
                    Text("Tiếp tục mua sắm")
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),

                verticalArrangement =
                Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Kiểm tra thông tin trước khi đặt hàng",
                    color = CheckoutGray,
                    fontSize = 13.sp
                )

                // Địa chỉ giao hàng đã lưu

                CheckoutCard("Địa chỉ nhận hàng") {
                    if (state.loadingAddresses) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                            Arrangement.Center,
                            verticalAlignment =
                            Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = CheckoutGreen,
                                strokeWidth = 2.dp
                            )

                            Spacer(Modifier.width(10.dp))

                            Text(
                                "Đang tải địa chỉ...",
                                color = CheckoutGray,
                                fontSize = 13.sp
                            )
                        }
                    }

                    state.addressError?.let { message ->
                        Text(
                            text = message,
                            color = MaterialTheme.colorScheme.error,
                            fontSize = 13.sp
                        )
                    }

                    if (
                        !state.loadingAddresses &&
                        state.addresses.isEmpty()
                    ) {
                        Text(
                            text = "Bạn chưa có địa chỉ giao hàng đã lưu.",
                            color = CheckoutGray,
                            fontSize = 13.sp
                        )

                        Text(
                            text = "Vui lòng thêm địa chỉ trong mục Sổ địa chỉ trước khi đặt hàng.",
                            color = CheckoutGray,
                            fontSize = 12.sp
                        )
                    }

                    state.addresses.forEach { address ->

                        val selected =
                            state.selectedAddressId == address.addressId

                        Card(
                            modifier = Modifier.fillMaxWidth(),

                            onClick = {
                                if (!state.busy) {
                                    onAddressSelected(address.addressId)
                                }
                            },

                            enabled = !state.busy,

                            shape = RoundedCornerShape(12.dp),

                            colors = CardDefaults.cardColors(
                                containerColor = if (selected) {
                                    Color(0xFFF0FDF4)
                                } else {
                                    Color.White
                                }
                            ),

                            border = androidx.compose.foundation.BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) {
                                    CheckoutGreen
                                } else {
                                    Color(0xFFE2E8F0)
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),

                                verticalAlignment =
                                Alignment.CenterVertically
                            ) {
                                RadioButton(
                                    selected = selected,

                                    onClick = {
                                        if (!state.busy) {
                                            onAddressSelected(
                                                address.addressId
                                            )
                                        }
                                    },

                                    enabled = !state.busy,

                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = CheckoutGreen
                                    )
                                )

                                Spacer(Modifier.width(8.dp))

                                Column(
                                    modifier = Modifier.weight(1f),

                                    verticalArrangement =
                                    Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment =
                                        Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = address.recipientName,
                                            fontWeight = FontWeight.Bold,
                                            color = CheckoutDark
                                        )

                                        if (address.isDefault) {
                                            Spacer(Modifier.width(8.dp))

                                            Surface(
                                                color = Color(0xFFDCFCE7),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = "Mặc định",
                                                    modifier = Modifier.padding(
                                                        horizontal = 7.dp,
                                                        vertical = 3.dp
                                                    ),
                                                    color = Color(0xFF15803D),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = address.phone,
                                        color = CheckoutGray,
                                        fontSize = 13.sp
                                    )

                                    Text(
                                        text = address.fullAddress,
                                        color = CheckoutDark,
                                        fontSize = 13.sp
                                    )

                                    if (selected) {
                                        Text(
                                            text = "Đang chọn địa chỉ này",
                                            color = CheckoutGreen,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Ghi chú đơn hàng

                CheckoutCard("Ghi chú đơn hàng") {
                    CheckoutField(
                        value = state.note,
                        onChange = onNoteChange,
                        label = "Ghi chú (không bắt buộc)",
                        enabled = !state.busy,
                        multiline = true
                    )
                }

                // Danh sách sản phẩm đặt mua

                CheckoutCard("Sản phẩm đặt mua") {
                    if (state.cart.items.isEmpty()) {
                        Text(
                            "Giỏ hàng đang trống",
                            color = CheckoutGray
                        )
                    }

                    state.cart.items.forEach { item ->

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement =
                            Arrangement.spacedBy(8.dp)
                        ) {
                            Column(
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = item.productName,
                                    fontWeight = FontWeight.SemiBold,
                                    color = CheckoutDark
                                )

                                Text(
                                    text = "Số lượng: ${item.quantity}",
                                    fontSize = 12.sp,
                                    color = CheckoutGray
                                )

                                if (
                                    item.quantity > item.quantityOnHand ||
                                    item.stockStatus == "OUT_OF_STOCK"
                                ) {
                                    Text(
                                        text = "Không đủ tồn kho",
                                        color = MaterialTheme.colorScheme.error,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            Text(
                                text = checkoutMoney(item.lineTotal),
                                color = CheckoutGreen,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        HorizontalDivider(
                            color = Color(0xFFE5E7EB)
                        )
                    }
                }

                // Voucher

                CheckoutCard("Mã giảm giá") {
                    CheckoutField(
                        value = state.voucherInput,
                        onChange = onVoucherChange,
                        label = "Nhập mã giảm giá",
                        enabled = !state.busy
                    )

                    Row(
                        horizontalArrangement =
                        Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onApplyVoucher,

                            enabled = !state.busy &&
                                state.cart.items.isNotEmpty(),

                            modifier = Modifier.weight(1f),

                            colors = ButtonDefaults.buttonColors(
                                containerColor = CheckoutGreen
                            )
                        ) {
                            if (state.checkingVoucher) {
                                Text("Đang kiểm tra...")
                            } else {
                                Text("Áp dụng")
                            }
                        }

                        if (state.voucherInput.isNotEmpty()) {
                            OutlinedButton(
                                onClick = onRemoveVoucher,
                                enabled = !state.busy
                            ) {
                                Text("Xóa mã")
                            }
                        }
                    }

                    state.voucherMessage?.let {
                        Text(
                            text = it,

                            color = if (state.voucherError) {
                                MaterialTheme.colorScheme.error
                            } else {
                                CheckoutGreen
                            },

                            fontSize = 13.sp
                        )
                    }
                }

                // Chi tiết thanh toán

                CheckoutCard("Chi tiết thanh toán") {
                    MoneyRow(
                        label = "Tạm tính",
                        amount = state.cart.subtotal
                    )

                    MoneyRow(
                        label = "Giảm giá",
                        amount = state.discount.negate()
                    )

                    MoneyRow(
                        label = "Phí giao hàng",
                        amount = state.shippingFee
                    )

                    HorizontalDivider(
                        color = Color(0xFFE5E7EB)
                    )

                    MoneyRow(
                        label = "Tổng thanh toán",
                        amount = state.grandTotal,
                        emphasized = true
                    )

                    Text(
                        text = "Tổng tiền cuối cùng do máy chủ xác nhận khi đặt hàng.",
                        color = CheckoutGray,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun CheckoutCard(title: String, content: @Composable ColumnScope.() -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),

        colors = CardDefaults.cardColors(
            containerColor = Color.White
        ),

        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),

            verticalArrangement =
            Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = CheckoutDark
            )

            content()
        }
    }
}

@Composable
private fun CheckoutField(
    value: String,
    onChange: (String) -> Unit,
    label: String,
    enabled: Boolean,
    keyboardType: KeyboardType = KeyboardType.Text,
    multiline: Boolean = false
) {
    OutlinedTextField(
        value = value,

        onValueChange = onChange,

        label = {
            Text(label)
        },

        enabled = enabled,

        singleLine = !multiline,

        keyboardOptions = KeyboardOptions(
            keyboardType = keyboardType
        ),

        modifier = Modifier.fillMaxWidth(),

        shape = RoundedCornerShape(12.dp),

        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = CheckoutGreen,
            focusedLabelColor = CheckoutGreen,
            focusedTextColor = CheckoutDark,
            unfocusedTextColor = CheckoutDark,
            unfocusedLabelColor = CheckoutGray,
            unfocusedBorderColor = Color(0xFFCBD5E1)
        )
    )
}

@Composable
private fun MoneyRow(label: String, amount: BigDecimal, emphasized: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),

        horizontalArrangement =
        Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = CheckoutDark,

            fontWeight = if (emphasized) {
                FontWeight.Bold
            } else {
                FontWeight.Normal
            }
        )

        Text(
            text = checkoutMoney(amount),

            color = if (emphasized) {
                CheckoutGreen
            } else {
                CheckoutDark
            },

            fontWeight = FontWeight.Bold
        )
    }
}

private fun checkoutMoney(value: BigDecimal): String = NumberFormat
    .getNumberInstance(
        Locale.forLanguageTag("vi-VN")
    )
    .format(value) + " đ"

// Preview

@Preview(
    showBackground = true,
    widthDp = 390,
    heightDp = 850
)
@Composable
private fun CheckoutPreview() {
    val sampleCart = CartResponse(
        items = listOf(
            CartItemResponse(
                productId = 1L,
                productName = "Sữa tươi",
                price = BigDecimal("25000"),
                quantity = 2,
                quantityOnHand = 10,
                lineTotal = BigDecimal("50000"),
                stockStatus = "IN_STOCK"
            )
        ),

        totalItems = 2,
        subtotal = BigDecimal("50000")
    )

    SmartMartTheme(
        darkTheme = false,
        dynamicColor = false
    ) {
        CheckoutContent(
            state = CheckoutUiState(cart = sampleCart)
        )
    }
}
