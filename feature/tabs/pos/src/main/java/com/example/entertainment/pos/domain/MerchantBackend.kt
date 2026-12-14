package com.example.entertainment.pos.domain

import com.example.entertainment.pos.domain.model.CartLine

/**
 * Our own backend's payment endpoints. The app never decides what a sale costs: it sends item ids,
 * the backend prices them and creates the payment intent with its secret key.
 */
interface MerchantBackend {

    /** Only barcodes and quantities leave the app; the backend applies its own prices. */
    suspend fun createPaymentSession(saleId: String, lines: List<CartLine>): PaymentSession

    /** Asked after checkout closes, so a sale is completed on the server's word, not the SDK's. */
    suspend fun paymentStatus(saleId: String): ServerPaymentStatus
}

class PaymentSession(val clientSecret: String, val amountCents: Long) {
    /* The client secret lets anyone holding our publishable key pay this sale. */
    override fun toString() = "PaymentSession(amountCents=$amountCents)"
}

sealed interface ServerPaymentStatus {
    data class Paid(val transactionId: String, val cardLast4: String?) : ServerPaymentStatus
    data object NotPaid : ServerPaymentStatus
}
