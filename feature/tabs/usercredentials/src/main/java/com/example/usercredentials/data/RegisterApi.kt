package com.example.usercredentials.data

import androidx.room.Query
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST

interface RegisterApi {

    @POST("post")
    suspend fun register(@Body body: RegisterRequestDto): Response<EchoResponseDto>

    companion object {
        const val BASE_URL = "https://httpbin.org/"
    }
}
