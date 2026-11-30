package com.businesspilot.feature.dashboard

import com.businesspilot.domain.model.DashboardSummary
import com.businesspilot.domain.repository.DashboardRepository
import com.businesspilot.domain.repository.FakeDashboardRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardViewModelTest {

    private val testDispatcher = UnconfinedTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun uiState_emitsSuccess_whenRepositoryReturnsData() = runTest {
        val repository = FakeDashboardRepository()
        val viewModel = DashboardViewModel(repository)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is DashboardUiState.Success)
        val successState = state as DashboardUiState.Success
        assertEquals("$8,450", successState.summary.outstandingAmount)
        assertEquals("$3,200", successState.summary.overdueAmount)
        assertEquals("$1,250", successState.summary.dueSoonAmount)
        assertEquals("$4,000", successState.summary.paidAmount)

        collectJob.cancel()
    }

    @Test
    fun uiState_emitsEmpty_whenRepositoryReturnsEmptySummary() = runTest {
        val emptyRepo = object : DashboardRepository {
            override fun getDashboardSummary(): Flow<DashboardSummary> {
                return flowOf(
                    DashboardSummary(
                        outstandingAmount = "$0",
                        overdueAmount = "$0",
                        dueSoonAmount = "$0",
                        paidAmount = "$0",
                        activities = emptyList(),
                        aiRecommendation = "No pending invoices."
                    )
                )
            }
        }
        val viewModel = DashboardViewModel(emptyRepo)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is DashboardUiState.Empty)

        collectJob.cancel()
    }
}
