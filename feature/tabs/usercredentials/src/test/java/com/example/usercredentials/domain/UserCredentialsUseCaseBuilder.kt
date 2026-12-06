package com.example.usercredentials.domain

import com.example.entertainment.core.domain.AppError
import com.example.entertainment.core.domain.Result
import com.example.usercredentials.fakes.FakeUserCredentialsRepo

class UserCredentialsUseCaseBuilder {

    val repo = FakeUserCredentialsRepo()

    fun withResult(result: Result<RegisterUser, AppError>) = apply { repo.result = result }

    fun build() = UserCredentialsUseCase(repo)
}
