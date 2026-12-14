package com.example.reviews.presentation

import com.example.entertainment.core.domain.AiError
import app.cash.turbine.test
import com.example.entertainment.core.domain.NetworkError
import com.example.reviews.MainDispatcherRule
import com.example.reviews.testdata.WELL_FORMED_REPLY_CHUNKS
import com.example.reviews.testdata.aReview
import com.example.reviews.testdata.anAiTake
import com.example.reviews.testdata.reviewsError
import com.example.reviews.testdata.reviewsSuccess
import com.example.reviews.testdata.twoReviews
import java.io.IOException
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class MovieReviewsViewModelAiTakeTest {

    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val given = MovieReviewsViewModelBuilder()

    @Test
    fun `card is hidden until reviews load`() {
        val viewModel = given.build()

        assertEquals(AiTakeUiState.Hidden, viewModel.aiTakeState.value)
    }

    @Test
    fun `two or more reviews show the Idle card with the count`() = runTest {
        val viewModel = given.withResult(movieId = 1, result = reviewsSuccess(*twoReviews().toTypedArray())).build()

        viewModel.load(1)
        advanceUntilIdle()

        assertEquals(AiTakeUiState.Idle(reviewCount = 2), viewModel.aiTakeState.value)
    }

    @Test
    fun `a single review shows NotEnoughReviews and never calls the model`() = runTest {
        val viewModel = given.withResult(movieId = 1, result = reviewsSuccess(aReview())).build()

        viewModel.load(1)
        advanceUntilIdle()
        viewModel.generateAiTake()
        advanceUntilIdle()

        assertEquals(AiTakeUiState.NotEnoughReviews, viewModel.aiTakeState.value)
        assertEquals(0, given.aiTake.generator.calls)
    }

    @Test
    fun `reviews error keeps the card hidden`() = runTest {
        val viewModel = given.withResult(movieId = 1, result = reviewsError(NetworkError.NoInternetError)).build()

        viewModel.load(1)
        advanceUntilIdle()

        assertEquals(AiTakeUiState.Hidden, viewModel.aiTakeState.value)
    }

    @Test
    fun `generate streams partial takes then lands on Done`() = runTest {
        val viewModel = given
            .withResult(movieId = 1, result = reviewsSuccess(*twoReviews().toTypedArray()))
            .withAiReply(*WELL_FORMED_REPLY_CHUNKS.toTypedArray())
            .build()
        viewModel.load(1)
        advanceUntilIdle()

        viewModel.aiTakeState.test {
            assertEquals(AiTakeUiState.Idle(reviewCount = 2), awaitItem())
            viewModel.generateAiTake()
            assertEquals(AiTakeUiState.Streaming(take = null), awaitItem())
            repeat(WELL_FORMED_REPLY_CHUNKS.size) {
                assertTrue(awaitItem() is AiTakeUiState.Streaming)
            }
            assertEquals(AiTakeUiState.Done(anAiTake()), awaitItem())
        }
    }

    @Test
    fun `model failure shows a retryable error`() = runTest {
        val viewModel = given
            .withResult(movieId = 1, result = reviewsSuccess(*twoReviews().toTypedArray()))
            .withAiFailure(IOException("quota"))
            .build()
        viewModel.load(1)
        advanceUntilIdle()

        viewModel.generateAiTake()
        advanceUntilIdle()

        assertEquals(AiTakeUiState.Error(AI_TAKE_ERROR_MESSAGE), viewModel.aiTakeState.value)
    }

    @Test
    fun `quota error shows the quota message, not Done`() = runTest {
        val viewModel = given
            .withResult(movieId = 1, result = reviewsSuccess(*twoReviews().toTypedArray()))
            .withAiError(AiError.QuotaExceeded)
            .build()
        viewModel.load(1)
        advanceUntilIdle()

        viewModel.generateAiTake()
        advanceUntilIdle()

        assertEquals(AiTakeUiState.Error(AI_TAKE_QUOTA_MESSAGE), viewModel.aiTakeState.value)
    }

    @Test
    fun `empty model reply is an error, not a blank card`() = runTest {
        val viewModel = given
            .withResult(movieId = 1, result = reviewsSuccess(*twoReviews().toTypedArray()))
            .withAiReply()
            .build()
        viewModel.load(1)
        advanceUntilIdle()

        viewModel.generateAiTake()
        advanceUntilIdle()

        assertEquals(AiTakeUiState.Error(AI_TAKE_EMPTY_MESSAGE), viewModel.aiTakeState.value)
    }

    @Test
    fun `generate before reviews load does nothing`() = runTest {
        val viewModel = given.build()

        viewModel.generateAiTake()
        advanceUntilIdle()

        assertEquals(AiTakeUiState.Hidden, viewModel.aiTakeState.value)
        assertEquals(0, given.aiTake.generator.calls)
    }

    @Test
    fun `loading another movie resets the take`() = runTest {
        val viewModel = given
            .withResult(movieId = 1, result = reviewsSuccess(*twoReviews().toTypedArray()))
            .withResult(movieId = 2, result = reviewsSuccess(aReview(id = "x"), aReview(id = "y"), aReview(id = "z")))
            .withAiReply("SUMMARY: done")
            .build()
        viewModel.load(1)
        advanceUntilIdle()
        viewModel.generateAiTake()
        advanceUntilIdle()

        viewModel.load(2)
        advanceUntilIdle()

        assertEquals(AiTakeUiState.Idle(reviewCount = 3), viewModel.aiTakeState.value)
    }
}
