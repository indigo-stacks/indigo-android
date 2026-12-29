package com.example.indigo.feature.root

import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.ui.NavDisplay
import com.example.indigo.components.IndigoDepth
import com.example.indigo.feature.account.AccountRoute
import com.example.indigo.feature.account.AccountScreen
import com.example.indigo.feature.auth.AuthRoute
import com.example.indigo.feature.auth.AuthScreen
import com.example.indigo.feature.noteeditor.NoteEditorRoute
import com.example.indigo.feature.noteslist.NotesListRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun IndigoRoot(
    viewModel: RootViewModel = hiltViewModel(),
    newNoteRequests: Flow<Unit> = emptyFlow(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val backStack = rememberNavBackStack(NotesListRoute)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(lifecycle, newNoteRequests) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            newNoteRequests.collect {
                // Back from a shortcut always returns to the list, even from account or sign-in.
                while (backStack.size > 1 && backStack.last() !is NoteEditorRoute) {
                    backStack.removeLastOrNull()
                }
                backStack.openEditor(NoteEditorRoute())
            }
        }
    }
    val destination = backStack.lastOrNull()
    LaunchedEffect(state, destination) {
        if (shouldDismissSessionDestination(state, destination)) backStack.removeLastOrNull()
    }
    val onBack: () -> Unit = { if (backStack.size > 1) backStack.removeLastOrNull() }
    val listDetail =
        rememberListDetailSceneStrategy<NavKey>(
            backNavigationBehavior = BackNavigationBehavior.PopLatest
        )
    val singlePane = listDetail.directive.maxHorizontalPartitions == 1
    // Scenes compare entries by instance. New ones on each pop would end a back gesture too early.
    val entries =
        remember(backStack) {
            entryProvider<NavKey> {
                notesEntries(
                    backStack,
                    onAccountClick = {
                        accountDestination(state)?.let {
                            // An account change must not uncover the previous user's editor.
                            if (backStack.lastOrNull() is NoteEditorRoute)
                                backStack.removeLastOrNull()
                            if (backStack.lastOrNull() != it) backStack.add(it)
                        }
                    },
                )
                entry<AuthRoute> { AuthScreen(onBack = onBack) }
                entry<AccountRoute> { AccountScreen(onBack = onBack) }
            }
        }
    Surface(Modifier.fillMaxSize(), color = IndigoDepth.screen) {
        SharedTransitionLayout {
            val savedState = rememberSaveableStateHolderNavEntryDecorator<NavKey>()
            val viewModels = rememberViewModelStoreNavEntryDecorator<NavKey>()
            val motion = rememberMotionNavEntryDecorator(host = this.takeIf { singlePane })
            val decorators =
                remember(savedState, viewModels, motion) { listOf(savedState, viewModels, motion) }
            NavDisplay(
                backStack = backStack,
                onBack = onBack,
                sceneStrategies = listOf(listDetail),
                transitionSpec = { forwardTransition() },
                popTransitionSpec = { backTransition() },
                predictivePopTransitionSpec = { predictiveBackTransition(it) },
                entryDecorators = decorators,
                entryProvider = entries,
            )
        }
    }
}
