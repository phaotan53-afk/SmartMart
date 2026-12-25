
package com.example.smartmart.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import coil3.compose.AsyncImage
import com.example.smartmart.model.CartItemResponse
import com.example.smartmart.model.CartResponse
import com.example.smartmart.repository.AddressRepository
import com.example.smartmart.repository.CartRepository
import com.example.smartmart.repository.CheckoutRepository
import com.example.smartmart.service.RetrofitClient
import com.example.smartmart.service.address.AddressApiService
import com.example.smartmart.service.cart.CartApiService
import com.example.smartmart.service.checkout.CheckoutApiService
import com.example.smartmart.viewmodel.CheckoutViewModel
import kotlinx.coroutines.launch
import java.math.BigDecimal
import java.text.NumberFormat
import java.util.Locale

private val CartGreen = Color(0xFF16A34A)
private val CartBackground = Color(0xFFF8FAF9)
private val CartText = Color(0xFF111827)
private val CartGray = Color(0xFF6B7280)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerCartScreen(
    onBackClick: () -> Unit,
    onAccountClick: () -> Unit,
    onContinueShopping: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    // Dùng chung một Retrofit cho Cart, Checkout và Address.
    val retrofit = remember(context) {
        RetrofitClient.create(context.applicationContext)
    }

    val repository = remember(retrofit) {
        CartRepository(
            retrofit.create(CartApiService::class.java)
        )
    }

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

    // ==========================================
    // SPRINT 3: SWA-24, SWA-71, SWA-72
    // Khởi tạo CheckoutViewModel
    // ==========================================

    val checkoutFactory = remember(retrofit) {
        object : ViewModelProvider.Factory {

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>
            ): T {

                require(
                    modelClass == CheckoutViewModel::class.java
                )

                val checkoutRepository = CheckoutRepository(
                    retrofit.create(
                        CheckoutApiService::class.java
                    )
                )

                val addressRepository = AddressRepository(
                    retrofit.create(
                        AddressApiService::class.java
                    )
                )

                return CheckoutViewModel(
                    repository = checkoutRepository,
                    addressRepository = addressRepository
                ) as T
            }
        }
    }

    val checkoutViewModel: CheckoutViewModel =
        viewModel(factory = checkoutFactory)

    val checkoutState by checkoutViewModel.state.collectAsState()

    var showCheckout by remember {
        mutableStateOf(false)
    }

    // Cập nhật dữ liệu giỏ hàng

    fun applyCart(
        items: List<CartItemResponse>,
        newSubtotal: BigDecimal,
        newTotalItems: Int
    ) {
        cartItems = items
        subtotal = newSubtotal
        totalItems = newTotalItems
    }

    // Tải dữ liệu giỏ hàng từ Backend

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

    // Cập nhật số lượng sản phẩm

    fun updateQuantity(
        item: CartItemResponse,
        quantity: Int
    ) {
        if (isUpdating) return

        if (quantity <= 0) return

        if (quantity > item.quantityOnHand) {
            notice = "Số lượng vượt quá tồn kho."
            return
        }

        scope.launch {

            isUpdating = true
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

    // Xóa sản phẩm khỏi giỏ hàng

    fun removeItem(item: CartItemResponse) {

        if (isUpdating) return

        scope.launch {

            isUpdating = true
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

    // Định dạng tiền Việt Nam

    fun formatMoney(value: BigDecimal): String {

        return NumberFormat
            .getNumberInstance(
                Locale.forLanguageTag("vi-VN")
            )
            .format(value) + " đ"
    }

    // ==========================================
    // SPRINT 3: Điều hướng sang Checkout
    // ==========================================

    if (showCheckout) {

        CheckoutScreen(
            viewModel = checkoutViewModel,

            onBackClick = {
                showCheckout = false
                refreshKey++
            },

            onOrderFinished = {
                showCheckout = false
                refreshKey++
                onContinueShopping()
            }
        )

        return
    }

    // ==========================================
    // GIAO DIỆN GIỎ HÀNG
    // ==========================================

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

                // Đang tải giỏ hàng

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

                // Lỗi tải giỏ hàng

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

                // Giỏ hàng trống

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
                            text = "🛒",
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

                // Giỏ hàng có sản phẩm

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

                    // ==================================
                    // TỔNG TIỀN VÀ THANH TOÁN
                    // ==================================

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

                            // SWA-24: Tiếp tục thanh toán

                            Button(
                                onClick = {

                                    checkoutViewModel.start(
                                        CartResponse(
                                            items = cartItems,
                                            totalItems = totalItems,
                                            subtotal = subtotal
                                        )
                                    )

                                    showCheckout = true
                                },

                                enabled = !isUpdating &&
                                        !checkoutState.busy &&
                                        cartItems.isNotEmpty(),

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

// ==========================================
// COMPONENT HIỂN THỊ SẢN PHẨM TRONG GIỎ
// ==========================================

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

            // Hình ảnh sản phẩm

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
                        text = "🛒",
                        fontSize = 32.sp
                    )
                }
            }

            // Thông tin sản phẩm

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

                // Tăng giảm số lượng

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

                // Xóa sản phẩm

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

            // Thành tiền sản phẩm

            Text(
                text = formatMoney(item.lineTotal),
                fontWeight = FontWeight.Bold,
                color = CartText,
                fontSize = 12.sp
            )
        }
    }
}
