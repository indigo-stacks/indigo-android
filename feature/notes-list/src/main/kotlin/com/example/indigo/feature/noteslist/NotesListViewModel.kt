package com.example.indigo.feature.noteslist

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.indigo.core.model.Note
import com.example.indigo.core.notes.NotesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class NotesListState(
    val notes: List<Note> = emptyList(),
    val isLoading: Boolean = true,
    val hasError: Boolean = false,
)

sealed interface NotesListAction {
    data class Delete(val note: Note) : NotesListAction

    data class UndoDelete(val note: Note) : NotesListAction

    data object Retry : NotesListAction

    data object DismissError : NotesListAction
}

sealed interface NotesListEvent {
    data class Deleted(val note: Note) : NotesListEvent
}

@HiltViewModel
class NotesListViewModel @Inject constructor(private val repository: NotesRepository) :
    ViewModel() {
    private val mutableState = MutableStateFlow(NotesListState())
    val state: StateFlow<NotesListState> = mutableState.asStateFlow()
    private val eventChannel = Channel<NotesListEvent>()
    val events = eventChannel.receiveAsFlow()
    private var observation: kotlinx.coroutines.Job? = null

    init {
        observe()
    }

    private fun observe() {
        observation?.cancel()
        observation = viewModelScope.launch {
            mutableState.update { it.copy(isLoading = true, hasError = false) }
            flow { emitAll(repository.observeNotes()) }
                .catch { error ->
                    if (error is CancellationException) throw error
                    mutableState.update { it.copy(isLoading = false, hasError = true) }
                }
                .collect { notes ->
                    mutableState.update { it.copy(notes = notes, isLoading = false) }
                }
        }
    }

    fun send(action: NotesListAction) {
        when (action) {
            is NotesListAction.Delete ->
                persist {
                    repository.delete(action.note.id)
                    // Offer Undo only to the active list, never after returning from another
                    // session.
                    eventChannel.trySend(NotesListEvent.Deleted(action.note))
                }
            is NotesListAction.UndoDelete -> persist { repository.upsert(action.note) }
            NotesListAction.Retry -> observe()
            NotesListAction.DismissError -> mutableState.update { it.copy(hasError = false) }
        }
    }

    private fun persist(operation: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                operation()
            } catch (error: Exception) {
                if (error is CancellationException) throw error
                mutableState.update { it.copy(hasError = true) }
            }
        }
    }
}
