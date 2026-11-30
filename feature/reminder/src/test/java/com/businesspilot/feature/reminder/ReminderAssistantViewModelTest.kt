package com.businesspilot.feature.reminder

import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.repository.FakeReminderRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
    private lateinit var repository: FakeReminderRepository
    private lateinit var viewModel: ReminderAssistantViewModel

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
        repository = FakeReminderRepository()
        viewModel = ReminderAssistantViewModel("104", repository)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun initialUiState_loadsProfessionalToneAndInvoice104() = runTest {
        val state = viewModel.uiState.value
        assertTrue(state is ReminderAssistantUiState.Success)
        val successState = state as ReminderAssistantUiState.Success
        assertEquals("INVOICE #104", successState.invoiceDetail.invoiceNumber)
        assertEquals("ABC Studio", successState.invoiceDetail.clientName)
        assertEquals(ReminderTone.PROFESSIONAL, successState.selectedTone)
    }

    @Test
    fun selectTone_updatesToneAndGeneratesNewReminder() = runTest {
        viewModel.selectTone(ReminderTone.FIRM)
        val state = viewModel.uiState.value
        assertTrue(state is ReminderAssistantUiState.Success)
        val successState = state as ReminderAssistantUiState.Success
        assertEquals(ReminderTone.FIRM, successState.selectedTone)
        assertTrue(successState.generatedReminder.subject.contains("URGENT"))
    }

    @Test
    fun regenerateReminder_reloadsReminderForCurrentTone() = runTest {
        viewModel.selectTone(ReminderTone.FRIENDLY)
        viewModel.regenerateReminder()
        val state = viewModel.uiState.value
        assertTrue(state is ReminderAssistantUiState.Success)
        val successState = state as ReminderAssistantUiState.Success
        assertEquals(ReminderTone.FRIENDLY, successState.selectedTone)
    }

    @Test
    fun markReminderAsSent_updatesUserMessage() = runTest {
        viewModel.markAsSent()
        val state = viewModel.uiState.value
        assertTrue(state is ReminderAssistantUiState.Success)
        val successState = state as ReminderAssistantUiState.Success
        assertNotNull(successState.userMessage)
        assertEquals("Reminder marked as sent!", successState.userMessage)
    }

    @Test
    fun toggleEditMode_enablesEditingAndSavesChanges() = runTest {
        viewModel.toggleEditMode()
        var state = viewModel.uiState.value as ReminderAssistantUiState.Success
        assertTrue(state.isEditing)

        val updatedText = "Edited custom reminder message."
        viewModel.updateEditedBody(updatedText)
        viewModel.toggleEditMode()

        state = viewModel.uiState.value as ReminderAssistantUiState.Success
        assertEquals(false, state.isEditing)
        assertEquals(updatedText, state.generatedReminder.body)
        assertEquals(true, state.generatedReminder.isEdited)
    }
}
