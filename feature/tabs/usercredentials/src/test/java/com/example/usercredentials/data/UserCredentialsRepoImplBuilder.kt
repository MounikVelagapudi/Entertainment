package com.example.usercredentials.data

import com.example.usercredentials.fakes.FakeRegisterApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import retrofit2.Response

class UserCredentialsRepoImplBuilder {

    val api = FakeRegisterApi()

    fun withResponse(response: Response<EchoResponseDto>) = apply { api.response = response }

    fun withError(error: Exception) = apply { api.error = error }

    /* Shares the test's scheduler so retry delays run in virtual time. */
    fun build(scope: TestScope) = UserCredentialsRepoImpl(api, StandardTestDispatcher(scope.testScheduler))
}
