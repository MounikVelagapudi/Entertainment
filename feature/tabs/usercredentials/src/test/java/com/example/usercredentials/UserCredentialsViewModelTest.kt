package com.example.usercredentials

import com.example.entertainment.core.domain.NetworkError
import com.example.entertainment.core.domain.NetworkFailure
import com.example.entertainment.core.domain.Result
import com.example.usercredentials.testdata.aRegisterUser
import com.example.usercredentials.testdata.filledWith
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class UserCredentialsViewModelTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    @Test
    fun `starts with an empty form and Idle status`() {
        val viewModel = UserCredentialsViewModelBuilder().build()

        assertEquals(RegisterUiModel(), viewModel.state.value)
    }

    @Test
    fun `onRegisterUser updates only the changed field`() {
        val viewModel = UserCredentialsViewModelBuilder().build()

        viewModel.onRegisterUser { copy(name = "Alex") }

        assertEquals(RegisterUiModel(name = "Alex"), viewModel.state.value)
    }

    @Test
    fun `submit shows Loading before the request finishes`() = runTest {
        val viewModel = UserCredentialsViewModelBuilder().build()

        viewModel.onEvent(RegisterStateEvents.OnTapOFSubmit)

        assertEquals(SubmitStatus.Loading, viewModel.state.value.submitStatus)
    }

    @Test
    fun `submit sends the form to the repo and shows Success`() = runTest {
        val builder = UserCredentialsViewModelBuilder()
        val viewModel = builder.build()
        viewModel.onRegisterUser { filledWith(aRegisterUser()) }

        viewModel.onEvent(RegisterStateEvents.OnTapOFSubmit)
        advanceUntilIdle()

        assertEquals(listOf(aRegisterUser()), builder.repo.sent)
        assertEquals(SubmitStatus.Success, viewModel.state.value.submitStatus)
    }

    @Test
    fun `submit shows Error when the repo returns an error`() = runTest {
        val viewModel = UserCredentialsViewModelBuilder()
            .withSubmitResult(Result.Error(NetworkError.NoInternetError))
            .build()

        viewModel.onEvent(RegisterStateEvents.OnTapOFSubmit)
        advanceUntilIdle()

        assertEquals(SubmitStatus.Error, viewModel.state.value.submitStatus)
    }

    @Test
    fun `submit shows Error when the repo returns a failure`() = runTest {
        val viewModel = UserCredentialsViewModelBuilder()
            .withSubmitResult(Result.Failure(NetworkFailure.IOFailure))
            .build()

        viewModel.onEvent(RegisterStateEvents.OnTapOFSubmit)
        advanceUntilIdle()

        assertEquals(SubmitStatus.Error, viewModel.state.value.submitStatus)
    }

    @Test
    fun `a second tap while loading does not send twice`() = runTest {
        val builder = UserCredentialsViewModelBuilder()
        val viewModel = builder.build()

        viewModel.onEvent(RegisterStateEvents.OnTapOFSubmit)
        viewModel.onEvent(RegisterStateEvents.OnTapOFSubmit)
        advanceUntilIdle()

        assertEquals(1, builder.repo.sent.size)
    }

    @Test
    fun `form keeps its values after submit`() = runTest {
        val viewModel = UserCredentialsViewModelBuilder().build()
        viewModel.onRegisterUser { filledWith(aRegisterUser()) }

        viewModel.onEvent(RegisterStateEvents.OnTapOFSubmit)
        advanceUntilIdle()

        assertEquals(
            RegisterUiModel().filledWith(aRegisterUser()).copy(submitStatus = SubmitStatus.Success),
            viewModel.state.value
        )
    }
}
