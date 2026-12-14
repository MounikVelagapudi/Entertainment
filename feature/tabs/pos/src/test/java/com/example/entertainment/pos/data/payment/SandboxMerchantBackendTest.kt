package com.example.entertainment.pos.data.payment

import com.example.entertainment.pos.domain.ServerPaymentStatus
import com.example.entertainment.pos.testdata.TestProducts
import com.example.entertainment.pos.testdata.aCartLine
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class SandboxMerchantBackendTest {

    private val backend = SandboxMerchantBackendBuilder().build()

    @Test
    fun `prices come from the backend's list, not from the app's cart`() = runTest {
        val tampered = aCartLine(TestProducts.POPCORN.copy(priceCents = 1), quantity = 2)

        val session = backend.createPaymentSession("sale-1", listOf(tampered))

        assertEquals(TestProducts.POPCORN.priceCents * 2, session.amountCents)
    }

    @Test
    fun `a new session is not paid yet`() = runTest {
        backend.createPaymentSession("sale-1", listOf(aCartLine()))

        assertEquals(ServerPaymentStatus.NotPaid, backend.paymentStatus("sale-1"))
        assertEquals(ServerPaymentStatus.NotPaid, backend.paymentStatus("unknown-sale"))
    }

    @Test
    fun `the session never prints its client secret`() = runTest {
        val session = backend.createPaymentSession("sale-1", listOf(aCartLine()))

        assertFalse(session.toString().contains(session.clientSecret))
    }
}
