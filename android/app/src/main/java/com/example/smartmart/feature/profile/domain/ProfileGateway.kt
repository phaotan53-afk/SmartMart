package com.example.smartmart.feature.profile.domain

import com.example.smartmart.core.network.ApiResponse

/**
 * Đọc hồ sơ của người dùng hiện tại (SWA-13).
 *
 * @author Phạm Hồng Phong
 */
interface ProfileGateway {
    suspend fun getMyProfile(): ApiResponse<UserProfile>
}
