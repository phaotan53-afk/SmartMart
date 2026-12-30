package com.example.smartmart.feature.profile.data

import com.example.smartmart.core.network.ApiResponse
import com.example.smartmart.feature.profile.domain.UserProfile
import retrofit2.http.GET

/**
 * Khai báo yêu cầu lấy hồ sơ theo phiên đăng nhập (SWA-13).
 *
 * @author Phạm Hồng Phong
 */
interface UserApiService {
    @GET("api/users/me")
    suspend fun getMyProfile(): ApiResponse<UserProfile>
}
