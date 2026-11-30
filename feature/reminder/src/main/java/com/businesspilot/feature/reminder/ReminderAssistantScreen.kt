package com.businesspilot.feature.reminder

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.businesspilot.domain.model.GeneratedReminder
import com.businesspilot.domain.model.InvoiceDetail
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.ReminderTone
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
    onClearUserMessage: () -> Unit = {}
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current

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
                    onOpenEmailClick = {
                        val bodyText = if (uiState.isEditing) uiState.editedBody else uiState.generatedReminder.body
                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:${uiState.invoiceDetail.clientEmail}")
                            putExtra(Intent.EXTRA_SUBJECT, uiState.generatedReminder.subject)
                            putExtra(Intent.EXTRA_TEXT, bodyText)
                        }
                        try {
                            context.startActivity(Intent.createChooser(intent, "Send Email"))
                        } catch (e: Exception) {
                            scope.launch {
                                snackbarHostState.showSnackbar("No email app found.")
                            }
                        }
                    },
                    onMarkAsSentClick = onMarkAsSentClick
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
                        onClientClick = onClientClick,
                        onToneSelected = onToneSelected,
                        onRegenerateClick = onRegenerateClick,
                        onToggleEditClick = onToggleEditClick,
                        onEditedBodyChange = onEditedBodyChange,
                        onCopyClick = {
                            val textToCopy = if (uiState.isEditing) uiState.editedBody else uiState.generatedReminder.body
                            clipboardManager.setText(AnnotatedString(textToCopy))
                            scope.launch {
                                snackbarHostState.showSnackbar("Copied to clipboard!")
                            }
                        },
                        onShareClick = {
                            val textToShare = if (uiState.isEditing) uiState.editedBody else uiState.generatedReminder.body
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, uiState.generatedReminder.subject)
                                putExtra(Intent.EXTRA_TEXT, textToShare)
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Share Reminder"))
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
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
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
                subject = generatedReminder.subject,
                body = generatedReminder.body,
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

                Surface(
                    shape = CircleShape,
                    color = Color(0xFFDC2626)
                ) {
                    Text(
                        text = "Overdue: ${invoiceDetail.daysOverdue} days",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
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
            text = "AI REMINDER ASSISTANT",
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
    subject: String,
    body: String,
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
                    text = "AI GENERATED MESSAGE",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF374151),
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (subject.isNotBlank()) {
                    Text(
                        text = "Subject: $subject",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF374151)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                }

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
                        text = body,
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
    onOpenEmailClick: () -> Unit,
    onMarkAsSentClick: () -> Unit
) {
    Surface(
        color = Color(0xFFF8F9FB),
        shadowElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onOpenEmailClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1E1B4B),
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Open Email",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            OutlinedButton(
                onClick = onMarkAsSentClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = CircleShape,
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF111827)
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF6B7280))
            ) {
                Text(
                    text = "Mark as Sent",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

// ==========================================
// PREVIEWS
// ==========================================

private val sampleInvoiceDetail = InvoiceDetail(
    invoiceId = "104",
    invoiceNumber = "INVOICE #104",
    clientId = "client_abc",
    clientName = "ABC Studio",
    clientContactName = "Alex Morgan",
    clientEmail = "alex@abcstudio.com",
    formattedAmount = "$1,200",
    dueDateFormatted = "15 November",
    daysOverdue = 13,
    status = InvoiceStatus.OVERDUE
)

private val sampleGeneratedReminder = GeneratedReminder(
    tone = ReminderTone.PROFESSIONAL,
    subject = "Payment Reminder: Invoice #104 - ABC Studio",
    body = "Dear Alex Morgan,\n\nThis is a friendly reminder that Invoice #104 ($1,200) was due on 15 November and is currently 13 days overdue.\n\nPlease let us know when we can expect payment or if you need another copy of the invoice.\n\nBest regards,\nYour Finance Team"
)

@Preview(name = "Reminder Assistant Success - Professional", showBackground = true)
@Composable
fun ReminderAssistantSuccessPreview() {
    ReminderAssistantScreen(
        uiState = ReminderAssistantUiState.Success(
            invoiceDetail = sampleInvoiceDetail,
            selectedTone = ReminderTone.PROFESSIONAL,
            generatedReminder = sampleGeneratedReminder
        )
    )
}

@Preview(name = "Reminder Assistant Editing State", showBackground = true)
@Composable
fun ReminderAssistantEditingPreview() {
    ReminderAssistantScreen(
        uiState = ReminderAssistantUiState.Success(
            invoiceDetail = sampleInvoiceDetail,
            selectedTone = ReminderTone.PROFESSIONAL,
            generatedReminder = sampleGeneratedReminder,
            isEditing = true,
            editedBody = sampleGeneratedReminder.body
        )
    )
}
