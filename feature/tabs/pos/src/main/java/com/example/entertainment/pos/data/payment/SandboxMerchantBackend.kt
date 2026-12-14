package com.example.entertainment.pos.data.payment

import com.example.entertainment.pos.domain.MerchantBackend
import com.example.entertainment.pos.domain.PaymentSession
import com.example.entertainment.pos.domain.ProductCatalog
import com.example.entertainment.pos.domain.ServerPaymentStatus
import com.example.entertainment.pos.domain.model.CartLine
import com.paymentsdk.api.PaymentIntentStatus
import com.paymentsdk.api.PaymentSDKSandbox
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Stands in for our backend while there's no server. Everything here would run server-side:
 * the price lookup, the secret key, and the intent calls.
 */
@Singleton
class SandboxMerchantBackend @Inject constructor(
    /* Plays the backend's own product database. */
    private val priceList: ProductCatalog,
) : MerchantBackend {

    private val intentIdBySaleId = ConcurrentHashMap<String, String>()

    override suspend fun createPaymentSession(saleId: String, lines: List<CartLine>): PaymentSession {
        val amountCents = lines.sumOf { line ->
            val product = requireNotNull(priceList.lookup(line.product.barcode)) { "Unknown item ${line.product.barcode}" }
            product.priceCents * line.quantity
        }
        val intent = PaymentSDKSandbox.createPaymentIntent(SECRET_KEY, orderId = saleId, amountInCents = amountCents)
        intentIdBySaleId[saleId] = intent.id
        return PaymentSession(clientSecret = requireNotNull(intent.clientSecret), amountCents = intent.amountInCents)
    }

    /*
     * TODO(you, webhooks): a real backend wouldn't ask the payment server here. It would:
     *  1. Expose POST /webhooks/payments, verify the PaymentSDK-Signature header (WebhookSignature.verify),
     *     ignore event ids it already handled, and save "order X paid, txn Y" in its own database.
     *  2. Answer this call from that database. The webhook, not the phone, decides an order is paid.
     *  Here we have no server, so polling the sandbox stands in for that.
     */
    override suspend fun paymentStatus(saleId: String): ServerPaymentStatus {
        val intentId = intentIdBySaleId[saleId] ?: return ServerPaymentStatus.NotPaid
        val intent = PaymentSDKSandbox.retrievePaymentIntent(SECRET_KEY, intentId)
        val transactionId = intent?.transactionId
        return if (intent?.status == PaymentIntentStatus.SUCCEEDED && transactionId != null) {
            ServerPaymentStatus.Paid(transactionId, intent.cardLast4)
        } else {
            ServerPaymentStatus.NotPaid
        }
    }

    private companion object {
        /* On a real backend this comes from its secret store. It must never ship in an app. */
        const val SECRET_KEY = PaymentSDKSandbox.SECRET_KEY
    }
}
