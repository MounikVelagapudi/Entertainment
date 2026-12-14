package com.example.entertainment.pos.fakes

import com.example.entertainment.pos.domain.MerchantBackend
import com.example.entertainment.pos.domain.PaymentSession
import com.example.entertainment.pos.domain.ServerPaymentStatus
import com.example.entertainment.pos.domain.model.CartLine
import java.io.IOException

class FakeMerchantBackend : MerchantBackend {
    var status: ServerPaymentStatus = ServerPaymentStatus.NotPaid
    /* Null = charge what the cart says, like an up-to-date server. */
    var serverAmountCents: Long? = null
    var failCreate = false

    override suspend fun createPaymentSession(saleId: String, lines: List<CartLine>): PaymentSession {
        if (failCreate) throw IOException("backend down")
        return PaymentSession(clientSecret(saleId), serverAmountCents ?: lines.sumOf { it.lineTotalCents })
    }

    override suspend fun paymentStatus(saleId: String): ServerPaymentStatus = status

    companion object {
        fun clientSecret(saleId: String) = "pi_${saleId}_secret_test"
    }
}
