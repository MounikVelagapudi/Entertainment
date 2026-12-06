package com.example.usercredentials.data

import com.example.usercredentials.domain.RegisterUser
import kotlinx.serialization.Serializable

@Serializable
data class RegisterRequestDto(
    val name: String,
    val age: Int,
    val salary: Int,
    val gender: String,
    val career: String
)

/* httpbin echoes the posted body back under "json". */
@Serializable
data class EchoResponseDto(
    val json: RegisterRequestDto? = null
)

fun RegisterUser.toDto() = RegisterRequestDto(
    name = name,
    age = age,
    salary = salary,
    gender = gender,
    career = career
)

fun RegisterRequestDto.toDomain() = RegisterUser(
    name = name,
    age = age,
    salary = salary,
    gender = gender,
    career = career
)
