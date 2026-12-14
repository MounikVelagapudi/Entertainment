package com.example.entertainment.pos.presentation

import com.example.entertainment.pos.domain.model.PaymentResult
import com.paymentsdk.api.PaymentResult as SdkPaymentResult

/* Declines and network errors are retried inside the SDK, so only its final outcome reaches the POS. */
fun SdkPaymentResult.toPosPaymentResult(): PaymentResult = when (this) {
    is SdkPaymentResult.Success -> PaymentResult.Approved(reference = transactionId, cardLast4 = cardLast4)
    SdkPaymentResult.Cancelled -> PaymentResult.Error("Customer cancelled PaymentSDK checkout")
    is SdkPaymentResult.Failed -> PaymentResult.Error("PaymentSDK: $message")
    /*
     * SDK 2.0.0: "sent, final answer unknown". Never treat it as paid, and tell the cashier NOT to charge again.
     * TODO(you): a proper pending state instead of an error: keep the sale AWAITING_PAYMENT, show
     *  "Confirming payment...", and ask MerchantBackend.paymentStatus(saleId) until the backend (which hears it
     *  from the signed webhook) says Paid or not.
     */
    is SdkPaymentResult.Processing -> PaymentResult.Error(
        "Payment still processing for order $orderId. Check its status before charging again.",
    )
}
