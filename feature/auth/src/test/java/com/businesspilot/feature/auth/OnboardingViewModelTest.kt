package com.businesspilot.feature.auth

import com.businesspilot.domain.model.AuthState
import com.businesspilot.domain.model.AuthUser
import com.businesspilot.domain.model.UserProfile
import com.businesspilot.domain.repository.FakeAuthRepository
import com.businesspilot.domain.repository.FakeUserProfileRepository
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
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class OnboardingViewModelTest {

    private val testDispatcher = StandardTestDispatcher()
    private lateinit var authRepository: FakeAuthRepository
    private lateinit var userProfileRepository: FakeUserProfileRepository
    private lateinit var viewModel: OnboardingViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        authRepository = FakeAuthRepository(
            initialState = AuthState.Authenticated(
                AuthUser(
                    id = "user_123",
                    email = "test@example.com",
                    displayName = "John Google"
                )
            )
        )
        userProfileRepository = FakeUserProfileRepository()
        viewModel = OnboardingViewModel(userProfileRepository, authRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `initial state pre-fills display name from AuthUser`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        val state = viewModel.uiState.value
        assertEquals("John Google", state.fullName)
    }

    @Test
    fun `submitOnboarding fails when business name is blank`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()
        var successCalled = false

        viewModel.submitOnboarding { successCalled = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertFalse(successCalled)
        assertNotNull(viewModel.uiState.value.businessNameError)
    }

    @Test
    fun `submitOnboarding succeeds and saves profile when business name is provided`() = runTest {
        testDispatcher.scheduler.advanceUntilIdle()

        viewModel.onBusinessNameChanged("Acme Corp")
        viewModel.onCurrencySelected("USD $")
        viewModel.onPaymentDetailsChanged("UPI: acme@upi")

        var successCalled = false
        viewModel.submitOnboarding { successCalled = true }
        testDispatcher.scheduler.advanceUntilIdle()

        assertTrue(successCalled)
        assertTrue(viewModel.uiState.value.isCompleted)

        val savedProfile = userProfileRepository.fetchRemoteProfile().getOrNull()
        assertNotNull(savedProfile)
        assertEquals("Acme Corp", savedProfile?.businessName)
        assertEquals("USD $", savedProfile?.defaultCurrency)
        assertEquals("UPI: acme@upi", savedProfile?.paymentDetails)
        assertTrue(savedProfile?.onboardingCompleted == true)
    }
}
