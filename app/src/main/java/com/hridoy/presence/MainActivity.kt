package com.hridoy.presence

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import com.hridoy.presence.ui.PresenceApp
import com.hridoy.presence.ui.PresenceViewModel
import com.hridoy.presence.ui.theme.PresenceTheme

class MainActivity : ComponentActivity() {
    private val viewModel: PresenceViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PresenceTheme {
                PresenceApp(viewModel, intent?.data)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        viewModel.handleOAuthCallback(intent.data)
    }
}
