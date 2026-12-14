package com.example.entertainment.pos.testdata

import com.paymentsdk.api.FailureReason
import com.paymentsdk.api.PaymentResult

fun aPaymentSdkSuccess(
    orderId: String = "tx-0",
    transactionId: String = "txn_1",
    cardLast4: String = "4242",
    creditsEarned: Int = 25,
) = PaymentResult.Success(
    transactionId = transactionId,
    amountInCents = 1798,
    cardLast4 = cardLast4,
    creditsEarned = creditsEarned,
    orderId = orderId,
)

fun aPaymentSdkProcessing(orderId: String = "tx-0") = PaymentResult.Processing(orderId = orderId)

fun aPaymentSdkFailure(message: String = "Call PaymentSDK.initialize() in Application.onCreate().") =
    PaymentResult.Failed(FailureReason.NOT_INITIALIZED, message)
