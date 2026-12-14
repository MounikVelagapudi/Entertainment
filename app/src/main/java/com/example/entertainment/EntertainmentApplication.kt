package com.example.entertainment

import android.app.Application
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import com.example.entertainment.push.PushNotifications
import com.google.firebase.messaging.FirebaseMessaging
import com.paymentsdk.api.PaymentMethodType
import com.paymentsdk.api.PaymentSDK
import com.paymentsdk.api.PaymentSDKAppearance
import com.paymentsdk.api.PaymentSDKConfig
import com.paymentsdk.api.PaymentSDKEnvironment
import com.paymentsdk.api.PaymentSDKSandbox
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class EntertainmentApplication : Application(), Configuration.Provider {

    // Hilt's own worker factory -- without handing this to WorkManager,
    // it'd fall back to its no-arg default factory and crash trying to
    // construct a Hilt-injected worker like HomeSyncWorker.
    @Inject
    lateinit var hiltWorkerFactory: HiltWorkerFactory

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setWorkerFactory(hiltWorkerFactory)
            .build()

    override fun onCreate() {
        super.onCreate()
        /* Before any push can arrive -- posting to a missing channel is silently dropped on 26+. */
        PushNotifications.createChannel(this)

        /* Here, not in the POS screen: after process death Android restores straight into checkout. */
        PaymentSDK.initialize(
            this,
            PaymentSDKConfig(
                merchantName = "Entertainment Snacks",
                environment = PaymentSDKEnvironment.Sandbox,
                /* Publishable key only. The secret key belongs to the backend (SandboxMerchantBackend here). */
                publishableKey = PaymentSDKSandbox.PUBLISHABLE_KEY,
                /* SDK 2.0.0: checkout matches the app's purple, with rounder corners. Looks and language only:
                   no merchant ID and no amount here on purpose. The key says who the merchant is, and the
                   backend's payment intent says how much. */
                appearance = PaymentSDKAppearance(primaryColorArgb = 0xFF6750A4, cornerRadiusDp = 12),
                locale = null, // null = follow the phone's language
                allowedPaymentMethods = setOf(PaymentMethodType.CARD),
            ),
        )

        /* onNewToken only fires when the token changes, so log it on every debug launch too. */
        if (BuildConfig.DEBUG) {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { Log.d("PushService", "FCM token: $it") }
        }
    }
}
