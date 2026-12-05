
package com.example.smartmart.feature.profile.data

import com.example.smartmart.core.network.ApiResponse

class UserRepository(
    private val apiService: UserApiService
) {

    suspend fun getMyProfile(): ApiResponse<UserProfile> {
        return apiService.getMyProfile()
    }
}
