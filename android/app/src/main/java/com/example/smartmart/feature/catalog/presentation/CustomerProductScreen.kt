package com.example.smartmart.feature.catalog.presentation

import android.util.Log
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.example.smartmart.core.designsystem.component.CustomerBottomBar
import com.example.smartmart.feature.catalog.domain.CatalogGateway
import com.example.smartmart.feature.catalog.domain.Category
import com.example.smartmart.feature.catalog.domain.CategoryGateway
import com.example.smartmart.feature.catalog.domain.Product
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch

private val SmartGreen = Color(0xFF16A34A)
private val DarkGreen = Color(0xFF15803D)
private val ScreenBackground = Color(0xFFF8FAF9)
private val TextDark = Color(0xFF111827)
private val TextGray = Color(0xFF6B7280)

private const val PRODUCTS_PER_PAGE = 8

/**
 * Duyệt, tìm kiếm và phân trang sản phẩm theo danh mục (SWA-35, SWA-17).
 *
 * @author Nguyễn Tấn Phao
 * @author Phạm Hồng Phong
 * @author Lê Tuấn Thành
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerProductScreen(
    catalog: CatalogGateway,
    categoriesSource: CategoryGateway,
    addItem: suspend (Long, Int) -> Result<Unit>,
    cartContent: @Composable (close: () -> Unit, openProfile: () -> Unit) -> Unit,
    onBackClick: () -> Unit,
    onAccountClick: () -> Unit,
    isLoggedIn: Boolean,
    onLoginRequired: () -> Unit,
    onOrdersClick: () -> Unit = {}
) {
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
            val result = categoriesSource.getCategories()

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
            val result = catalog.searchProductPage(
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

    if (showCart) {
        cartContent({ showCart = false }, onAccountClick)
        return
    }

    if (selectedProductId != null) {
        CustomerProductDetailScreen(
            catalog = catalog,
            addItem = addItem,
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
                            fontSize = 12.sp,
                            color = TextGray
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .size(44.dp)
                            .clickable(onClick = onAccountClick),
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFE8F5E9)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("\u2659", fontSize = 25.sp, color = DarkGreen)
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
private fun CustomerProductGridCard(product: Product, modifier: Modifier = Modifier, onClick: () -> Unit) {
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
        name.contains("rau") -> "\uD83E\uDD6C"
        name.contains("cà rốt") -> "\uD83E\uDD55"
        name.contains("táo") -> "\uD83C\uDF4E"
        name.contains("cam") -> "\uD83C\uDF4A"
        name.contains("chuối") -> "\uD83C\uDF4C"
        name.contains("sữa") -> "\uD83E\uDD5B"
        name.contains("bánh") -> "\uD83C\uDF6A"
        name.contains("nước") -> "\uD83E\uDD64"
        name.contains("gạo") -> "\uD83C\uDF5A"
        else -> "\uD83D\uDED2"
    }
}
