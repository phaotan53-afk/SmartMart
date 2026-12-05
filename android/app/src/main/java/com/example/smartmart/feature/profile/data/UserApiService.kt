
package com.example.smartmart.feature.profile.data

import com.example.smartmart.core.network.ApiResponse
import retrofit2.http.GET

interface UserApiService {

    @GET("api/users/me")
    suspend fun getMyProfile(): ApiResponse<UserProfile>
}
