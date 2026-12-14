package com.example.entertainment

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.tooling.preview.Preview
import com.example.entertainment.navigation.EntertainmentApp
import com.example.entertainment.push.PushNotifications
import com.example.entertainment.push.RequestNotificationPermission
import com.example.entertainment.ui.theme.EntertainmentTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    /* mediaId from a tapped notification, cleared once we've navigated. */
    private var pushMediaId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        /* Cold start from a tap. Skip on recreation or rotation re-opens the detail screen. */
        if (savedInstanceState == null) {
            pushMediaId = intent.getStringExtra(PushNotifications.EXTRA_MEDIA_ID)
        }
        enableEdgeToEdge()
        setContent {
            RequestNotificationPermission()
            /* Exposes testTag() as an Android resource-id so out-of-process drivers
               (Appium/UiAutomator2) can find it -- testTag alone is Compose-internal. */
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .semantics { testTagsAsResourceId = true }
            ) {
                EntertainmentTheme {
                    EntertainmentApp(
                        pushMediaId = pushMediaId,
                        onPushHandled = { pushMediaId = null },
                    )
                }
            }
        }
    }

    /* Warm tap -- activity already alive, SINGLE_TOP routes the intent here instead of onCreate. */
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        intent.getStringExtra(PushNotifications.EXTRA_MEDIA_ID)?.let { pushMediaId = it }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    EntertainmentTheme {
        Greeting("Android")
    }
}