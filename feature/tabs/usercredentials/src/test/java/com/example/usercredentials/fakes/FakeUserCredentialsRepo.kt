package com.example.usercredentials.fakes

import com.example.entertainment.core.domain.AppError
import com.example.entertainment.core.domain.Result
import com.example.usercredentials.domain.UserCredentialsRepo
import com.example.usercredentials.domain.RegisterUser

/* Returns whatever `result` is set to and remembers what it was sent. */
class FakeUserCredentialsRepo : UserCredentialsRepo {

    var result: Result<RegisterUser, AppError>? = null
    val sent = mutableListOf<RegisterUser>()

    override suspend fun submitUserData(user: RegisterUser): Result<RegisterUser, AppError> {
        sent += user
        return result ?: Result.Success(user)
    }
}
