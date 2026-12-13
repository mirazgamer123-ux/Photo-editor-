package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.security.configureAppCheck
import com.example.ui.screens.ClarityStudioScreen
import com.example.ui.theme.ClarityStudioTheme
import com.example.viewmodel.ClarityViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before any UI or ViewModel creation
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            ClarityStudioTheme {
                val clarityViewModel: ClarityViewModel = viewModel()
                ClarityStudioScreen(viewModel = clarityViewModel)
            }
        }
    }
}
