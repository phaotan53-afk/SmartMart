package com.example.smartmart.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.example.smartmart.core.common.UiState
import com.example.smartmart.core.designsystem.component.CustomerBottomBar
import com.example.smartmart.di.AppContainer
import com.example.smartmart.feature.address.presentation.AddressBookScreen
import com.example.smartmart.feature.admin.order.presentation.AdminOrderDetailScreen
import com.example.smartmart.feature.admin.order.presentation.AdminOrderListScreen
import com.example.smartmart.feature.auth.presentation.LoginScreen
import com.example.smartmart.feature.auth.presentation.RegisterScreen
import com.example.smartmart.feature.cart.presentation.CustomerCartScreen
import com.example.smartmart.feature.catalog.presentation.CustomerProductScreen
import com.example.smartmart.feature.chatbot.presentation.ChatScreen
import com.example.smartmart.feature.checkout.presentation.CheckoutScreen
import com.example.smartmart.feature.order.presentation.CustomerOrderDetailScreen
import com.example.smartmart.feature.order.presentation.CustomerOrderHistoryScreen
import com.example.smartmart.feature.order.presentation.CustomerOrderStatusScreen
import com.example.smartmart.feature.profile.presentation.ProfileScreen
import com.example.smartmart.feature.profile.presentation.SessionValidationResult
import com.example.smartmart.feature.warehouse.presentation.WarehouseProductScreen
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

/**
 * Khôi phục phiên đăng nhập và điều phối các màn hình theo vai trò.
 *
 * @author Nguyễn Tấn Phao
 * @author Phạm Hồng Phong
 * @author Lê Tuấn Thành
 */
@Composable
internal fun SmartMartNavHost(container: AppContainer) {
    val tokenManager = container.tokenManager
    val authViewModel = container.authViewModel
    val profileViewModel = container.profileViewModel
    val customerOrderViewModel = container.customerOrderViewModel
    val adminOrderViewModel = container.adminOrderViewModel
    val addressViewModel = container.addressViewModel

    val loginState by authViewModel.loginState.collectAsState()
    val registerState by authViewModel.registerState.collectAsState()
    val logoutState by authViewModel.logoutState.collectAsState()

    val profileState by profileViewModel.profileState.collectAsState()
    val addressState by addressViewModel.state.collectAsState()

    val token by tokenManager.token.collectAsState(initial = null)

    var currentScreen by rememberSaveable {
        mutableStateOf(SmartMartDestination.ROLE_SELECTION)
    }

    // Lưu màn hình đích cần chuyển tới ngay sau khi người dùng đăng nhập thành công
    var postLoginTarget by rememberSaveable {
        mutableStateOf(SmartMartDestination.CUSTOMER)
    }

    var selectedCustomerOrderId by rememberSaveable {
        mutableLongStateOf(0L)
    }

    // Ghi nhớ màn hình trước khi mở SWA-29 để nút Quay lại trở về đúng (Lịch sử hoặc Chi tiết)
    var statusReturnScreen by rememberSaveable {
        mutableStateOf(SmartMartDestination.CUSTOMER_ORDERS)
    }

    var selectedAdminOrderId by rememberSaveable {
        mutableLongStateOf(0L)
    }

    var isCheckingSession by remember {
        mutableStateOf(false)
    }

    var sessionError by remember {
        mutableStateOf<String?>(null)
    }

    LaunchedEffect(Unit) {
        val savedToken = tokenManager.token.first()

        if (!savedToken.isNullOrBlank()) {
            isCheckingSession = true

            try {
                when (val result = profileViewModel.validateSession()) {
                    is SessionValidationResult.Valid -> {
                        if (currentScreen == SmartMartDestination.ROLE_SELECTION) {
                            currentScreen = SmartMartDestination.CUSTOMER
                        }
                    }

                    is SessionValidationResult.Unauthorized -> {
                        container.chatViewModel.resetSession()
                        tokenManager.clearToken()
                        currentScreen = SmartMartDestination.LOGIN
                    }

                    is SessionValidationResult.Failed -> {
                        sessionError = result.message
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                sessionError =
                    "Không thể kiểm tra phiên đăng nhập. Vui lòng thử lại."
            } finally {
                isCheckingSession = false
            }
        }
    }

    val isBusy =
        isCheckingSession ||
            loginState is UiState.Loading ||
            registerState is UiState.Loading ||
            logoutState is UiState.Loading

    LaunchedEffect(loginState) {
        if (
            loginState is UiState.Success &&
            currentScreen == SmartMartDestination.LOGIN
        ) {
            authViewModel.resetLoginState()

            val destination = postLoginTarget
            postLoginTarget = SmartMartDestination.CUSTOMER

            if (destination == SmartMartDestination.CUSTOMER_ORDERS) {
                customerOrderViewModel.loadOrderHistory(page = 0)
            } else if (destination == SmartMartDestination.ADMIN_ORDERS) {
                adminOrderViewModel.loadAdminOrders(page = 0)
            }

            currentScreen = destination
        }
    }

    LaunchedEffect(registerState) {
        if (
            registerState is UiState.Success &&
            currentScreen == SmartMartDestination.REGISTER
        ) {
            authViewModel.resetRegisterState()
            authViewModel.resetLoginState()

            currentScreen = SmartMartDestination.LOGIN
        }
    }

    LaunchedEffect(logoutState) {
        if (logoutState is UiState.Success) {
            container.chatViewModel.resetSession()
            postLoginTarget = SmartMartDestination.CUSTOMER
            authViewModel.resetLogoutState()
            authViewModel.resetLoginState()
            authViewModel.resetRegisterState()

            profileViewModel.resetProfileState()
            customerOrderViewModel.resetDetailState()
            customerOrderViewModel.resetStatusState()
            adminOrderViewModel.resetDetailState()

            currentScreen = SmartMartDestination.LOGIN
        }
    }

    BackHandler(
        enabled = currentScreen != SmartMartDestination.ROLE_SELECTION
    ) {
        if (!isBusy) {
            currentScreen = when (currentScreen) {
                SmartMartDestination.REGISTER -> {
                    authViewModel.resetRegisterState()
                    SmartMartDestination.LOGIN
                }

                SmartMartDestination.LOGIN -> {
                    val target = postLoginTarget
                    postLoginTarget = SmartMartDestination.CUSTOMER
                    when (target) {
                        SmartMartDestination.ADMIN_ORDERS -> SmartMartDestination.ROLE_SELECTION
                        SmartMartDestination.CHAT -> SmartMartDestination.CHAT
                        else -> SmartMartDestination.CUSTOMER
                    }
                }
                SmartMartDestination.ADDRESS_BOOK -> SmartMartDestination.PROFILE

                SmartMartDestination.CHAT,
                SmartMartDestination.PROFILE,
                SmartMartDestination.CUSTOMER_ORDERS -> SmartMartDestination.CUSTOMER

                SmartMartDestination.CUSTOMER_ORDER_DETAIL -> SmartMartDestination.CUSTOMER_ORDERS

                SmartMartDestination.CUSTOMER_ORDER_STATUS -> statusReturnScreen

                SmartMartDestination.ADMIN_ORDER_DETAIL -> SmartMartDestination.ADMIN_ORDERS

                SmartMartDestination.ADMIN_ORDERS,
                SmartMartDestination.CUSTOMER,
                SmartMartDestination.WAREHOUSE -> SmartMartDestination.ROLE_SELECTION

                SmartMartDestination.ROLE_SELECTION -> SmartMartDestination.ROLE_SELECTION
            }
        }
    }

    when (currentScreen) {
        SmartMartDestination.ROLE_SELECTION -> {
            RoleSelectionScreen(
                onCustomerClick = {
                    if (!isBusy) {
                        currentScreen = SmartMartDestination.CUSTOMER
                    }
                },
                onWarehouseClick = {
                    if (!isBusy) {
                        currentScreen = SmartMartDestination.WAREHOUSE
                    }
                },
                onAdminOrdersClick = {
                    if (!isBusy) {
                        if (token.isNullOrBlank()) {
                            authViewModel.resetLoginState()
                            authViewModel.resetRegisterState()
                            postLoginTarget = SmartMartDestination.ADMIN_ORDERS
                            currentScreen = SmartMartDestination.LOGIN
                        } else {
                            adminOrderViewModel.loadAdminOrders(page = 0)
                            currentScreen = SmartMartDestination.ADMIN_ORDERS
                        }
                    }
                }

            )
        }

        SmartMartDestination.CUSTOMER -> {
            CustomerProductScreen(
                catalog = container.catalog,
                categoriesSource = container.categories,
                onChatClick = { currentScreen = SmartMartDestination.CHAT },
                addItem = { id, quantity -> container.cart.addItem(id, quantity).map { Unit } },
                cartContent = { close, openProfile ->
                    val checkout = container.checkoutViewModel
                    val checkoutState by checkout.state.collectAsState()
                    CustomerCartScreen(
                        repository = container.cart,
                        checkoutBusy = checkoutState.busy,
                        startCheckout = checkout::start,
                        checkoutContent = { back, finish ->
                            CheckoutScreen(viewModel = checkout, onBackClick = back, onOrderFinished = finish)
                        },
                        onBackClick = close,
                        onAccountClick = openProfile,
                        onContinueShopping = close
                    )
                },
                isLoggedIn = !token.isNullOrBlank(),

                onLoginRequired = {
                    authViewModel.resetLoginState()
                    authViewModel.resetRegisterState()
                    postLoginTarget = SmartMartDestination.CUSTOMER
                    currentScreen = SmartMartDestination.LOGIN
                },

                onBackClick = {
                    currentScreen = SmartMartDestination.ROLE_SELECTION
                },

                onAccountClick = {
                    authViewModel.resetLoginState()
                    authViewModel.resetRegisterState()
                    postLoginTarget = SmartMartDestination.CUSTOMER

                    currentScreen = if (token.isNullOrBlank()) {
                        SmartMartDestination.LOGIN
                    } else {
                        SmartMartDestination.PROFILE
                    }
                },

                onOrdersClick = {
                    if (token.isNullOrBlank()) {
                        authViewModel.resetLoginState()
                        authViewModel.resetRegisterState()
                        postLoginTarget = SmartMartDestination.CUSTOMER_ORDERS
                        currentScreen = SmartMartDestination.LOGIN
                    } else {
                        customerOrderViewModel.loadOrderHistory(page = 0)
                        currentScreen = SmartMartDestination.CUSTOMER_ORDERS
                    }
                }
            )
        }

        SmartMartDestination.CHAT -> {
            ChatScreen(
                viewModel = container.chatViewModel,
                onBackClick = { currentScreen = SmartMartDestination.CUSTOMER },
                onAddToCart = { id ->
                    if (token.isNullOrBlank()) {
                        authViewModel.resetLoginState()
                        authViewModel.resetRegisterState()
                        postLoginTarget = SmartMartDestination.CHAT
                        currentScreen = SmartMartDestination.LOGIN
                    } else {
                        container.chatViewModel.addToCart(id)
                    }
                }
            )
        }

        SmartMartDestination.WAREHOUSE -> {
            WarehouseProductScreen(
                catalog = container.catalog,
                onBackClick = {
                    currentScreen = SmartMartDestination.ROLE_SELECTION
                }
            )
        }

        // Lịch sử đơn hàng (SWA-31)

        SmartMartDestination.CUSTOMER_ORDERS -> {
            CustomerOrderHistoryScreen(
                viewModel = customerOrderViewModel,
                onBackClick = {
                    currentScreen = SmartMartDestination.CUSTOMER
                },
                onViewOrderDetail = { orderId ->
                    selectedCustomerOrderId = orderId
                    currentScreen = SmartMartDestination.CUSTOMER_ORDER_DETAIL
                },
                onTrackOrderStatus = { orderId ->
                    selectedCustomerOrderId = orderId
                    statusReturnScreen = SmartMartDestination.CUSTOMER_ORDERS
                    currentScreen = SmartMartDestination.CUSTOMER_ORDER_STATUS
                },
                onContinueShopping = {
                    currentScreen = SmartMartDestination.CUSTOMER
                },
                bottomBar = {
                    CustomerBottomBar(
                        onHomeClick = { currentScreen = SmartMartDestination.CUSTOMER },
                        onCartClick = { currentScreen = SmartMartDestination.CUSTOMER },
                        onOrdersClick = {},
                        onAccountClick = { currentScreen = SmartMartDestination.PROFILE },
                        selectedIndex = 3
                    )
                }
            )
        }

        // Chi tiết đơn đã mua (SWA-32)

        SmartMartDestination.CUSTOMER_ORDER_DETAIL -> {
            CustomerOrderDetailScreen(
                orderId = selectedCustomerOrderId,
                viewModel = customerOrderViewModel,
                onBackClick = {
                    currentScreen = SmartMartDestination.CUSTOMER_ORDERS
                },
                onTrackOrderStatus = { orderId ->
                    selectedCustomerOrderId = orderId
                    statusReturnScreen = SmartMartDestination.CUSTOMER_ORDER_DETAIL
                    currentScreen = SmartMartDestination.CUSTOMER_ORDER_STATUS
                }
            )
        }

        // Trạng thái đơn hàng (SWA-29)

        SmartMartDestination.CUSTOMER_ORDER_STATUS -> {
            CustomerOrderStatusScreen(
                orderId = selectedCustomerOrderId,
                viewModel = customerOrderViewModel,
                onBackClick = {
                    currentScreen = statusReturnScreen
                },
                onViewOrderDetail = { orderId ->
                    selectedCustomerOrderId = orderId
                    currentScreen = SmartMartDestination.CUSTOMER_ORDER_DETAIL
                }
            )
        }

        // Danh sách đơn quản trị (SWA-54)

        SmartMartDestination.ADMIN_ORDERS -> {
            AdminOrderListScreen(
                viewModel = adminOrderViewModel,
                onBackClick = {
                    currentScreen = SmartMartDestination.ROLE_SELECTION
                },
                onOpenOrderDetail = { orderId ->
                    selectedAdminOrderId = orderId
                    currentScreen = SmartMartDestination.ADMIN_ORDER_DETAIL
                },
                onAccountClick = {
                    currentScreen = if (token.isNullOrBlank()) {
                        postLoginTarget = SmartMartDestination.ADMIN_ORDERS
                        SmartMartDestination.LOGIN
                    } else {
                        SmartMartDestination.PROFILE
                    }
                }
            )
        }

        // Xử lý đơn quản trị (SWA-55, SWA-56, SWA-57)

        SmartMartDestination.ADMIN_ORDER_DETAIL -> {
            AdminOrderDetailScreen(
                orderId = selectedAdminOrderId,
                viewModel = adminOrderViewModel,
                onBackClick = {
                    currentScreen = SmartMartDestination.ADMIN_ORDERS
                }
            )
        }

        SmartMartDestination.LOGIN -> {
            LoginScreen(
                loginState = loginState,

                onLogin = { email, password ->

                    if (!isBusy) {
                        authViewModel.login(email, password)
                    }
                },

                onNavigateToRegister = {
                    if (!isBusy) {
                        authViewModel.resetLoginState()
                        authViewModel.resetRegisterState()

                        currentScreen = SmartMartDestination.REGISTER
                    }
                }
            )
        }

        SmartMartDestination.REGISTER -> {
            RegisterScreen(
                registerState = registerState,

                onRegister = {
                        name,
                        email,
                        phone,
                        password,
                        confirmPassword
                    ->

                    if (!isBusy) {
                        authViewModel.register(
                            name,
                            email,
                            phone,
                            password,
                            confirmPassword
                        )
                    }
                },

                onNavigateToLogin = {
                    if (!isBusy) {
                        authViewModel.resetRegisterState()
                        authViewModel.resetLoginState()

                        currentScreen = SmartMartDestination.LOGIN
                    }
                }
            )
        }

        SmartMartDestination.PROFILE -> {
            ProfileScreen(
                profileState = profileState,

                onLoadProfile = {
                    profileViewModel.loadProfile()
                },

                onLogout = {
                    if (
                        authViewModel.logoutState.value !is UiState.Loading
                    ) {
                        authViewModel.logout()
                    }
                },

                onBackClick = {
                    if (!isBusy) {
                        currentScreen = SmartMartDestination.CUSTOMER
                    }
                },

                onCustomerOrdersClick = {
                    if (!isBusy) {
                        customerOrderViewModel.loadOrderHistory(page = 0)
                        currentScreen = SmartMartDestination.CUSTOMER_ORDERS
                    }
                },

                onAdminOrdersClick = {
                    if (!isBusy) {
                        adminOrderViewModel.loadAdminOrders(page = 0)
                        currentScreen = SmartMartDestination.ADMIN_ORDERS
                    }
                },

                onAddressesClick = {
                    if (!isBusy) {
                        currentScreen = SmartMartDestination.ADDRESS_BOOK
                    }
                }
            )
        }

        SmartMartDestination.ADDRESS_BOOK -> {
            AddressBookScreen(
                addressState = addressState,
                onLoadAddresses = {
                    addressViewModel.loadAddresses()
                },
                onCreateAddress = addressViewModel::createAddress,
                onUpdateAddress = addressViewModel::updateAddress,
                onDeleteAddress = addressViewModel::deleteAddress,
                onSetDefaultAddress = addressViewModel::setDefaultAddress,
                onBackClick = {
                    currentScreen = SmartMartDestination.PROFILE
                }
            )
        }
    }

    if (currentScreen == SmartMartDestination.PROFILE) {
        when (val state = logoutState) {
            UiState.Loading -> {
                AlertDialog(
                    onDismissRequest = {},

                    properties = DialogProperties(
                        dismissOnBackPress = false,
                        dismissOnClickOutside = false
                    ),

                    title = {
                        Text("Đang đăng xuất")
                    },

                    text = {
                        CircularProgressIndicator()
                    },

                    confirmButton = {}
                )
            }

            is UiState.Error -> {
                AlertDialog(
                    onDismissRequest = {
                        authViewModel.resetLogoutState()
                    },

                    title = {
                        Text("Đăng xuất thất bại")
                    },

                    text = {
                        Text(state.message)
                    },

                    confirmButton = {
                        TextButton(
                            onClick = {
                                authViewModel.resetLogoutState()
                            }
                        ) {
                            Text("Đóng")
                        }
                    }
                )
            }

            else -> Unit
        }
    }

    if (isCheckingSession) {
        AlertDialog(
            onDismissRequest = {},

            properties = DialogProperties(
                dismissOnBackPress = false,
                dismissOnClickOutside = false
            ),

            title = {
                Text("Đang khôi phục phiên")
            },

            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    CircularProgressIndicator()

                    Text("Đang kiểm tra thông tin đăng nhập...")
                }
            },

            confirmButton = {}
        )
    }

    sessionError?.let { message ->

        AlertDialog(
            onDismissRequest = {
                sessionError = null
            },

            title = {
                Text("Không thể xác thực phiên")
            },

            text = {
                Text(message)
            },

            confirmButton = {
                TextButton(
                    onClick = {
                        sessionError = null
                    }
                ) {
                    Text("Đóng")
                }
            }
        )
    }
}
