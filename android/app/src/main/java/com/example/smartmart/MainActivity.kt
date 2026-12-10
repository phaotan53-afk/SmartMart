
package com.example.smartmart

import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.smartmart.ui.theme.SmartMartTheme

private const val ACCESS_LOCAL_NETWORK_PERMISSION =
    "android.permission.ACCESS_LOCAL_NETWORK"

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            SmartMartTheme {

                var hasLocalNetworkPermission by remember {
                    mutableStateOf(
                        Build.VERSION.SDK_INT < 37 ||
                                this@MainActivity.checkSelfPermission(
                                    ACCESS_LOCAL_NETWORK_PERMISSION
                                ) == PackageManager.PERMISSION_GRANTED
                    )
                }

                val permissionLauncher =
                    rememberLauncherForActivityResult(
                        contract = ActivityResultContracts.RequestPermission()
                    ) { isGranted ->
                        hasLocalNetworkPermission = isGranted
                    }

                LaunchedEffect(Unit) {
                    if (
                        Build.VERSION.SDK_INT >= 37 &&
                        !hasLocalNetworkPermission
                    ) {
                        permissionLauncher.launch(
                            ACCESS_LOCAL_NETWORK_PERMISSION
                        )
                    }
                }

                if (hasLocalNetworkPermission) {

                    // Chi hien thi ung dung sau khi co quyen mang
                    SmartMartApp()

                } else {

                    // Man hinh khi nguoi dung chua cap quyen
                    Column(
                        modifier = Modifier.padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "SmartMart cần quyền truy cập mạng nội bộ " +
                                    "để kết nối máy chủ và tải danh sách sản phẩm."
                        )

                        Button(
                            onClick = {
                                permissionLauncher.launch(
                                    ACCESS_LOCAL_NETWORK_PERMISSION
                                )
                            }
                        ) {
                            Text("Cấp quyền truy cập mạng")
                        }
                    }
                }
            }
        }
    }
}
