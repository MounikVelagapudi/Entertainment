package com.example.usercredentials.data

import com.example.entertainment.core.data.networking.apiCall
import com.example.entertainment.core.di.IoDispatcher
import com.example.entertainment.core.domain.Result
import com.example.entertainment.core.domain.AppError
import com.example.usercredentials.domain.UserCredentialsRepo
import com.example.usercredentials.domain.RegisterUser
import javax.inject.Inject
import kotlinx.coroutines.CoroutineDispatcher

class UserCredentialsRepoImpl @Inject constructor(
    private val api: RegisterApi,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) : UserCredentialsRepo {

    override suspend fun submitUserData(user: RegisterUser): Result<RegisterUser, AppError> =
        when (val result = apiCall(ioDispatcher) { api.register(user.toDto()) }) {
            /* Fall back to what we sent if the echo comes back empty. */
            is Result.Success -> Result.Success(result.data.json?.toDomain() ?: user)
            is Result.Error -> Result.Error(result.error)
            is Result.Failure -> Result.Failure(result.failure)
        }
}
