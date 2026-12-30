package com.example.smartmart.feature.catalog.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.smartmart.feature.catalog.domain.Product
import com.example.smartmart.feature.catalog.domain.ProductListGateway
import kotlinx.coroutines.CancellationException

/**
 * Tải lại danh sách sản phẩm khi khách hàng yêu cầu (SWA-35, SWA-144).
 *
 * @author Phạm Hồng Phong
 */
@Composable
fun ProductListRoute(repository: ProductListGateway) {
    var products by remember {
        mutableStateOf<List<Product>>(emptyList())
    }

    var isLoading by remember {
        mutableStateOf(true)
    }

    var error by remember {
        mutableStateOf<String?>(null)
    }

    var retryCount by remember {
        mutableIntStateOf(0)
    }

    LaunchedEffect(retryCount) {
        isLoading = true
        error = null

        try {
            products = repository.getProducts()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.localizedMessage
                ?: "Không thể tải sản phẩm"

            products = emptyList()
        } finally {
            isLoading = false
        }
    }

    ProductListScreen(
        products = products,
        isLoading = isLoading,
        error = error,
        onRetry = {
            retryCount++
        }
    )
}
