package com.example.smartmart.feature.catalog

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.smartmart.BuildConfig
import com.example.smartmart.feature.catalog.data.ProductApiService
import com.example.smartmart.feature.catalog.data.ProductRepository
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.Proxy
import java.net.URL
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Kiểm tra hai hợp đồng danh sách, bộ lọc và chi tiết sản phẩm (SWA-35, SWA-17, SWA-36).
 *
 * @author Lê Tuấn Thành
 */
@RunWith(AndroidJUnit4::class)
class ProductApiServiceTest {
    private val product = """
        {"productId":7,"productName":"Gạo","sku":"G7","unit":"kg","price":16000,"isActive":false,
         "categoryId":2,"description":"Gạo thơm","imageUrl":"img.png"}
    """.trimIndent()

    private lateinit var lastRequest: Connection
    private var selectedProxy: Proxy? = null

    private fun service(body: String, code: Int = 200) = ProductApiService { url, proxy ->
        selectedProxy = proxy
        Connection(url, code, body).also { lastRequest = it }
    }

    @Test
    fun fullListReadsAllFieldsAndBypassesProxy() = runBlocking {
        val item = service("[$product]").getProducts().single()
        assertEquals(BuildConfig.BASE_URL + "api/products", lastRequest.url.toString())
        assertSame(Proxy.NO_PROXY, selectedProxy)
        assertEquals("GET", lastRequest.requestMethod)
        assertEquals(10_000, lastRequest.connectTimeout)
        assertEquals(10_000, lastRequest.readTimeout)
        assertTrue(lastRequest.disconnected)
        assertEquals(7L, item.productId)
        assertEquals("Gạo", item.productName)
        assertEquals("G7", item.sku)
        assertEquals("kg", item.unit)
        assertEquals(16000.0, item.price, 0.0)
        assertFalse(item.isActive)
        assertEquals(2L, item.categoryId)
        assertEquals("Gạo thơm", item.description)
        assertEquals("img.png", item.imageUrl)
    }

    @Test
    fun compactListUsesDefaultProxyAndSixFields() = runBlocking {
        val item = ProductRepository(service("[$product]")).getProducts().single()
        assertEquals(BuildConfig.BASE_URL + "api/products", lastRequest.url.toString())
        assertNull(selectedProxy)
        assertEquals(10_000, lastRequest.connectTimeout)
        assertEquals(10_000, lastRequest.readTimeout)
        assertTrue(lastRequest.disconnected)
        assertEquals("G7", item.sku)
        assertFalse(item.isActive)
        assertNull(item.categoryId)
        assertEquals("", item.description)
        assertNull(item.imageUrl)
    }

    @Test
    fun missingFieldsKeepDefaults() = runBlocking {
        val item = service("""{"productId":5,"imageUrl":"null"}""").getProductById(5)
        assertEquals("/api/products/5", lastRequest.url.path)
        assertEquals("Chưa có tên", item.productName)
        assertEquals(0.0, item.price, 0.0)
        assertTrue(item.isActive)
        assertNull(item.categoryId)
        assertNull(item.imageUrl)
    }

    @Test
    fun searchEncodesKeywordsAndMapsPagination() = runBlocking {
        val page = service("""{"content":[$product],"number":1,"totalPages":3,"totalElements":21}""")
            .searchProductPage("  gạo + sữa  ", 2, 1)
        assertEquals("/api/products/search", lastRequest.url.path)
        assertEquals("tuKhoa=g%E1%BA%A1o+%2B+s%E1%BB%AFa&maDanhMuc=2&trang=1&kichThuoc=8", lastRequest.url.query)
        assertEquals(1, page.currentPage)
        assertEquals(3, page.totalPages)
        assertEquals(21L, page.totalElements)
        assertEquals(7L, page.products.single().productId)
    }

    @Test
    fun searchWithPriceLimitsUsesCompatibleKeys() = runBlocking {
        val items = service("""{"content":[]}""").searchProducts(minPrice = 10.0, maxPrice = 50.0)
        assertTrue(items.isEmpty())
        assertEquals("giaToiThieu=10.0&giaToiDa=50.0&trang=0&kichThuoc=10", lastRequest.url.query)
    }

    @Test
    fun fullListPreservesHttpErrorAndClosesConnection() = runBlocking {
        val error = runCatching { service("Không tìm thấy", 404).getProducts() }.exceptionOrNull()
        assertTrue(error is IllegalStateException)
        assertEquals("Không tìm thấy", error?.message)
        assertTrue(lastRequest.disconnected)
    }

    @Test
    fun compactListKeepsIoExceptionAndClosesConnection() = runBlocking {
        val error = runCatching { service("Lỗi", 500).getProductList() }.exceptionOrNull()
        assertTrue(error is IOException)
        assertEquals("Server trả về HTTP 500: Lỗi", error?.message)
        assertTrue(lastRequest.disconnected)
    }

    private class Connection(url: URL, private val status: Int, private val body: String) : HttpURLConnection(url) {
        var disconnected = false
            private set

        override fun connect() = Unit

        override fun usingProxy() = false

        override fun getResponseCode(): Int = status

        override fun getInputStream(): InputStream = body.byteInputStream()

        override fun getErrorStream(): InputStream = body.byteInputStream()

        override fun disconnect() {
            disconnected = true
        }
    }
}
