package com.example.smartmart.feature.cart.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.smartmart.core.designsystem.component.CustomerBottomBar
import com.example.smartmart.core.designsystem.component.SmartMartBackButton
import com.example.smartmart.feature.cart.domain.CartGateway
import com.example.smartmart.feature.cart.domain.CartItemResponse
import com.example.smartmart.feature.cart.domain.CartResponse
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch

private val CartGreen = Color(0xFF16A34A)
private val CartBackground = Color(0xFFF8FAF9)
private val CartText = Color(0xFF111827)
private val CartGray = Color(0xFF6B7280)

/**
 * Hiển thị giỏ, điều chỉnh số lượng và chuyển sang thanh toán (SWA-19, SWA-20, SWA-21, SWA-24).
 *
 * @author Nguyễn Tấn Phao
 * @author Phạm Hồng Phong
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerCartScreen(
    repository: CartGateway,
    checkoutBusy: Boolean,
    startCheckout: (CartResponse) -> Unit,
    checkoutContent: @Composable (back: () -> Unit, finish: () -> Unit) -> Unit,
    onBackClick: () -> Unit,
    onAccountClick: () -> Unit,
    onContinueShopping: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var cartItems by remember {
        mutableStateOf<List<CartItemResponse>>(emptyList())
    }

    var subtotal by remember {
        mutableStateOf(BigDecimal.ZERO)
    }

    var totalItems by remember {
        mutableIntStateOf(0)
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var isUpdating by remember {
        mutableStateOf(false)
    }

    var errorMessage by remember {
        mutableStateOf<String?>(null)
    }

    var notice by remember {
        mutableStateOf<String?>(null)
    }

    var refreshKey by remember {
        mutableIntStateOf(0)
    }

    var showCheckout by remember {
        mutableStateOf(false)
    }

    fun applyCart(items: List<CartItemResponse>, newSubtotal: BigDecimal, newTotalItems: Int) {
        cartItems = items
        subtotal = newSubtotal
        totalItems = newTotalItems
    }

    LaunchedEffect(refreshKey) {
        isLoading = true
        errorMessage = null

        repository.getCart()
            .onSuccess { cart ->
                applyCart(
                    cart.items,
                    cart.subtotal,
                    cart.totalItems
                )
            }
            .onFailure { error ->
                errorMessage = error.message
                    ?: "Không thể tải giỏ hàng."
            }

        isLoading = false
    }

    fun updateQuantity(item: CartItemResponse, quantity: Int) {
        if (isUpdating) return

        if (quantity <= 0) return

        if (quantity > item.quantityOnHand) {
            notice = "Số lượng vượt quá tồn kho."
            return
        }

        isUpdating = true
        scope.launch {
            notice = null

            repository.updateItem(
                productId = item.productId,
                quantity = quantity
            ).onSuccess { cart ->

                applyCart(
                    cart.items,
                    cart.subtotal,
                    cart.totalItems
                )
            }.onFailure { error ->

                notice = error.message
                    ?: "Không thể cập nhật số lượng."
            }

            isUpdating = false
        }
    }

    fun removeItem(item: CartItemResponse) {
        if (isUpdating) return

        isUpdating = true
        scope.launch {
            notice = null

            repository.removeItem(item.productId)
                .onSuccess { cart ->

                    applyCart(
                        cart.items,
                        cart.subtotal,
                        cart.totalItems
                    )

                    notice = "Đã xóa sản phẩm khỏi giỏ hàng."
                }
                .onFailure { error ->

                    notice = error.message
                        ?: "Không thể xóa sản phẩm."
                }

            isUpdating = false
        }
    }

    fun formatMoney(value: BigDecimal): String = NumberFormat
        .getNumberInstance(
            Locale.forLanguageTag("vi-VN")
        )
        .format(value) + " đ"

    if (showCheckout) {
        checkoutContent(
            {
                showCheckout = false
                refreshKey++
            },

            {
                showCheckout = false
                refreshKey++
                onContinueShopping()
            }
        )

        return
    }

    Scaffold(
        containerColor = CartBackground,

        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Giỏ hàng",
                        fontWeight = FontWeight.Bold,
                        color = CartText
                    )
                },

                navigationIcon = {
                    SmartMartBackButton(
                        onClick = onBackClick
                    )
                },

                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },

        bottomBar = {
            CustomerBottomBar(
                onAccountClick = onAccountClick,
                onCartClick = {},
                selectedIndex = 2
            )
        }

    ) { innerPadding ->

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = CartGreen
                        )
                    }
                }

                errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),

                        horizontalAlignment =
                        Alignment.CenterHorizontally,

                        verticalArrangement =
                        Arrangement.Center
                    ) {
                        Text(
                            text = errorMessage
                                ?: "Có lỗi xảy ra.",
                            color = CartText
                        )

                        Spacer(Modifier.height(12.dp))

                        Button(
                            onClick = {
                                refreshKey++
                            },

                            colors = ButtonDefaults.buttonColors(
                                containerColor = CartGreen
                            )
                        ) {
                            Text("Thử lại")
                        }
                    }
                }

                cartItems.isEmpty() -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),

                        horizontalAlignment =
                        Alignment.CenterHorizontally,

                        verticalArrangement =
                        Arrangement.Center
                    ) {
                        Text(
                            text = "\uD83D\uDED2",
                            fontSize = 58.sp
                        )

                        Spacer(Modifier.height(12.dp))

                        Text(
                            text = "Giỏ hàng đang trống",
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = CartText
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = "Hãy chọn sản phẩm bạn muốn mua.",
                            color = CartGray
                        )

                        Spacer(Modifier.height(18.dp))

                        Button(
                            onClick = onContinueShopping,

                            colors = ButtonDefaults.buttonColors(
                                containerColor = CartGreen
                            )
                        ) {
                            Text("Tiếp tục mua sắm")
                        }
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.weight(1f),

                        contentPadding =
                        PaddingValues(16.dp),

                        verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            Text(
                                text = "$totalItems sản phẩm trong giỏ",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = CartText
                            )
                        }

                        if (notice != null) {
                            item {
                                Text(
                                    text = notice ?: "",
                                    color = CartGreen,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        items(
                            items = cartItems,
                            key = { it.productId }
                        ) { item ->

                            CartItemCard(
                                item = item,
                                isUpdating = isUpdating,

                                formatMoney = ::formatMoney,

                                onDecrease = {
                                    updateQuantity(
                                        item,
                                        item.quantity - 1
                                    )
                                },

                                onIncrease = {
                                    updateQuantity(
                                        item,
                                        item.quantity + 1
                                    )
                                },

                                onRemove = {
                                    removeItem(item)
                                }
                            )
                        }
                    }

                    Surface(
                        color = Color.White,
                        shadowElevation = 5.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),

                            verticalArrangement =
                            Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),

                                horizontalArrangement =
                                Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Tạm tính",
                                    color = CartGray
                                )

                                Text(
                                    text = formatMoney(subtotal),
                                    fontWeight = FontWeight.Bold,
                                    color = CartText
                                )
                            }

                            Text(
                                text = "Phí giao hàng và các khoản khác (nếu có) sẽ được tính ở bước tiếp theo.",
                                fontSize = 11.sp,
                                color = CartGray
                            )

                            // Tiếp tục thanh toán (SWA-24).

                            Button(
                                onClick = {
                                    startCheckout(
                                        CartResponse(
                                            items = cartItems,
                                            totalItems = totalItems,
                                            subtotal = subtotal
                                        )
                                    )

                                    showCheckout = true
                                },

                                enabled = !isUpdating &&
                                    !checkoutBusy &&
                                    cartItems.isNotEmpty() &&
                                    cartItems.all { it.quantity in 1..it.quantityOnHand && it.stockStatus == "IN_STOCK" },

                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),

                                shape = RoundedCornerShape(12.dp),

                                colors = ButtonDefaults.buttonColors(
                                    containerColor = CartGreen
                                )
                            ) {
                                Text(
                                    text = "Tiếp tục thanh toán",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            if (notice != null) {
                                Text(
                                    text = notice ?: "",
                                    fontSize = 12.sp,
                                    color = CartGray
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemCard(
    item: CartItemResponse,
    isUpdating: Boolean,
    formatMoney: (BigDecimal) -> String,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onRemove: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),

        shape = RoundedCornerShape(14.dp),

        colors = CardDefaults.cardColors(
            containerColor = Color.White
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),

            horizontalArrangement =
            Arrangement.spacedBy(12.dp),

            verticalAlignment =
            Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(88.dp)
                    .background(
                        Color(0xFFF3F4F6),
                        RoundedCornerShape(10.dp)
                    ),

                contentAlignment = Alignment.Center
            ) {
                if (!item.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = item.imageUrl,

                        contentDescription =
                        item.productName,

                        modifier = Modifier.fillMaxSize(),

                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = "\uD83D\uDED2",
                        fontSize = 32.sp
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),

                verticalArrangement =
                Arrangement.spacedBy(5.dp)
            ) {
                Text(
                    text = item.productName,
                    fontWeight = FontWeight.SemiBold,
                    color = CartText,
                    maxLines = 2
                )

                Text(
                    text = formatMoney(item.price),
                    color = CartGreen,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = "Tồn kho: ${item.quantityOnHand}",
                    color = CartGray,
                    fontSize = 11.sp
                )

                Row(
                    verticalAlignment =
                    Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onDecrease,

                        enabled = !isUpdating &&
                            item.quantity > 1,

                        contentPadding = PaddingValues(0.dp),

                        modifier = Modifier.size(34.dp)
                    ) {
                        Text("−")
                    }

                    Text(
                        text = item.quantity.toString(),

                        modifier = Modifier.padding(
                            horizontal = 12.dp
                        ),

                        fontWeight = FontWeight.Bold
                    )

                    OutlinedButton(
                        onClick = onIncrease,

                        enabled = !isUpdating &&
                            item.quantity < item.quantityOnHand,

                        contentPadding = PaddingValues(0.dp),

                        modifier = Modifier.size(34.dp)
                    ) {
                        Text("+")
                    }
                }

                TextButton(
                    onClick = onRemove,
                    enabled = !isUpdating,

                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = "Xóa sản phẩm",
                        color = Color(0xFFDC2626),
                        fontSize = 12.sp
                    )
                }
            }

            Text(
                text = formatMoney(item.lineTotal),
                fontWeight = FontWeight.Bold,
                color = CartText,
                fontSize = 12.sp
            )
        }
    }
}
