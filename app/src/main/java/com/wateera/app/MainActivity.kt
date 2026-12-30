package com.wateera.app

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.os.LocaleListCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.wateera.app.core.designsystem.WateeraAppTheme
import com.wateera.app.ui.navigation.WateeraRootScaffold
import com.wateera.app.ui.viewmodel.WateeraViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: WateeraViewModel = hiltViewModel()
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(state.prefs.languageCode) {
                val targetLocales = LocaleListCompat.forLanguageTags(state.prefs.languageCode)
                if (AppCompatDelegate.getApplicationLocales() != targetLocales) {
                    AppCompatDelegate.setApplicationLocales(targetLocales)
                }
            }

            WateeraAppTheme(
                themeMode = state.prefs.themeMode,
                accentPreset = state.prefs.accentPreset,
                isRtl = state.prefs.languageCode == "ar"
            ) {
                WateeraRootScaffold(viewModel = viewModel)
            }
        }
    }
}
