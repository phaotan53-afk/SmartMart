
package com.example.smartmart

import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties

import com.example.smartmart.local.TokenManager
import com.example.smartmart.service.RetrofitClient
import com.example.smartmart.utils.UiState

import com.example.smartmart.service.AuthApiService
import com.example.smartmart.repository.AuthRepository
import com.example.smartmart.viewmodel.AuthViewModel

import com.example.smartmart.service.UserApiService
import com.example.smartmart.repository.UserRepository
import com.example.smartmart.component.ProfileScreen
import com.example.smartmart.viewmodel.ProfileViewModel
import com.example.smartmart.viewmodel.SessionValidationResult

import com.example.smartmart.component.CustomerProductScreen
import com.example.smartmart.component.WarehouseProductScreen
import com.example.smartmart.component.LoginScreen
import com.example.smartmart.component.RegisterScreen

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

private val SmartGreen = Color(0xFF16A34A)
private val Background = Color(0xFFF8F9FA)
private val Border = Color(0xFFE5E7EB)
private val DarkText = Color(0xFF111827)
private val GrayText = Color(0xFF64748B)

private enum class AppScreen {
    ROLE_SELECTION,
    CUSTOMER,
    WAREHOUSE,
    LOGIN,
    REGISTER,
    PROFILE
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

    // ==========================================
    // OBSERVE VIEWMODEL STATES
    // ==========================================

    val loginState by authViewModel.loginState.collectAsState()
    val registerState by authViewModel.registerState.collectAsState()
    val logoutState by authViewModel.logoutState.collectAsState()

    val profileState by profileViewModel.profileState.collectAsState()

    val token by tokenManager.token.collectAsState(initial = null)

    // ==========================================
    // APP SCREEN STATE
    // ==========================================

    var currentScreen by rememberSaveable {
        mutableStateOf(AppScreen.ROLE_SELECTION)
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

        // Chờ DataStore đọc token đã lưu.
        val savedToken = tokenManager.token.first()

        if (!savedToken.isNullOrBlank()) {

            isCheckingSession = true

            try {

                when (val result = profileViewModel.validateSession()) {

                    is SessionValidationResult.Valid -> {

                        // Token hợp lệ: chuyển đến giao diện khách hàng.
                        currentScreen = AppScreen.CUSTOMER
                    }

                    is SessionValidationResult.Unauthorized -> {

                        // HTTP 401: token không còn hợp lệ.
                        tokenManager.clearToken()

                        currentScreen = AppScreen.LOGIN
                    }

                    is SessionValidationResult.Failed -> {

                        // Lỗi mạng hoặc máy chủ:
                        // Không tự động xóa token.
                        sessionError = result.message
                    }
                }

            } catch (e: CancellationException) {

                throw e

            } catch (e: Exception) {

                // Lỗi ngoài dự kiến: vẫn giữ token.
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

            currentScreen = AppScreen.CUSTOMER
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

            // Đăng ký thành công chuyển về đăng nhập.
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

            // Đăng xuất thành công quay về đăng nhập.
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

                AppScreen.LOGIN,
                AppScreen.PROFILE -> AppScreen.CUSTOMER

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
                }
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
                    currentScreen = AppScreen.LOGIN
                },

                onBackClick = {
                    currentScreen = AppScreen.ROLE_SELECTION
                },

                onAccountClick = {
                    authViewModel.resetLoginState()
                    authViewModel.resetRegisterState()

                    currentScreen = if (token.isNullOrBlank()) {
                        AppScreen.LOGIN
                    } else {
                        AppScreen.PROFILE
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
    onWarehouseClick: () -> Unit
) {

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Background)
            .padding(horizontal = 24.dp),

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

        Spacer(Modifier.height(36.dp))

        Text(
            text = "Chọn giao diện trải nghiệm",
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = DarkText
        )

        Spacer(Modifier.height(8.dp))

        Text(
            text = "Lựa chọn vai trò để xem danh sách sản phẩm",
            fontSize = 13.sp,
            color = GrayText
        )

        Spacer(Modifier.height(24.dp))

        DemoRoleCard(
            emoji = "🛍️",
            title = "Khách hàng",
            description = "Xem danh sách và giá sản phẩm",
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

        Spacer(Modifier.height(28.dp))

        Text(
            text = "CHẾ ĐỘ DEMO • CHƯA XÁC THỰC VAI TRÒ",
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
