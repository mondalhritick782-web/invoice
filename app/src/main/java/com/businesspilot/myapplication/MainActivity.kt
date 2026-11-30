package com.businesspilot.myapplication

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.businesspilot.domain.model.AuthState
import com.businesspilot.domain.model.InvoiceFilter
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.feature.auth.AuthViewModel
import com.businesspilot.feature.auth.ForgotPasswordRoute
import com.businesspilot.feature.auth.LoginRoute
import com.businesspilot.feature.auth.SignUpRoute
import com.businesspilot.feature.clients.ClientProfileRoute
import com.businesspilot.feature.clients.ClientProfileViewModel
import com.businesspilot.feature.clients.ClientsListRoute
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

sealed interface Screen {
    data object Login : Screen
    data object SignUp : Screen
    data object ForgotPassword : Screen
    data object Dashboard : Screen
    data class ReminderAssistant(val invoiceId: String) : Screen
    data class Invoices(
        val initialFilter: InvoiceFilter = InvoiceFilter.ALL,
        val snackbarMessage: String? = null
    ) : Screen
    data object AddInvoice : Screen
    data object ClientsList : Screen
    data class ClientProfile(val clientId: String) : Screen
    data object Settings : Screen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as InvoiceChaserApplication).container

        setContent {
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    val authViewModel = remember(container) {
                        AuthViewModel(container.authRepository)
                    }
                    val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()

                    var currentScreen by remember { mutableStateOf<Screen>(Screen.Login) }

                    LaunchedEffect(authUiState.authState) {
                        when (authUiState.authState) {
                            is AuthState.Authenticated -> {
                                if (currentScreen is Screen.Login || currentScreen is Screen.SignUp || currentScreen is Screen.ForgotPassword) {
                                    currentScreen = Screen.Dashboard
                                }
                            }
                            is AuthState.Unauthenticated -> {
                                if (currentScreen !is Screen.Login && currentScreen !is Screen.SignUp && currentScreen !is Screen.ForgotPassword) {
                                    currentScreen = Screen.Login
                                }
                            }
                            is AuthState.Loading -> { }
                        }
                    }

                    when (authUiState.authState) {
                        is AuthState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator(color = Color(0xFF1E1B4B))
                            }
                        }
                        else -> {
                            when (val screen = currentScreen) {
                                is Screen.Login -> {
                                    LoginRoute(
                                        viewModel = authViewModel,
                                        onNavigateToSignUp = { currentScreen = Screen.SignUp },
                                        onNavigateToForgotPassword = { currentScreen = Screen.ForgotPassword }
                                    )
                                }
                                is Screen.SignUp -> {
                                    SignUpRoute(
                                        viewModel = authViewModel,
                                        onNavigateToLogin = { currentScreen = Screen.Login }
                                    )
                                }
                                is Screen.ForgotPassword -> {
                                    ForgotPasswordRoute(
                                        viewModel = authViewModel,
                                        onNavigateToLogin = { currentScreen = Screen.Login }
                                    )
                                }
                                is Screen.Dashboard -> {
                                    DashboardRoute(
                                        viewModel = remember(container) { DashboardViewModel(container.dashboardRepository) },
                                        onProfileClick = {
                                            currentScreen = Screen.Settings
                                        },
                                        onInvoiceClick = { invoiceId ->
                                            currentScreen = Screen.ReminderAssistant(invoiceId)
                                        },
                                        onReviewRemindersClick = { invoiceId ->
                                            currentScreen = Screen.ReminderAssistant(invoiceId ?: "104")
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
                                            currentScreen = Screen.AddInvoice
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
                                        viewModel = remember(container) {
                                            AddInvoiceViewModel(
                                                invoiceRepository = container.invoiceRepository,
                                                clientRepository = container.clientRepository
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
                                            ClientProfileViewModel(clientId = "client_abc", repository = container.clientRepository)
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
                                    SettingsRoute(
                                        viewModel = remember(container) { SettingsViewModel(container.settingsRepository) },
                                        onSignOutClick = {
                                            authViewModel.signOut()
                                            currentScreen = Screen.Login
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
}
