package com.example.smartmart.di

import androidx.activity.ComponentActivity
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.smartmart.core.local.TokenManager
import com.example.smartmart.core.network.RetrofitClient
import com.example.smartmart.feature.address.data.AddressApiService
import com.example.smartmart.feature.address.data.AddressRepository
import com.example.smartmart.feature.address.presentation.AddressViewModel
import com.example.smartmart.feature.admin.order.data.AdminOrderApiService
import com.example.smartmart.feature.admin.order.data.AdminOrderRepository
import com.example.smartmart.feature.admin.order.presentation.AdminOrderViewModel
import com.example.smartmart.feature.auth.data.AuthApiService
import com.example.smartmart.feature.auth.data.AuthRepository
import com.example.smartmart.feature.auth.presentation.AuthViewModel
import com.example.smartmart.feature.cart.data.CartApiService
import com.example.smartmart.feature.cart.data.CartRepository
import com.example.smartmart.feature.cart.domain.CartGateway
import com.example.smartmart.feature.catalog.data.CategoryApiService
import com.example.smartmart.feature.catalog.data.CategoryRepository
import com.example.smartmart.feature.catalog.data.ProductApiService
import com.example.smartmart.feature.catalog.domain.CatalogGateway
import com.example.smartmart.feature.catalog.domain.CategoryGateway
import com.example.smartmart.feature.chatbot.data.ChatApiService
import com.example.smartmart.feature.chatbot.data.ChatRepository
import com.example.smartmart.feature.chatbot.presentation.ChatViewModel
import com.example.smartmart.feature.checkout.data.CheckoutApiService
import com.example.smartmart.feature.checkout.data.CheckoutRepository
import com.example.smartmart.feature.checkout.presentation.CheckoutViewModel
import com.example.smartmart.feature.order.data.OrderApiService
import com.example.smartmart.feature.order.data.OrderRepository
import com.example.smartmart.feature.order.presentation.CustomerOrderViewModel
import com.example.smartmart.feature.profile.data.UserApiService
import com.example.smartmart.feature.profile.data.UserRepository
import com.example.smartmart.feature.profile.presentation.ProfileViewModel

/**
 * Cung cấp kết nối, kho dữ liệu và ViewModel theo vòng đời của Activity.
 *
 * @author Nguyễn Tấn Phao
 * @author Phạm Hồng Phong
 * @author Lê Tuấn Thành
 */
internal class AppContainer(activity: ComponentActivity) {
    private val context = activity.applicationContext
    private val retrofit = RetrofitClient.create(context)

    val tokenManager = TokenManager(context)
    val catalog: CatalogGateway = ProductApiService()
    val categories: CategoryGateway = CategoryRepository(retrofit.create(CategoryApiService::class.java))
    val cart: CartGateway = CartRepository(retrofit.create(CartApiService::class.java))
    private val addresses = AddressRepository(retrofit.create(AddressApiService::class.java))

    private val factory = viewModelFactory {
        initializer {
            AuthViewModel(AuthRepository(retrofit.create(AuthApiService::class.java)), tokenManager)
        }
        initializer { ProfileViewModel(UserRepository(retrofit.create(UserApiService::class.java))) }
        initializer { AddressViewModel(addresses) }
        initializer {
            val service = RetrofitClient.createRagClient().create(ChatApiService::class.java)
            ChatViewModel(ChatRepository(service)) { id -> cart.addItem(id, 1).map { Unit } }
        }
        initializer { CustomerOrderViewModel(OrderRepository(retrofit.create(OrderApiService::class.java))) }
        initializer { AdminOrderViewModel(AdminOrderRepository(retrofit.create(AdminOrderApiService::class.java))) }
        initializer {
            CheckoutViewModel(
                repository = CheckoutRepository(retrofit.create(CheckoutApiService::class.java)),
                addressRepository = addresses
            )
        }
    }
    private val provider = ViewModelProvider(activity, factory)

    val authViewModel = provider[AuthViewModel::class.java]
    val profileViewModel = provider[ProfileViewModel::class.java]
    val customerOrderViewModel = provider[CustomerOrderViewModel::class.java]
    val adminOrderViewModel = provider[AdminOrderViewModel::class.java]
    val addressViewModel = provider[AddressViewModel::class.java]
    val chatViewModel by lazy { provider[ChatViewModel::class.java] }
    val checkoutViewModel by lazy { provider[CheckoutViewModel::class.java] }
}
