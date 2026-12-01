package com.businesspilot.feature.settings

import com.businesspilot.domain.model.AuthState
import com.businesspilot.domain.model.AuthUser
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.repository.FakeAuthRepository
import com.businesspilot.domain.repository.FakeSettingsRepository
import com.businesspilot.domain.repository.FakeUserProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SettingsViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var repository: FakeSettingsRepository
    private lateinit var userProfileRepository: FakeUserProfileRepository
    private lateinit var authRepository: FakeAuthRepository
    private lateinit var viewModel: SettingsViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeSettingsRepository()
        userProfileRepository = FakeUserProfileRepository(
            com.businesspilot.domain.model.UserProfile(
                id = "user1",
                fullName = "John Smith",
                businessName = "ABC Studio",
                defaultCurrency = "$ USD",
                paymentDetails = "UPI: test@upi"
            )
        )
        authRepository = FakeAuthRepository()
        viewModel = SettingsViewModel(
            repository = repository,
            userProfileRepository = userProfileRepository,
            authRepository = authRepository
        )
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialLoad_populatesUiStateFromRepositoryAndProfileWithoutFalseUnsavedChanges() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertFalse(state.isLoading)
        assertEquals("ABC Studio", state.businessName)
        assertEquals("John Smith", state.senderName)
        assertEquals("$ USD", state.defaultCurrencySymbol)
        assertEquals(ReminderTone.PROFESSIONAL, state.defaultReminderTone)
        assertTrue(state.autoAttachSignature)
        assertTrue(state.overdueNotificationEnabled)
        assertFalse(state.hasUnsavedChanges)

        collectJob.cancel()
    }

    @Test
    fun defaultSenderEmail_fallsBackToAuthenticatedGoogleAccount() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        authRepository.setAuthState(
            AuthState.Authenticated(
                AuthUser(
                    id = "user1",
                    email = "google.user@example.com",
                    displayName = "Google User"
                )
            )
        )

        val state = viewModel.uiState.value
        assertEquals("google.user@example.com", state.senderEmail)
        assertFalse(state.hasUnsavedChanges)

        collectJob.cancel()
    }

    @Test
    fun togglingOverdueNotification_persistsImmediately() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onOverdueNotificationToggled(false)
        val state = viewModel.uiState.value
        assertFalse(state.overdueNotificationEnabled)
        assertFalse(state.hasUnsavedChanges)

        collectJob.cancel()
    }

    @Test
    fun editingField_triggersHasUnsavedChanges() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onBusinessNameChanged("New Studio Name")
        var state = viewModel.uiState.value
        assertTrue(state.hasUnsavedChanges)
        assertEquals("New Studio Name", state.businessName)

        viewModel.onReminderToneSelected(ReminderTone.FIRM)
        state = viewModel.uiState.value
        assertTrue(state.hasUnsavedChanges)
        assertEquals(ReminderTone.FIRM, state.defaultReminderTone)

        viewModel.onAutoAttachSignatureToggled(false)
        state = viewModel.uiState.value
        assertTrue(state.hasUnsavedChanges)
        assertFalse(state.autoAttachSignature)

        collectJob.cancel()
    }

    @Test
    fun saveSettings_persistsPreferencesAndResetsHasUnsavedChanges() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.onBusinessNameChanged("Updated Studio")

        viewModel.saveSettings()

        val state = viewModel.uiState.value
        assertFalse(state.hasUnsavedChanges)
        assertEquals("Settings saved", state.userMessage)
        assertEquals("Updated Studio", state.businessName)

        collectJob.cancel()
    }
}
