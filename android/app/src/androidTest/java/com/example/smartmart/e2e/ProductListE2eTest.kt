package com.example.smartmart.e2e

import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.smartmart.MainActivity
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Kiểm tra danh sách sản phẩm từ máy chủ đang chạy (SWA-35, SWA-145).
 *
 * @author Y Kyly Mlô
 */
@RunWith(AndroidJUnit4::class)
class ProductListE2eTest {
    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun a5ProductListShowsBasicInfo() {
        val catalog = CustomerCatalog(composeRule)
        catalog.open()
        catalog.show("Sản phẩm nổi bật")
        catalog.show("Mã: TEST001")
        composeRule.onNodeWithText("Nước suối 500ml").assertIsDisplayed()
        composeRule.onNodeWithText("5.000 đ").assertIsDisplayed()
        composeRule.onNodeWithText("Sữa tươi 1 lít").assertIsDisplayed()
    }

    /** TC-35-02 chọn SKU ngừng bán trong cơ sở dữ liệu kiểm thử riêng. */
    @Test
    fun a6InactiveProductIsNotDisplayed() {
        val sku = InstrumentationRegistry.getArguments().getString("inactiveSku") ?: "TEST-INACTIVE"
        val catalog = CustomerCatalog(composeRule)
        catalog.open()
        catalog.show("Mã: TEST002")
        catalog.search(sku)
        catalog.show("Không tìm thấy sản phẩm phù hợp")
        composeRule.onNodeWithText("Mã: $sku").assertDoesNotExist()
        composeRule.onAllNodesWithText("Ngừng kinh doanh").assertCountEquals(0)
    }
}

/**
 * Thao tác trên danh sách cuộn của màn hình khách hàng (SWA-35, SWA-17).
 *
 * @author Y Kyly Mlô
 */
internal class CustomerCatalog(private val rule: AndroidComposeTestRule<*, MainActivity>) {
    private val list = hasScrollToIndexAction() and
        SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)

    fun open() {
        rule.onNodeWithText("Khách hàng").performClick()
        waitForResults()
    }

    fun show(text: String) {
        rule.onNode(list).performScrollToNode(hasText(text))
        rule.onNodeWithText(text).assertIsDisplayed()
    }

    fun search(keyword: String) {
        rule.onNode(list).performScrollToNode(hasSetTextAction())
        rule.onNode(hasSetTextAction()).performTextReplacement(keyword)
        rule.onNodeWithText("Tìm").performClick()
        waitForResults()
    }

    private fun waitForResults() {
        rule.waitUntil(timeoutMillis = 15_000) {
            rule.onAllNodes(hasText("Tìm") and isEnabled()).fetchSemanticsNodes().isNotEmpty()
        }
    }
}
