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

internal fun NavBackStack<NavKey>.openEditor(route: NoteEditorRoute) {
    if (lastOrNull() is NoteEditorRoute) this[lastIndex] = route else add(route)
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
fun EntryProviderScope<NavKey>.notesEntries(
    backStack: NavBackStack<NavKey>,
    onAccountClick: () -> Unit,
) {
    notesListEntry(
        metadata =
            ListDetailSceneStrategy.listPane {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text(stringResource(R.string.root_select_note))
                }
            },
        onAccountClick = onAccountClick,
        onNewNote = { backStack.openEditor(NoteEditorRoute()) },
        onOpenNote = { backStack.openEditor(NoteEditorRoute(it.toString())) },
        onNoteDeleted = { backStack.remove(NoteEditorRoute(it.toString())) },
    )
    noteEditorEntry(
        metadata = { route ->
            ListDetailSceneStrategy.detailPane() + route.noteId?.let(::opensFromCard).orEmpty()
        }
    ) { route ->
        backStack.remove(route)
    }
}
