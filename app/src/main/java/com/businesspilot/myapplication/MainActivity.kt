package com.businesspilot.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.businesspilot.data.BuildConfig
import com.businesspilot.domain.model.AuthState
import com.businesspilot.domain.model.InvoiceFilter
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.feature.auth.AuthViewModel
import com.businesspilot.feature.auth.GoogleSignInRoute
import com.businesspilot.feature.auth.OnboardingRoute
import com.businesspilot.feature.auth.OnboardingViewModel
import com.businesspilot.feature.clients.ClientProfileRoute
import com.businesspilot.feature.clients.ClientProfileViewModel
import com.businesspilot.feature.clients.ClientsListRoute
import com.businesspilot.feature.clients.ClientsListViewModel
import com.businesspilot.feature.dashboard.DashboardRoute
import com.businesspilot.feature.dashboard.DashboardViewModel
import com.businesspilot.feature.invoices.AddInvoiceRoute
import com.businesspilot.feature.invoices.AddInvoiceViewModel
import com.businesspilot.feature.invoices.InvoicesRoute
import com.businesspilot.feature.invoices.InvoicesViewModel
import com.businesspilot.feature.reminder.ReminderAssistantRoute
import com.businesspilot.feature.reminder.ReminderAssistantViewModel
import com.businesspilot.feature.settings.SettingsRoute
import com.businesspilot.feature.settings.SettingsViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

sealed interface Screen {
    data object Login : Screen
    data object Onboarding : Screen
    data object Dashboard : Screen
    data class ReminderAssistant(val invoiceId: String) : Screen
    data class Invoices(
        val initialFilter: InvoiceFilter = InvoiceFilter.ALL,
        val snackbarMessage: String? = null
    ) : Screen
    data class AddInvoice(val clientId: String? = null) : Screen
    data object ClientsList : Screen
    data class ClientProfile(val clientId: String) : Screen
    data object Settings : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT
            )
        )

        val container = (application as InvoiceChaserApplication).container

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val authViewModel = remember(container) {
                        AuthViewModel(container.authRepository)
                    }
                    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
                    val userProfileState by container.userProfileRepository.observeProfile().collectAsStateWithLifecycle(initialValue = null)
                    val hasCompletedInitialSync by container.syncManager.hasCompletedInitialProfileSync.collectAsStateWithLifecycle()

                    var currentScreen by remember { mutableStateOf<Screen?>(null) }

                    LaunchedEffect(authUiState.authState, userProfileState, hasCompletedInitialSync) {
                        when (authUiState.authState) {
                            is AuthState.Authenticated -> {
                                val profile = userProfileState
                                if (!hasCompletedInitialSync && profile == null) {
                                    // Wait for initial profile sync to finish before making onboarding decision
                                } else if (profile == null || !profile.onboardingCompleted) {
                                    if (currentScreen == null || currentScreen is Screen.Login || currentScreen is Screen.Dashboard) {
                                        currentScreen = Screen.Onboarding
                                    }
                                } else {
                                    if (currentScreen == null || currentScreen is Screen.Login || currentScreen is Screen.Onboarding) {
                                        currentScreen = Screen.Dashboard
                                    }
                                }
                            }
                            is AuthState.Unauthenticated -> {
                                currentScreen = Screen.Login
                            }
                            is AuthState.Loading -> { }
                        }
                    }

                    val isWaitingForProfileSync = (authUiState.authState is AuthState.Authenticated) && (userProfileState == null) && !hasCompletedInitialSync

                    if (authUiState.authState is AuthState.Loading || isWaitingForProfileSync || currentScreen == null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .safeDrawingPadding()
                                .imePadding(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color(0xFF1E1B4B))
                        }
                    } else {
                        when (val screen = currentScreen!!) {
                            is Screen.Login -> {
                                GoogleSignInRoute(
                                    viewModel = authViewModel
                                )
                            }
                            is Screen.Onboarding -> {
                                val onboardingViewModel = remember(container) {
                                    OnboardingViewModel(
                                        userProfileRepository = container.userProfileRepository,
                                        authRepository = container.authRepository
                                    )
                                }
                                OnboardingRoute(
                                    viewModel = onboardingViewModel,
                                    onOnboardingCompleted = {
                                        currentScreen = Screen.Dashboard
                                    }
                                )
                            }
                            is Screen.Dashboard -> {
                                DashboardRoute(
                                    viewModel = remember(container) {
                                        DashboardViewModel(
                                            repository = container.dashboardRepository,
                                            invoiceRepository = container.invoiceRepository
                                        )
                                    },
                                    onProfileClick = {
                                        currentScreen = Screen.Settings
                                    },
                                    onAddInvoiceClick = {
                                        currentScreen = Screen.AddInvoice()
                                    },
                                    onInvoiceClick = { invoiceId ->
                                        currentScreen = Screen.ReminderAssistant(invoiceId)
                                    },
                                    onReviewRemindersClick = { invoiceId ->
                                        if (!invoiceId.isNullOrBlank()) {
                                            currentScreen = Screen.ReminderAssistant(invoiceId)
                                        } else {
                                            currentScreen = Screen.Invoices(
                                                initialFilter = InvoiceFilter.ALL,
                                                snackbarMessage = "No unpaid invoices to follow up on right now"
                                            )
                                        }
                                    },
                                        onFilterInvoicesClick = { status ->
                                            val filter = when (status) {
                                                InvoiceStatus.OVERDUE -> InvoiceFilter.OVERDUE
                                                InvoiceStatus.DUE_SOON -> InvoiceFilter.DUE_SOON
                                                InvoiceStatus.PAID -> InvoiceFilter.PAID
                                                InvoiceStatus.UNPAID -> InvoiceFilter.ALL
                                            }
                                            currentScreen = Screen.Invoices(filter)
                                        },
                                        onNavTabSelected = { tab ->
                                            when (tab) {
                                                "Invoices" -> currentScreen = Screen.Invoices(InvoiceFilter.ALL)
                                                "Clients" -> currentScreen = Screen.ClientsList
                                                "Settings" -> currentScreen = Screen.Settings
                                            }
                                        }
                                    )
                                }
                                is Screen.Invoices -> {
                                    InvoicesRoute(
                                        viewModel = remember(screen.initialFilter, container) {
                                            InvoicesViewModel(initialFilter = screen.initialFilter, repository = container.invoiceRepository)
                                        },
                                        snackbarMessage = screen.snackbarMessage,
                                        onInvoiceClick = { invoiceId ->
                                            currentScreen = Screen.ReminderAssistant(invoiceId)
                                        },
                                        onAddInvoiceClick = {
                                            currentScreen = Screen.AddInvoice()
                                        },
                                        onNavTabSelected = { tab ->
                                            when (tab) {
                                                "Home" -> currentScreen = Screen.Dashboard
                                                "Clients" -> currentScreen = Screen.ClientsList
                                                "Settings" -> currentScreen = Screen.Settings
                                            }
                                        }
                                    )
                                }
                                is Screen.AddInvoice -> {
                                    AddInvoiceRoute(
                                        viewModel = remember(screen.clientId, container) {
                                            AddInvoiceViewModel(
                                                invoiceRepository = container.invoiceRepository,
                                                clientRepository = container.clientRepository,
                                                settingsRepository = container.settingsRepository,
                                                initialClientId = screen.clientId
                                            )
                                        },
                                        onBackClick = {
                                            currentScreen = Screen.Invoices(InvoiceFilter.ALL)
                                        },
                                        onInvoiceAddedSuccess = { invoiceNum ->
                                            currentScreen = Screen.Invoices(
                                                initialFilter = InvoiceFilter.ALL,
                                                snackbarMessage = "$invoiceNum added"
                                            )
                                        }
                                    )
                                }
                                is Screen.ClientsList -> {
                                    ClientsListRoute(
                                        viewModel = remember(container) {
                                            ClientsListViewModel(repository = container.clientRepository)
                                        },
                                        onClientClick = { clientId ->
                                            currentScreen = Screen.ClientProfile(clientId)
                                        },
                                        onNavTabSelected = { tab ->
                                            when (tab) {
                                                "Home" -> currentScreen = Screen.Dashboard
                                                "Invoices" -> currentScreen = Screen.Invoices(InvoiceFilter.ALL)
                                                "Settings" -> currentScreen = Screen.Settings
                                            }
                                        }
                                    )
                                }
                                is Screen.ClientProfile -> {
                                    ClientProfileRoute(
                                        viewModel = remember(screen.clientId, container) {
                                            ClientProfileViewModel(clientId = screen.clientId, repository = container.clientRepository)
                                        },
                                        onBackClick = {
                                            currentScreen = Screen.ClientsList
                                        },
                                        onInvoiceClick = { invoiceId ->
                                            currentScreen = Screen.ReminderAssistant(invoiceId)
                                        },
                                        onAddInvoiceForClient = { clientId ->
                                            currentScreen = Screen.AddInvoice(clientId = clientId)
                                        }
                                    )
                                }
                                is Screen.ReminderAssistant -> {
                                    ReminderAssistantRoute(
                                        viewModel = remember(screen.invoiceId, container) {
                                            ReminderAssistantViewModel(invoiceId = screen.invoiceId, repository = container.reminderRepository)
                                        },
                                        onBackClick = {
                                            currentScreen = Screen.Dashboard
                                        },
                                        onClientClick = { clientId ->
                                            currentScreen = Screen.ClientProfile(clientId)
                                        }
                                    )
                                }
                                is Screen.Settings -> {
                                    val scope = rememberCoroutineScope()
                                    SettingsRoute(
                                        viewModel = remember(container) {
                                            SettingsViewModel(
                                                repository = container.settingsRepository,
                                                userProfileRepository = container.userProfileRepository,
                                                authRepository = container.authRepository,
                                                syncRepository = container.syncManager
                                            )
                                        },
                                        showDebugTools = BuildConfig.DEBUG,
                                        onSignOutClick = {
                                            authViewModel.signOut(this@MainActivity)
                                            currentScreen = Screen.Login
                                        },
                                        onSyncNowClick = {
                                            scope.launch(Dispatchers.IO) {
                                                container.syncManager.pullAllFromRemote()
                                            }
                                        },
                                        onTestNotificationClick = {
                                            com.businesspilot.data.worker.OverdueNotificationScheduler.triggerImmediateTest(this@MainActivity)
                                        },
                                        onNavTabSelected = { tab ->
                                            when (tab) {
                                                "Home" -> currentScreen = Screen.Dashboard
                                                "Invoices" -> currentScreen = Screen.Invoices(InvoiceFilter.ALL)
                                                "Clients" -> currentScreen = Screen.ClientsList
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
