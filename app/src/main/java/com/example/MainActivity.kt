package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.TactiCodeScreen
import com.example.ui.TactiCodeViewModel
import com.example.ui.theme.TactiCodeTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val viewModel: TactiCodeViewModel = viewModel()
            val uiState by viewModel.uiState.collectAsStateWithLifecycle()

            TactiCodeTheme(themeMode = uiState.themeMode) {
                TactiCodeScreen(
                    uiState = uiState,
                    viewModel = viewModel
                )
            }
        }
    }
}
