package com.example.indigo.feature.noteslist

import android.text.format.DateUtils
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import com.example.indigo.components.Appear
import com.example.indigo.components.EmptyState
import com.example.indigo.components.ErrorText
import com.example.indigo.components.IndigoDepth
import com.example.indigo.components.IndigoTheme
import com.example.indigo.components.LoadingIndicator
import com.example.indigo.components.RaisedCard
import com.example.indigo.components.Reveal
import com.example.indigo.components.sharedCard
import com.example.indigo.components.softShadow
import com.example.indigo.core.model.Note
import java.time.Duration
import java.time.Instant
import java.util.UUID
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object NotesListRoute : NavKey

fun EntryProviderScope<NavKey>.notesListEntry(
    onAccountClick: () -> Unit,
    onNewNote: () -> Unit,
    onOpenNote: (UUID) -> Unit,
    onNoteDeleted: (UUID) -> Unit,
    metadata: Map<String, Any>,
) {
    entry<NotesListRoute>(metadata = metadata) {
        NotesListScreen(onAccountClick, onNewNote, onOpenNote, onNoteDeleted)
    }
}

@Composable
fun NotesListScreen(
    onAccountClick: () -> Unit = {},
    onNewNote: () -> Unit = {},
    onOpenNote: (UUID) -> Unit = {},
    onNoteDeleted: (UUID) -> Unit = {},
    viewModel: NotesListViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val host = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val owner = LocalLifecycleOwner.current
    val currentOnNoteDeleted by rememberUpdatedState(onNoteDeleted)
    val deleted = stringResource(R.string.notes_list_note_deleted)
    val undo = stringResource(R.string.notes_list_undo)
    LaunchedEffect(viewModel, owner, deleted, undo) {
        owner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            viewModel.events.collect { event ->
                when (event) {
                    is NotesListEvent.Deleted -> {
                        currentOnNoteDeleted(event.note.id)
                        // Closing the detail pane can restart the list's lifecycle collector.
                        // Keep Undo with the visible list, not with that collector.
                        host.currentSnackbarData?.dismiss()
                        scope.launch {
                            val result =
                                host.showSnackbar(deleted, undo, duration = SnackbarDuration.Long)
                            if (result == SnackbarResult.ActionPerformed) {
                                viewModel.send(NotesListAction.UndoDelete(event.note))
                            }
                        }
                    }
                }
            }
        }
    }
    NotesListContent(state, viewModel::send, onAccountClick, onNewNote, onOpenNote, host)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesListContent(
    state: NotesListState,
    onAction: (NotesListAction) -> Unit,
    onAccountClick: () -> Unit,
    onNewNote: () -> Unit,
    onOpenNote: (UUID) -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val newNoteLabel = stringResource(R.string.notes_list_new_note)
    val list = rememberLazyListState()
    val barState = rememberTopAppBarState()
    val bar =
        TopAppBarDefaults.exitUntilCollapsedScrollBehavior(
            state = barState,
            // A short list fits below the expanded title, so do not collapse it for nothing. More
            // fits below a collapsed title, so always let that one expand again.
            canScroll = {
                list.canScrollForward || list.canScrollBackward || barState.heightOffset < 0f
            },
        )
    val firstNote = state.notes.firstOrNull()?.id
    DisposableEffect(firstNote) {
        // A list follows its first row, which would hide a note that is added above it.
        if (list.firstVisibleItemIndex == 0 && list.firstVisibleItemScrollOffset == 0)
            list.requestScrollToItem(0)
        onDispose {}
    }
    Scaffold(
        Modifier.nestedScroll(bar.nestedScrollConnection),
        containerColor = IndigoDepth.screen,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LargeTopAppBar(
                colors = IndigoDepth.appBarColors(),
                scrollBehavior = bar,
                title = { Text(stringResource(R.string.notes_list_notes_title)) },
                actions = {
                    IconButton(onClick = onAccountClick) {
                        Icon(
                            Icons.Default.AccountCircle,
                            stringResource(R.string.notes_list_account),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                modifier =
                    Modifier.softShadow(
                            IndigoDepth.ButtonElevation,
                            FloatingActionButtonDefaults.extendedFabShape,
                        )
                        .semantics { contentDescription = newNoteLabel },
                onClick = onNewNote,
                icon = { Icon(Icons.Default.Add, null) },
                text = { Text(newNoteLabel) },
                elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Reveal(state.hasError) {
                Column {
                    ErrorText(
                        stringResource(R.string.notes_list_notes_error),
                        Modifier.padding(horizontal = 16.dp),
                    )
                    TextButton(onClick = { onAction(NotesListAction.Retry) }) {
                        Text(stringResource(R.string.notes_list_retry))
                    }
                }
            }
            LazyColumn(
                Modifier.fillMaxSize(),
                state = list,
                contentPadding =
                    PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Inside the list, so a drag still expands the title when there are no notes.
                if (state.isLoading || state.notes.isEmpty())
                    item(key = "status") {
                        Box(Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                            if (state.isLoading) LoadingIndicator()
                            else
                                Appear {
                                    EmptyState(
                                        stringResource(R.string.notes_list_no_notes),
                                        stringResource(R.string.notes_list_no_notes_description),
                                    )
                                }
                        }
                    }
                else
                    items(state.notes, key = { it.id.toString() }) { note ->
                        NoteCard(
                            note,
                            { onOpenNote(note.id) },
                            { onAction(NotesListAction.Delete(note)) },
                            Modifier.animateItem().sharedCard(note.id.toString()),
                        )
                    }
            }
        }
    }
}

@Composable
private fun NoteCard(
    note: Note,
    onClick: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var menuOpen by remember { mutableStateOf(false) }
    val actionsLabel = stringResource(R.string.notes_list_note_actions)
    val deleteLabel = stringResource(R.string.notes_list_delete_note)
    RaisedCard(
        modifier.fillMaxWidth().semantics {
            customActions =
                listOf(
                    CustomAccessibilityAction(deleteLabel) {
                        onDelete()
                        true
                    }
                )
        },
        onClick = onClick,
        onLongClick = { menuOpen = true },
        onLongClickLabel = actionsLabel,
    ) {
        Row(
            Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    note.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (note.body.isNotEmpty())
                    Text(
                        note.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                Text(
                    relativeDate(note.updatedAt ?: note.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Default.MoreVert, actionsLabel)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text(deleteLabel) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun relativeDate(time: Instant): String {
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000)
            now = Instant.now()
        }
    }
    val minutes = Duration.between(time, now).toMinutes().coerceAtLeast(0)
    return when {
        minutes < 1 -> stringResource(R.string.notes_list_just_now)
        minutes < 60 ->
            pluralStringResource(R.plurals.notes_list_minutes_ago, minutes.toInt(), minutes.toInt())
        minutes < 1440 ->
            (minutes / 60).toInt().let {
                pluralStringResource(R.plurals.notes_list_hours_ago, it, it)
            }
        minutes < 10080 ->
            (minutes / 1440).toInt().let {
                pluralStringResource(R.plurals.notes_list_days_ago, it, it)
            }
        else ->
            DateUtils.formatDateTime(
                androidx.compose.ui.platform.LocalContext.current,
                time.toEpochMilli(),
                DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_YEAR,
            )
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun NotesPreview() {
    IndigoTheme(dynamicColor = false) {
        NotesListContent(
            NotesListState(
                notes = listOf(Note(title = "A first note", body = "A few things to remember.")),
                isLoading = false,
            ),
            {},
            {},
            {},
            {},
        )
    }
}
