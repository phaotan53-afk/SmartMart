package com.example.smartmart.feature.profile.data

import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.profile.domain.ProfileGateway
import com.example.smartmart.feature.profile.domain.UserProfile

/**
 * Tải hồ sơ từ dịch vụ người dùng (SWA-13).
 *
 * @author Phạm Hồng Phong
 */
class UserRepository(private val apiService: UserApiService) : ProfileGateway {
    override suspend fun getMyProfile(): ApiResponse<UserProfile> = apiService.getMyProfile()
}
