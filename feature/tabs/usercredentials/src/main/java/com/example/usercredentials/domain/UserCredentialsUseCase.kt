package com.example.usercredentials.domain

import com.example.entertainment.core.domain.Result
import com.example.entertainment.core.domain.AppError
import javax.inject.Inject

class UserCredentialsUseCase @Inject constructor(
    private val repo: UserCredentialsRepo
) {
    suspend operator fun invoke(user: RegisterUser): Result<RegisterUser, AppError> =
        repo.submitUserData(user)
}

data class RegisterUser(
    val name: String,
    val age: Int,
    val salary: Int,
    val gender: String,
    val career: String
)
