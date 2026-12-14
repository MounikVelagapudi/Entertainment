package com.example.usercredentials.testdata

import com.example.usercredentials.data.EchoResponseDto
import com.example.usercredentials.data.RegisterRequestDto
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import retrofit2.Response

/* Same values as aRegisterUser(). */
fun aRegisterRequestDto(
    name: String = "Alex",
    age: Int = 30,
    salary: Int = 5000,
    gender: String = "Male",
    career: String = "Engineer"
) = RegisterRequestDto(name, age, salary, gender, career)

fun anEchoResponse(json: RegisterRequestDto? = aRegisterRequestDto()): Response<EchoResponseDto> =
    Response.success(EchoResponseDto(json))

fun anErrorResponse(code: Int, body: String = "{}"): Response<EchoResponseDto> =
    Response.error(code, body.toResponseBody("application/json".toMediaType()))
