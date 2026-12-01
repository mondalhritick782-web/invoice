package com.businesspilot.feature.reminder

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.businesspilot.domain.model.CommunicationEvent
import com.businesspilot.domain.model.GeneratedReminder
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.ReminderTone
import com.businesspilot.domain.util.ReminderShareHelper
import kotlinx.coroutines.launch

@Composable
fun ReminderAssistantRoute(
    viewModel: ReminderAssistantViewModel,
    onBackClick: () -> Unit = {},
    onClientClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ReminderAssistantScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onClientClick = onClientClick,
        onToneSelected = viewModel::selectTone,
        onRegenerateClick = viewModel::regenerateReminder,
        onToggleEditClick = viewModel::toggleEditMode,
        onEditedBodyChange = viewModel::updateEditedBody,
        onMarkAsSentClick = viewModel::markAsSent,
        onMarkAsPaidClick = viewModel::markAsPaid,
        onClearUserMessage = viewModel::clearUserMessage
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderAssistantScreen(
    uiState: ReminderAssistantUiState,
    onBackClick: () -> Unit = {},
    onClientClick: (String) -> Unit = {},
    onToneSelected: (ReminderTone) -> Unit = {},
    onRegenerateClick: () -> Unit = {},
    onToggleEditClick: () -> Unit = {},
    onEditedBodyChange: (String) -> Unit = {},
    onMarkAsSentClick: () -> Unit = {},
    onMarkAsPaidClick: (Boolean) -> Unit = {},
    onClearUserMessage: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    val titleText = when (uiState) {
        is ReminderAssistantUiState.Success -> uiState.invoiceDetail.invoiceNumber.uppercase()
        else -> "INVOICE DETAIL"
    }

    LaunchedEffect(uiState) {
        if (uiState is ReminderAssistantUiState.Success && uiState.userMessage != null) {
            scope.launch {
                snackbarHostState.showSnackbar(uiState.userMessage)
                onClearUserMessage()
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFFF8F9FB),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = titleText,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111827)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF111827)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF8F9FB)
                )
            )
        },
        bottomBar = {
            if (uiState is ReminderAssistantUiState.Success) {
                StickyBottomActionBar(
                    isPaid = uiState.invoiceDetail.status == InvoiceStatus.PAID,
                    onSendEmailClick = {
                        val bodyText = if (uiState.isEditing) uiState.editedBody else uiState.generatedReminder.message
                        val sent = ReminderShareHelper.sendViaEmail(
                            context = context,
                            email = uiState.invoiceDetail.clientEmail,
                            subject = "Payment Reminder - ${uiState.invoiceDetail.invoiceNumber}",
                            body = bodyText
                        )
                        if (sent) {
                            onMarkAsSentClick()
                        } else {
                            scope.launch { snackbarHostState.showSnackbar("Unable to open Email client.") }
                        }
                    },
                    onSendWhatsAppClick = {
                        val bodyText = if (uiState.isEditing) uiState.editedBody else uiState.generatedReminder.message
                        val sent = ReminderShareHelper.sendViaWhatsApp(
                            context = context,
                            phoneNumber = uiState.invoiceDetail.clientPhone,
                            body = bodyText
                        )
                        if (sent) {
                            onMarkAsSentClick()
                        } else {
                            scope.launch { snackbarHostState.showSnackbar("Unable to open WhatsApp.") }
                        }
                    },
                    onSendSmsClick = {
                        val bodyText = if (uiState.isEditing) uiState.editedBody else uiState.generatedReminder.message
                        val sent = ReminderShareHelper.sendViaSms(
                            context = context,
                            phoneNumber = uiState.invoiceDetail.clientPhone,
                            body = bodyText
                        )
                        if (sent) {
                            onMarkAsSentClick()
                        } else {
                            scope.launch { snackbarHostState.showSnackbar("Unable to open SMS / Messages.") }
                        }
                    },
                    onToggleMarkPaidClick = {
                        val newPaidState = uiState.invoiceDetail.status != InvoiceStatus.PAID
                        onMarkAsPaidClick(newPaidState)
                        if (newPaidState) {
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Invoice marked as paid",
                                    actionLabel = "Undo"
                                )
                                if (result == SnackbarResult.ActionPerformed) {
                                    onMarkAsPaidClick(false)
                                }
                            }
                        }
                    }
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (uiState) {
                is ReminderAssistantUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFF1E1B4B))
                    }
                }
                is ReminderAssistantUiState.Error -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = uiState.message,
                            fontSize = 14.sp,
                            color = Color(0xFFDC2626)
                        )
                    }
                }
                is ReminderAssistantUiState.Success -> {
                    ReminderAssistantContent(
                        invoiceDetail = uiState.invoiceDetail,
                        selectedTone = uiState.selectedTone,
                        generatedReminder = uiState.generatedReminder,
                        isRegenerating = uiState.isRegenerating,
                        isEditing = uiState.isEditing,
                        editedBody = uiState.editedBody,
                        history = uiState.history,
                        onClientClick = onClientClick,
                        onToneSelected = onToneSelected,
                        onRegenerateClick = onRegenerateClick,
                        onToggleEditClick = onToggleEditClick,
                        onEditedBodyChange = onEditedBodyChange,
                        onCopyClick = {
                            val textToCopy = if (uiState.isEditing) uiState.editedBody else uiState.generatedReminder.message
                            ReminderShareHelper.copyToClipboard(context, "Reminder", textToCopy)
                            scope.launch {
                                snackbarHostState.showSnackbar("Copied to clipboard!")
                            }
                        },
                        onShareClick = {
                            val textToShare = if (uiState.isEditing) uiState.editedBody else uiState.generatedReminder.message
                            ReminderShareHelper.sendViaEmail(
                                context,
                                uiState.invoiceDetail.clientEmail,
                                "Payment Reminder - ${uiState.invoiceDetail.invoiceNumber}",
                                textToShare
                            )
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun ReminderAssistantContent(
    invoiceDetail: InvoiceDetail,
    selectedTone: ReminderTone,
    generatedReminder: GeneratedReminder,
    isRegenerating: Boolean,
    isEditing: Boolean,
    editedBody: String,
    history: List<CommunicationEvent>,
    onClientClick: (String) -> Unit,
    onToneSelected: (ReminderTone) -> Unit,
    onRegenerateClick: () -> Unit,
    onToggleEditClick: () -> Unit,
    onEditedBodyChange: (String) -> Unit,
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            InvoiceSummaryCard(
                invoiceDetail = invoiceDetail,
                onClientClick = onClientClick
            )
        }

        item {
            ToneSelectorSection(
                selectedTone = selectedTone,
                onToneSelected = onToneSelected
            )
        }

        item {
            AiMessageCard(
                message = generatedReminder.message,
                isRegenerating = isRegenerating,
                isEditing = isEditing,
                editedBody = editedBody,
                onEditedBodyChange = onEditedBodyChange,
                onRegenerateClick = onRegenerateClick,
                onToggleEditClick = onToggleEditClick,
                onCopyClick = onCopyClick,
                onShareClick = onShareClick
            )
        }

        if (history.isNotEmpty()) {
            item {
                HistorySection(history = history)
            }
        }
    }
}

@Composable
private fun InvoiceSummaryCard(
    invoiceDetail: InvoiceDetail,
    onClientClick: (String) -> Unit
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
                .fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Client: ${invoiceDetail.clientName}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF111827),
                    modifier = Modifier.clickable { onClientClick(invoiceDetail.clientId) }
                )

                val badgeBg = if (invoiceDetail.status == InvoiceStatus.PAID) Color(0xFFDCFCE7) else Color(0xFFDC2626)
                val badgeText = if (invoiceDetail.status == InvoiceStatus.PAID) Color(0xFF166534) else Color.White

                Surface(
                    shape = CircleShape,
                    color = badgeBg
                ) {
                    Text(
                        text = if (invoiceDetail.status == InvoiceStatus.PAID) "Paid ✓" else "Overdue: ${invoiceDetail.daysOverdue} days",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeText,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "Amount: ${invoiceDetail.formattedAmount}",
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF111827)
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = "Due date: ${invoiceDetail.dueDateFormatted}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF374151)
            )
        }
    }
}

@Composable
private fun ToneSelectorSection(
    selectedTone: ReminderTone,
    onToneSelected: (ReminderTone) -> Unit
) {
    Column {
        Text(
            text = "REMINDER ASSISTANT",
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF111827),
            letterSpacing = 0.6.sp
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Choose communication style:",
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xFF6B7280)
        )
        Spacer(modifier = Modifier.height(10.dp))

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
                        .clickable { onToneSelected(tone) },
                    shape = CircleShape,
                    color = backgroundColor
                ) {
                    Text(
                        text = tone.displayName,
                        fontSize = 14.sp,
                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                        color = textColor,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AiMessageCard(
    message: String,
    isRegenerating: Boolean,
    isEditing: Boolean,
    editedBody: String,
    onEditedBodyChange: (String) -> Unit,
    onRegenerateClick: () -> Unit,
    onToggleEditClick: () -> Unit,
    onCopyClick: () -> Unit,
    onShareClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .fillMaxWidth()
            ) {
                Text(
                    text = "GENERATED MESSAGE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF374151),
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (isRegenerating) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(120.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF1E1B4B),
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                } else if (isEditing) {
                    OutlinedTextField(
                        value = editedBody,
                        onValueChange = onEditedBodyChange,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFF1E1B4B),
                            unfocusedBorderColor = Color(0xFFE5E7EB),
                            focusedContainerColor = Color(0xFFF8F9FB),
                            unfocusedContainerColor = Color(0xFFF8F9FB)
                        ),
                        shape = RoundedCornerShape(12.dp)
                    )
                } else {
                    Text(
                        text = message,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF111827),
                        lineHeight = 22.sp
                    )
                }
            }

            HorizontalDivider(color = Color(0xFFE5E7EB))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                ActionBarIconButton(
                    icon = Icons.Rounded.Refresh,
                    label = "Regenerate",
                    onClick = onRegenerateClick
                )

                ActionBarIconButton(
                    icon = if (isEditing) Icons.Rounded.Check else Icons.Rounded.Edit,
                    label = if (isEditing) "Done" else "Edit",
                    onClick = onToggleEditClick
                )

                ActionBarIconButton(
                    icon = Icons.Rounded.ContentCopy,
                    label = "Copy",
                    onClick = onCopyClick
                )

                ActionBarIconButton(
                    icon = Icons.Rounded.Share,
                    label = "Share",
                    onClick = onShareClick
                )
            }
        }
    }
}

@Composable
private fun HistorySection(
    history: List<CommunicationEvent>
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
                .fillMaxWidth()
        ) {
            Text(
                text = "COMMUNICATION HISTORY",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF374151),
                letterSpacing = 0.8.sp
            )
            Spacer(modifier = Modifier.height(10.dp))

            history.forEachIndexed { index, event ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = event.title,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color(0xFF111827)
                        )
                    }
                    Text(
                        text = event.formattedDate,
                        fontSize = 12.sp,
                        color = Color(0xFF6B7280)
                    )
                }
                if (index < history.size - 1) {
                    HorizontalDivider(
                        color = Color(0xFFF3F4F6),
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionBarIconButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = Color(0xFF374151),
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF374151)
        )
    }
}

@Composable
private fun StickyBottomActionBar(
    isPaid: Boolean,
    onSendEmailClick: () -> Unit,
    onSendWhatsAppClick: () -> Unit,
    onSendSmsClick: () -> Unit,
    onToggleMarkPaidClick: () -> Unit
) {
    Surface(
        color = Color(0xFFF8F9FB),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onSendEmailClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1E1B4B),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Email",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = onSendWhatsAppClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF16A34A),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "WhatsApp",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = onSendSmsClick,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2563EB),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "SMS",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            OutlinedButton(
                onClick = onToggleMarkPaidClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = if (isPaid) Color(0xFFDCFCE7) else Color.White,
                    contentColor = if (isPaid) Color(0xFF166534) else Color(0xFF111827)
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, if (isPaid) Color(0xFF166534) else Color(0xFF6B7280))
            ) {
                Text(
                    text = if (isPaid) "Paid ✓ (Tap to Mark Unpaid)" else "Mark as Paid",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}
