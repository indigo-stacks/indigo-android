package com.example.indigo.feature.auth

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.width
import com.example.indigo.components.IndigoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w1280dp-h800dp")
class AuthContentTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun `sign in has a maximum width and is centered in a wide window`() {
        show(AuthFormState(mode = AuthMode.SignIn))
        assertCentered(field("Email"), field("Password"))
    }

    @Test
    fun `sign up has a maximum width and is centered in a wide window`() {
        show(AuthFormState(mode = AuthMode.SignUp))
        assertCentered(field("Name"), field("Email"), field("Password"))
    }

    @Test
    fun `reset password has a maximum width and is centered in a wide window`() {
        show(AuthFormState(mode = AuthMode.ForgotPassword))
        assertCentered(field("Email"), field("Send Reset Link"))
    }

    @Test
    fun `text stays at the start of the form in a wide window`() {
        show(AuthFormState(mode = AuthMode.ForgotPassword, resetEmailSent = true))
        assertEquals(460f, field("Done").left.value, 1f)
    }

    @Test
    @Config(qualifiers = "w411dp-h800dp")
    fun `form fills the page between the margins on a phone`() {
        show(AuthFormState())
        assertEquals(24f, field("Email").left.value, 1f)
        assertEquals(411f - 24f, field("Email").right.value, 1f)
    }

    @Test
    @Config(qualifiers = "w1280dp-h320dp")
    fun `page scrolls from outside the form`() {
        show(AuthFormState(mode = AuthMode.SignUp))
        val start = field("Email").top
        compose.onRoot().performTouchInput {
            swipe(Offset(40f, bottom - 20f), Offset(40f, bottom - 160f))
        }
        assertTrue(field("Email").top < start)
    }

    private fun show(state: AuthFormState) = compose.setContent {
        IndigoTheme(dynamicColor = false) { AuthContent(state, {}) }
    }

    private fun field(text: String): DpRect {
        compose.waitForIdle()
        return compose.onNode(hasText(text) and hasClickAction()).getUnclippedBoundsInRoot()
    }

    private fun assertCentered(vararg parts: DpRect) = parts.forEach {
        assertEquals(360f, it.width.value, 1f)
        assertEquals(1280f / 2, (it.left + it.right).value / 2, 1f)
    }
}
