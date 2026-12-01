package com.businesspilot.feature.reminder

import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.model.UserProfile
import com.businesspilot.domain.repository.FakeReminderRepository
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
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ReminderAssistantViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var userProfileRepository: FakeUserProfileRepository
    private lateinit var repository: FakeReminderRepository
    private lateinit var viewModel: ReminderAssistantViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        userProfileRepository = FakeUserProfileRepository()
        repository = FakeReminderRepository(userProfileRepository = userProfileRepository)
        viewModel = ReminderAssistantViewModel("104", repository, userProfileRepository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialUiState_loadsProfessionalToneAndInvoice104() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is ReminderAssistantUiState.Success)
        val successState = state as ReminderAssistantUiState.Success
        assertEquals("INVOICE #104", successState.invoiceDetail.invoiceNumber)
        assertEquals("ABC Studio", successState.invoiceDetail.clientName)
        assertEquals(ReminderTone.PROFESSIONAL, successState.selectedTone)

        collectJob.cancel()
    }

    @Test
    fun liveRefresh_updatesReminderMessageWhenPaymentDetailsChangeInProfile() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val initialMsg = (viewModel.uiState.value as ReminderAssistantUiState.Success).generatedReminder.message
        assertTrue(!initialMsg.contains("Payment Details:"))

        userProfileRepository.saveProfile(
            UserProfile(
                id = "user1",
                fullName = "John Doe",
                businessName = "ABC Studio",
                paymentDetails = "UPI: business@okaxis"
            )
        )

        val updatedMsg = (viewModel.uiState.value as ReminderAssistantUiState.Success).generatedReminder.message
        assertTrue(updatedMsg.contains("Payment Details:"))
        assertTrue(updatedMsg.contains("UPI: business@okaxis"))

        collectJob.cancel()
    }

    @Test
    fun selectTone_updatesToneAndGeneratesNewReminder() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.selectTone(ReminderTone.FIRM)
        val state = viewModel.uiState.value
        assertTrue(state is ReminderAssistantUiState.Success)
        val successState = state as ReminderAssistantUiState.Success
        assertEquals(ReminderTone.FIRM, successState.selectedTone)
        assertTrue(successState.generatedReminder.message.contains("days past due"))

        collectJob.cancel()
    }

    @Test
    fun markReminderAsSent_updatesUserMessage() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.markAsSent()
        val state = viewModel.uiState.value as ReminderAssistantUiState.Success
        assertNotNull(state.userMessage)
        assertEquals("Reminder marked as sent!", state.userMessage)

        collectJob.cancel()
    }

    @Test
    fun toggleEditMode_enablesEditingAndSavesChanges() = runTest {
        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        viewModel.toggleEditMode()
        var state = viewModel.uiState.value as ReminderAssistantUiState.Success
        assertTrue(state.isEditing)

        val updatedText = "Edited custom reminder message."
        viewModel.updateEditedBody(updatedText)
        viewModel.toggleEditMode()

        state = viewModel.uiState.value as ReminderAssistantUiState.Success
        assertEquals(false, state.isEditing)
        assertEquals(updatedText, state.generatedReminder.message)
        assertEquals(true, state.generatedReminder.isEdited)

        collectJob.cancel()
    }
}
