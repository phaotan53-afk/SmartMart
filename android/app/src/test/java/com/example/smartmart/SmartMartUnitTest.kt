package com.example.smartmart

import com.example.smartmart.model.LoginRequest
import com.example.smartmart.model.LoginResponse
import com.example.smartmart.model.RegisterRequest
import com.example.smartmart.model.UserProfile
import com.example.smartmart.model.UserResponse
import com.example.smartmart.repository.AuthRepository
import com.example.smartmart.repository.UserRepository
import com.example.smartmart.service.AuthApiService
import com.example.smartmart.service.UserApiService

import com.example.smartmart.model.Product
import com.example.smartmart.utils.filterProducts
import com.example.smartmart.utils.formatPrice
import org.junit.Assert.*
import com.example.smartmart.model.ApiResponse
import com.example.smartmart.utils.UiState
import com.example.smartmart.model.*
import com.example.smartmart.service.*
import com.example.smartmart.repository.*
import kotlinx.coroutines.runBlocking
import com.google.gson.Gson
import java.io.IOException
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okio.Buffer

class SmartMartUnitTest {

    private val products = listOf(
        Product(1, "Sua tuoi", "MILK001", "Hop", 25000.0, true),
        Product(2, "Nuoc suoi", "WATER001", "Chai", 10000.0, false),
        Product(3, "Sua chua", "YOGURT001", "Hop", 12000.0, true)
    )

    // API giả lập: không gọi mạng, kiểm tra Repository thật.
    private val loginRequest = LoginRequest("user@gmail.com", "Password123")
    private val registerRequest = RegisterRequest(
        fullName = "Nguyen Van A",
        email = "user@gmail.com",
        phone = "0912345678",
        password = "Password123",
        confirmPassword = "Password123"
    )
    private val loginData = LoginResponse("sample-token", 1, "Nguyen Van A", "user@gmail.com", "CUSTOMER")
    private val userData = UserResponse(1, "Nguyen Van A", "user@gmail.com", "0912345678", "CUSTOMER")
    private val profileData = UserProfile(1, "Nguyen Van A", "user@gmail.com", "0912345678", "CUSTOMER")
    private inner class FakeAuthApi : AuthApiService {
        var lastLogin: LoginRequest? = null
        var lastRegister: RegisterRequest? = null
        var logoutCalls = 0
        var failure: IOException? = null
        var loginResult = ApiResponse(true, "OK", loginData)
        var registerResult = ApiResponse(true, "OK", userData)
        var logoutResult = ApiResponse<Any>(true, "OK", null)
        override suspend fun login(request: LoginRequest): ApiResponse<LoginResponse> {
            lastLogin = request
            failure?.let { throw it }
            return loginResult
        }
        override suspend fun register(request: RegisterRequest): ApiResponse<UserResponse> {
            lastRegister = request
            failure?.let { throw it }
            return registerResult
        }
        override suspend fun logout(): ApiResponse<Any> {
            logoutCalls++
            failure?.let { throw it }
            return logoutResult
        }
    }
    private inner class FakeUserApi : UserApiService {
        var calls = 0
        var result = ApiResponse(true, "OK", profileData)
        var failure: IOException? = null
        override suspend fun getMyProfile(): ApiResponse<UserProfile> {
            calls++
            failure?.let { throw it }
            return result
        }
    }

    // ===== Kiểm tra hợp đồng HTTP thật qua Retrofit, không kết nối mạng =====
    private class OfflineHttp {
        lateinit var request: Request
        var statusCode = 200
        var json = """{"success":true,"message":"OK","data":null}"""
        val retrofit: Retrofit = Retrofit.Builder()
            .baseUrl("http://localhost/")
            .client(OkHttpClient.Builder().addInterceptor { chain ->
                request = chain.request()
                Response.Builder().request(request).protocol(Protocol.HTTP_1_1)
                    .code(statusCode).message("HTTP response")
                    .body(json.toResponseBody("application/json".toMediaType())).build()
            }.build())
            .addConverterFactory(GsonConverterFactory.create()).build()
        fun payload(): com.google.gson.JsonObject {
            val buffer = Buffer()
            request.body!!.writeTo(buffer)
            return Gson().fromJson(buffer.readUtf8(), com.google.gson.JsonObject::class.java)
        }
    }

    // ==================================================
    // SWA-9 - Đăng ký
    // ==================================================

    // Test 01: Repository chuyển đúng dữ liệu đăng ký
    @Test
    fun test01_registerRepositoryForwardsRequest() {
        runBlocking {
            val api = FakeAuthApi()
            AuthRepository(api).register(registerRequest)
            assertEquals(registerRequest, api.lastRegister)
        }
    }

    // Test 02: Nhận thông tin người dùng khi thành công
    @Test
    fun test02_registerRepositoryReturnsUser() {
        runBlocking {
            val api = FakeAuthApi()
            val result = AuthRepository(api).register(registerRequest)
            assertEquals(userData, result.data); assertTrue(result.success)
        }
    }

    // Test 03: Xử lý phản hồi email đã tồn tại
    @Test
    fun test03_registerRepositoryReturnsDuplicateEmail() {
        runBlocking {
            val api = FakeAuthApi(); api.registerResult = ApiResponse(false, "Email đã tồn tại", null)
            val result = AuthRepository(api).register(registerRequest)
            assertFalse(result.success); assertNull(result.data); assertEquals("Email đã tồn tại", result.message)
        }
    }

    // Test 04: Truyền lỗi kết nối từ API
    @Test
    fun test04_registerRepositoryPropagatesNetworkError() {
        runBlocking {
            val api = FakeAuthApi()
            val error = IOException("Offline")
            api.failure = error
            try {
                AuthRepository(api).register(registerRequest)
                fail("Expected IOException")
            } catch (e: IOException) {
                assertSame(error, e)
            }
        }
    }

    // Test 05: Kiểm tra POST đăng ký và JSON gửi đi
    @Test
    fun test05_registerHttpContract() { runBlocking {
        val http = OfflineHttp()
        http.json = Gson().toJson(ApiResponse(true, "OK", userData))
        val response = AuthRepository(http.retrofit.create(AuthApiService::class.java)).register(registerRequest)
        assertEquals("POST", http.request.method)
        assertEquals("/api/auth/register", http.request.url.encodedPath)
        assertEquals(Gson().toJsonTree(registerRequest), http.payload())
        assertEquals(userData, response.data)
    } }


    // ==================================================
    // SWA-10 - Đăng nhập
    // ==================================================

    // Test 06: Chuyển đúng email và mật khẩu
    @Test
    fun test06_loginRepositoryForwardsRequest() {
        runBlocking {
            val api = FakeAuthApi()
            AuthRepository(api).login(loginRequest)
            assertEquals(loginRequest, api.lastLogin)
        }
    }

    // Test 07: Nhận token khi đăng nhập thành công
    @Test
    fun test07_loginRepositoryReturnsToken() {
        runBlocking {
            val api = FakeAuthApi()
            val result = AuthRepository(api).login(loginRequest)
            assertEquals(loginData, result.data); assertTrue(result.success)
        }
    }

    // Test 08: Nhận phản hồi đăng nhập thất bại
    @Test
    fun test08_loginRepositoryReturnsFailure() {
        runBlocking {
            val api = FakeAuthApi(); api.loginResult = ApiResponse(false, "Sai mật khẩu", null)
            val result = AuthRepository(api).login(loginRequest)
            assertFalse(result.success); assertEquals("Sai mật khẩu", result.message); assertNull(result.data)
        }
    }

    // Test 09: Truyền lỗi kết nối đăng nhập
    @Test
    fun test09_loginRepositoryPropagatesNetworkError() {
        runBlocking {
            val api = FakeAuthApi()
            val error = IOException("Offline")
            api.failure = error
            try {
                AuthRepository(api).login(loginRequest)
                fail("Expected IOException")
            } catch (e: IOException) {
                assertSame(error, e)
            }
        }
    }

    // Test 10: Kiểm tra POST đăng nhập và JSON gửi đi
    @Test
    fun test10_loginHttpContract() { runBlocking {
        val http = OfflineHttp()
        http.json = Gson().toJson(ApiResponse(true, "OK", loginData))
        val response = AuthRepository(http.retrofit.create(AuthApiService::class.java)).login(loginRequest)
        assertEquals("POST", http.request.method)
        assertEquals("/api/auth/login", http.request.url.encodedPath)
        assertEquals(loginRequest.email, http.payload().get("email").asString)
        assertEquals(loginRequest.password, http.payload().get("password").asString)
        assertEquals(loginData, response.data)
    } }


    // ==================================================
    // SWA-11 - Đăng xuất
    // ==================================================

    // Test 11: Gọi API đăng xuất và nhận phản hồi thành công
    @Test
    fun test11_logoutRepositoryCallsApi() {
        runBlocking {
            val api = FakeAuthApi()
            val result = AuthRepository(api).logout()
            assertEquals(1, api.logoutCalls); assertTrue(result.success); assertNull(result.data)
        }
    }

    // Test 12: Nhận phản hồi đăng xuất thất bại
    @Test
    fun test12_logoutRepositoryReturnsFailure() {
        runBlocking {
            val api = FakeAuthApi(); api.logoutResult = ApiResponse(false, "Lỗi", null)
            val result = AuthRepository(api).logout()
            assertFalse(result.success); assertEquals("Lỗi", result.message)
        }
    }

    // Test 13: Truyền lỗi kết nối đăng xuất
    @Test
    fun test13_logoutRepositoryPropagatesNetworkError() {
        runBlocking {
            val api = FakeAuthApi()
            val error = IOException("Offline")
            api.failure = error
            try {
                AuthRepository(api).logout()
                fail("Expected IOException")
            } catch (e: IOException) {
                assertSame(error, e)
            }
        }
    }

    // Test 14: Kiểm tra đường dẫn POST đăng xuất
    @Test
    fun test14_logoutHttpContract() { runBlocking {
        val http = OfflineHttp()
        val response = AuthRepository(http.retrofit.create(AuthApiService::class.java)).logout()
        assertEquals("POST", http.request.method)
        assertEquals("/api/auth/logout", http.request.url.encodedPath)
        assertTrue(response.success)
        assertNull(response.data)
    } }


    // ==================================================
    // SWA-13 - Thông tin cá nhân
    // ==================================================

    // Test 15: Nhận dữ liệu hồ sơ
    @Test
    fun test15_profileRepositoryReturnsUser() {
        runBlocking {
            val api = FakeUserApi()
            val result = UserRepository(api).getMyProfile()
            assertEquals(1, api.calls); assertEquals(profileData, result.data)
        }
    }

    // Test 16: Nhận lỗi chưa đăng nhập
    @Test
    fun test16_profileRepositoryReturnsUnauthorized() {
        runBlocking {
            val api = FakeUserApi(); api.result = ApiResponse(false, "Chưa đăng nhập", null)
            val result = UserRepository(api).getMyProfile()
            assertFalse(result.success); assertNull(result.data); assertEquals("Chưa đăng nhập", result.message)
        }
    }

    // Test 17: Truyền lỗi kết nối hồ sơ
    @Test
    fun test17_profileRepositoryPropagatesNetworkError() {
        runBlocking {
            val api = FakeUserApi()
            val error = IOException("Offline")
            api.failure = error
            try {
                UserRepository(api).getMyProfile()
                fail("Expected IOException")
            } catch (e: IOException) {
                assertSame(error, e)
            }
        }
    }

    // Test 18: Kiểm tra GET hồ sơ và dữ liệu JSON
    @Test
    fun test18_profileHttpContract() { runBlocking {
        val http = OfflineHttp()
        http.json = Gson().toJson(ApiResponse(true, "OK", profileData))
        val response = UserRepository(http.retrofit.create(UserApiService::class.java)).getMyProfile()
        assertEquals("GET", http.request.method)
        assertEquals("/api/users/me", http.request.url.encodedPath)
        assertEquals(profileData, response.data)
    } }


    // ==================================================
    // BUG-03 - Logic danh sách sản phẩm và hồi quy
    // ==================================================

    // Test 19: Danh sách đầu vào rỗng
    @Test
    fun test19_emptyProductList() {
        val result = filterProducts(
            emptyList(),
            "",
            false
        )

        assertTrue(result.isEmpty())
    }

    // Test 20: Không có sản phẩm phù hợp
    @Test
    fun test20_searchNoResult() {
        val result = filterProducts(
            products,
            "KhongTonTai",
            false
        )

        assertTrue(result.isEmpty())
    }

    // Test 21: Từ khóa trắng không làm mất sản phẩm
    @Test
    fun test21_blankSearchReturnsAll() {
        assertEquals(products, filterProducts(products, "   ", false))
    }

    // Test 22: Tìm theo tên sản phẩm
    @Test
    fun test22_searchByProductName() {
        val result = filterProducts(products, "Sua tuoi", false)

        assertEquals(1, result.size)
        assertEquals("Sua tuoi", result[0].productName)
    }

    // Test 23: Tìm theo mã SKU
    @Test
    fun test23_searchBySku() {
        val result = filterProducts(products, "WATER001", false)

        assertEquals(1, result.size)
        assertEquals("WATER001", result[0].sku)
    }

    // Test 24: Lọc sản phẩm đang kinh doanh
    @Test
    fun test24_filterActiveProducts() {
        val result = filterProducts(products, "", true)

        assertEquals(2, result.size)
        assertTrue(result.all { it.isActive })
    }

    // Test 25: Không có kết quả khi sản phẩm khớp đã ngừng kinh doanh
    @Test
    fun test25_activeFilterExcludesMatchingInactiveProduct() {
        assertTrue(filterProducts(products, "WATER001", true).isEmpty())
    }


    // ==================================================
    // BUG-03 - Bổ sung tình huống tìm kiếm và lọc
    // ==================================================

    // Test 26: Tìm tên không phân biệt chữ hoa thường
    @Test
    fun test26_searchIgnoresCase() {
        assertEquals(listOf(products[0]), filterProducts(products, "SUA TUOI", false))
    }

    // Test 27: Tìm kiếm bỏ khoảng trắng đầu cuối
    @Test
    fun test27_searchTrimsKeyword() {
        assertEquals(listOf(products[1]), filterProducts(products, "  Nuoc suoi  ", false))
    }

    // Test 28: Tìm một phần tên, trả về đúng sản phẩm
    @Test
    fun test28_searchPartialName() {
        assertEquals(listOf(products[0], products[2]), filterProducts(products, "Sua", false))
    }

    // Test 29: Tìm một phần mã SKU không phân biệt hoa thường
    @Test
    fun test29_searchPartialSku() {
        assertEquals(listOf(products[2]), filterProducts(products, "yogurt", false))
    }

    // Test 30: Từ khóa rỗng trả về đầy đủ danh sách
    @Test
    fun test30_searchEmptyKeyword() {
        assertEquals(products, filterProducts(products, "", false))
    }

    // Test 31: Danh sách rỗng khi bật lọc đang kinh doanh
    @Test
    fun test31_emptyListWithFilter() {
        assertTrue(filterProducts(emptyList(), "Sua", true).isEmpty())
    }

    // Test 32: Tất cả sản phẩm ngừng kinh doanh bị lọc bỏ
    @Test
    fun test32_allInactiveFilteredOut() {
        assertTrue(filterProducts(listOf(products[1]), "", true).isEmpty())
    }

    // Test 33: Kết hợp tìm theo tên và lọc trạng thái
    @Test
    fun test33_searchAndActiveFilter() {
        assertEquals(listOf(products[0], products[2]), filterProducts(products, "sua", true))
    }

    // Test 34: Lọc không làm thay đổi danh sách nguồn
    @Test
    fun test34_filterDoesNotMutateSource() {
        val source = products.toMutableList()
        val snapshot = source.toList()
        filterProducts(source, "MILK", true)
        assertEquals(snapshot, source)
    }

    // Test 35: Kết quả lọc giữ đúng thứ tự đầu vào
    @Test
    fun test35_filterPreservesOrder() {
        val reversed = products.reversed()
        assertEquals(listOf(products[2], products[0]), filterProducts(reversed, "sua", false))
    }

    // ==================================================
    // Hồi quy định dạng giá sản phẩm
    // ==================================================

    // Test 36: Định dạng giá tiền thực tế của ứng dụng
    @Test
    fun test36_formatNormalPrice() {
        assertEquals("25.000 đ", formatPrice(25000.0))
    }

    // Test 37: Định dạng giá bằng không
    @Test
    fun test37_formatZeroPrice() {
        assertEquals("0 đ", formatPrice(0.0))
    }

    // Test 38: Định dạng giá hàng triệu
    @Test
    fun test38_formatLargePrice() {
        assertEquals("1.234.567 đ", formatPrice(1234567.0))
    }

    // Test 39: Định dạng giá nhỏ hơn một nghìn
    @Test
    fun test39_formatSmallPrice() {
        assertEquals("999 đ", formatPrice(999.0))
    }

    // Test 40: Định dạng tại ngưỡng một nghìn
    @Test
    fun test40_formatThousandsBoundary() {
        assertEquals("1.000 đ", formatPrice(1000.0))
    }

    // Test 41: Định dạng giá có phần thập phân theo hàm hiện tại
    @Test
    fun test41_formatFractionalPrice() {
        assertEquals("1.001 đ", formatPrice(1000.6))
    }

    // ==================================================
    // SWA-9 / SWA-10 / SWA-13 - Hợp đồng JSON
    // ==================================================

    // Test 42: JSON đăng ký có đúng các trường của hợp đồng API
    @Test
    fun test42_registerJsonFields() {
        val json = Gson().toJsonTree(registerRequest).asJsonObject

        assertEquals(
            setOf("fullName", "email", "phone", "password", "confirmPassword"),
            json.keySet()
        )

        assertEquals("0912345678", json.get("phone").asString)
        assertEquals(
            registerRequest.confirmPassword,
            json.get("confirmPassword").asString
        )
    }

    // Test 43: JSON đăng nhập chỉ chứa email và mật khẩu
    @Test
    fun test43_loginJsonFields() {
        val json = Gson().toJsonTree(loginRequest).asJsonObject
        assertEquals(setOf("email", "password"), json.keySet())
        assertEquals(loginRequest.password, json.get("password").asString)
    }

    // Test 44: Giải mã phản hồi đăng nhập từ JSON thật giả lập
    @Test
    fun test44_loginJsonToken() {
        val json = """{"token":"jwt-test","userId":7,"fullName":"Test User","email":"test@example.com","role":"CUSTOMER"}"""
        val result = Gson().fromJson(json, LoginResponse::class.java)
        assertEquals("jwt-test", result.token)
        assertEquals(7, result.userId)
        assertEquals("CUSTOMER", result.role)
    }

    // Test 45: Giải mã hồ sơ và giữ số 0 đầu số điện thoại
    @Test
    fun test45_profileJsonPhone() {
        val json = """{"userId":7,"fullName":"Test User","email":"test@example.com","phone":"0901234567","role":"CUSTOMER"}"""
        val result = Gson().fromJson(json, UserProfile::class.java)
        assertEquals("0901234567", result.phone)
        assertEquals(7, result.userId)
    }

    // ==================================================
    // SWA-9 / SWA-10 / SWA-11 / SWA-13 - Phản hồi HTTP
    // ==================================================

    // Test 46: Đăng ký bị HTTP 409 được truyền lên tầng xử lý
    @Test
    fun test46_registerHttpError() {
        runBlocking {
            val http = OfflineHttp()
            http.statusCode = 409
            http.json = """{"success":false,"message":"Rejected","data":null}"""
            try {
                AuthRepository(http.retrofit.create(AuthApiService::class.java)).register(registerRequest)
                fail("Expected HttpException")
            } catch (e: retrofit2.HttpException) {
                assertEquals(409, e.code())
            }
        }
    }

    // Test 47: Đăng nhập bị HTTP 401 được truyền lên tầng xử lý
    @Test
    fun test47_loginHttpError() {
        runBlocking {
            val http = OfflineHttp()
            http.statusCode = 401
            http.json = """{"success":false,"message":"Rejected","data":null}"""
            try {
                AuthRepository(http.retrofit.create(AuthApiService::class.java)).login(loginRequest)
                fail("Expected HttpException")
            } catch (e: retrofit2.HttpException) {
                assertEquals(401, e.code())
            }
        }
    }

    // Test 48: Đăng xuất bị HTTP 401 được truyền lên tầng xử lý
    @Test
    fun test48_logoutHttpError() {
        runBlocking {
            val http = OfflineHttp()
            http.statusCode = 401
            http.json = """{"success":false,"message":"Rejected","data":null}"""
            try {
                AuthRepository(http.retrofit.create(AuthApiService::class.java)).logout()
                fail("Expected HttpException")
            } catch (e: retrofit2.HttpException) {
                assertEquals(401, e.code())
            }
        }
    }

    // Test 49: Lấy hồ sơ bị HTTP 401 được truyền lên tầng xử lý
    @Test
    fun test49_profileHttpError() {
        runBlocking {
            val http = OfflineHttp()
            http.statusCode = 401
            http.json = """{"success":false,"message":"Rejected","data":null}"""
            try {
                UserRepository(http.retrofit.create(UserApiService::class.java)).getMyProfile()
                fail("Expected HttpException")
            } catch (e: retrofit2.HttpException) {
                assertEquals(401, e.code())
            }
        }
    }

    // Test 50: Đăng ký nhận phản hồi HTTP 201 và dữ liệu người dùng
    @Test
    fun test50_registerCreatedHttp201() {
        runBlocking {
            val http = OfflineHttp()
            http.statusCode = 201
            http.json = Gson().toJson(ApiResponse(true, "Created", userData))
            val result = AuthRepository(http.retrofit.create(AuthApiService::class.java)).register(registerRequest)
            assertTrue(result.success)
            assertEquals(userData, result.data)
        }
    }
}
