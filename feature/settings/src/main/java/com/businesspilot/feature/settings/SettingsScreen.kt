package com.businesspilot.feature.settings

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.businesspilot.domain.model.ReminderTone
import kotlinx.coroutines.launch

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onSignOutClick: () -> Unit = {},
    onNavTabSelected: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    SettingsScreen(
        uiState = uiState,
        onBusinessNameChanged = viewModel::onBusinessNameChanged,
        onSenderNameChanged = viewModel::onSenderNameChanged,
        onSenderEmailChanged = viewModel::onSenderEmailChanged,
        onCurrencySelected = viewModel::onCurrencySelected,
        onReminderToneSelected = viewModel::onReminderToneSelected,
        onAutoAttachSignatureToggled = viewModel::onAutoAttachSignatureToggled,
        onOverdueNotificationToggled = viewModel::onOverdueNotificationToggled,
        onSaveSettingsClick = viewModel::saveSettings,
        onClearUserMessage = viewModel::clearUserMessage,
        onSignOutClick = onSignOutClick,
        onNavTabSelected = onNavTabSelected
    )
}

@Composable
fun SettingsScreen(
    uiState: SettingsUiState,
    onBusinessNameChanged: (String) -> Unit = {},
    onSenderNameChanged: (String) -> Unit = {},
    onSenderEmailChanged: (String) -> Unit = {},
    onCurrencySelected: (String) -> Unit = {},
    onReminderToneSelected: (ReminderTone) -> Unit = {},
    onAutoAttachSignatureToggled: (Boolean) -> Unit = {},
    onOverdueNotificationToggled: (Boolean) -> Unit = {},
    onSaveSettingsClick: () -> Unit = {},
    onClearUserMessage: () -> Unit = {},
    onSignOutClick: () -> Unit = {},
    onNavTabSelected: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf("Settings") }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    LaunchedEffect(uiState.userMessage) {
        if (!uiState.userMessage.isNullOrBlank()) {
            scope.launch {
                snackbarHostState.showSnackbar(uiState.userMessage)
                onClearUserMessage()
            }
        }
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
                    onBusinessNameChanged = onBusinessNameChanged,
                    onSenderNameChanged = onSenderNameChanged,
                    onSenderEmailChanged = onSenderEmailChanged
                )

                AiBillingPreferencesCard(
                    selectedCurrency = uiState.defaultCurrencySymbol,
                    selectedTone = uiState.defaultReminderTone,
                    autoAttachSignature = uiState.autoAttachSignature,
                    onCurrencySelected = onCurrencySelected,
                    onReminderToneSelected = onReminderToneSelected,
                    onAutoAttachSignatureToggled = onAutoAttachSignatureToggled
                )

                NotificationsAppInfoCard(
                    overdueNotificationEnabled = uiState.overdueNotificationEnabled,
                    onOverdueNotificationToggled = onOverdueNotificationToggled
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

                        Button(
                            onClick = onSignOutClick,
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
            }
        }
    }
}

@Composable
private fun BusinessProfileCard(
    businessName: String,
    senderName: String,
    senderEmail: String,
    onBusinessNameChanged: (String) -> Unit,
    onSenderNameChanged: (String) -> Unit,
    onSenderEmailChanged: (String) -> Unit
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
                label = { Text("Your Name (Email Signature)") },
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
        }
    }
}

@Composable
private fun AiBillingPreferencesCard(
    selectedCurrency: String,
    selectedTone: ReminderTone,
    autoAttachSignature: Boolean,
    onCurrencySelected: (String) -> Unit,
    onReminderToneSelected: (ReminderTone) -> Unit,
    onAutoAttachSignatureToggled: (Boolean) -> Unit
) {
    val currencies = listOf("$ USD", "₹ INR", "€ EUR", "£ GBP")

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
                text = "AI & BILLING",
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
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    currencies.forEach { currency ->
                        val isSelected = currency == selectedCurrency || (currency.startsWith("$") && selectedCurrency == "$")
                        val backgroundColor = if (isSelected) Color(0xFF1E1B4B) else Color(0xFFE5E7EB)
                        val textColor = if (isSelected) Color.White else Color(0xFF1F2937)

                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onCurrencySelected(currency) },
                            shape = CircleShape,
                            color = backgroundColor
                        ) {
                            Text(
                                text = currency,
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                color = textColor,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }

            Column {
                Text(
                    text = "Default Reminder Tone",
                    fontSize = 13.sp,
                    color = Color(0xFF374151),
                    modifier = Modifier.padding(bottom = 6.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ReminderTone.entries.toTypedArray()) { tone ->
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
                    text = "Include signature in AI emails",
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
    onOverdueNotificationToggled: (Boolean) -> Unit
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
                        text = "Overdue invoice alerts",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF111827)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Get notified when an invoice passes its due date",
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

            HorizontalDivider(color = Color(0xFFE5E7EB))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "App Version",
                    fontSize = 14.sp,
                    color = Color(0xFF374151)
                )
                Text(
                    text = "1.0.0",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF6B7280)
                )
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
