package com.example.smartmart.feature.chatbot.presentation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.smartmart.core.designsystem.component.SmartMartBackButton
import com.example.smartmart.feature.chatbot.data.dto.SourceDocument

private val ChatGreen = Color(0xFF15803D)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    onBackClick: () -> Unit,
    onAddToCart: (Long) -> Unit
) {
    val state by viewModel.state.collectAsState()
    var input by rememberSaveable { mutableStateOf("") }
    val list = rememberLazyListState()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.messages.size, state.sending) {
        list.animateScrollToItem(if (state.sending) state.messages.size else state.messages.lastIndex)
    }
    LaunchedEffect(state.cartNotice) {
        state.cartNotice?.let {
            snackbar.showSnackbar(it)
            viewModel.dismissNotice()
        }
    }

    Scaffold(
        modifier = Modifier.imePadding(),
        containerColor = Color(0xFFF8FAF9),
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text("Trợ lý SmartMart", color = ChatGreen, fontWeight = FontWeight.Bold) },
                navigationIcon = { SmartMartBackButton(onClick = onBackClick) }
            )
        },
        bottomBar = {
            Surface(color = Color.White) {
                Row(
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding().padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = input,
                        onValueChange = { if (it.length <= MAX_QUESTION_LENGTH) input = it },
                        modifier = Modifier.weight(1f).testTag("chatQuestion"),
                        placeholder = { Text("Bạn muốn tìm gì?") },
                        maxLines = 4,
                        shape = RoundedCornerShape(20.dp)
                    )
                    Button(
                        enabled = input.isNotBlank() && !state.sending,
                        colors = ButtonDefaults.buttonColors(containerColor = ChatGreen),
                        onClick = {
                            viewModel.sendMessage(input)
                            input = ""
                        }
                    ) { Text("Gửi") }
                }
            }
        }
    ) { padding ->
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.messages) { message ->
                MessageBubble(message, state.addingProductId, onAddToCart)
            }
            if (state.sending) item {
                Text("Đang tìm sản phẩm…", color = ChatGreen, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    addingProductId: Long?,
    onAddToCart: (Long) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (message.isFromUser) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (message.isFromUser) ChatGreen else Color.White,
            contentColor = if (message.isFromUser) Color.White else Color(0xFF182820)
        ) {
            Text(message.text, modifier = Modifier.widthIn(max = 320.dp).padding(14.dp))
        }
        if (message.relatedProducts.isNotEmpty()) {
            Text("Sản phẩm gợi ý", color = ChatGreen, fontWeight = FontWeight.SemiBold)
            message.relatedProducts.forEach { product ->
                SuggestedProductCard(product, addingProductId, onAddToCart)
            }
        }
    }
}

@Composable
private fun SuggestedProductCard(
    product: SourceDocument,
    addingProductId: Long?,
    onAddToCart: (Long) -> Unit
) {
    OutlinedCard(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.outlinedCardColors(containerColor = Color.White, contentColor = Color(0xFF182820))
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(product.productName, fontWeight = FontWeight.Bold)
            Text(product.snippet, style = MaterialTheme.typography.bodySmall)
            Button(
                enabled = addingProductId == null,
                onClick = { onAddToCart(product.productId) },
                colors = ButtonDefaults.buttonColors(containerColor = ChatGreen)
            ) {
                Text(if (addingProductId == product.productId) "Đang thêm…" else "Thêm vào giỏ")
            }
        }
    }
}
