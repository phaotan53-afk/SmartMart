package com.example.smartmart.service.address

import com.example.smartmart.model.AddressRequest
import com.example.smartmart.model.AddressResponse
import com.example.smartmart.model.ApiResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface AddressApiService {

    @GET("api/addresses")
    suspend fun getAddresses(): Response<ApiResponse<List<AddressResponse>>>

    @GET("api/addresses/{addressId}")
    suspend fun getAddress(
        @Path("addressId") addressId: Long
    ): Response<ApiResponse<AddressResponse>>

    @POST("api/addresses")
    suspend fun createAddress(
        @Body request: AddressRequest
    ): Response<ApiResponse<AddressResponse>>

    @PUT("api/addresses/{addressId}")
    suspend fun updateAddress(
        @Path("addressId") addressId: Long,
        @Body request: AddressRequest
    ): Response<ApiResponse<AddressResponse>>

    @DELETE("api/addresses/{addressId}")
    suspend fun deleteAddress(
        @Path("addressId") addressId: Long
    ): Response<ApiResponse<Unit>>

    @PATCH("api/addresses/{addressId}/default")
    suspend fun setDefaultAddress(
        @Path("addressId") addressId: Long
    ): Response<ApiResponse<AddressResponse>>
}
