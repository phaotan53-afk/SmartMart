package com.example.smartmart

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasProgressBarRangeInfo
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.text.AnnotatedString
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.smartmart.core.common.UiState
import com.example.smartmart.core.designsystem.theme.SmartMartTheme
import com.example.smartmart.feature.auth.presentation.LoginScreen
import com.example.smartmart.feature.auth.presentation.RegisterScreen
import com.example.smartmart.feature.catalog.domain.Product
import com.example.smartmart.feature.catalog.presentation.ProductListScreen
import com.example.smartmart.feature.profile.domain.UserProfile
import com.example.smartmart.feature.profile.presentation.ProfileScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Kiểm tra giao diện tài khoản và danh sách sản phẩm (SWA-9, SWA-10, SWA-13, SWA-35).
 *
 * @author Phạm Hồng Phong
 * @author Nguyễn Tấn Phao
 */
@RunWith(AndroidJUnit4::class)
class SmartMartUiTest {
    @get:Rule
    val composeTestRule = createComposeRule()

    private fun showLogin(
        state: UiState<Boolean> = UiState.Idle,
        onLogin: (String, String) -> Unit = { _, _ -> },
        onRegister: () -> Unit = {}
    ) {
        composeTestRule.setContent {
            MaterialTheme {
                LoginScreen(
                    loginState = state,
                    onLogin = onLogin,
                    onNavigateToRegister = onRegister
                )
            }
        }
    }

    private fun showRegister(
        state: UiState<Boolean> = UiState.Idle,
        onRegister: (String, String, String, String, String) -> Unit =
            { _, _, _, _, _ -> },
        onLogin: () -> Unit = {}
    ) {
        composeTestRule.setContent {
            MaterialTheme {
                RegisterScreen(
                    registerState = state,
                    onRegister = onRegister,
                    onNavigateToLogin = onLogin
                )
            }
        }
    }

    private fun createProfile(): UserProfile = UserProfile(
        userId = 1,
        fullName = "Nguyen Van A",
        email = "user@gmail.com",
        phone = "0912345678",
        role = "CUSTOMER"
    )

    private fun showProfile(
        state: UiState<UserProfile> =
            UiState.Success(createProfile()),
        onLoad: () -> Unit = {},
        onLogout: () -> Unit = {},
        onBack: () -> Unit = {}
    ) {
        composeTestRule.setContent {
            MaterialTheme {
                ProfileScreen(
                    profileState = state,
                    onLoadProfile = onLoad,
                    onLogout = onLogout,
                    onBackClick = onBack
                )
            }
        }
    }

    private fun field(label: String): SemanticsNodeInteraction = composeTestRule.onNode(
        hasText(label) and hasSetTextAction()
    )

    private fun button(label: String): SemanticsNodeInteraction = composeTestRule.onNode(
        hasText(label) and hasClickAction()
    )

    // Nhập qua SetText của Compose, không yêu cầu focus hoặc mở bàn phím IME.
    // Vẫn đi qua onValueChange của TextField thật, không gán biến giả lập.
    private fun SemanticsNodeInteraction.setTestText(value: String) {
        assertExists()
        performSemanticsAction(SemanticsActions.SetText) { setText ->
            assertTrue(
                "Không thể nhập dữ liệu vào TextField",
                setText(AnnotatedString(value))
            )
        }
    }

    private fun fillRegisterForm(password: String = "Password123", confirmPassword: String = "Password123") {
        // Column không lazy: các ô đã có trong cây semantics dù ngoài màn hình.
        // Không cuộn giữa các ô để tránh xung đột với bàn phím.
        field("Họ và tên").setTestText("Nguyen Van A")
        field("Email").setTestText("user@gmail.com")
        field("Số điện thoại").setTestText("0912345678")
        field("Mật khẩu").setTestText(password)
        field("Xác nhận mật khẩu").setTestText(confirmPassword)
    }

    private val sampleProducts = listOf(
        Product(1, "Sua tuoi", "MILK001", "Hop", 25000.0, true),
        Product(2, "Nuoc suoi", "WATER001", "Chai", 10000.0, false)
    )

    private fun showScreen(
        products: List<Product> = sampleProducts,
        loading: Boolean = false,
        error: String? = null,
        onRetry: () -> Unit = {}
    ) {
        composeTestRule.setContent {
            SmartMartTheme {
                ProductListScreen(
                    products = products,
                    isLoading = loading,
                    error = error,
                    onRetry = onRetry
                )
            }
        }
    }

    // SWA-9 - Giao diện đăng ký

    // Test 01: Hiển thị tiêu đề
    @Test
    fun test01RegisterTitleDisplayed() {
        showRegister()

        composeTestRule
            .onNodeWithText("Tạo tài khoản")
            .assertExists()
    }

    // Test 02: Hiển thị ô họ tên
    @Test
    fun test02RegisterFullNameDisplayed() {
        showRegister()

        field("Họ và tên")
            .performScrollTo()
            .assertIsDisplayed()
    }

    // Test 03: Hiển thị ô email
    @Test
    fun test03RegisterEmailDisplayed() {
        showRegister()

        field("Email")
            .performScrollTo()
            .assertIsDisplayed()
    }

    // Test 04: Hiển thị ô điện thoại
    @Test
    fun test04RegisterPhoneDisplayed() {
        showRegister()

        field("Số điện thoại")
            .performScrollTo()
            .assertIsDisplayed()
    }

    // Test 05: Hiển thị ô mật khẩu
    @Test
    fun test05RegisterPasswordDisplayed() {
        showRegister()

        field("Mật khẩu")
            .performScrollTo()
            .assertIsDisplayed()
    }

    // Test 06: Hiển thị ô xác nhận mật khẩu
    @Test
    fun test06RegisterConfirmPasswordDisplayed() {
        showRegister()

        field("Xác nhận mật khẩu")
            .performScrollTo()
            .assertIsDisplayed()
    }

    // Test 07: Gọi callback về đăng nhập
    @Test
    fun test07RegisterNavigateToLogin() {
        var clicked = false

        showRegister(
            onLogin = {
                clicked = true
            }
        )

        button("Đã có tài khoản? Đăng nhập")
            .performScrollTo()
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(clicked)
        }
    }

    // Test 08: Hiển thị lỗi đăng ký
    @Test
    fun test08RegisterErrorDisplayed() {
        showRegister(
            state = UiState.Error("Email đã tồn tại")
        )

        composeTestRule
            .onNodeWithText("Email đã tồn tại")
            .performScrollTo()
            .assertIsDisplayed()
    }

    // Test 09: Hiển thị thông báo thành công
    @Test
    fun test09RegisterSuccessDisplayed() {
        showRegister(
            state = UiState.Success(true)
        )

        composeTestRule
            .onNodeWithText("Đăng ký thành công!")
            .performScrollTo()
            .assertIsDisplayed()
    }

    // Test 10: Không gửi khi mật khẩu không khớp
    @Test
    fun test10RegisterPasswordMismatch() {
        var submitted = false

        showRegister(
            onRegister = { _, _, _, _, _ ->
                submitted = true
            }
        )

        fillRegisterForm(
            password = "Password123",
            confirmPassword = "Password456"
        )

        button("Đăng ký")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        composeTestRule.runOnIdle {
            assertFalse(
                "Không được gửi khi mật khẩu khác nhau",
                submitted
            )
        }

        // Kiểm chứng lại: sửa xác nhận đúng thì cùng form phải gửi được.
        field("Xác nhận mật khẩu").setTestText("Password123")

        button("Đăng ký")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(
                "Phải gửi được sau khi sửa xác nhận mật khẩu",
                submitted
            )
        }
    }

    // Test 11: Gửi đầy đủ dữ liệu đã nhập
    @Test
    fun test11RegisterSubmitCorrectData() {
        var receivedData = emptyList<String>()

        showRegister(
            onRegister = { name, email, phone, password, confirmPassword ->
                receivedData = listOf(
                    name,
                    email,
                    phone,
                    password,
                    confirmPassword
                )
            }
        )

        fillRegisterForm()

        button("Đăng ký")
            .performScrollTo()
            .assertIsEnabled()
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals(
                listOf(
                    "Nguyen Van A",
                    "user@gmail.com",
                    "0912345678",
                    "Password123",
                    "Password123"
                ),
                receivedData
            )
        }
    }

    // Test 12: Hiển thị loading
    @Test
    fun test12RegisterLoadingDisplayed() {
        showRegister(state = UiState.Loading)

        composeTestRule
            .onNode(hasProgressBarRangeInfo(ProgressBarRangeInfo.Indeterminate))
            .performScrollTo()
            .assertExists()
    }

    // SWA-10 - Giao diện đăng nhập

    // Test 13: Hiển thị tiêu đề
    @Test
    fun test13LoginTitleDisplayed() {
        showLogin()

        composeTestRule
            .onNode(
                hasText("Đăng nhập") and !hasClickAction()
            )
            .assertIsDisplayed()
    }

    // Test 14: Hiển thị ô email
    @Test
    fun test14LoginEmailFieldDisplayed() {
        showLogin()

        field("Email")
            .assertIsDisplayed()
    }

    // Test 15: Hiển thị ô mật khẩu
    @Test
    fun test15LoginPasswordFieldDisplayed() {
        showLogin()

        field("Mật khẩu")
            .assertIsDisplayed()
    }

    // Test 16: Gọi callback mở đăng ký
    @Test
    fun test16NavigateToRegister() {
        var clicked = false

        showLogin(
            onRegister = {
                clicked = true
            }
        )

        button("Chưa có tài khoản? Đăng ký")
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(clicked)
        }
    }

    // Test 17: Hiển thị lỗi đăng nhập
    @Test
    fun test17LoginErrorDisplayed() {
        showLogin(
            state = UiState.Error("Sai email hoặc mật khẩu")
        )

        composeTestRule
            .onNodeWithText("Sai email hoặc mật khẩu")
            .assertIsDisplayed()
    }

    // Test 18: Hiển thị thành công
    @Test
    fun test18LoginSuccessDisplayed() {
        showLogin(
            state = UiState.Success(true)
        )

        composeTestRule
            .onNodeWithText("Đăng nhập thành công!")
            .assertIsDisplayed()
    }

    // Test 19: Hiển thị loading
    @Test
    fun test19LoginLoadingDisplayed() {
        showLogin(
            state = UiState.Loading
        )

        composeTestRule
            .onNode(
                hasProgressBarRangeInfo(
                    ProgressBarRangeInfo.Indeterminate
                )
            )
            .assertExists()
    }

    // Test 20: Gửi đúng email và mật khẩu
    @Test
    fun test20LoginSubmitCorrectData() {
        var receivedEmail = ""
        var receivedPassword = ""

        showLogin(
            onLogin = { email, password ->
                receivedEmail = email
                receivedPassword = password
            }
        )

        field("Email")
            .setTestText("user@gmail.com")

        field("Mật khẩu")
            .setTestText("Password123")

        button("Đăng nhập")
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals(
                "user@gmail.com",
                receivedEmail
            )

            assertEquals(
                "Password123",
                receivedPassword
            )
        }
    }

    // SWA-13 - Giao diện hồ sơ

    // Test 21: Hiển thị tiêu đề
    @Test
    fun test21ProfileTitleDisplayed() {
        showProfile()

        composeTestRule
            .onNodeWithText("Thông tin cá nhân")
            .assertIsDisplayed()
    }

    // Test 22: Hiển thị họ tên
    @Test
    fun test22ProfileFullNameDisplayed() {
        showProfile()

        composeTestRule
            .onNodeWithText("Nguyen Van A")
            .assertIsDisplayed()
    }

    // Test 23: Hiển thị email
    @Test
    fun test23ProfileEmailDisplayed() {
        showProfile()

        composeTestRule
            .onNodeWithText("user@gmail.com")
            .assertIsDisplayed()
    }

    // Test 24: Hiển thị số điện thoại
    @Test
    fun test24ProfilePhoneDisplayed() {
        showProfile()

        composeTestRule
            .onNodeWithText("0912345678")
            .assertIsDisplayed()
    }

    // Test 25: Hiển thị vai trò
    @Test
    fun test25ProfileRoleDisplayed() {
        showProfile()

        composeTestRule
            .onNodeWithText("CUSTOMER")
            .assertIsDisplayed()
    }

    // Test 26: Hiển thị mã người dùng
    @Test
    fun test26ProfileUserIdDisplayed() {
        showProfile()

        composeTestRule
            .onNodeWithText(
                "1",
                substring = false
            )
            .assertIsDisplayed()
    }

    // Test 27: Hiển thị lỗi tải hồ sơ
    @Test
    fun test27ProfileErrorDisplayed() {
        showProfile(
            state = UiState.Error(
                "Không thể tải thông tin cá nhân"
            )
        )

        composeTestRule
            .onNodeWithText(
                "Không thể tải thông tin cá nhân"
            )
            .assertIsDisplayed()
    }

    // Test 28: Hiển thị loading
    @Test
    fun test28ProfileLoadingDisplayed() {
        showProfile(
            state = UiState.Loading
        )

        composeTestRule
            .onNode(
                hasProgressBarRangeInfo(
                    ProgressBarRangeInfo.Indeterminate
                )
            )
            .assertExists()
    }

    // Test 29: Gọi callback thử lại
    @Test
    fun test29ProfileRetryButton() {
        var loadCount = 0

        showProfile(
            state = UiState.Error("Lỗi kết nối"),
            onLoad = {
                loadCount++
            }
        )

        composeTestRule.waitForIdle()

        val initialCount = composeTestRule.runOnIdle {
            loadCount
        }

        button("Thử lại")
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals(
                initialCount + 1,
                loadCount
            )
        }
    }

    // Test 30: Tự gọi tải hồ sơ khi mở màn hình
    @Test
    fun test30ProfileLoadsOnEntry() {
        var calls = 0

        showProfile(
            onLoad = {
                calls++
            }
        )

        composeTestRule.runOnIdle {
            assertEquals(1, calls)
        }
    }

    // SWA-11 - Giao diện đăng xuất

    // Test 31: Nhấn nút và gọi callback đăng xuất
    @Test
    fun test31LogoutButtonClick() {
        var loggedOut = false

        showProfile(
            onLogout = {
                loggedOut = true
            }
        )

        button("Đăng xuất")
            .performClick()

        composeTestRule.runOnIdle {
            assertTrue(loggedOut)
        }
    }

    // BUG-03 - Giao diện ProductListScreen độc lập

    // Test 32: Danh sách rỗng không hiển thị dữ liệu cũ
    @Test
    fun test32EmptyListDoesNotShowOldProduct() {
        showScreen(products = emptyList())

        composeTestRule
            .onNodeWithTag("empty_state")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("product_list")
            .assertDoesNotExist()
    }

    // Test 33: Hiển thị đúng thông báo danh sách rỗng
    @Test
    fun test33EmptyListShowsCorrectMessage() {
        showScreen(products = emptyList())

        composeTestRule
            .onNodeWithText("Chưa có sản phẩm nào.")
            .assertIsDisplayed()
    }

    // Test 34: Hiển thị thông báo không có kết quả tìm kiếm
    @Test
    fun test34ShowNoSearchResult() {
        showScreen()

        composeTestRule
            .onNodeWithTag("search_input")
            .setTestText("KHONGTONTAI")

        composeTestRule
            .onNodeWithTag("no_result_state")
            .assertIsDisplayed()
    }

    // Test 35: Chuyển từ có dữ liệu sang rỗng
    @Test
    fun test35ProductListTransitionsToEmpty() {
        val items = mutableStateOf(sampleProducts)

        composeTestRule.setContent {
            SmartMartTheme {
                ProductListScreen(
                    items.value,
                    false,
                    null,
                    {}
                )
            }
        }

        composeTestRule
            .onNodeWithTag("product_1")
            .assertExists()

        composeTestRule.runOnIdle {
            items.value = emptyList()
        }

        composeTestRule
            .onNodeWithTag("empty_state")
            .assertIsDisplayed()

        composeTestRule
            .onNodeWithTag("product_1")
            .assertDoesNotExist()
    }

    // Test 36: Hiển thị lại sản phẩm khi có dữ liệu
    @Test
    fun test36ProductListRecoversFromEmpty() {
        val items = mutableStateOf(emptyList<Product>())

        composeTestRule.setContent {
            SmartMartTheme {
                ProductListScreen(
                    items.value,
                    false,
                    null,
                    {}
                )
            }
        }

        composeTestRule
            .onNodeWithTag("empty_state")
            .assertIsDisplayed()

        composeTestRule.runOnIdle {
            items.value = sampleProducts
        }

        composeTestRule
            .onNodeWithTag("product_1")
            .assertExists()

        composeTestRule
            .onNodeWithTag("empty_state")
            .assertDoesNotExist()
    }

    // Test 37: Loading ưu tiên hơn trạng thái rỗng
    @Test
    fun test37EmptyListLoadingTakesPriority() {
        showScreen(
            products = emptyList(),
            loading = true
        )

        composeTestRule
            .onNodeWithTag("loading_state")
            .assertExists()

        composeTestRule
            .onNodeWithTag("empty_state")
            .assertDoesNotExist()
    }

    // Test 38: Lỗi ưu tiên hơn trạng thái rỗng
    @Test
    fun test38EmptyListErrorTakesPriority() {
        showScreen(
            products = emptyList(),
            error = "Offline"
        )

        composeTestRule
            .onNodeWithTag("error_state")
            .assertExists()

        composeTestRule
            .onNodeWithTag("empty_state")
            .assertDoesNotExist()
    }

    // SWA-13 - Nút quay lại màn hình thông tin cá nhân

    // Test 39: Hiển thị và cho phép nhấn nút quay lại
    @Test
    fun test39ProfileBackButtonDisplayed() {
        showProfile()

        button("← Quay lại")
            .assertIsDisplayed()
            .assertIsEnabled()
    }

    // Test 40: Quay lại chỉ gọi callback điều hướng, không gọi đăng xuất
    @Test
    fun test40ProfileBackDoesNotLogout() {
        var backCalls = 0
        var logoutCalls = 0

        showProfile(
            onBack = {
                backCalls++
            },
            onLogout = {
                logoutCalls++
            }
        )

        button("← Quay lại")
            .performClick()

        composeTestRule.runOnIdle {
            assertEquals(1, backCalls)
            assertEquals(0, logoutCalls)
        }
    }
}
