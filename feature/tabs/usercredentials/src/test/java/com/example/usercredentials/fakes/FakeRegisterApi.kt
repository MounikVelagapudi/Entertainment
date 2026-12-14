package com.example.usercredentials.fakes

import com.example.usercredentials.data.EchoResponseDto
import com.example.usercredentials.data.RegisterApi
import com.example.usercredentials.data.RegisterRequestDto
import retrofit2.Response

/* Echoes the body back like httpbin, unless `response` or `error` is set. */
class FakeRegisterApi : RegisterApi {

    var response: Response<EchoResponseDto>? = null
    var error: Exception? = null
    val bodies = mutableListOf<RegisterRequestDto>()

    override suspend fun register(body: RegisterRequestDto): Response<EchoResponseDto> {
        bodies += body
        error?.let { throw it }
        return response ?: Response.success(EchoResponseDto(json = body))
    }
}
