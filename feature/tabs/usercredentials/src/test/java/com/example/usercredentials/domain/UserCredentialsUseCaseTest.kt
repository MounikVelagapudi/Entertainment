package com.example.usercredentials.domain

import com.example.entertainment.core.domain.NetworkError
import com.example.entertainment.core.domain.Result
import com.example.usercredentials.testdata.aRegisterUser
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class UserCredentialsUseCaseTest {

    @Test
    fun `passes the user to the repo`() = runTest {
        val builder = UserCredentialsUseCaseBuilder()

        builder.build()(aRegisterUser())

        assertEquals(listOf(aRegisterUser()), builder.repo.sent)
    }

    @Test
    fun `returns the repo's success`() = runTest {
        val useCase = UserCredentialsUseCaseBuilder()
            .withResult(Result.Success(aRegisterUser(name = "Saved")))
            .build()

        assertEquals(Result.Success<Any, Nothing>(aRegisterUser(name = "Saved")), useCase(aRegisterUser()))
    }

    @Test
    fun `returns the repo's error unchanged`() = runTest {
        val useCase = UserCredentialsUseCaseBuilder()
            .withResult(Result.Error(NetworkError.TimeoutError))
            .build()

        assertEquals(Result.Error<Any, NetworkError>(NetworkError.TimeoutError), useCase(aRegisterUser()))
    }
}
