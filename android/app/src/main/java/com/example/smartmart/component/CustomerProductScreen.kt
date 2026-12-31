package com.example.smartmart.component

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.smartmart.model.Category
import com.example.smartmart.model.Product
import com.example.smartmart.repository.CartRepository
import com.example.smartmart.repository.CategoryRepository
import com.example.smartmart.service.RetrofitClient
import com.example.smartmart.service.cart.CartApiService
import com.example.smartmart.service.category.CategoryApiService
import com.example.smartmart.service.product.ProductApi
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch

private val SmartGreen = Color(0xFF16A34A)
private val DarkGreen = Color(0xFF15803D)
private val ScreenBackground = Color(0xFFF8FAF9)
private val TextDark = Color(0xFF111827)
private val TextGray = Color(0xFF6B7280)

private const val PRODUCTS_PER_PAGE = 8

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerProductScreen(
    onBackClick: () -> Unit,
    onAccountClick: () -> Unit,
    isLoggedIn: Boolean,
    onLoginRequired: () -> Unit,
    onCartClick: () -> Unit = {},
    onOrdersClick: () -> Unit = {}
) {
    val context = LocalContext.current

    val snackbarHostState = remember {
        SnackbarHostState()
    }

    val coroutineScope = rememberCoroutineScope()

    fun promptLogin() {
        coroutineScope.launch {
            val result = snackbarHostState.showSnackbar(
                message = "Đăng nhập để tiếp tục",
                actionLabel = "Đăng nhập",
                withDismissAction = true,
                duration = SnackbarDuration.Long
            )

            if (result == SnackbarResult.ActionPerformed) {
                onLoginRequired()
            }
        }
    }

    var products by remember {
        mutableStateOf<List<Product>>(emptyList())
    }
    var keyword by remember { mutableStateOf("") }
    var appliedKeyword by remember { mutableStateOf("") }
    var currentPage by remember { mutableIntStateOf(0) }
    var totalPages by remember { mutableIntStateOf(0) }
    var totalElements by remember { mutableLongStateOf(0L) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var selectedProductId by remember { mutableStateOf<Long?>(null) }
    var showCart by remember { mutableStateOf(false) }
    var showChatbot by remember { mutableStateOf(false) }

    var categories by remember {
        mutableStateOf<List<Category>>(emptyList())
    }
    var selectedCategoryId by remember {
        mutableStateOf<Int?>(null)
    }
    var categoryError by remember {
        mutableStateOf<String?>(null)
    }
    var isLoadingCategories by remember {
        mutableStateOf(true)
    }
    var refreshCategoryRequest by remember {
        mutableIntStateOf(0)
    }

    LaunchedEffect(refreshCategoryRequest) {
        isLoadingCategories = true
        categoryError = null

        try {
            val api = RetrofitClient.create(context)
                .create(CategoryApiService::class.java)

            val result = CategoryRepository(api).getCategories()

            result.onSuccess {
                categories = it
            }.onFailure {
                categoryError = it.message ?: "Không thể tải danh mục"
                Log.e("SmartMartCategory", "Lỗi tải danh mục", it)
            }
        } catch (e: Exception) {
            categoryError = e.message ?: "Không thể tải danh mục"
            Log.e("SmartMartCategory", "Lỗi tải danh mục", e)
        } finally {
            isLoadingCategories = false
        }
    }

    LaunchedEffect(
        refreshKey,
        currentPage,
        appliedKeyword,
        selectedCategoryId
    ) {
        isLoading = true
        errorMessage = null

        try {
            val result = ProductApi.searchProductPage(
                keyword = appliedKeyword,
                categoryId = selectedCategoryId,
                page = currentPage,
                pageSize = PRODUCTS_PER_PAGE
            )

            products = result.products
            totalPages = result.totalPages
            totalElements = result.totalElements
            currentPage = result.currentPage
        } catch (e: Exception) {
            Log.e("SmartMartProduct", "Lỗi tải danh sách sản phẩm", e)
            errorMessage = e.message ?: "Không thể kết nối đến máy chủ"
            products = emptyList()
            totalPages = 0
            totalElements = 0L
        } finally {
            isLoading = false
        }
    }

    // Mở giỏ hàng từ tab dưới.
    if (showCart) {
        CustomerCartScreen(
            onBackClick = { showCart = false },
            onAccountClick = onAccountClick,
            onContinueShopping = { showCart = false }
        )
        return
    }

    // Mở màn hình chi tiết sản phẩm.
    if (selectedProductId != null) {
        CustomerProductDetailScreen(
            productId = selectedProductId!!,
            onBackClick = {
                selectedProductId = null
            },
            onAccountClick = onAccountClick,
            isLoggedIn = isLoggedIn,
            onLoginRequired = onLoginRequired,
            onCartClick = {
                if (isLoggedIn) {
                    selectedProductId = null
                    showCart = true
                } else {
                    promptLogin()
                }
            }
        )
        return
    }

    // Mở màn hình chatbot
    if (showChatbot) {
        val chatViewModel = androidx.lifecycle.viewmodel.compose.viewModel<com.example.smartmart.feature.chatbot.ui.ChatViewModel>(
            factory = object : androidx.lifecycle.ViewModelProvider.Factory {
                override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                    val api = RetrofitClient.createRagClient().create(com.example.smartmart.feature.chatbot.data.ChatApiService::class.java)
                    val repository = com.example.smartmart.feature.chatbot.data.ChatRepository(api)
                    @Suppress("UNCHECKED_CAST")
                    return com.example.smartmart.feature.chatbot.ui.ChatViewModel(repository) as T
                }
            }
        )
        val cartRepository = remember {
            CartRepository(
                RetrofitClient.create(context).create(CartApiService::class.java)
            )
        }
        com.example.smartmart.feature.chatbot.ui.ChatScreen(
            viewModel = chatViewModel,
            onBackClick = { showChatbot = false },
            onAddToCart = { productId ->
                if (!isLoggedIn) {
                    promptLogin()
                } else {
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                            message = "Đang thêm vào giỏ...",
                            duration = SnackbarDuration.Short
                        )
                        cartRepository.addItem(productId = productId, quantity = 1)
                            .onSuccess {
                                snackbarHostState.showSnackbar(
                                    message = "Đã thêm 1 sản phẩm vào giỏ hàng.",
                                    duration = SnackbarDuration.Short
                                )
                            }.onFailure { error ->
                                snackbarHostState.showSnackbar(
                                    message = error.message ?: "Không thể thêm sản phẩm vào giỏ hàng.",
                                    duration = SnackbarDuration.Short
                                )
                            }
                    }
                }
            }
        )
        return
    }

    Scaffold(
        containerColor = ScreenBackground,

        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },

        bottomBar = {
            CustomerBottomBar(
                onAccountClick = onAccountClick,
                onCartClick = {
                    if (isLoggedIn) {
                        showCart = true
                    } else {
                        promptLogin()
                    }
                },
                onOrdersClick = {
                    if (isLoggedIn) {
                        onOrdersClick()
                    } else {
                        promptLogin()
                    }
                },
                selectedIndex = 0
            )
        }
    ) { innerPadding ->

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = 20.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "SMARTMART",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = SmartGreen
                        )
                        Text(
                            text = "Mua sắm tiện lợi mỗi ngày",
                            fontSize = 13.sp,
                            color = TextGray
                        )
                    }
                    
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Nút mở Chatbot RAG
                        SmallFloatingActionButton(
                            onClick = { showChatbot = true },
                            containerColor = SmartGreen,
                            contentColor = Color.White
                        ) {
                            Text("✨ AI", fontWeight = FontWeight.Bold, modifier = Modifier.padding(8.dp))
                        }
    
                        Surface(
                            modifier = Modifier
                                .size(44.dp)
                                .clickable(onClick = onAccountClick),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFE8F5E9)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("♙", fontSize = 25.sp, color = DarkGreen)
                            }
                        }
                    }
                }
            }

        item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = keyword,
                        onValueChange = { keyword = it },
                        modifier = Modifier.weight(1f),
                        placeholder = {
                            Text("Tìm tên sản phẩm hoặc SKU")
                        },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        keyboardOptions = KeyboardOptions(
                            imeAction = ImeAction.Search
                        ),
                        keyboardActions = KeyboardActions(
                            onSearch = {
                                appliedKeyword = keyword.trim()
                                currentPage = 0
                            }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SmartGreen,
                            unfocusedBorderColor = Color(0xFFE5E7EB)
                        )
                    )

                    Button(
                        onClick = {
                            appliedKeyword = keyword.trim()
                            currentPage = 0
                        },
                        enabled = !isLoading,
                        contentPadding = PaddingValues(
                            horizontal = 14.dp,
                            vertical = 15.dp
                        ),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = SmartGreen
                        )
                    ) {
                        Text("Tìm")
                    }
                }
            }

            item {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Danh mục sản phẩm",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )

                    when {
                        isLoadingCategories -> {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth(),
                                color = SmartGreen
                            )
                        }

                        categoryError != null -> {
                            Text(
                                text = categoryError ?: "Không thể tải danh mục",
                                color = TextGray,
                                fontSize = 12.sp
                            )
                            TextButton(
                                onClick = { refreshCategoryRequest++ }
                            ) {
                                Text("Tải lại danh mục", color = DarkGreen)
                            }
                        }

                        else -> {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    FilterChip(
                                        selected = selectedCategoryId == null,
                                        onClick = {
                                            selectedCategoryId = null
                                            currentPage = 0
                                        },
                                        label = { Text("Tất cả") }
                                    )
                                }

                                items(
                                    items = categories,
                                    key = { it.categoryId }
                                ) { category ->
                                    FilterChip(
                                        selected = selectedCategoryId ==
                                                category.categoryId,
                                        onClick = {
                                            selectedCategoryId =
                                                category.categoryId
                                            currentPage = 0
                                        },
                                        label = {
                                            Text(category.categoryName)
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(156.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xFFDCFCE7))
                ) {
                    AsyncImage(
                        model = "https://images.unsplash.com/photo-1542838132-92c53300491e?w=1200&q=85",
                        contentDescription = "Rau củ và trái cây tại siêu thị",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0x66000000))
                    )

                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            "SMARTMART",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Tươi ngon mỗi ngày",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            "Khám phá sản phẩm dành cho gia đình bạn",
                            color = Color.White,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = when {
                                selectedCategoryId != null -> {
                                    categories.find {
                                        it.categoryId == selectedCategoryId
                                    }?.categoryName ?: "Sản phẩm"
                                }
                                appliedKeyword.isNotBlank() -> "Kết quả tìm kiếm"
                                else -> "Sản phẩm nổi bật"
                            },
                            fontSize = 19.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = "$totalElements sản phẩm",
                            fontSize = 12.sp,
                            color = TextGray
                        )
                    }

                    TextButton(
                        onClick = { refreshKey++ },
                        enabled = !isLoading
                    ) {
                        Text("Làm mới", color = DarkGreen)
                    }
                }
            }

            if (isLoading) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = SmartGreen)
                    }
                }
            } else if (errorMessage != null) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "Không thể tải sản phẩm",
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(errorMessage ?: "", color = TextGray)
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { refreshKey++ },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = SmartGreen
                            )
                        ) {
                            Text("Thử lại")
                        }
                    }
                }
            } else if (products.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "Không tìm thấy sản phẩm phù hợp",
                            color = TextGray
                        )
                    }
                }
            } else {
                items(products.chunked(2)) { productRow ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        productRow.forEach { product ->
                            CustomerProductGridCard(
                                product = product,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    selectedProductId = product.productId
                                }
                            )
                        }

                        if (productRow.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }

                if (totalPages > 1) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (currentPage > 0) currentPage--
                                },
                                enabled = currentPage > 0 && !isLoading
                            ) {
                                Text("Trước")
                            }

                            Text(
                                text = "  ${currentPage + 1} / $totalPages  ",
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark
                            )

                            Button(
                                onClick = {
                                    if (currentPage < totalPages - 1) {
                                        currentPage++
                                    }
                                },
                                enabled = currentPage < totalPages - 1 &&
                                        !isLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SmartGreen
                                )
                            ) {
                                Text("Tiếp")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerProductGridCard(
    product: Product,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val formattedPrice = NumberFormat
        .getNumberInstance(Locale.forLanguageTag("vi-VN"))
        .format(product.price)

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(112.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        smartMartProductIconBackground(product.productName)
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (!product.imageUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = product.imageUrl,
                        contentDescription = product.productName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Text(
                        text = smartMartProductEmoji(product.productName),
                        fontSize = 42.sp
                    )
                }
            }

            Text(
                text = product.productName,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextDark,
                minLines = 2,
                maxLines = 2
            )

            Text(
                text = "$formattedPrice đ",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = SmartGreen
            )

            Text(
                text = "Mã: ${product.sku}",
                fontSize = 10.sp,
                color = TextGray,
                maxLines = 1
            )
        }
    }
}

private fun smartMartProductIconBackground(productName: String): Color {
    val name = productName.lowercase()

    return when {
        name.contains("rau") || name.contains("củ") ->
            Color(0xFFDCFCE7)
        name.contains("trái cây") || name.contains("quả") ->
            Color(0xFFFFEDD5)
        name.contains("sữa") -> Color(0xFFE0F2FE)
        name.contains("bánh") -> Color(0xFFFEF3C7)
        name.contains("nước") || name.contains("đồ uống") ->
            Color(0xFFDBEAFE)
        else -> Color(0xFFF3F4F6)
    }
}

private fun smartMartProductEmoji(productName: String): String {
    val name = productName.lowercase()

    return when {
        name.contains("rau") -> "🥬"
        name.contains("cà rốt") -> "🥕"
        name.contains("táo") -> "🍎"
        name.contains("cam") -> "🍊"
        name.contains("chuối") -> "🍌"
        name.contains("sữa") -> "🥛"
        name.contains("bánh") -> "🍪"
        name.contains("nước") -> "🥤"
        name.contains("gạo") -> "🍚"
        else -> "🛒"
    }
}
