package com.businesspilot.feature.clients

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Message
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.businesspilot.domain.model.ClientPaymentHistoryItem
import com.businesspilot.domain.model.ClientProfile
import com.businesspilot.domain.model.ClientSummary
import com.businesspilot.domain.model.CommunicationEvent
import com.businesspilot.domain.model.InvoiceStatus
import kotlinx.coroutines.launch

@Composable
fun ClientProfileRoute(
    viewModel: ClientProfileViewModel,
    onBackClick: () -> Unit = {},
    onInvoiceClick: (String) -> Unit = {},
    onAddInvoiceForClient: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ClientProfileScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onInvoiceClick = onInvoiceClick,
        onAddInvoiceForClient = onAddInvoiceForClient,
        onUpdateClient = viewModel::updateClient,
        onDeleteClient = viewModel::deleteClient
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientProfileScreen(
    uiState: ClientProfileUiState,
    onBackClick: () -> Unit = {},
    onInvoiceClick: (String) -> Unit = {},
    onAddInvoiceForClient: (String) -> Unit = {},
    onUpdateClient: (String, String, String, () -> Unit, (String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onDeleteClient: (() -> Unit, (String) -> Unit) -> Unit = { _, _ -> }
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var showEditSheet by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    var editName by remember { mutableStateOf("") }
    var editPhone by remember { mutableStateOf("") }
    var editEmail by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }
    var isDeleting by remember { mutableStateOf(false) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val currentProfile = (uiState as? ClientProfileUiState.Success)?.profile

    if (showEditSheet && currentProfile != null) {
        ModalBottomSheet(
            onDismissRequest = { showEditSheet = false },
            sheetState = sheetState,
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Edit Client",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827)
                )

                OutlinedTextField(
                    value = editName,
                    onValueChange = { editName = it },
                    label = { Text("Company / Client Name *") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF1E1B4B),
                        unfocusedBorderColor = Color(0xFFE5E7EB)
                    )
                )

                OutlinedTextField(
                    value = editPhone,
                    onValueChange = { editPhone = it },
                    label = { Text("WhatsApp / Phone Number") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF1E1B4B),
                        unfocusedBorderColor = Color(0xFFE5E7EB)
                    )
                )

                OutlinedTextField(
                    value = editEmail,
                    onValueChange = { editEmail = it },
                    label = { Text("Email (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF1E1B4B),
                        unfocusedBorderColor = Color(0xFFE5E7EB)
                    )
                )

                Button(
                    onClick = {
                        isSaving = true
                        onUpdateClient(
                            editName,
                            editPhone,
                            editEmail,
                            {
                                isSaving = false
                                showEditSheet = false
                                scope.launch {
                                    snackbarHostState.showSnackbar("Client details updated")
                                }
                            },
                            { error ->
                                isSaving = false
                                scope.launch {
                                    snackbarHostState.showSnackbar(error)
                                }
                            }
                        )
                    },
                    enabled = !isSaving && editName.isNotBlank(),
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
                    if (isSaving) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(22.dp)
                        )
                    } else {
                        Text(
                            text = "Save Changes",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showDeleteDialog && currentProfile != null) {
        AlertDialog(
            onDismissRequest = { if (!isDeleting) showDeleteDialog = false },
            title = {
                Text(
                    text = "Delete Client?",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827)
                )
            },
            text = {
                Text(
                    text = "Delete ${currentProfile.summary.companyName}? This will permanently delete this client and their ${currentProfile.summary.totalInvoicesCount} invoice(s).",
                    fontSize = 14.sp,
                    color = Color(0xFF4B5563)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        isDeleting = true
                        onDeleteClient(
                            {
                                isDeleting = false
                                showDeleteDialog = false
                                onBackClick()
                            },
                            { error ->
                                isDeleting = false
                                showDeleteDialog = false
                                scope.launch {
                                    snackbarHostState.showSnackbar(error)
                                }
                            }
                        )
                    },
                    enabled = !isDeleting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFFDC2626),
                        contentColor = Color.White
                    )
                ) {
                    if (isDeleting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Text("Delete")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showDeleteDialog = false },
                    enabled = !isDeleting
                ) {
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
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "CLIENT PROFILE",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1F2937)
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF1F2937)
                        )
                    }
                },
                actions = {
                    if (currentProfile != null) {
                        IconButton(
                            onClick = {
                                editName = currentProfile.summary.companyName
                                editPhone = currentProfile.summary.phone
                                editEmail = currentProfile.summary.email
                                showEditSheet = true
                            }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit Client",
                                tint = Color(0xFF1F2937)
                            )
                        }
                        IconButton(onClick = { showDeleteDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = "Delete Client",
                                tint = Color(0xFFDC2626)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFFF8F9FB)
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (uiState) {
                is ClientProfileUiState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Color(0xFF1F2937))
                    }
                }
                is ClientProfileUiState.Error -> {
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
                is ClientProfileUiState.Success -> {
                    ClientProfileContent(
                        profile = uiState.profile,
                        onInvoiceClick = onInvoiceClick,
                        onAddInvoiceForClient = onAddInvoiceForClient
                    )
                }
            }
        }
    }
}

@Composable
private fun ClientProfileContent(
    profile: ClientProfile,
    onInvoiceClick: (String) -> Unit,
    onAddInvoiceForClient: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            ClientSummaryCard(
                summary = profile.summary,
                onAddInvoiceForClient = onAddInvoiceForClient
            )
        }

        item {
            PaymentHistorySection(
                paymentHistory = profile.paymentHistory,
                onInvoiceClick = onInvoiceClick
            )
        }

        item {
            CommunicationHistorySection(
                communicationHistory = profile.communicationHistory
            )
        }
    }
}

@Composable
private fun ClientSummaryCard(
    summary: ClientSummary,
    onAddInvoiceForClient: (String) -> Unit
) {
    val context = LocalContext.current
    val outstandingColor = if (summary.outstandingAmount > 0.0) Color(0xFFDC2626) else Color(0xFF15803D)
    val hasPhone = summary.phone.isNotBlank()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp)),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Column(
            modifier = Modifier
                .padding(20.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = summary.companyName,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF111827)
            )
            if (hasPhone) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Phone: ${summary.phone}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF1F2937)
                )
            }
            if (summary.email.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "Email: ${summary.email}",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF1F2937)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color(0xFFE5E7EB))
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Total Invoices",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF374151)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = summary.totalInvoicesCount.toString(),
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111827)
                    )
                }

                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .fillMaxHeight()
                        .background(Color(0xFFD1D5DB))
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "Outstanding",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Normal,
                        color = Color(0xFF374151)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = summary.formattedOutstandingAmount,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = outstandingColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = Color(0xFFE5E7EB))
            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val cleanPhone = summary.phone.filter { it.isDigit() }
                        if (cleanPhone.isNotBlank()) {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$cleanPhone"))
                            context.startActivity(intent)
                        }
                    },
                    enabled = hasPhone,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (hasPhone) Color(0xFF25D366) else Color(0xFFE5E7EB)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF15803D),
                        disabledContentColor = Color(0xFF9CA3AF)
                    ),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Message,
                        contentDescription = "WhatsApp",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("WhatsApp", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                OutlinedButton(
                    onClick = {
                        val cleanPhone = summary.phone.filter { it.isDigit() || it == '+' }
                        if (cleanPhone.isNotBlank()) {
                            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleanPhone"))
                            context.startActivity(intent)
                        }
                    },
                    enabled = hasPhone,
                    modifier = Modifier
                        .weight(1f)
                        .height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, if (hasPhone) Color(0xFF1E1B4B) else Color(0xFFE5E7EB)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF1E1B4B),
                        disabledContentColor = Color(0xFF9CA3AF)
                    ),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Call,
                        contentDescription = "Call",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Call", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }

                Button(
                    onClick = { onAddInvoiceForClient(summary.clientId) },
                    modifier = Modifier
                        .weight(1.1f)
                        .height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF1E1B4B),
                        contentColor = Color.White
                    ),
                    contentPadding = PaddingValues(horizontal = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "New Invoice",
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("New Invoice", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun PaymentHistorySection(
    paymentHistory: List<ClientPaymentHistoryItem>,
    onInvoiceClick: (String) -> Unit
) {
    Column {
        Text(
            text = "Payment History",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF111827),
            modifier = Modifier.padding(bottom = 10.dp)
        )

        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp)),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column {
                paymentHistory.forEachIndexed { index, item ->
                    PaymentHistoryRowItem(
                        item = item,
                        onClick = { onInvoiceClick(item.invoiceId) }
                    )
                    if (index < paymentHistory.size - 1) {
                        HorizontalDivider(color = Color(0xFFE5E7EB))
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentHistoryRowItem(
    item: ClientPaymentHistoryItem,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = item.invoiceNumber,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF111827)
            )
            if (item.formattedDate.isNotBlank()) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = item.formattedDate,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF4B5563)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.End
        ) {
            StatusBadgePill(status = item.status)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = item.formattedAmount,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF111827)
            )
        }
    }
}

@Composable
private fun StatusBadgePill(
    status: InvoiceStatus
) {
    val (containerColor, textColor, icon) = when (status) {
        InvoiceStatus.PAID -> Triple(Color(0xFFDCFCE7), Color(0xFF166534), Icons.Rounded.CheckCircle)
        InvoiceStatus.OVERDUE -> Triple(Color(0xFFFEE2E2), Color(0xFF991B1B), Icons.Rounded.Error)
        InvoiceStatus.DUE_SOON -> Triple(Color(0xFFFEF3C7), Color(0xFF92400E), Icons.Rounded.Schedule)
        InvoiceStatus.UNPAID -> Triple(Color(0xFFF3F4F6), Color(0xFF4B5563), Icons.Rounded.Info)
    }

    val badgeLabel = when (status) {
        InvoiceStatus.PAID -> "PAID"
        InvoiceStatus.OVERDUE -> "OVERDUE"
        InvoiceStatus.DUE_SOON -> "DUE SOON"
        InvoiceStatus.UNPAID -> "UNPAID"
    }

    Surface(
        shape = CircleShape,
        color = containerColor
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
        ) {
            Text(
                text = badgeLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = textColor
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = icon,
                contentDescription = badgeLabel,
                tint = textColor,
                modifier = Modifier.size(14.dp)
            )
        }
    }
}

@Composable
private fun CommunicationHistorySection(
    communicationHistory: List<CommunicationEvent>
) {
    Column {
        Text(
            text = "Communication History",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF111827),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        Column(
            modifier = Modifier.padding(start = 12.dp)
        ) {
            communicationHistory.forEachIndexed { index, event ->
                val isLast = index == communicationHistory.size - 1
                TimelineItemRow(
                    event = event,
                    isLast = isLast
                )
            }
        }
    }
}

@Composable
private fun TimelineItemRow(
    event: CommunicationEvent,
    isLast: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.width(16.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF9CA3AF))
            )
            if (!isLast) {
                Box(
                    modifier = Modifier
                        .width(2.dp)
                        .height(36.dp)
                        .background(Color(0xFF9CA3AF))
                )
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(
            modifier = Modifier.padding(bottom = if (isLast) 0.dp else 16.dp)
        ) {
            Text(
                text = event.title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF111827)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = event.formattedDate,
                fontSize = 13.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF4B5563)
            )
        }
    }
}

// ==========================================
// PREVIEWS
// ==========================================

private val sampleClientProfile = ClientProfile(
    summary = ClientSummary(
        clientId = "client_abc",
        companyName = "ABC Studio",
        email = "john@example.com",
        totalInvoicesCount = 12,
        formattedOutstandingAmount = "₹2,400",
        phone = "+15550199",
        outstandingAmount = 2400.0
    ),
    paymentHistory = listOf(
        ClientPaymentHistoryItem(
            invoiceId = "101",
            invoiceNumber = "Invoice #101",
            formattedDate = "Oct 10, 2026",
            formattedAmount = "₹2,400",
            status = InvoiceStatus.PAID
        ),
        ClientPaymentHistoryItem(
            invoiceId = "102",
            invoiceNumber = "Invoice #102",
            formattedDate = "Oct 14, 2026",
            formattedAmount = "₹2,400",
            status = InvoiceStatus.PAID
        ),
        ClientPaymentHistoryItem(
            invoiceId = "103",
            invoiceNumber = "Invoice #103",
            formattedDate = "Oct 28, 2026",
            formattedAmount = "₹2,400",
            status = InvoiceStatus.OVERDUE
        )
    ),
    communicationHistory = listOf(
        CommunicationEvent(
            eventId = "evt_1",
            title = "First reminder sent · #101",
            formattedDate = "Oct 10, 2026"
        ),
        CommunicationEvent(
            eventId = "evt_2",
            title = "Second reminder sent · #102",
            formattedDate = "Oct 17, 2026"
        ),
        CommunicationEvent(
            eventId = "evt_3",
            title = "Client replied · #103",
            formattedDate = "Oct 18, 2026"
        )
    )
)

@Preview(name = "Client Profile Success State", showBackground = true)
@Composable
fun ClientProfileSuccessPreview() {
    ClientProfileScreen(
        uiState = ClientProfileUiState.Success(sampleClientProfile)
    )
}
