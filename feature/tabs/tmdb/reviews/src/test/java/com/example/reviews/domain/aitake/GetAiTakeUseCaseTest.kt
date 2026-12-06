package com.example.reviews.domain.aitake

import com.example.entertainment.core.ai.domain.AiBackend
import com.example.entertainment.core.domain.AiError
import com.example.entertainment.core.domain.Result
import com.example.reviews.testdata.WELL_FORMED_REPLY_CHUNKS
import com.example.reviews.testdata.aReview
import com.example.reviews.testdata.anAiTake
import com.example.reviews.testdata.twoReviews
import java.io.IOException
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GetAiTakeUseCaseTest {

    private val given = GetAiTakeUseCaseBuilder()

    @Test
    fun `emits a parsed take per chunk, ending with the full take`() = runTest {
        val useCase = given.withReply(*WELL_FORMED_REPLY_CHUNKS.toTypedArray()).build()

        val takes = useCase(twoReviews()).toList().map { (it as Result.Success).data }

        assertEquals(3, takes.size)
        assertEquals("Viewers found it", takes.first().summary)
        assertEquals(anAiTake(), takes.last())
    }

    @Test
    fun `take reports which backend produced it`() = runTest {
        val useCase = given.withReply("SUMMARY: ok").withBackend(AiBackend.ON_DEVICE).build()

        val take = (useCase(twoReviews()).toList().last() as Result.Success).data

        assertEquals(AiBackend.ON_DEVICE, take.backend)
    }

    @Test
    fun `prompt contains the review text`() = runTest {
        val useCase = given.withReply("SUMMARY: ok").build()

        useCase(twoReviews()).toList()

        val prompt = given.generator.lastRequest?.prompt.orEmpty()
        assertTrue(prompt.contains("Loved the pacing."))
        assertTrue(prompt.contains("The ending fell flat."))
    }

    @Test(expected = IOException::class)
    fun `generator errors propagate to the caller`() = runTest {
        val useCase = given.withFailure(IOException("offline")).build()

        useCase(twoReviews()).toList()
    }

    @Test
    fun `generator error item is passed through after the chunks`() = runTest {
        val useCase = given.withErrorResult(AiError.QuotaExceeded, afterChunks = listOf("SUMMARY: ok")).build()

        val results = useCase(twoReviews()).toList()

        assertTrue(results.first() is Result.Success)
        assertEquals(Result.Error<AiTake, AiError>(AiError.QuotaExceeded), results.last())
    }

    @Test
    fun `needs at least two non-blank reviews`() {
        val useCase = given.build()

        assertFalse(useCase.canSummarize(listOf(aReview())))
        assertFalse(useCase.canSummarize(listOf(aReview(id = "1"), aReview(id = "2", content = " "))))
        assertTrue(useCase.canSummarize(twoReviews()))
    }
}
