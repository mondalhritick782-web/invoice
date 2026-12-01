package com.businesspilot.feature.settings

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.businesspilot.domain.model.ReminderTone
import kotlinx.coroutines.launch

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    showDebugTools: Boolean = false,
    onSignOutClick: () -> Unit = {},
    onSyncNowClick: () -> Unit = {},
    onTestNotificationClick: () -> Unit = {},
    onNavTabSelected: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        uiState = uiState,
        showDebugTools = showDebugTools,
        onBusinessNameChanged = viewModel::onBusinessNameChanged,
        onSenderNameChanged = viewModel::onSenderNameChanged,
        onSenderEmailChanged = viewModel::onSenderEmailChanged,
        onPaymentDetailsChanged = viewModel::onPaymentDetailsChanged,
        onCurrencySelected = viewModel::onCurrencySelected,
        onReminderToneSelected = viewModel::onReminderToneSelected,
        onAutoAttachSignatureToggled = viewModel::onAutoAttachSignatureToggled,
        onOverdueNotificationToggled = viewModel::onOverdueNotificationToggled,
        onSaveSettingsClick = viewModel::saveSettings,
        onClearUserMessage = viewModel::clearUserMessage,
        onSignOutClick = onSignOutClick,
        onSyncNowClick = onSyncNowClick,
        onTestNotificationClick = onTestNotificationClick,
        onNavTabSelected = onNavTabSelected
    )
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    showDebugTools: Boolean = false,
    onBusinessNameChanged: (String) -> Unit = {},
    onSenderNameChanged: (String) -> Unit = {},
    onSenderEmailChanged: (String) -> Unit = {},
    onPaymentDetailsChanged: (String) -> Unit = {},
    onCurrencySelected: (String) -> Unit = {},
    onReminderToneSelected: (ReminderTone) -> Unit = {},
    onAutoAttachSignatureToggled: (Boolean) -> Unit = {},
    onOverdueNotificationToggled: (Boolean) -> Unit = {},
    onSaveSettingsClick: () -> Unit = {},
    onClearUserMessage: () -> Unit = {},
    onSignOutClick: () -> Unit = {},
    onSyncNowClick: () -> Unit = {},
    onTestNotificationClick: () -> Unit = {},
    onNavTabSelected: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf("Settings") }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    var showSignOutDialog by remember { mutableStateOf(false) }
    var pendingNotificationAction by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            pendingNotificationAction?.invoke()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Notification permission denied")
            }
            onOverdueNotificationToggled(false)
        }
        pendingNotificationAction = null
    }

    fun requestNotificationPermissionIfNeeded(onGranted: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) {
                onGranted()
            } else {
                pendingNotificationAction = onGranted
                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            onGranted()
        }
    }

    LaunchedEffect(uiState.userMessage) {
        if (!uiState.userMessage.isNullOrBlank()) {
            scope.launch {
                snackbarHostState.showSnackbar(uiState.userMessage)
                onClearUserMessage()
            }
        }
    }

    if (showSignOutDialog) {
        AlertDialog(
            onDismissRequest = { showSignOutDialog = false },
            title = {
                Text(
                    text = "Sign Out?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827)
                )
            },
            text = {
                Text(
                    text = "Local data on this device will be cleared. Your synced invoices and clients remain safely backed up in your account.",
                    fontSize = 14.sp,
                    color = Color(0xFF4B5563)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSignOutDialog = false
                        onSignOutClick()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    )
                ) {
                    Text("Sign Out")
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutDialog = false }) {
                    Text("Cancel", color = Color(0xFF4B5563))
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(16.dp)
        )
    }

    Scaffold(
        containerColor = Color(0xFFF8F9FB),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            SettingsNavigationBar(
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    selectedTab = tab
                    onNavTabSelected(tab)
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Settings",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111827)
            )

            if (uiState.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFF111827))
                }
            } else {
                BusinessProfileCard(
                    businessName = uiState.businessName,
                    senderName = uiState.senderName,
                    senderEmail = uiState.senderEmail,
                    paymentDetails = uiState.paymentDetails,
                    onBusinessNameChanged = onBusinessNameChanged,
                    onSenderNameChanged = onSenderNameChanged,
                    onSenderEmailChanged = onSenderEmailChanged,
                    onPaymentDetailsChanged = onPaymentDetailsChanged
                )

                BillingPreferencesCard(
                    selectedCurrency = uiState.defaultCurrencySymbol,
                    selectedTone = uiState.defaultReminderTone,
                    autoAttachSignature = uiState.autoAttachSignature,
                    onCurrencySelected = onCurrencySelected,
                    onReminderToneSelected = onReminderToneSelected,
                    onAutoAttachSignatureToggled = onAutoAttachSignatureToggled
                )

                Button(
                    onClick = onSaveSettingsClick,
                    enabled = uiState.hasUnsavedChanges && !uiState.isSaving,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1E1B4B),
                        contentColor = Color.White,
                        disabledContainerColor = Color(0xFF9CA3AF),
                        disabledContentColor = Color.White
                    )
                ) {
                    if (uiState.isSaving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = "Save Preferences",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                NotificationsAppInfoCard(
                    overdueNotificationEnabled = uiState.overdueNotificationEnabled,
                    showDebugTools = showDebugTools,
                    onOverdueNotificationToggled = { enabled ->
                        if (enabled) {
                            requestNotificationPermissionIfNeeded {
                                onOverdueNotificationToggled(true)
                            }
                        } else {
                            onOverdueNotificationToggled(false)
                        }
                    },
                    onTestNotificationClick = {
                        requestNotificationPermissionIfNeeded {
                            onTestNotificationClick()
                        }
                    }
                )

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp)),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(16.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = "ACCOUNT",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF6B7280),
                            letterSpacing = 0.8.sp
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = uiState.accountName ?: "Google User",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF111827)
                            )
                            if (!uiState.accountEmail.isNullOrBlank()) {
                                Text(
                                    text = uiState.accountEmail,
                                    fontSize = 13.sp,
                                    color = Color(0xFF6B7280)
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0xFFE5E7EB))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "CLOUD SYNC",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF6B7280),
                                    letterSpacing = 0.8.sp
                                )
                                Text(
                                    text = if (uiState.isSyncing) "Syncing..." else (uiState.lastSyncedText ?: "Not synced yet"),
                                    fontSize = 13.sp,
                                    color = Color(0xFF6B7280)
                                )
                            }

                            Button(
                                onClick = onSyncNowClick,
                                enabled = !uiState.isSyncing,
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = Color(0xFF1E1B4B),
                                    contentColor = Color.White
                                )
                            ) {
                                if (uiState.isSyncing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = Color.White,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text(
                                        text = "Sync Now",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }

                        if (!uiState.syncError.isNullOrBlank()) {
                            Text(
                                text = uiState.syncError,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFFDC2626),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }

                        Button(
                            onClick = { showSignOutDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFFDC2626),
                                contentColor = Color.White
                            )
                        ) {
                            Text(
                                text = "Sign Out",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Text(
                    text = "Invoice Chaser · Version 1.0.0",
                    fontSize = 12.sp,
                    color = Color(0xFF9CA3AF),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, bottom = 16.dp)
                )
            }
        }
    }
}

@Composable
private fun BusinessProfileCard(
    businessName: String,
    senderName: String,
    senderEmail: String,
    paymentDetails: String,
    onBusinessNameChanged: (String) -> Unit,
    onSenderNameChanged: (String) -> Unit,
    onSenderEmailChanged: (String) -> Unit,
    onPaymentDetailsChanged: (String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "BUSINESS PROFILE",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6B7280),
                letterSpacing = 0.8.sp
            )

            OutlinedTextField(
                value = businessName,
                onValueChange = onBusinessNameChanged,
                label = { Text("Business / Studio Name") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF1E1B4B),
                    unfocusedBorderColor = Color(0xFFE5E7EB)
                )
            )

            OutlinedTextField(
                value = senderName,
                onValueChange = onSenderNameChanged,
                label = { Text("Your Name (Signature)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF1E1B4B),
                    unfocusedBorderColor = Color(0xFFE5E7EB)
                )
            )

            OutlinedTextField(
                value = senderEmail,
                onValueChange = onSenderEmailChanged,
                label = { Text("Reply-To Email") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF1E1B4B),
                    unfocusedBorderColor = Color(0xFFE5E7EB)
                )
            )

            OutlinedTextField(
                value = paymentDetails,
                onValueChange = onPaymentDetailsChanged,
                label = { Text("Payment Details (UPI ID, Bank info, or Link)") },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF1E1B4B),
                    unfocusedBorderColor = Color(0xFFE5E7EB)
                )
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BillingPreferencesCard(
    selectedCurrency: String,
    selectedTone: ReminderTone,
    autoAttachSignature: Boolean,
    onCurrencySelected: (String) -> Unit,
    onReminderToneSelected: (ReminderTone) -> Unit,
    onAutoAttachSignatureToggled: (Boolean) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "BILLING & TEMPLATES",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6B7280),
                letterSpacing = 0.8.sp
            )

            Column {
                Text(
                    text = "Default Currency",
                    fontSize = 13.sp,
                    color = Color(0xFF374151),
                    modifier = Modifier.padding(bottom = 6.dp)
                )

                Surface(
                    shape = CircleShape,
                    color = Color(0xFF1E1B4B)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = selectedCurrency.ifBlank { "USD $" },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = "Locked",
                            tint = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Chosen during onboarding (cannot be changed)",
                    fontSize = 12.sp,
                    color = Color(0xFF6B7280)
                )
            }

            Column {
                Text(
                    text = "Default Reminder Tone",
                    fontSize = 13.sp,
                    color = Color(0xFF374151),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ReminderTone.entries.forEach { tone ->
                        val isSelected = tone == selectedTone
                        val backgroundColor = if (isSelected) Color(0xFF1E1B4B) else Color(0xFFE5E7EB)
                        val textColor = if (isSelected) Color.White else Color(0xFF1F2937)

                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onReminderToneSelected(tone) },
                            shape = CircleShape,
                            color = backgroundColor
                        ) {
                            Text(
                                text = tone.displayName,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = Color(0xFFE5E7EB))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Include signature in reminders",
                    fontSize = 14.sp,
                    color = Color(0xFF111827)
                )

                Switch(
                    checked = autoAttachSignature,
                    onCheckedChange = onAutoAttachSignatureToggled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF1E1B4B)
                    )
                )
            }
        }
    }
}

@Composable
private fun NotificationsAppInfoCard(
    overdueNotificationEnabled: Boolean,
    showDebugTools: Boolean,
    onOverdueNotificationToggled: (Boolean) -> Unit,
    onTestNotificationClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "NOTIFICATIONS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6B7280),
                letterSpacing = 0.8.sp
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Daily Overdue Reminders",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF111827)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Get notified daily about overdue client invoices",
                        fontSize = 12.sp,
                        color = Color(0xFF6B7280)
                    )
                }

                Switch(
                    checked = overdueNotificationEnabled,
                    onCheckedChange = onOverdueNotificationToggled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = Color(0xFF1E1B4B)
                    )
                )
            }

            if (showDebugTools) {
                OutlinedButton(
                    onClick = onTestNotificationClick,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF1E1B4B)
                    ),
                    border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFE5E7EB))
                ) {
                    Text(
                        text = "Test Overdue Notification",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsNavigationBar(
    selectedTab: String,
    onTabSelected: (String) -> Unit
) {
    val items = listOf(
        NavigationTabItem("Home", Icons.Default.Home),
        NavigationTabItem("Invoices", Icons.Default.Description),
        NavigationTabItem("Clients", Icons.Default.People),
        NavigationTabItem("Settings", Icons.Default.Settings)
    )

    NavigationBar(
        containerColor = Color.White,
        windowInsets = NavigationBarDefaults.windowInsets,
        tonalElevation = 8.dp
    ) {
        items.forEach { item ->
            val isSelected = selectedTab == item.label
            NavigationBarItem(
                selected = isSelected,
                onClick = { onTabSelected(item.label) },
                icon = {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = item.label
                    )
                },
                label = {
                    Text(
                        text = item.label,
                        fontSize = 12.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color(0xFF111827),
                    selectedTextColor = Color(0xFF111827),
                    indicatorColor = Color(0xFFF3F4F6),
                    unselectedIconColor = Color(0xFF6B7280),
                    unselectedTextColor = Color(0xFF6B7280)
                )
            )
        }
    }
}

private data class NavigationTabItem(
    val label: String,
    val icon: ImageVector
)

@Preview(name = "Settings Screen Preview", showBackground = true)
@Composable
fun SettingsScreenPreview() {
    SettingsScreen(
        uiState = SettingsUiState(
            businessName = "ABC Studio",
            senderName = "John Smith",
            senderEmail = "john@abcstudio.com",
            defaultCurrencySymbol = "$ USD",
            defaultReminderTone = ReminderTone.PROFESSIONAL,
            autoAttachSignature = true,
            overdueNotificationEnabled = true,
            isLoading = false,
            hasUnsavedChanges = true
        )
    )
}
