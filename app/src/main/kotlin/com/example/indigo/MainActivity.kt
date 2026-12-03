package com.example.indigo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.example.indigo.components.IndigoTheme
import com.example.indigo.core.auth.AuthState
import com.example.indigo.feature.root.IndigoRoot
import com.example.indigo.feature.root.RootViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val rootViewModel: RootViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { rootViewModel.state.value == AuthState.Loading }
        enableEdgeToEdge()
        setContent { IndigoTheme { IndigoRoot(rootViewModel) } }
    }
}
