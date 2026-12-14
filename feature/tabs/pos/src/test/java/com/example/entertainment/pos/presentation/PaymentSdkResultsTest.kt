package com.example.entertainment.pos.presentation

import com.example.entertainment.pos.domain.model.PaymentResult
import com.example.entertainment.pos.testdata.aPaymentSdkFailure
import com.example.entertainment.pos.testdata.aPaymentSdkProcessing
import com.example.entertainment.pos.testdata.aPaymentSdkSuccess
import org.junit.Assert.assertEquals
import org.junit.Test
import com.paymentsdk.api.PaymentResult as SdkPaymentResult

class PaymentSdkResultsTest {

    @Test
    fun `given sdk success then it maps to approved with the sdk transaction as reference`() {
        assertEquals(
            PaymentResult.Approved(reference = "txn_1", cardLast4 = "4242"),
            aPaymentSdkSuccess().toPosPaymentResult(),
        )
    }

    @Test
    fun `given sdk cancelled then it maps to an error`() {
        assertEquals(
            PaymentResult.Error("Customer cancelled PaymentSDK checkout"),
            SdkPaymentResult.Cancelled.toPosPaymentResult(),
        )
    }

    @Test
    fun `given sdk failure then the sdk message is kept`() {
        assertEquals(
            PaymentResult.Error("PaymentSDK: boom"),
            aPaymentSdkFailure(message = "boom").toPosPaymentResult(),
        )
    }

    @Test
    fun `given sdk processing then it is not approved and warns against charging again`() {
        assertEquals(
            PaymentResult.Error("Payment still processing for order tx-9. Check its status before charging again."),
            aPaymentSdkProcessing(orderId = "tx-9").toPosPaymentResult(),
        )
    }
}
