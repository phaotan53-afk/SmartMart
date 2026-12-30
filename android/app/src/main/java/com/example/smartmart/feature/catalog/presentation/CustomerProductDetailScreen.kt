package com.example.smartmart.feature.catalog.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartmart.core.designsystem.component.CustomerBottomBar
import com.example.smartmart.core.designsystem.component.SmartMartBackButton
import com.example.smartmart.feature.catalog.domain.CatalogGateway
import com.example.smartmart.feature.catalog.domain.Product
import java.text.NumberFormat
import java.util.Locale
import kotlinx.coroutines.launch

private val DetailGreen = Color(0xFF16A34A)
private val DetailBackground = Color(0xFFF8FAF9)
private val DetailText = Color(0xFF111827)
private val DetailGray = Color(0xFF6B7280)

/**
 * Xem thông tin sản phẩm và chọn số lượng thêm vào giỏ (SWA-36, SWA-147, SWA-18).
 *
 * @author Lê Tuấn Thành
 * @author Nguyễn Tấn Phao
 * @author Phạm Hồng Phong
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerProductDetailScreen(
    catalog: CatalogGateway,
    addItem: suspend (Long, Int) -> Result<Unit>,
    productId: Long,
    onBackClick: () -> Unit,
    onAccountClick: () -> Unit,
    isLoggedIn: Boolean,
    onLoginRequired: () -> Unit,
    onCartClick: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()

    val snackbarHostState = remember {
        SnackbarHostState()
    }

    fun promptLogin() {
        scope.launch {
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

    var product by remember(productId) {
        mutableStateOf<Product?>(null)
    }
    var isLoading by remember(productId) {
        mutableStateOf(true)
    }
    var errorMessage by remember(productId) {
        mutableStateOf<String?>(null)
    }
    var refreshKey by remember {
        mutableIntStateOf(0)
    }
    var quantity by remember(productId) {
        mutableIntStateOf(1)
    }
    var isAddingToCart by remember {
        mutableStateOf(false)
    }
    var cartMessage by remember {
        mutableStateOf<String?>(null)
    }
    var cartError by remember {
        mutableStateOf(false)
    }
    var addedSuccessfully by remember {
        mutableStateOf(false)
    }

    LaunchedEffect(productId, refreshKey) {
        isLoading = true
        errorMessage = null
        product = null

        try {
            product = catalog.getProductById(productId)
        } catch (e: Exception) {
            errorMessage = e.message
                ?: "Không thể tải chi tiết sản phẩm"
        } finally {
            isLoading = false
        }
    }

    fun addToCart() {
        if (isAddingToCart) return

        scope.launch {
            isAddingToCart = true
            cartMessage = null
            cartError = false
            addedSuccessfully = false

            addItem(productId, quantity).onSuccess {
                cartMessage = "Đã thêm $quantity sản phẩm vào giỏ hàng."
                addedSuccessfully = true
            }.onFailure { error ->
                cartMessage = error.message
                    ?: "Không thể thêm sản phẩm vào giỏ hàng."
                cartError = true
            }

            isAddingToCart = false
        }
    }

    Scaffold(
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        containerColor = DetailBackground,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Chi tiết sản phẩm",
                        fontWeight = FontWeight.Bold,
                        color = DetailText
                    )
                },
                navigationIcon = {
                    SmartMartBackButton(onClick = onBackClick)
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.White
                )
            )
        },
        bottomBar = {
            CustomerBottomBar(
                onAccountClick = onAccountClick,
                onCartClick = {
                    if (isLoggedIn) {
                        onCartClick()
                    } else {
                        promptLogin()
                    }
                },
                selectedIndex = 0
            )
        }
    ) { innerPadding ->

        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when {
                isLoading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        color = DetailGreen
                    )
                }

                errorMessage != null -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Không thể tải chi tiết sản phẩm",
                            fontWeight = FontWeight.Bold
                        )

                        Spacer(Modifier.height(8.dp))

                        Text(
                            text = errorMessage ?: "",
                            color = DetailGray
                        )

                        Spacer(Modifier.height(16.dp))

                        Button(
                            onClick = { refreshKey++ },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DetailGreen
                            )
                        ) {
                            Text("Thử lại")
                        }
                    }
                }

                product != null -> {
                    val currentProduct = product!!

                    val formattedPrice = NumberFormat
                        .getNumberInstance(Locale.forLanguageTag("vi-VN"))
                        .format(currentProduct.price)

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(190.dp)
                                .background(
                                    getProductIconBackground(
                                        currentProduct.productName
                                    ),
                                    RoundedCornerShape(16.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (!currentProduct.imageUrl.isNullOrBlank()) {
                                coil3.compose.AsyncImage(
                                    model = currentProduct.imageUrl,
                                    contentDescription = currentProduct.productName,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = getProductEmoji(
                                        currentProduct.productName
                                    ),
                                    fontSize = 80.sp
                                )
                            }
                        }

                        Text(
                            text = currentProduct.productName,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = DetailText
                        )

                        Text(
                            text = "$formattedPrice đ",
                            fontSize = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = DetailGreen
                        )

                        HorizontalDivider()

                        DetailInfoRow(
                            label = "Mã sản phẩm",
                            value = currentProduct.sku
                        )

                        DetailInfoRow(
                            label = "Đơn vị tính",
                            value = currentProduct.unit
                        )

                        DetailInfoRow(
                            label = "Danh mục",
                            value = currentProduct.categoryId?.toString()
                                ?: "Chưa xác định"
                        )

                        DetailInfoRow(
                            label = "Trạng thái",
                            value = if (currentProduct.isActive) {
                                "Đang kinh doanh"
                            } else {
                                "Ngừng kinh doanh"
                            }
                        )

                        HorizontalDivider()

                        Text(
                            text = "Mô tả sản phẩm",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = DetailText
                        )

                        Text(
                            text = currentProduct.description.ifBlank {
                                "Chưa có mô tả"
                            },
                            fontSize = 14.sp,
                            color = DetailGray
                        )

                        HorizontalDivider()

                        Text(
                            text = "Số lượng",
                            fontWeight = FontWeight.Bold,
                            color = DetailText
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    if (quantity > 1) quantity--
                                },
                                enabled = quantity > 1
                            ) {
                                Text("−")
                            }

                            Text(
                                text = quantity.toString(),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )

                            OutlinedButton(
                                onClick = {
                                    if (quantity < 99) quantity++
                                },
                                enabled = quantity < 99
                            ) {
                                Text("+")
                            }
                        }

                        Button(
                            onClick = { addToCart() },
                            enabled = !isAddingToCart &&
                                currentProduct.isActive,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = DetailGreen
                            )
                        ) {
                            if (isAddingToCart) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text(
                                    text = "Thêm vào giỏ hàng",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (cartMessage != null) {
                            Text(
                                text = cartMessage ?: "",
                                color = if (cartError) {
                                    Color(0xFFDC2626)
                                } else {
                                    DetailGreen
                                },
                                fontSize = 13.sp
                            )
                        }

                        if (addedSuccessfully) {
                            OutlinedButton(
                                onClick = onCartClick,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Xem giỏ hàng")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DetailInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            color = DetailGray,
            fontSize = 14.sp
        )

        Spacer(Modifier.width(16.dp))

        Text(
            text = value,
            color = DetailText,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium
        )
    }
}
