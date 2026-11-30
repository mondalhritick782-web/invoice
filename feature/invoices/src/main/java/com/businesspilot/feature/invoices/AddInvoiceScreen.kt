package com.businesspilot.feature.invoices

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.CalendarToday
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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.businesspilot.domain.model.ClientSummary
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

    LaunchedEffect(uiState.isSavedSuccess) {
        if (uiState.isSavedSuccess && uiState.createdInvoiceNumber != null) {
            onInvoiceAddedSuccess(uiState.createdInvoiceNumber!!)
        }
    }

    AddInvoiceScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onClientSelected = viewModel::onClientSelected,
        onClientNameChanged = viewModel::onClientNameChanged,
        onClientContactNameChanged = viewModel::onClientContactNameChanged,
        onClientEmailChanged = viewModel::onClientEmailChanged,
        onInvoiceNumberChanged = viewModel::onInvoiceNumberChanged,
        onAmountChanged = viewModel::onAmountChanged,
        onDueDateSelected = viewModel::onDueDateSelected,
        onNotesChanged = viewModel::onNotesChanged,
        onSaveInvoiceClick = viewModel::saveInvoice
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddInvoiceScreen(
    uiState: AddInvoiceUiState,
    onBackClick: () -> Unit = {},
    onClientSelected: (String) -> Unit = {},
    onClientNameChanged: (String) -> Unit = {},
    onClientContactNameChanged: (String) -> Unit = {},
    onClientEmailChanged: (String) -> Unit = {},
    onInvoiceNumberChanged: (String) -> Unit = {},
    onAmountChanged: (String) -> Unit = {},
    onDueDateSelected: (Long, String) -> Unit = { _, _ -> },
    onNotesChanged: (String) -> Unit = {},
    onSaveInvoiceClick: () -> Unit = {}
) {
    var showDatePicker by remember { mutableStateOf(false) }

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

    Scaffold(
        containerColor = Color(0xFFF8F9FB),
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
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ClientDetailsCard(
                clients = uiState.clients,
                selectedClientId = uiState.selectedClientId,
                isNewClient = uiState.isNewClient,
                clientName = uiState.clientName,
                clientContactName = uiState.clientContactName,
                clientEmail = uiState.clientEmail,
                clientNameError = uiState.clientNameError,
                clientEmailError = uiState.clientEmailError,
                onClientSelected = onClientSelected,
                onClientNameChanged = onClientNameChanged,
                onClientContactNameChanged = onClientContactNameChanged,
                onClientEmailChanged = onClientEmailChanged
            )

            InvoiceDetailsCard(
                invoiceNumber = uiState.invoiceNumber,
                amountInput = uiState.amountInput,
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
    clientContactName: String,
    clientEmail: String,
    clientNameError: String?,
    clientEmailError: String?,
    onClientSelected: (String) -> Unit,
    onClientNameChanged: (String) -> Unit,
    onClientContactNameChanged: (String) -> Unit,
    onClientEmailChanged: (String) -> Unit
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
            Text(
                text = "CLIENT DETAILS",
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF6B7280),
                letterSpacing = 0.8.sp
            )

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
                    value = clientContactName,
                    onValueChange = onClientContactNameChanged,
                    label = { Text("Contact Person") },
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
                    label = { Text("Client Email *") },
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
                label = { Text("Amount ($) *") },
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

// ==========================================
// PREVIEWS
// ==========================================

private val sampleClients = listOf(
    ClientSummary("client_abc", "ABC Studio", "John", "john@example.com", 12, "$2,400"),
    ClientSummary("client_pixel", "Pixel Labs", "Sam", "sam@pixel.com", 5, "$800")
)

@Preview(name = "Add Invoice - Existing Client Form", showBackground = true)
@Composable
fun AddInvoiceExistingClientPreview() {
    AddInvoiceScreen(
        uiState = AddInvoiceUiState(
            clients = sampleClients,
            selectedClientId = "client_abc",
            isNewClient = false,
            invoiceNumber = "#111",
            amountInput = "1200",
            dueDateFormatted = "15 Dec 2026"
        )
    )
}

@Preview(name = "Add Invoice - New Client Form", showBackground = true)
@Composable
fun AddInvoiceNewClientPreview() {
    AddInvoiceScreen(
        uiState = AddInvoiceUiState(
            clients = sampleClients,
            selectedClientId = "NEW_CLIENT",
            isNewClient = true,
            clientName = "Acme Corp",
            clientContactName = "Jane Doe",
            clientEmail = "jane@acme.com",
            invoiceNumber = "#112",
            amountInput = "3500",
            dueDateFormatted = "20 Dec 2026"
        )
    )
}
