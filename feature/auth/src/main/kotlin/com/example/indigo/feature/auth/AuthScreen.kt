package com.example.indigo.feature.auth

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentType
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import com.example.indigo.components.Appear
import com.example.indigo.components.IndigoDepth
import com.example.indigo.components.IndigoTextField
import com.example.indigo.components.IndigoTheme
import com.example.indigo.components.PasswordField
import com.example.indigo.components.PrimaryButton
import com.example.indigo.components.Reveal
import com.example.indigo.components.RevealError
import com.example.indigo.components.SlidingSegments
import kotlinx.serialization.Serializable

@Serializable data object AuthRoute : NavKey

private val FormMaxWidth = 360.dp
private val WideWindow = 600.dp

@Composable
fun AuthScreen(onBack: () -> Unit = {}, viewModel: AuthFormViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    AuthContent(state, viewModel::send, onBack)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthContent(state: AuthFormState, onAction: (AuthFormAction) -> Unit, onBack: () -> Unit = {}) {
    val reset = state.mode == AuthMode.ForgotPassword
    BackHandler(enabled = reset && !state.isLoading) {
        onAction(AuthFormAction.ModeChanged(AuthMode.SignIn))
    }
    val focus = LocalFocusManager.current
    val submit = {
        focus.clearFocus()
        onAction(AuthFormAction.Submit)
    }
    val bar = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        Modifier.nestedScroll(bar.nestedScrollConnection),
        containerColor = IndigoDepth.screen,
        topBar = {
            TopAppBar(
                colors = IndigoDepth.appBarColors(),
                scrollBehavior = bar,
                title = {
                    Text(
                        stringResource(
                            if (reset) R.string.auth_reset_password
                            else if (state.mode == AuthMode.SignUp) R.string.auth_sign_up
                            else R.string.auth_sign_in
                        )
                    )
                },
                navigationIcon = {
                    TextButton(
                        onClick = {
                            if (reset) onAction(AuthFormAction.ModeChanged(AuthMode.SignIn))
                            else onBack()
                        },
                        enabled = !state.isLoading,
                    ) {
                        Text(stringResource(R.string.auth_back))
                    }
                },
            )
        },
    ) { padding ->
        // The page scrolls, not the form, so a drag beside the form works too.
        Column(
            Modifier.fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // A phone form fills the page, even where that is a little wider than the maximum.
            val wide = LocalWindowInfo.current.containerDpSize.width >= WideWindow
            Column(
                Modifier.widthIn(max = if (wide) FormMaxWidth else Dp.Unspecified).fillMaxWidth()
            ) {
                // Padding inside each part opens and closes with it, so the form never jumps.
                Reveal(!reset) {
                    val modes = listOf(AuthMode.SignIn, AuthMode.SignUp)
                    SlidingSegments(
                        listOf(
                            stringResource(R.string.auth_sign_in),
                            stringResource(R.string.auth_sign_up),
                        ),
                        selected = modes.indexOf(state.mode).coerceAtLeast(0),
                        onSelect = { onAction(AuthFormAction.ModeChanged(modes[it])) },
                        Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        enabled = !state.isLoading,
                    )
                }
                Reveal(state.signUpSuccess) {
                    Text(
                        stringResource(R.string.auth_sign_up_success),
                        Modifier.padding(bottom = 16.dp),
                    )
                }
                if (reset && state.resetEmailSent) {
                    Appear {
                        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(stringResource(R.string.auth_reset_sent))
                            Button(
                                onClick = { onAction(AuthFormAction.ModeChanged(AuthMode.SignIn)) }
                            ) {
                                Text(stringResource(R.string.auth_done))
                            }
                        }
                    }
                } else {
                    Reveal(reset) {
                        Text(
                            stringResource(R.string.auth_reset_help),
                            Modifier.padding(bottom = 16.dp),
                        )
                    }
                    Reveal(state.mode == AuthMode.SignUp) {
                        IndigoTextField(
                            value = state.name,
                            onValueChange = { onAction(AuthFormAction.NameChanged(it)) },
                            label = stringResource(R.string.auth_name),
                            enabled = !state.isLoading,
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            keyboardOptions =
                                KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Next,
                                ),
                            keyboardActions =
                                KeyboardActions(onNext = { focus.moveFocus(FocusDirection.Down) }),
                        )
                    }
                    IndigoTextField(
                        value = state.email,
                        onValueChange = { onAction(AuthFormAction.EmailChanged(it)) },
                        label = stringResource(R.string.auth_email),
                        enabled = !state.isLoading,
                        modifier =
                            Modifier.fillMaxWidth().semantics {
                                contentType = ContentType.EmailAddress
                            },
                        keyboardOptions =
                            KeyboardOptions(
                                keyboardType = KeyboardType.Email,
                                autoCorrectEnabled = false,
                                imeAction = if (reset) ImeAction.Go else ImeAction.Next,
                            ),
                        keyboardActions =
                            KeyboardActions(
                                onNext = { focus.moveFocus(FocusDirection.Down) },
                                onGo = { submit() },
                            ),
                    )
                    Reveal(!reset) {
                        PasswordField(
                            value = state.password,
                            onValueChange = { onAction(AuthFormAction.PasswordChanged(it)) },
                            label = stringResource(R.string.auth_password),
                            enabled = !state.isLoading,
                            modifier =
                                Modifier.fillMaxWidth().padding(top = 16.dp).semantics {
                                    contentType =
                                        if (state.mode == AuthMode.SignUp) ContentType.NewPassword
                                        else ContentType.Password
                                },
                            keyboardOptions =
                                KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Go,
                                ),
                            keyboardActions = KeyboardActions(onGo = { submit() }),
                        )
                    }
                    Reveal(state.mode == AuthMode.SignIn) {
                        TextButton(
                            onClick = {
                                onAction(AuthFormAction.ModeChanged(AuthMode.ForgotPassword))
                            },
                            modifier = Modifier.padding(top = 16.dp),
                            enabled = !state.isLoading,
                        ) {
                            Text(stringResource(R.string.auth_forgot_password))
                        }
                    }
                    PrimaryButton(
                        text =
                            stringResource(
                                if (state.isLoading) R.string.auth_working
                                else if (reset) R.string.auth_send_reset
                                else if (state.mode == AuthMode.SignUp) R.string.auth_sign_up
                                else R.string.auth_sign_in
                            ),
                        onClick = submit,
                        enabled = state.canSubmit,
                        loading = state.isLoading,
                        modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
                    )
                    RevealError(
                        (state.errorMessage ?: stringResource(R.string.auth_generic_error)).takeIf {
                            state.failed
                        },
                        Modifier.padding(top = 16.dp),
                    )
                    Reveal(state.unverifiedEmail != null && !state.verificationEmailSent) {
                        TextButton(
                            onClick = { onAction(AuthFormAction.ResendVerification) },
                            modifier = Modifier.padding(top = 16.dp),
                            enabled = !state.isLoading,
                        ) {
                            Text(stringResource(R.string.auth_resend))
                        }
                    }
                    Reveal(state.verificationEmailSent) {
                        Text(
                            stringResource(R.string.auth_verification_sent),
                            Modifier.padding(top = 16.dp),
                        )
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Preview(showBackground = true, uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun AuthPreview() {
    IndigoTheme(dynamicColor = false) { AuthContent(AuthFormState(), {}) }
}
