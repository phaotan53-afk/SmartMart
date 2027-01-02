package com.example.smartmart.e2e

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.smartmart.MainActivity
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Kiểm tra gói ứng dụng và mở danh sách sản phẩm từ màn hình chọn vai trò (SWA-35, SWA-145).
 *
 * @author Y Kyly Mlô
 * @author Nguyễn Tấn Phao
 */
@RunWith(AndroidJUnit4::class)
class SmartMartSmokeTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun customerOpensProductDetail() {
        val catalog = CustomerCatalog(composeRule)
        catalog.open()
        catalog.show("Mã: TEST002")
        composeRule.onNodeWithText("Sữa tươi 1 lít").performClick()
        composeRule.waitUntil(timeoutMillis = 15_000) {
            composeRule.onAllNodesWithText("Mô tả sản phẩm").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Chi tiết sản phẩm").assertIsDisplayed()
        composeRule.onNodeWithText("Sữa tươi 1 lít").assertIsDisplayed()
        composeRule.onNodeWithText("32.000 đ").assertIsDisplayed()
    }

    @Test
    fun customerSearchesBySku() {
        val catalog = CustomerCatalog(composeRule)
        catalog.open()
        catalog.search("TEST002")
        catalog.show("Kết quả tìm kiếm")
        catalog.show("1 sản phẩm")
        catalog.show("Mã: TEST002")
        composeRule.onNodeWithText("Sữa tươi 1 lít").assertIsDisplayed()
        composeRule.onNodeWithText("Mã: TEST001").assertDoesNotExist()
    }

    @Test
    fun guestCanOpenChatAndReturnWithoutSubmittingBlankText() {
        CustomerCatalog(composeRule).open()
        composeRule.onNodeWithTag("openChatbot").performClick()
        composeRule.onNodeWithText("Trợ lý SmartMart").assertIsDisplayed()
        composeRule.onNodeWithTag("chatQuestion").performTextInput("  ")
        composeRule.onNodeWithText("Gửi").assertIsNotEnabled()
        composeRule.onNodeWithText("←").performClick()
        composeRule.onNodeWithText("Tìm").assertIsDisplayed()
    }

    @Test
    fun applicationUsesSmartMartPackage() {
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.example.smartmart", appContext.packageName)
    }
}
