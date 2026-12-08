package com.example.smartmart.ui.cart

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.smartmart.domain.cart.CartItem
import com.example.smartmart.domain.cart.CartUiState
import com.example.smartmart.ui.components.SmartMartBackButton
import com.example.smartmart.utils.formatPrice

private val CartGreen = Color(0xFF16A34A)
private val CartBackground = Color(0xFFF8FAF9)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartScreen(
    viewModel: CartViewModel,
    onNavigateBack: () -> Unit,
    onContinueShopping: () -> Unit,
    onCheckoutClick: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()
    val actionMessage by viewModel.actionMessage.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var itemPendingDelete by remember { mutableStateOf<CartItem?>(null) }

    LaunchedEffect(Unit) { viewModel.loadCart() }

    LaunchedEffect(actionMessage) {
        actionMessage?.let { message ->
            snackbarHostState.showSnackbar(message)
            viewModel.clearActionMessage()
        }
    }

    itemPendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemPendingDelete = null },
            title = { Text("Xóa sản phẩm") },
            text = { Text("Bạn có chắc muốn xóa \"${item.productName}\" khỏi giỏ hàng?") },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.removeItem(item.cartItemId)
                    itemPendingDelete = null
                }) { Text("Xóa", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { itemPendingDelete = null }) { Text("Hủy") }
            }
        )
    }

    Scaffold(
        containerColor = CartBackground,
        topBar = {
            TopAppBar(
                title = { Text("Giỏ hàng", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    SmartMartBackButton(onClick = onNavigateBack)
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            val successState = uiState as? CartUiState.Success
            if (successState != null) {
                CartBottomBar(
                    totalQuantity = successState.cart.totalQuantity,
                    totalAmount = successState.cart.totalAmount,
                    onCheckoutClick = onCheckoutClick
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (val state = uiState) {
                CartUiState.Loading ->
                    CircularProgressIndicator(
                        color = CartGreen,
                        modifier = Modifier.align(Alignment.Center)
                    )

                CartUiState.Empty ->
                    CartEmptyState(
                        onContinueShopping = onContinueShopping,
                        modifier = Modifier.align(Alignment.Center)
                    )

                is CartUiState.Error ->
                    CartErrorState(
                        message = state.message,
                        onRetry = { viewModel.loadCart() },
                        modifier = Modifier.align(Alignment.Center)
                    )

                is CartUiState.Success -> {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(items = state.cart.items, key = { it.cartItemId }) { item ->
                            CartItemCard(
                                item = item,
                                isUpdating = item.cartItemId in state.updatingItemIds,
                                onDecrease = {
                                    viewModel.updateQuantity(item.cartItemId, item.quantity - 1)
                                },
                                onIncrease = {
                                    viewModel.updateQuantity(item.cartItemId, item.quantity + 1)
                                },
                                onDeleteClick = { itemPendingDelete = item }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CartItemCard(
    item: CartItem,
    isUpdating: Boolean,
    onDecrease: () -> Unit,
    onIncrease: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.productName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                TextButton(onClick = onDeleteClick, enabled = !isUpdating) {
                    Text(
                        text = "Xóa",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            Text(
                text = "Đơn giá: ${formatPrice(item.unitPrice)}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onDecrease,
                        enabled = !isUpdating && item.quantity > 1
                    ) {
                        Text(text = "−", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        text = item.quantity.toString(),
                        style = MaterialTheme.typography.titleMedium
                    )
                    IconButton(
                        onClick = onIncrease,
                        enabled = !isUpdating && item.quantity < item.stockQuantity
                    ) {
                        Text(text = "+", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Text(
                    text = formatPrice(item.subtotal),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = CartGreen
                )
            }
        }
    }
}

@Composable
private fun CartBottomBar(
    totalQuantity: Int,
    totalAmount: Double,
    onCheckoutClick: () -> Unit
) {
    Surface(tonalElevation = 4.dp, color = Color.White, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "Tổng cộng ($totalQuantity sản phẩm)",
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = formatPrice(totalAmount),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = CartGreen
                )
            }
            Button(
                onClick = onCheckoutClick,
                colors = ButtonDefaults.buttonColors(containerColor = CartGreen)
            ) {
                Text("Đặt hàng")
            }
        }
    }
}

@Composable
private fun CartEmptyState(onContinueShopping: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Giỏ hàng của bạn đang trống", style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Hãy chọn thêm sản phẩm để tiếp tục mua sắm.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(16.dp))
        Button(
            onClick = onContinueShopping,
            colors = ButtonDefaults.buttonColors(containerColor = CartGreen)
        ) {
            Text("Tiếp tục mua sắm")
        }
    }
}

@Composable
private fun CartErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(text = message, style = MaterialTheme.typography.bodyLarge)
        Spacer(modifier = Modifier.height(12.dp))
        Button(
            onClick = onRetry,
            colors = ButtonDefaults.buttonColors(containerColor = CartGreen)
        ) {
            Text("Thử lại")
        }
    }
}
