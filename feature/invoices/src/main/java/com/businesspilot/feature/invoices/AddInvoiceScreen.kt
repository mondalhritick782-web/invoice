package com.businesspilot.feature.invoices

import android.content.Context
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
import androidx.compose.material.icons.rounded.PermContactCalendar
import com.businesspilot.feature.invoices.util.rememberContactPickerLauncher
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.businesspilot.domain.model.ClientSummary
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import com.businesspilot.domain.util.ReminderShareHelper
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun AddInvoiceRoute(
    viewModel: AddInvoiceViewModel,
    onBackClick: () -> Unit = {},
    onInvoiceAddedSuccess: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val userMessage = uiState.userMessage
    LaunchedEffect(userMessage) {
        if (!userMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(userMessage)
            viewModel.onUserMessageShown()
        }
    }

    AddInvoiceScreen(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onBackClick = onBackClick,
        onClientSelected = viewModel::onClientSelected,
        onContactPicked = viewModel::onContactPicked,
        onClientNameChanged = viewModel::onClientNameChanged,
        onClientPhoneChanged = viewModel::onClientPhoneChanged,
        onClientEmailChanged = viewModel::onClientEmailChanged,
        onInvoiceNumberChanged = viewModel::onInvoiceNumberChanged,
        onAmountChanged = viewModel::onAmountChanged,
        onDueDateSelected = viewModel::onDueDateSelected,
        onNotesChanged = viewModel::onNotesChanged,
        onSaveInvoiceClick = viewModel::saveInvoice,
        onSendWhatsApp = { phone, msg ->
            val sent = ReminderShareHelper.sendViaWhatsApp(context, phone, msg)
            if (!sent) {
                scope.launch { snackbarHostState.showSnackbar("Unable to open WhatsApp.") }
            }
        },
        onSendSms = { phone, msg ->
            val sent = ReminderShareHelper.sendViaSms(context, phone, msg)
            if (!sent) {
                scope.launch { snackbarHostState.showSnackbar("Unable to open Messages/SMS.") }
            }
        },
        onDoneSuccess = {
            uiState.createdInvoiceNumber?.let { onInvoiceAddedSuccess(it) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddInvoiceScreen(
    uiState: AddInvoiceUiState,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    onBackClick: () -> Unit = {},
    onClientSelected: (String) -> Unit = {},
    onContactPicked: (String, String) -> Unit = { _, _ -> },
    onClientNameChanged: (String) -> Unit = {},
    onClientPhoneChanged: (String) -> Unit = {},
    onClientEmailChanged: (String) -> Unit = {},
    onInvoiceNumberChanged: (String) -> Unit = {},
    onAmountChanged: (String) -> Unit = {},
    onDueDateSelected: (Long, String) -> Unit = { _, _ -> },
    onNotesChanged: (String) -> Unit = {},
    onSaveInvoiceClick: () -> Unit = {},
    onSendWhatsApp: (String?, String) -> Unit = { _, _ -> },
    onSendSms: (String?, String) -> Unit = { _, _ -> },
    onDoneSuccess: () -> Unit = {}
) {
    var showDatePicker by remember { mutableStateOf(false) }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = rememberCoroutineScope()

    val launchContactPicker = rememberContactPickerLauncher(
        onContactPicked = { pickedContact ->
            onContactPicked(pickedContact.name, pickedContact.phoneNumber)
        },
        onError = { errorMsg ->
            scope.launch { snackbarHostState.showSnackbar(errorMsg) }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState()
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            val date = Instant.ofEpochMilli(millis)
                                .atZone(ZoneId.systemDefault())
                                .toLocalDate()
                            val formatted = date.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
                            onDueDateSelected(millis, formatted)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("OK", fontWeight = FontWeight.SemiBold, color = Color(0xFF1E1B4B))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = Color(0xFF6B7280))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (uiState.isSavedSuccess) {
        val defaultClientName = if (uiState.isNewClient) {
            uiState.clientName.ifBlank { "Client" }
        } else {
            uiState.clients.find { it.clientId == uiState.selectedClientId }?.companyName ?: "Client"
        }
        val defaultClientPhone = if (uiState.isNewClient) {
            uiState.clientPhone
        } else {
            uiState.clients.find { it.clientId == uiState.selectedClientId }?.phone ?: ""
        }
        val createdNum = uiState.createdInvoiceNumber ?: uiState.invoiceNumber
        val defaultMessage = uiState.createdInvoiceMessage ?: run {
            val paymentBlock = if (uiState.userPaymentDetails.isNotBlank()) "\n\nPayment Details:\n${uiState.userPaymentDetails.trim()}" else ""
            "Hi $defaultClientName,\n\nA new invoice $createdNum for ${uiState.currencySymbol}${uiState.amountInput} has been created, due on ${uiState.dueDateFormatted}.$paymentBlock\n\nBest regards,\nYour Accounts Team"
        }

        ModalBottomSheet(
            onDismissRequest = onDoneSuccess,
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
                    text = "Invoice Created — Send to Client",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827)
                )

                Text(
                    text = defaultMessage,
                    fontSize = 14.sp,
                    color = Color(0xFF374151),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(12.dp))
                        .padding(14.dp)
                )

                Button(
                    onClick = { onSendWhatsApp(defaultClientPhone, defaultMessage) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF16A34A),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Send via WhatsApp",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Button(
                    onClick = { onSendSms(defaultClientPhone, defaultMessage) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2563EB),
                        contentColor = Color.White
                    )
                ) {
                    Text(
                        text = "Send via SMS / Messages",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedButton(
                    onClick = onDoneSuccess,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape
                ) {
                    Text(
                        text = "Done",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF111827)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFFF8F9FB),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "Add Invoice",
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
            Surface(
                color = Color(0xFFF8F9FB),
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = onSaveInvoiceClick,
                        enabled = !uiState.isSaving && uiState.isValid,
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
                                text = "Save Invoice",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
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
            ClientDetailsCard(
                clients = uiState.clients,
                selectedClientId = uiState.selectedClientId,
                isNewClient = uiState.isNewClient,
                clientName = uiState.clientName,
                clientPhone = uiState.clientPhone,
                clientEmail = uiState.clientEmail,
                clientNameError = uiState.clientNameError,
                clientEmailError = uiState.clientEmailError,
                onClientSelected = onClientSelected,
                onClientNameChanged = onClientNameChanged,
                onClientPhoneChanged = onClientPhoneChanged,
                onClientEmailChanged = onClientEmailChanged,
                onImportContactClick = launchContactPicker
            )

            InvoiceDetailsCard(
                invoiceNumber = uiState.invoiceNumber,
                amountInput = uiState.amountInput,
                currencySymbol = uiState.currencySymbol,
                dueDateFormatted = uiState.dueDateFormatted,
                notes = uiState.notes,
                invoiceNumberError = uiState.invoiceNumberError,
                amountError = uiState.amountError,
                dueDateError = uiState.dueDateError,
                onInvoiceNumberChanged = onInvoiceNumberChanged,
                onAmountChanged = onAmountChanged,
                onDueDateClick = { showDatePicker = true },
                onNotesChanged = onNotesChanged
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ClientDetailsCard(
    clients: List<ClientSummary>,
    selectedClientId: String?,
    isNewClient: Boolean,
    clientName: String,
    clientPhone: String,
    clientEmail: String,
    clientNameError: String?,
    clientEmailError: String?,
    onClientSelected: (String) -> Unit,
    onClientNameChanged: (String) -> Unit,
    onClientPhoneChanged: (String) -> Unit,
    onClientEmailChanged: (String) -> Unit,
    onImportContactClick: () -> Unit = {}
) {
    var expanded by remember { mutableStateOf(false) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CLIENT DETAILS",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF6B7280),
                    letterSpacing = 0.8.sp
                )

                TextButton(
                    onClick = onImportContactClick,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PermContactCalendar,
                        contentDescription = "From Contacts",
                        tint = Color(0xFF1E1B4B),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "From Contacts",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1E1B4B)
                    )
                }
            }

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                val selectedLabel = if (isNewClient) {
                    "+ New Client"
                } else {
                    clients.find { it.clientId == selectedClientId }?.companyName ?: "Select Client"
                }

                OutlinedTextField(
                    value = selectedLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Client") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier
                        .menuAnchor()
                        .fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF1E1B4B),
                        unfocusedBorderColor = Color(0xFFE5E7EB)
                    )
                )

                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    clients.forEach { client ->
                        DropdownMenuItem(
                            text = { Text(client.companyName) },
                            onClick = {
                                onClientSelected(client.clientId)
                                expanded = false
                            }
                        )
                    }
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "+ New Client",
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1E1B4B)
                            )
                        },
                        onClick = {
                            onClientSelected("NEW_CLIENT")
                            expanded = false
                        }
                    )
                }
            }

            if (!isNewClient) {
                val selectedClient = clients.find { it.clientId == selectedClientId }
                if (selectedClient != null && selectedClient.phone.isNotBlank()) {
                    Text(
                        text = "WhatsApp / Phone: ${selectedClient.phone}",
                        fontSize = 12.sp,
                        color = Color(0xFF4B5563),
                        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
                    )
                }
            }

            if (isNewClient) {
                OutlinedTextField(
                    value = clientName,
                    onValueChange = onClientNameChanged,
                    label = { Text("Company / Client Name *") },
                    isError = clientNameError != null,
                    supportingText = clientNameError?.let { { Text(it, color = Color(0xFFDC2626)) } },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF1E1B4B),
                        unfocusedBorderColor = Color(0xFFE5E7EB)
                    )
                )

                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = onClientPhoneChanged,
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
                    value = clientEmail,
                    onValueChange = onClientEmailChanged,
                    label = { Text("Email (Optional)") },
                    isError = clientEmailError != null,
                    supportingText = clientEmailError?.let { { Text(it, color = Color(0xFFDC2626)) } },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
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
}

@Composable
private fun InvoiceDetailsCard(
    invoiceNumber: String,
    amountInput: String,
    currencySymbol: String,
    dueDateFormatted: String,
    notes: String,
    invoiceNumberError: String?,
    amountError: String?,
    dueDateError: String?,
    onInvoiceNumberChanged: (String) -> Unit,
    onAmountChanged: (String) -> Unit,
    onDueDateClick: () -> Unit,
    onNotesChanged: (String) -> Unit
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
                text = "INVOICE DETAILS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6B7280),
                letterSpacing = 0.8.sp
            )

            OutlinedTextField(
                value = invoiceNumber,
                onValueChange = onInvoiceNumberChanged,
                label = { Text("Invoice Number *") },
                isError = invoiceNumberError != null,
                supportingText = invoiceNumberError?.let { { Text(it, color = Color(0xFFDC2626)) } },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF1E1B4B),
                    unfocusedBorderColor = Color(0xFFE5E7EB)
                )
            )

            OutlinedTextField(
                value = amountInput,
                onValueChange = onAmountChanged,
                label = { Text("Amount ($currencySymbol) *") },
                isError = amountError != null,
                supportingText = amountError?.let { { Text(it, color = Color(0xFFDC2626)) } },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF1E1B4B),
                    unfocusedBorderColor = Color(0xFFE5E7EB)
                )
            )

            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = dueDateFormatted.ifEmpty { "Select Due Date" },
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Due Date *") },
                    isError = dueDateError != null,
                    supportingText = dueDateError?.let { { Text(it, color = Color(0xFFDC2626)) } },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CalendarToday,
                            contentDescription = "Calendar",
                            tint = Color(0xFF4B5563)
                        )
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF1E1B4B),
                        unfocusedBorderColor = Color(0xFFE5E7EB)
                    )
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable { onDueDateClick() }
                )
            }

            OutlinedTextField(
                value = notes,
                onValueChange = onNotesChanged,
                label = { Text("Notes (Optional)") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp),
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF1E1B4B),
                    unfocusedBorderColor = Color(0xFFE5E7EB)
                )
            )
        }
    }
}
