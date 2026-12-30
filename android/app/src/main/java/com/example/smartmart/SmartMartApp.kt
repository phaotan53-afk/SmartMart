package com.example.smartmart

import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.smartmart.di.AppContainer
import com.example.smartmart.navigation.SmartMartNavHost

/**
 * Gắn các phụ thuộc của Activity với luồng điều hướng SmartMart.
 *
 * @author Nguyễn Tấn Phao
 * @author Phạm Hồng Phong
 * @author Lê Tuấn Thành
 */
@Composable
fun SmartMartApp() {
    val activity = checkNotNull(LocalActivity.current as? ComponentActivity)
    val container = remember(activity) { AppContainer(activity) }
    SmartMartNavHost(container)
}
