package com.example.usercredentials

import com.example.entertainment.core.domain.AppError
import com.example.entertainment.core.domain.Result
import com.example.usercredentials.domain.UserCredentialsUseCase
import com.example.usercredentials.domain.RegisterUser
import com.example.usercredentials.fakes.FakeUserCredentialsRepo

class UserCredentialsViewModelBuilder {

    val repo = FakeUserCredentialsRepo()

    fun withSubmitResult(result: Result<RegisterUser, AppError>) = apply { repo.result = result }

    fun build() = UserCredentialsViewModel(UserCredentialsUseCase(repo))
}
