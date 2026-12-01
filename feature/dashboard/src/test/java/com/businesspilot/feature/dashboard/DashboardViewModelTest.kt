package com.businesspilot.feature.dashboard

import com.businesspilot.domain.model.DashboardSummary
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.PaymentActivity
import com.businesspilot.domain.model.UserProfile
import com.businesspilot.domain.repository.DashboardRepository
import com.businesspilot.domain.repository.FakeDashboardRepository
import com.businesspilot.domain.repository.FakeUserProfileRepository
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
import java.util.concurrent.TimeUnit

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
    fun uiState_excludesPaidInvoicesFromNeedsAttention_andPreservesPaidCountInSummary() = runTest {
        val activities = listOf(
            PaymentActivity(
                id = "paid_1",
                invoiceNumber = "Invoice #101",
                clientName = "Alpha Corp",
                statusSubtitle = "Paid",
                status = InvoiceStatus.PAID,
                amountFormatted = "₹673",
                dueDateEpochMillis = 1000L
            ),
            PaymentActivity(
                id = "overdue_recent",
                invoiceNumber = "Invoice #102",
                clientName = "Beta Traders",
                statusSubtitle = "2d Overdue",
                status = InvoiceStatus.OVERDUE,
                amountFormatted = "₹1728",
                dueDateEpochMillis = 500L
            ),
            PaymentActivity(
                id = "overdue_oldest",
                invoiceNumber = "Invoice #103",
                clientName = "Gamma Inc",
                statusSubtitle = "10d Overdue",
                status = InvoiceStatus.OVERDUE,
                amountFormatted = "₹2500",
                dueDateEpochMillis = 200L
            ),
            PaymentActivity(
                id = "due_soon",
                invoiceNumber = "Invoice #104",
                clientName = "Delta LLC",
                statusSubtitle = "Due in 3d",
                status = InvoiceStatus.DUE_SOON,
                amountFormatted = "₹1000",
                dueDateEpochMillis = 1500L
            ),
            PaymentActivity(
                id = "paid_2",
                invoiceNumber = "Invoice #105",
                clientName = "Epsilon Tech",
                statusSubtitle = "Paid",
                status = InvoiceStatus.PAID,
                amountFormatted = "₹1200",
                dueDateEpochMillis = 1200L
            )
        )

        val customRepo = object : DashboardRepository {
            override fun getDashboardSummary(): Flow<DashboardSummary> = flowOf(
                DashboardSummary(
                    outstandingAmount = "₹5228",
                    overdueAmount = "₹4228",
                    dueSoonAmount = "₹1000",
                    paidAmount = "₹1873",
                    paidCount = 2,
                    activities = activities
                )
            )
        }

        val viewModel = DashboardViewModel(repository = customRepo)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is DashboardUiState.Success)
        val summary = (state as DashboardUiState.Success).summary
        val filteredList = summary.activities

        // Paid items are excluded from NEEDS ATTENTION activities list
        assertEquals(3, filteredList.size)
        assertEquals("overdue_oldest", filteredList[0].id)
        assertEquals("overdue_recent", filteredList[1].id)
        assertEquals("due_soon", filteredList[2].id)
        assertTrue(filteredList.none { it.status == InvoiceStatus.PAID })

        // Paid count and paid amount summary card stats remain accurately counted
        assertEquals(2, summary.paidCount)
        assertEquals("₹1,873", summary.paidAmount)

        collectJob.cancel()
    }

    @Test
    fun uiState_includes15DaysFutureInvoiceInUpcoming_andMathBalances() = runTest {
        val now = System.currentTimeMillis()
        val day = TimeUnit.DAYS.toMillis(1)

        val activities = listOf(
            PaymentActivity(
                id = "inv_overdue",
                invoiceNumber = "Invoice #101",
                clientName = "Alpha Corp",
                statusSubtitle = "5d Overdue",
                status = InvoiceStatus.OVERDUE,
                amountFormatted = "₹1,000",
                dueDateEpochMillis = now - (5 * day)
            ),
            PaymentActivity(
                id = "inv_far_future",
                invoiceNumber = "Invoice #115",
                clientName = "Beta Traders",
                statusSubtitle = "Due 15 Dec",
                status = InvoiceStatus.DUE_SOON,
                amountFormatted = "₹2,000",
                dueDateEpochMillis = now + (15 * day)
            )
        )

        val customRepo = object : DashboardRepository {
            override fun getDashboardSummary(): Flow<DashboardSummary> = flowOf(
                DashboardSummary(
                    outstandingAmount = "₹3000",
                    overdueAmount = "₹1000",
                    dueSoonAmount = "₹2000",
                    paidAmount = "₹0",
                    overdueCount = 1,
                    dueSoonCount = 1,
                    paidCount = 0,
                    unpaidCount = 2,
                    activities = activities
                )
            )
        }

        val viewModel = DashboardViewModel(repository = customRepo)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is DashboardUiState.Success)
        val summary = (state as DashboardUiState.Success).summary

        assertEquals("₹3,000", summary.outstandingAmount)
        assertEquals("₹1,000", summary.overdueAmount)
        assertEquals("₹2,000", summary.dueSoonAmount)
        assertEquals(1, summary.overdueCount)
        assertEquals(1, summary.dueSoonCount)
        assertEquals(2, summary.unpaidCount)
        // Check overdueCount + upcomingCount == unpaidCount
        assertEquals(summary.unpaidCount, summary.overdueCount + summary.dueSoonCount)

        collectJob.cancel()
    }

    @Test
    fun uiState_computesCountsAndFormattedTotalsAccurately() = runTest {
        val customRepo = object : DashboardRepository {
            override fun getDashboardSummary(): Flow<DashboardSummary> = flowOf(
                DashboardSummary(
                    outstandingAmount = "₹4228",
                    overdueAmount = "₹4228",
                    dueSoonAmount = "₹0",
                    paidAmount = "₹673",
                    overdueCount = 2,
                    dueSoonCount = 0,
                    paidCount = 4,
                    unpaidCount = 2,
                    activities = listOf(
                        PaymentActivity(
                            id = "1",
                            invoiceNumber = "Invoice #1",
                            clientName = "Client A",
                            statusSubtitle = "Overdue",
                            status = InvoiceStatus.OVERDUE,
                            amountFormatted = "₹2500"
                        ),
                        PaymentActivity(
                            id = "2",
                            invoiceNumber = "Invoice #2",
                            clientName = "Client B",
                            statusSubtitle = "Overdue",
                            status = InvoiceStatus.OVERDUE,
                            amountFormatted = "₹1728"
                        )
                    )
                )
            )
        }

        val viewModel = DashboardViewModel(repository = customRepo)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is DashboardUiState.Success)
        val summary = (state as DashboardUiState.Success).summary

        assertEquals("₹4,228", summary.outstandingAmount)
        assertEquals("₹4,228", summary.overdueAmount)
        assertEquals("₹0", summary.dueSoonAmount)
        assertEquals("₹673", summary.paidAmount)
        assertEquals(2, summary.overdueCount)
        assertEquals(0, summary.dueSoonCount)
        assertEquals(4, summary.paidCount)
        assertEquals(2, summary.unpaidCount)

        collectJob.cancel()
    }

    @Test
    fun uiState_populatesClientNamesOnEveryDashboardRow() = runTest {
        val repository = FakeDashboardRepository()
        val viewModel = DashboardViewModel(repository)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is DashboardUiState.Success)
        val activities = (state as DashboardUiState.Success).summary.activities

        assertTrue(activities.isNotEmpty())
        for (activity in activities) {
            assertTrue("Client name should be non-blank", activity.clientName.isNotBlank())
        }

        collectJob.cancel()
    }

    @Test
    fun uiState_usesBusinessNameFromUserProfileRepository_orFallback() = runTest {
        val userProfileRepo = FakeUserProfileRepository(
            UserProfile(businessName = "Rahul Traders")
        )
        val viewModel = DashboardViewModel(userProfileRepository = userProfileRepo)

        val collectJob = backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.uiState.collect()
        }

        val state = viewModel.uiState.value
        assertTrue(state is DashboardUiState.Success)
        assertEquals("Rahul Traders", (state as DashboardUiState.Success).summary.businessName)

        userProfileRepo.saveProfile(UserProfile(businessName = ""))
        val updatedState = viewModel.uiState.value
        assertTrue(updatedState is DashboardUiState.Success)
        assertEquals("Your Payment Overview", (updatedState as DashboardUiState.Success).summary.businessName)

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
