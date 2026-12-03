package com.example.indigo.feature.root

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import com.example.indigo.feature.noteeditor.NoteEditorRoute
import com.example.indigo.feature.noteeditor.noteEditorEntry
import com.example.indigo.feature.noteslist.notesListEntry

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun EntryProviderScope<NavKey>.notesEntries(
    backStack: NavBackStack<NavKey>,
    onAccountClick: () -> Unit,
) {
    fun openEditor(route: NoteEditorRoute) {
        if (backStack.lastOrNull() is NoteEditorRoute) backStack[backStack.lastIndex] = route
        else backStack.add(route)
    }

    notesListEntry(
        metadata =
            ListDetailSceneStrategy.listPane {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.root_select_note))
                }
            },
        onAccountClick = onAccountClick,
        onNewNote = { openEditor(NoteEditorRoute()) },
        onOpenNote = { openEditor(NoteEditorRoute(it.toString())) },
        onNoteDeleted = { backStack.remove(NoteEditorRoute(it.toString())) },
    )
    noteEditorEntry(metadata = ListDetailSceneStrategy.detailPane()) { route ->
        backStack.remove(route)
    }
}
