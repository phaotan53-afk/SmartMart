package com.example.smartmart

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

import com.example.smartmart.component.AddressBookScreen
import com.example.smartmart.component.AdminOrderDetailScreen
import com.example.smartmart.component.AdminOrderListScreen
import com.example.smartmart.component.CustomerBottomBar
import com.example.smartmart.component.CustomerOrderDetailScreen
import com.example.smartmart.component.CustomerOrderHistoryScreen
import com.example.smartmart.component.CustomerOrderStatusScreen
import com.example.smartmart.component.CustomerProductScreen
import com.example.smartmart.component.LoginScreen
import com.example.smartmart.component.ProfileScreen
import com.example.smartmart.component.RegisterScreen
import com.example.smartmart.component.WarehouseProductScreen
import com.example.smartmart.local.TokenManager
import com.example.smartmart.repository.AddressRepository
import com.example.smartmart.repository.AdminOrderRepository
import com.example.smartmart.repository.AuthRepository
import com.example.smartmart.repository.OrderRepository
import com.example.smartmart.repository.UserRepository
import com.example.smartmart.service.address.AddressApiService
import com.example.smartmart.service.AuthApiService
import com.example.smartmart.service.RetrofitClient
import com.example.smartmart.service.UserApiService
import com.example.smartmart.service.order.AdminOrderApiService
import com.example.smartmart.service.order.OrderApiService
import com.example.smartmart.utils.UiState
import com.example.smartmart.viewmodel.AddressViewModel
import com.example.smartmart.viewmodel.AdminOrderViewModel
import com.example.smartmart.viewmodel.AuthViewModel
import com.example.smartmart.viewmodel.CustomerOrderViewModel
import com.example.smartmart.viewmodel.ProfileViewModel
import com.example.smartmart.viewmodel.SessionValidationResult

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

private val SmartGreen = Color(0xFF16A34A)
private val Background = Color(0xFFF8F9FA)
private val Border = Color(0xFFE5E7EB)
private val DarkText = Color(0xFF111827)
private val GrayText = Color(0xFF64748B)

/**
 * Toàn bộ các màn hình điều hướng cấp ứng dụng của SmartMart.
 *
 * Bổ sung trong Sprint 3 (Thành - Android Developer):
 * - Nhóm B (Khách hàng): [CUSTOMER_ORDERS] (SWA-31), [CUSTOMER_ORDER_DETAIL] (SWA-32), [CUSTOMER_ORDER_STATUS] (SWA-29).
 * - Nhóm C (Quản trị viên): [ADMIN_ORDERS] (SWA-54), [ADMIN_ORDER_DETAIL] (SWA-55, SWA-56, SWA-57).
 */
private enum class AppScreen {
    ROLE_SELECTION,
    CUSTOMER,
    WAREHOUSE,
    LOGIN,
    REGISTER,
    PROFILE,
    ADDRESS_BOOK,
    CUSTOMER_ORDERS,
    CUSTOMER_ORDER_DETAIL,
    CUSTOMER_ORDER_STATUS,
    ADMIN_ORDERS,
    ADMIN_ORDER_DETAIL
}

@Composable
fun SmartMartApp() {

    val activity = LocalActivity.current as ComponentActivity
    val context = activity.applicationContext

    val tokenManager = remember(context) {
        TokenManager(context)
    }

    val retrofit = remember(context) {
        RetrofitClient.create(context)
    }

    val authViewModel = remember(activity) {
        val factory = object : ViewModelProvider.Factory {

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>
            ): T {
                return AuthViewModel(
                    AuthRepository(
                        retrofit.create(AuthApiService::class.java)
                    ),
                    tokenManager
                ) as T
            }
        }

        ViewModelProvider(activity, factory)[AuthViewModel::class.java]
    }

    val profileViewModel = remember(activity) {
        val factory = object : ViewModelProvider.Factory {

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(
                modelClass: Class<T>
            ): T {
                return ProfileViewModel(
                    UserRepository(
                        retrofit.create(UserApiService::class.java)
                    )
                ) as T
            }
        }

        ViewModelProvider(activity, factory)[ProfileViewModel::class.java]
    }

    // Khởi tạo ViewModel theo dõi đơn hàng cho Khách hàng (SWA-29, SWA-31, SWA-32)
    val customerOrderViewModel = remember(activity) {
        val factory = object : ViewModelProvider.Factory {

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return CustomerOrderViewModel(
                    OrderRepository(
                        retrofit.create(OrderApiService::class.java)
                    )
                ) as T
            }
        }

        ViewModelProvider(activity, factory)[CustomerOrderViewModel::class.java]
    }

    // Khởi tạo ViewModel quản lý đơn hàng cho Quản trị viên (SWA-54, SWA-55, SWA-56, SWA-57)
    val adminOrderViewModel = remember(activity) {
        val factory = object : ViewModelProvider.Factory {

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AdminOrderViewModel(
                    AdminOrderRepository(
                        retrofit.create(AdminOrderApiService::class.java)
                    )
                ) as T
            }
        }

        ViewModelProvider(activity, factory)[AdminOrderViewModel::class.java]
    }
    // Khởi tạo ViewModel quản lý sổ địa chỉ khách hàng
    val addressViewModel = remember(activity) {
        val factory = object : ViewModelProvider.Factory {

            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AddressViewModel(
                    AddressRepository(
                        retrofit.create(AddressApiService::class.java)
                    )
                ) as T
            }
        }

        ViewModelProvider(activity, factory)[AddressViewModel::class.java]
    }

    // ==========================================
    // OBSERVE VIEWMODEL STATES
    // ==========================================

    val loginState by authViewModel.loginState.collectAsState()
    val registerState by authViewModel.registerState.collectAsState()
    val logoutState by authViewModel.logoutState.collectAsState()

    val profileState by profileViewModel.profileState.collectAsState()
    val addressState by addressViewModel.state.collectAsState()

    val token by tokenManager.token.collectAsState(initial = null)

    // ==========================================
    // APP SCREEN STATE
    // ==========================================

    var currentScreen by rememberSaveable {
        mutableStateOf(AppScreen.ROLE_SELECTION)
    }

    // Lưu màn hình đích cần chuyển tới ngay sau khi người dùng đăng nhập thành công
    var postLoginTarget by rememberSaveable {
        mutableStateOf(AppScreen.CUSTOMER)
    }

    // Mã đơn hàng đang được chọn xem chi tiết / theo dõi trạng thái
    var selectedCustomerOrderId by rememberSaveable {
        mutableLongStateOf(0L)
    }

    // Ghi nhớ màn hình trước khi mở SWA-29 để nút Quay lại trở về đúng (Lịch sử hoặc Chi tiết)
    var statusReturnScreen by rememberSaveable {
        mutableStateOf(AppScreen.CUSTOMER_ORDERS)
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

    // ==========================================
    // RESTORE LOGIN SESSION
    // ==========================================

    LaunchedEffect(Unit) {

        val savedToken = tokenManager.token.first()

        if (!savedToken.isNullOrBlank()) {

            isCheckingSession = true

            try {

                when (val result = profileViewModel.validateSession()) {

                    is SessionValidationResult.Valid -> {
                        currentScreen = AppScreen.CUSTOMER
                    }

                    is SessionValidationResult.Unauthorized -> {
                        tokenManager.clearToken()
                        currentScreen = AppScreen.LOGIN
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

    // ==========================================
    // BUSY STATE
    // ==========================================

    val isBusy =
        isCheckingSession ||
                loginState is UiState.Loading ||
                registerState is UiState.Loading ||
                logoutState is UiState.Loading

    // ==========================================
    // LOGIN SUCCESS
    // ==========================================

    LaunchedEffect(loginState) {

        if (
            loginState is UiState.Success &&
            currentScreen == AppScreen.LOGIN
        ) {
            authViewModel.resetLoginState()

            val destination = postLoginTarget
            postLoginTarget = AppScreen.CUSTOMER

            if (destination == AppScreen.CUSTOMER_ORDERS) {
                customerOrderViewModel.loadOrderHistory(page = 0)
            } else if (destination == AppScreen.ADMIN_ORDERS) {
                adminOrderViewModel.loadAdminOrders(page = 0)
            }

            currentScreen = destination
        }
    }

    // ==========================================
    // REGISTER SUCCESS
    // ==========================================

    LaunchedEffect(registerState) {

        if (
            registerState is UiState.Success &&
            currentScreen == AppScreen.REGISTER
        ) {

            authViewModel.resetRegisterState()
            authViewModel.resetLoginState()

            currentScreen = AppScreen.LOGIN
        }
    }

    // ==========================================
    // LOGOUT SUCCESS
    // ==========================================

    LaunchedEffect(logoutState) {

        if (logoutState is UiState.Success) {

            authViewModel.resetLogoutState()
            authViewModel.resetLoginState()
            authViewModel.resetRegisterState()

            profileViewModel.resetProfileState()
            customerOrderViewModel.resetDetailState()
            customerOrderViewModel.resetStatusState()
            adminOrderViewModel.resetDetailState()

            currentScreen = AppScreen.LOGIN
        }
    }

    // ==========================================
    // BACK BUTTON
    // ==========================================

    BackHandler(
        enabled = currentScreen != AppScreen.ROLE_SELECTION
    ) {

        if (!isBusy) {

            currentScreen = when (currentScreen) {

                AppScreen.REGISTER -> {
                    authViewModel.resetRegisterState()
                    AppScreen.LOGIN
                }

                AppScreen.LOGIN -> {
                    if (postLoginTarget == AppScreen.ADMIN_ORDERS) {
                        postLoginTarget = AppScreen.CUSTOMER
                        AppScreen.ROLE_SELECTION
                    } else {
                        AppScreen.CUSTOMER
                    }
                }
                AppScreen.ADDRESS_BOOK -> AppScreen.PROFILE

                AppScreen.PROFILE,
                AppScreen.CUSTOMER_ORDERS -> AppScreen.CUSTOMER

                AppScreen.CUSTOMER_ORDER_DETAIL -> AppScreen.CUSTOMER_ORDERS

                AppScreen.CUSTOMER_ORDER_STATUS -> statusReturnScreen

                AppScreen.ADMIN_ORDER_DETAIL -> AppScreen.ADMIN_ORDERS

                AppScreen.ADMIN_ORDERS,
                AppScreen.CUSTOMER,
                AppScreen.WAREHOUSE -> AppScreen.ROLE_SELECTION

                AppScreen.ROLE_SELECTION -> AppScreen.ROLE_SELECTION
            }
        }
    }

    // ==========================================
    // SCREEN NAVIGATION
    // ==========================================

    when (currentScreen) {

        // --------------------------------------
        // ROLE SELECTION
        // --------------------------------------

        AppScreen.ROLE_SELECTION -> {

            RoleSelectionScreen(
                onCustomerClick = {
                    if (!isBusy) {
                        currentScreen = AppScreen.CUSTOMER
                    }
                },
                onWarehouseClick = {
                    if (!isBusy) {
                        currentScreen = AppScreen.WAREHOUSE
                    }
                },
                onAdminOrdersClick = {
                    if (!isBusy) {
                        if (token.isNullOrBlank()) {
                            authViewModel.resetLoginState()
                            authViewModel.resetRegisterState()
                            postLoginTarget = AppScreen.ADMIN_ORDERS
                            currentScreen = AppScreen.LOGIN
                        } else {
                            adminOrderViewModel.loadAdminOrders(page = 0)
                            currentScreen = AppScreen.ADMIN_ORDERS
                        }
                    }
                },

            )
        }

        // --------------------------------------
        // CUSTOMER
        // --------------------------------------

        AppScreen.CUSTOMER -> {

            CustomerProductScreen(
                isLoggedIn = !token.isNullOrBlank(),

                onLoginRequired = {
                    authViewModel.resetLoginState()
                    authViewModel.resetRegisterState()
                    postLoginTarget = AppScreen.CUSTOMER
                    currentScreen = AppScreen.LOGIN
                },

                onBackClick = {
                    currentScreen = AppScreen.ROLE_SELECTION
                },

                onAccountClick = {
                    authViewModel.resetLoginState()
                    authViewModel.resetRegisterState()
                    postLoginTarget = AppScreen.CUSTOMER

                    currentScreen = if (token.isNullOrBlank()) {
                        AppScreen.LOGIN
                    } else {
                        AppScreen.PROFILE
                    }
                },

                onOrdersClick = {
                    if (token.isNullOrBlank()) {
                        authViewModel.resetLoginState()
                        authViewModel.resetRegisterState()
                        postLoginTarget = AppScreen.CUSTOMER_ORDERS
                        currentScreen = AppScreen.LOGIN
                    } else {
                        customerOrderViewModel.loadOrderHistory(page = 0)
                        currentScreen = AppScreen.CUSTOMER_ORDERS
                    }
                }
            )
        }

        // --------------------------------------
        // WAREHOUSE
        // --------------------------------------

        AppScreen.WAREHOUSE -> {

            WarehouseProductScreen(
                onBackClick = {
                    currentScreen = AppScreen.ROLE_SELECTION
                }
            )
        }

        // --------------------------------------
        // CUSTOMER ORDERS (SWA-31)
        // --------------------------------------

        AppScreen.CUSTOMER_ORDERS -> {

            CustomerOrderHistoryScreen(
                viewModel = customerOrderViewModel,
                onBackClick = {
                    currentScreen = AppScreen.CUSTOMER
                },
                onViewOrderDetail = { orderId ->
                    selectedCustomerOrderId = orderId
                    currentScreen = AppScreen.CUSTOMER_ORDER_DETAIL
                },
                onTrackOrderStatus = { orderId ->
                    selectedCustomerOrderId = orderId
                    statusReturnScreen = AppScreen.CUSTOMER_ORDERS
                    currentScreen = AppScreen.CUSTOMER_ORDER_STATUS
                },
                onContinueShopping = {
                    currentScreen = AppScreen.CUSTOMER
                },
                bottomBar = {
                    CustomerBottomBar(
                        onHomeClick = { currentScreen = AppScreen.CUSTOMER },
                        onCartClick = { currentScreen = AppScreen.CUSTOMER },
                        onOrdersClick = {},
                        onAccountClick = { currentScreen = AppScreen.PROFILE },
                        selectedIndex = 3
                    )
                }
            )
        }

        // --------------------------------------
        // CUSTOMER ORDER DETAIL (SWA-32)
        // --------------------------------------

        AppScreen.CUSTOMER_ORDER_DETAIL -> {

            CustomerOrderDetailScreen(
                orderId = selectedCustomerOrderId,
                viewModel = customerOrderViewModel,
                onBackClick = {
                    currentScreen = AppScreen.CUSTOMER_ORDERS
                },
                onTrackOrderStatus = { orderId ->
                    selectedCustomerOrderId = orderId
                    statusReturnScreen = AppScreen.CUSTOMER_ORDER_DETAIL
                    currentScreen = AppScreen.CUSTOMER_ORDER_STATUS
                }
            )
        }

        // --------------------------------------
        // CUSTOMER ORDER STATUS (SWA-29)
        // --------------------------------------

        AppScreen.CUSTOMER_ORDER_STATUS -> {

            CustomerOrderStatusScreen(
                orderId = selectedCustomerOrderId,
                viewModel = customerOrderViewModel,
                onBackClick = {
                    currentScreen = statusReturnScreen
                },
                onViewOrderDetail = { orderId ->
                    selectedCustomerOrderId = orderId
                    currentScreen = AppScreen.CUSTOMER_ORDER_DETAIL
                }
            )
        }

        // --------------------------------------
        // ADMIN ORDER LIST (SWA-54)
        // --------------------------------------

        AppScreen.ADMIN_ORDERS -> {

            AdminOrderListScreen(
                viewModel = adminOrderViewModel,
                onBackClick = {
                    currentScreen = AppScreen.ROLE_SELECTION
                },
                onOpenOrderDetail = { orderId ->
                    selectedAdminOrderId = orderId
                    currentScreen = AppScreen.ADMIN_ORDER_DETAIL
                },
                onAccountClick = {
                    currentScreen = if (token.isNullOrBlank()) {
                        postLoginTarget = AppScreen.ADMIN_ORDERS
                        AppScreen.LOGIN
                    } else {
                        AppScreen.PROFILE
                    }
                }
            )
        }

        // --------------------------------------
        // ADMIN ORDER DETAIL (SWA-55, SWA-56, SWA-57)
        // --------------------------------------

        AppScreen.ADMIN_ORDER_DETAIL -> {

            AdminOrderDetailScreen(
                orderId = selectedAdminOrderId,
                viewModel = adminOrderViewModel,
                onBackClick = {
                    currentScreen = AppScreen.ADMIN_ORDERS
                }
            )
        }

        // --------------------------------------
        // LOGIN
        // --------------------------------------

        AppScreen.LOGIN -> {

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

                        currentScreen = AppScreen.REGISTER
                    }
                }
            )
        }

        // --------------------------------------
        // REGISTER
        // --------------------------------------

        AppScreen.REGISTER -> {

            RegisterScreen(
                registerState = registerState,

                onRegister = {
                        name,
                        email,
                        phone,
                        password,
                        confirmPassword ->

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

                        currentScreen = AppScreen.LOGIN
                    }
                }
            )
        }

        // --------------------------------------
        // PROFILE
        // --------------------------------------

        AppScreen.PROFILE -> {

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
                        currentScreen = AppScreen.CUSTOMER
                    }
                },

                onCustomerOrdersClick = {
                    if (!isBusy) {
                        customerOrderViewModel.loadOrderHistory(page = 0)
                        currentScreen = AppScreen.CUSTOMER_ORDERS
                    }
                },

                onAdminOrdersClick = {
                    if (!isBusy) {
                        adminOrderViewModel.loadAdminOrders(page = 0)
                        currentScreen = AppScreen.ADMIN_ORDERS
                    }
                },

                onAddressesClick = {
                    if (!isBusy) {
                        currentScreen = AppScreen.ADDRESS_BOOK
                    }
                }
            )
        }

        AppScreen.ADDRESS_BOOK -> {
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
                    currentScreen = AppScreen.PROFILE
                }
            )
        }
    }


    // ==========================================
    // LOGOUT STATE DIALOG
    // ==========================================

    if (currentScreen == AppScreen.PROFILE) {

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

    // ==========================================
    // SESSION CHECKING DIALOG
    // ==========================================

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

    // ==========================================
    // SESSION ERROR DIALOG
    // ==========================================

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

// ==========================================
// ROLE SELECTION SCREEN
// ==========================================

@Composable
private fun RoleSelectionScreen(
    onCustomerClick: () -> Unit,
    onWarehouseClick: () -> Unit,
    onAdminOrdersClick: () -> Unit = {}
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 24.dp),

        horizontalAlignment = Alignment.CenterHorizontally,

        verticalArrangement = Arrangement.Center
    ) {

        Box(
            modifier = Modifier
                .size(72.dp)
                .background(
                    Color(0xFFDCFCE7),
                    RoundedCornerShape(20.dp)
                ),

            contentAlignment = Alignment.Center
        ) {

            Text(
                text = "🛒",
                fontSize = 36.sp
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "SmartMart",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = SmartGreen
        )

        Spacer(Modifier.height(6.dp))

        Text(
            text = "Hệ thống quản lý siêu thị thông minh",
            fontSize = 13.sp,
            color = GrayText
        )

        Spacer(Modifier.height(32.dp))

        Text(
            text = "Chọn giao diện trải nghiệm",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Lựa chọn vai trò để trải nghiệm mua sắm hoặc quản trị",
            fontSize = 13.sp,
            color = GrayText
        )

        Spacer(Modifier.height(24.dp))

        DemoRoleCard(
            emoji = "🛍️",
            title = "Khách hàng",
            description = "Mua sắm, xem trạng thái và lịch sử đơn hàng",
            iconBackground = Color(0xFFEFF6FF),
            onClick = onCustomerClick
        )

        Spacer(Modifier.height(14.dp))

        DemoRoleCard(
            emoji = "🏬",
            title = "Quản lý kho",
            description = "Xem SKU, giá và trạng thái sản phẩm",
            iconBackground = Color(0xFFF0FDF4),
            onClick = onWarehouseClick
        )

        Spacer(Modifier.height(14.dp))

        DemoRoleCard(
            emoji = "📋",
            title = "Quản trị đơn hàng",
            description = "Xem danh sách, xác nhận và hủy đơn hàng hệ thống",
            iconBackground = Color(0xFFFEF3C7),
            onClick = onAdminOrdersClick
        )

        Spacer(Modifier.height(28.dp))

        Text(
            text = "SMARTMART • SPRINT 3 ORDER TRACKING & ADMIN",
            fontSize = 10.sp,
            color = GrayText
        )
    }
}

// ==========================================
// DEMO ROLE CARD
// ==========================================

@Composable
private fun DemoRoleCard(
    emoji: String,
    title: String,
    description: String,
    iconBackground: Color,
    onClick: () -> Unit
) {

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .border(
                1.dp,
                Border,
                RoundedCornerShape(16.dp)
            )
            .clickable(onClick = onClick),

        shape = RoundedCornerShape(16.dp),

        color = Color.White
    ) {

        Row(
            modifier = Modifier.padding(16.dp),

            verticalAlignment = Alignment.CenterVertically,

            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .background(
                        iconBackground,
                        RoundedCornerShape(12.dp)
                    ),

                contentAlignment = Alignment.Center
            ) {

                Text(
                    text = emoji,
                    fontSize = 26.sp
                )
            }

            Column(
                modifier = Modifier.weight(1f),

                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {

                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DarkText
                )

                Text(
                    text = description,
                    fontSize = 12.sp,
                    color = GrayText
                )
            }

            Text(
                text = "›",
                fontSize = 28.sp,
                color = Color(0xFF94A3B8)
            )
        }
    }
}






