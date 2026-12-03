package com.example.indigo.core.auth
sealed interface AuthState {
    /** Stored credentials not read yet (launch gate). */
    data object Loading : AuthState

    /** Stored credentials could not be read; the session identity is unknown. */
    data object Unavailable : AuthState

    data object SignedOut : AuthState

    /** userId = the access token's `sub` claim. */
    data class SignedIn(val userId: String) : AuthState
}
