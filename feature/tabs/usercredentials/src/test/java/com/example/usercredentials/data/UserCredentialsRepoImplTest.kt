package com.example.usercredentials.data

import com.example.entertainment.core.data.networking.TRANSIENT_RETRY_ATTEMPTS
import com.example.entertainment.core.domain.APIFailure
import com.example.entertainment.core.domain.NetworkError
import com.example.entertainment.core.domain.NetworkFailure
import com.example.entertainment.core.domain.Result
import com.example.usercredentials.testdata.aRegisterRequestDto
import com.example.usercredentials.testdata.aRegisterUser
import com.example.usercredentials.testdata.anEchoResponse
import com.example.usercredentials.testdata.anErrorResponse
import java.io.IOException
import java.net.UnknownHostException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UserCredentialsRepoImplTest {

    @Test
    fun `sends the user as a request dto`() = runTest {
        val builder = UserCredentialsRepoImplBuilder()

        builder.build(this).submitUserData(aRegisterUser())

        assertEquals(listOf(aRegisterRequestDto()), builder.api.bodies)
    }

    @Test
    fun `returns the echoed user on success`() = runTest {
        val repo = UserCredentialsRepoImplBuilder()
            .withResponse(anEchoResponse(aRegisterRequestDto(name = "Echoed")))
            .build(this)

        val result = repo.submitUserData(aRegisterUser())

        assertEquals(Result.Success<Any, Nothing>(aRegisterUser(name = "Echoed")), result)
    }

    @Test
    fun `falls back to the sent user when the echo is empty`() = runTest {
        val repo = UserCredentialsRepoImplBuilder()
            .withResponse(anEchoResponse(json = null))
            .build(this)

        val result = repo.submitUserData(aRegisterUser())

        assertEquals(Result.Success<Any, Nothing>(aRegisterUser()), result)
    }

    @Test
    fun `server error comes back as an InternalServerFailure`() = runTest {
        val repo = UserCredentialsRepoImplBuilder()
            .withResponse(anErrorResponse(500))
            .build(this)

        val result = repo.submitUserData(aRegisterUser())

        assertTrue(result is Result.Failure && result.failure is APIFailure.InternalServerFailure)
    }

    @Test
    fun `no internet retries and then returns NoInternetError`() = runTest {
        val builder = UserCredentialsRepoImplBuilder().withError(UnknownHostException())

        val result = builder.build(this).submitUserData(aRegisterUser())

        assertEquals(TRANSIENT_RETRY_ATTEMPTS + 1, builder.api.bodies.size)
        assertEquals(Result.Failure<Any, Nothing>(NetworkError.NoInternetError), result)
    }

    @Test
    fun `io error is not retried and returns IOFailure`() = runTest {
        val builder = UserCredentialsRepoImplBuilder().withError(IOException())

        val result = builder.build(this).submitUserData(aRegisterUser())

        assertEquals(1, builder.api.bodies.size)
        assertEquals(Result.Failure<Any, Nothing>(NetworkFailure.IOFailure), result)
    }
}
