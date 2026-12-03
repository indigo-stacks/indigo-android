package com.example.indigo

import android.content.Intent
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
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.receiveAsFlow

private const val ACTION_NEW_NOTE = "com.example.indigo.action.NEW_NOTE"

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val rootViewModel: RootViewModel by viewModels()

    private val newNoteRequests = Channel<Unit>(Channel.CONFLATED)

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { rootViewModel.state.value == AuthState.Loading }
        enableEdgeToEdge()
        if (savedInstanceState == null) handleShortcut(intent)
        val requests = newNoteRequests.receiveAsFlow()
        setContent { IndigoTheme { IndigoRoot(rootViewModel, newNoteRequests = requests) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShortcut(intent)
    }

    private fun handleShortcut(intent: Intent) {
        if (intent.action == ACTION_NEW_NOTE) newNoteRequests.trySend(Unit)
    }
}
