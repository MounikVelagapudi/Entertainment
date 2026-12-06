package com.example.usercredentials.domain

import com.example.entertainment.core.domain.Result
import com.example.entertainment.core.domain.AppError

interface UserCredentialsRepo {
    suspend fun submitUserData(user: RegisterUser): Result<RegisterUser, AppError>
}
