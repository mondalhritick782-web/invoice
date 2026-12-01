package com.businesspilot.feature.auth

import androidx.credentials.exceptions.GetCredentialCancellationException
import com.businesspilot.domain.model.AuthState
import com.businesspilot.domain.model.AuthUser
import com.businesspilot.domain.repository.FakeAuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class AuthViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var fakeAuthRepository: FakeAuthRepository
    private lateinit var viewModel: AuthViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        fakeAuthRepository = FakeAuthRepository()
        viewModel = AuthViewModel(fakeAuthRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialState_isUnauthenticated() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals(AuthState.Unauthenticated, state.authState)
    }

    @Test
    fun onGoogleIdTokenReceived_success_updatesStateToAuthenticated() = runTest {
        viewModel.onGoogleIdTokenReceived("valid_google_id_token")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertNotNull(state.successMessage)
        assertEquals(
            AuthState.Authenticated(
                AuthUser(
                    id = "user_google_123",
                    email = "google.user@example.com",
                    displayName = "Google User",
                    avatarUrl = null
                )
            ),
            state.authState
        )
    }

    @Test
    fun onGoogleIdTokenReceived_failure_setsErrorMessage() = runTest {
        viewModel.onGoogleIdTokenReceived("error_token")
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Google Sign-In failed.", state.errorMessage)
    }

    @Test
    fun onGoogleSignInError_cancellation_setsCancelledErrorMessage() = runTest {
        viewModel.onGoogleSignInError(GetCredentialCancellationException("Cancelled"))
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("Sign-in was cancelled.", state.errorMessage)
    }

    @Test
    fun signOut_resetsAuthStateToUnauthenticated() = runTest {
        viewModel.onGoogleIdTokenReceived("valid_google_id_token")
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.signOut()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AuthState.Unauthenticated, state.authState)
    }
}
