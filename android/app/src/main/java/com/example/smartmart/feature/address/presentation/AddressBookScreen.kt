package com.example.smartmart.feature.address.presentation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.smartmart.feature.address.domain.AddressRequest
import com.example.smartmart.feature.address.domain.AddressResponse

private val AddressBrandGreen = Color(0xFF16A34A)

/**
 * Cho phép thêm, sửa, xóa và chọn địa chỉ mặc định khi mua hàng (SWA-24).
 *
 * @author Nguyễn Tấn Phao
 */
@Composable
fun AddressBookScreen(
    addressState: AddressUiState,
    onLoadAddresses: () -> Unit,
    onCreateAddress: (AddressRequest) -> Unit,
    onUpdateAddress: (Long, AddressRequest) -> Unit,
    onDeleteAddress: (Long) -> Unit,
    onSetDefaultAddress: (Long) -> Unit,
    onBackClick: () -> Unit
) {
    var showEditor by remember { mutableStateOf(false) }
    var editingAddress by remember { mutableStateOf<AddressResponse?>(null) }
    var deletingAddress by remember { mutableStateOf<AddressResponse?>(null) }

    LaunchedEffect(Unit) {
        onLoadAddresses()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp)
    ) {
        TextButton(
            onClick = onBackClick,
            contentPadding = PaddingValues(0.dp)
        ) {
            Text("← Quay lại")
        }

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = "Sổ địa chỉ",
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "Quản lý địa chỉ nhận hàng của bạn.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.secondary
        )

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = {
                editingAddress = null
                showEditor = true
            },
            modifier = Modifier.fillMaxWidth(),
            enabled = !addressState.submitting,
            colors = ButtonDefaults.buttonColors(
                containerColor = AddressBrandGreen
            )
        ) {
            Text("+ Thêm địa chỉ mới")
        }

        addressState.message?.let { message ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                color = AddressBrandGreen,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        addressState.error?.let { error ->
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = error,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            addressState.loading && addressState.addresses.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            addressState.addresses.isEmpty() -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = androidx.compose.ui.Alignment.Center
                ) {
                    Text(
                        text = "Bạn chưa có địa chỉ nhận hàng nào.",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 16.dp)
                ) {
                    items(
                        items = addressState.addresses,
                        key = { it.addressId }
                    ) { address ->
                        AddressCard(
                            address = address,
                            submitting = addressState.submitting,
                            onEdit = {
                                editingAddress = address
                                showEditor = true
                            },
                            onDelete = {
                                deletingAddress = address
                            },
                            onSetDefault = {
                                onSetDefaultAddress(address.addressId)
                            }
                        )
                    }
                }
            }
        }

        if (addressState.submitting) {
            LinearProgressIndicator(
                modifier = Modifier.fillMaxWidth(),
                color = AddressBrandGreen
            )
        }
    }

    if (showEditor) {
        AddressEditorDialog(
            address = editingAddress,
            submitting = addressState.submitting,
            onDismiss = {
                if (!addressState.submitting) {
                    showEditor = false
                    editingAddress = null
                }
            },
            onSave = { request ->
                val currentAddress = editingAddress

                if (currentAddress == null) {
                    onCreateAddress(request)
                } else {
                    onUpdateAddress(currentAddress.addressId, request)
                }

                showEditor = false
                editingAddress = null
            }
        )
    }

    deletingAddress?.let { address ->
        AlertDialog(
            onDismissRequest = {
                if (!addressState.submitting) {
                    deletingAddress = null
                }
            },
            title = {
                Text("Xác nhận xóa địa chỉ")
            },
            text = {
                Text(
                    "Bạn có chắc chắn muốn xóa địa chỉ của " +
                        "${address.recipientName} không?"
                )
            },
            confirmButton = {
                TextButton(
                    enabled = !addressState.submitting,
                    onClick = {
                        onDeleteAddress(address.addressId)
                        deletingAddress = null
                    }
                ) {
                    Text(
                        "Xóa",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    enabled = !addressState.submitting,
                    onClick = {
                        deletingAddress = null
                    }
                ) {
                    Text("Hủy")
                }
            }
        )
    }
}

@Composable
private fun AddressCard(
    address: AddressResponse,
    submitting: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSetDefault: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(
            defaultElevation = 2.dp
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = address.recipientName,
                    style = MaterialTheme.typography.titleMedium
                )

                if (address.isDefault) {
                    Surface(
                        color = AddressBrandGreen.copy(alpha = 0.12f),
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "Mặc định",
                            modifier = Modifier.padding(
                                horizontal = 8.dp,
                                vertical = 4.dp
                            ),
                            color = AddressBrandGreen,
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = address.phone,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = address.fullAddress,
                style = MaterialTheme.typography.bodyMedium
            )

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                if (!address.isDefault) {
                    TextButton(
                        onClick = onSetDefault,
                        enabled = !submitting
                    ) {
                        Text("Đặt mặc định")
                    }
                }

                TextButton(
                    onClick = onEdit,
                    enabled = !submitting
                ) {
                    Text("Sửa")
                }

                TextButton(
                    onClick = onDelete,
                    enabled = !submitting
                ) {
                    Text(
                        "Xóa",
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
        }
    }
}

@Composable
private fun AddressEditorDialog(
    address: AddressResponse?,
    submitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (AddressRequest) -> Unit
) {
    var recipientName by remember(address?.addressId) {
        mutableStateOf(address?.recipientName.orEmpty())
    }
    var phone by remember(address?.addressId) {
        mutableStateOf(address?.phone.orEmpty())
    }
    var addressLine by remember(address?.addressId) {
        mutableStateOf(address?.addressLine.orEmpty())
    }
    var ward by remember(address?.addressId) {
        mutableStateOf(address?.ward.orEmpty())
    }
    var district by remember(address?.addressId) {
        mutableStateOf(address?.district.orEmpty())
    }
    var province by remember(address?.addressId) {
        mutableStateOf(address?.province.orEmpty())
    }
    var isDefault by remember(address?.addressId) {
        mutableStateOf(address?.isDefault ?: false)
    }
    var validationError by remember(address?.addressId) {
        mutableStateOf<String?>(null)
    }

    AlertDialog(
        onDismissRequest = {
            if (!submitting) onDismiss()
        },
        title = {
            Text(
                if (address == null) {
                    "Thêm địa chỉ mới"
                } else {
                    "Chỉnh sửa địa chỉ"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 500.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = recipientName,
                    onValueChange = { recipientName = it },
                    label = { Text("Tên người nhận") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !submitting
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Số điện thoại") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !submitting
                )

                OutlinedTextField(
                    value = addressLine,
                    onValueChange = { addressLine = it },
                    label = { Text("Số nhà, tên đường") },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !submitting
                )

                OutlinedTextField(
                    value = ward,
                    onValueChange = { ward = it },
                    label = { Text("Phường / xã (không bắt buộc)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !submitting
                )

                OutlinedTextField(
                    value = district,
                    onValueChange = { district = it },
                    label = { Text("Quận / huyện") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !submitting
                )

                OutlinedTextField(
                    value = province,
                    onValueChange = { province = it },
                    label = { Text("Tỉnh / thành phố") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    enabled = !submitting
                )

                Row(
                    verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = isDefault,
                        onCheckedChange = { isDefault = it },
                        enabled = !submitting
                    )
                    Text("Đặt làm địa chỉ mặc định")
                }

                validationError?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !submitting,
                onClick = {
                    val normalizedName = recipientName.trim()
                    val normalizedPhone = phone.trim()
                    val normalizedLine = addressLine.trim()
                    val normalizedDistrict = district.trim()
                    val normalizedProvince = province.trim()

                    validationError = when {
                        normalizedName.isBlank() ->
                            "Vui lòng nhập tên người nhận."

                        normalizedPhone.isBlank() ->
                            "Vui lòng nhập số điện thoại."

                        !normalizedPhone.matches(Regex("^[0-9+(). -]{9,15}$")) ->
                            "Số điện thoại không hợp lệ."

                        normalizedLine.isBlank() ->
                            "Vui lòng nhập địa chỉ cụ thể."

                        normalizedDistrict.isBlank() ->
                            "Vui lòng nhập quận / huyện."

                        normalizedProvince.isBlank() ->
                            "Vui lòng nhập tỉnh / thành phố."

                        else -> null
                    }

                    if (validationError == null) {
                        onSave(
                            AddressRequest(
                                recipientName = normalizedName,
                                phone = normalizedPhone,
                                addressLine = normalizedLine,
                                ward = ward.trim().ifBlank { null },
                                district = normalizedDistrict,
                                province = normalizedProvince,
                                isDefault = isDefault
                            )
                        )
                    }
                }
            ) {
                Text(if (submitting) "Đang lưu..." else "Lưu")
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !submitting
            ) {
                Text("Hủy")
            }
        }
    )
}
