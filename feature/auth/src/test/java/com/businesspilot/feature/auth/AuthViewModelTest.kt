package com.businesspilot.feature.auth

import com.businesspilot.domain.model.AuthState
import com.businesspilot.domain.repository.FakeAuthRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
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
        assertEquals("", state.emailInput)
        assertEquals("", state.passwordInput)
    }

    @Test
    fun signIn_withValidCredentials_updatesAuthStateToAuthenticated() = runTest {
        viewModel.onEmailChanged("test@example.com")
        viewModel.onPasswordChanged("password123")

        viewModel.signIn()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.authState is AuthState.Authenticated)
        val user = (state.authState as AuthState.Authenticated).user
        assertEquals("test@example.com", user.email)
        assertEquals("Signed in successfully!", state.successMessage)
        assertNull(state.errorMessage)
    }

    @Test
    fun signIn_withEmptyCredentials_showsError() = runTest {
        viewModel.onEmailChanged("")
        viewModel.onPasswordChanged("")

        viewModel.signIn()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Email and password cannot be empty.", state.errorMessage)
    }

    @Test
    fun signUp_withMismatchedPasswords_showsError() = runTest {
        viewModel.onEmailChanged("test@example.com")
        viewModel.onPasswordChanged("password123")
        viewModel.onConfirmPasswordChanged("different123")

        viewModel.signUp()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Passwords do not match.", state.errorMessage)
    }

    @Test
    fun signUp_withValidDetails_createsAccount() = runTest {
        viewModel.onEmailChanged("test@example.com")
        viewModel.onPasswordChanged("password123")
        viewModel.onConfirmPasswordChanged("password123")

        viewModel.signUp()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertTrue(state.authState is AuthState.Authenticated)
        assertNotNull(state.successMessage)
    }

    @Test
    fun resetPassword_withValidEmail_sendsResetEmail() = runTest {
        viewModel.onEmailChanged("test@example.com")

        viewModel.resetPassword()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals("Password reset email sent to test@example.com", state.successMessage)
    }

    @Test
    fun signOut_resetsAuthStateToUnauthenticated() = runTest {
        viewModel.onEmailChanged("test@example.com")
        viewModel.onPasswordChanged("password123")
        viewModel.signIn()
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.signOut()
        testDispatcher.scheduler.advanceUntilIdle()

        val state = viewModel.uiState.value
        assertEquals(AuthState.Unauthenticated, state.authState)
    }
}
