package com.example.indigo.feature.noteslist

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import com.example.indigo.components.IndigoTheme
import com.example.indigo.core.model.Note
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h680dp")
class NotesListContentTest {
    @get:Rule val compose = createComposeRule()

    private val notes = List(20) { Note(title = "Note ${it + 1}") }
    private var shown by mutableStateOf(notes)

    @Test
    fun `title stays expanded when the list fits below it`() {
        show(notes.take(1))
        val start = top("Note 1")
        swipeUp()
        assertEquals(start, top("Note 1"), 1f)
    }

    @Test
    fun `title expands again when the list fits only below the collapsed title`() {
        show(notes.take(5))
        val start = top("Note 1")
        swipeUp()
        assertTrue("The title must collapse first", top("Note 1") < start)
        swipeDown()
        assertEquals(start, top("Note 1"), 1f)
    }

    @Test
    fun `title expands again after the list becomes short or empty`() {
        show(notes.take(1))
        val start = top("Note 1")
        shown = emptyList()
        val emptyStart = top("No Notes")
        for ((text, expanded, content) in
            listOf(Triple("Note 1", start, notes.take(1)), Triple("No Notes", emptyStart, null))) {
            shown = notes
            swipeUp()
            shown = content.orEmpty()
            assertTrue("The title must collapse first", top(text) < expanded)
            swipeDown()
            assertEquals(expanded, top(text), 1f)
        }
    }

    @Test
    fun `a note added above the first one is in view`() {
        show(notes.drop(1))
        shown = notes
        compose.onNodeWithText("Note 1").assertIsDisplayed()
    }

    private fun show(content: List<Note>) {
        shown = content
        compose.setContent {
            IndigoTheme(dynamicColor = false) {
                NotesListContent(NotesListState(shown, isLoading = false), {}, {}, {}, {})
            }
        }
    }

    private fun top(text: String): Float {
        compose.waitForIdle()
        return compose.onNodeWithText(text).getUnclippedBoundsInRoot().top.value
    }

    private fun swipeUp() = compose.onRoot().performTouchInput { swipeUp() }

    private fun swipeDown() =
        compose.onRoot().performTouchInput { swipeDown(startY = centerY, endY = bottom - 1f) }
}
