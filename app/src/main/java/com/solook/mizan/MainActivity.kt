package com.solook.mizan

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.solook.mizan.data.local.prefs.UserSettings
import com.solook.mizan.ui.navigation.MizanNavGraph
import com.solook.mizan.ui.theme.MizanTheme

/**
 * Single root Activity extending FragmentActivity (Strict Rule 4 in SPEC.md)
 * so androidx.biometric.BiometricPrompt works seamlessly across API 26–35.
 */
class MainActivity : FragmentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appContainer = (application as MizanApplication).container

        setContent {
            val settings by appContainer.userPreferences.settingsFlow.collectAsStateWithLifecycle(
                initialValue = UserSettings()
            )
            MizanTheme(themeMode = settings.themeMode) {
                MizanNavGraph(appContainer = appContainer)
            }
        }
    }
}
