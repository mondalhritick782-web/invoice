package com.businesspilot.feature.clients

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PermContactCalendar
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.businesspilot.domain.model.ClientSummary
import com.businesspilot.feature.invoices.util.rememberContactPickerLauncher
import kotlinx.coroutines.launch

@Composable
fun ClientsListRoute(
    viewModel: ClientsListViewModel,
    onClientClick: (String) -> Unit = {},
    onNavTabSelected: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ClientsListScreen(
        uiState = uiState,
        onClientClick = onClientClick,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onClearFilters = viewModel::clearFilters,
        onAddClient = viewModel::addClient,
        onNavTabSelected = onNavTabSelected
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientsListScreen(
    uiState: ClientsListUiState,
    onClientClick: (String) -> Unit = {},
    onSearchQueryChanged: (String) -> Unit = {},
    onClearFilters: () -> Unit = {},
    onAddClient: (String, String, String, () -> Unit, (String) -> Unit) -> Unit = { _, _, _, _, _ -> },
    onNavTabSelected: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf("Clients") }
    var showAddClientSheet by remember { mutableStateOf(false) }

    var clientName by remember { mutableStateOf("") }
    var clientPhone by remember { mutableStateOf("") }
    var clientEmail by remember { mutableStateOf("") }
    var isSaving by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val launchContactPicker = rememberContactPickerLauncher(
        onContactPicked = { pickedContact ->
            clientName = pickedContact.name
            clientPhone = pickedContact.phoneNumber
        },
        onError = { errorMsg ->
            scope.launch { snackbarHostState.showSnackbar(errorMsg) }
        }
    )

    val currentQuery = when (uiState) {
        is ClientsListUiState.Success -> uiState.searchQuery
        is ClientsListUiState.EmptyFilterResult -> uiState.searchQuery
        else -> ""
    }

    if (showAddClientSheet) {
        ModalBottomSheet(
            onDismissRequest = {
                showAddClientSheet = false
                clientName = ""
                clientPhone = ""
                clientEmail = ""
            },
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
                    text = "Add New Client",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827)
                )

                OutlinedButton(
                    onClick = { launchContactPicker() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color(0xFF1E1B4B)),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = Color(0xFF1E1B4B)
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PermContactCalendar,
                        contentDescription = "Import from Contacts",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Import from Contacts",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                OutlinedTextField(
                    value = clientName,
                    onValueChange = { clientName = it },
                    label = { Text("Company / Client Name *") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFF1E1B4B),
                        unfocusedBorderColor = Color(0xFFE5E7EB)
                    )
                )

                OutlinedTextField(
                    value = clientPhone,
                    onValueChange = { clientPhone = it },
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
                    onValueChange = { clientEmail = it },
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
                        onAddClient(
                            clientName,
                            clientPhone,
                            clientEmail,
                            {
                                isSaving = false
                                showAddClientSheet = false
                                clientName = ""
                                clientPhone = ""
                                clientEmail = ""
                                scope.launch {
                                    snackbarHostState.showSnackbar("Client added successfully")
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
                    enabled = !isSaving && clientName.isNotBlank(),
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
                            text = "Save Client",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    Scaffold(
        containerColor = Color(0xFFF8F9FB),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            ClientsNavigationBar(
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    selectedTab = tab
                    onNavTabSelected(tab)
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddClientSheet = true },
                containerColor = Color(0xFF1E1B4B),
                contentColor = Color.White,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add Client",
                        tint = Color.White
                    )
                },
                text = {
                    Text(
                        text = "Add Client",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = "Clients",
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = currentQuery,
                    onValueChange = onSearchQueryChanged,
                    placeholder = {
                        Text(
                            text = "Search clients...",
                            fontSize = 15.sp,
                            color = Color(0xFF6B7280)
                        )
                    },
                    trailingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = "Search",
                            tint = Color(0xFF4B5563)
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color.Transparent,
                        unfocusedBorderColor = Color.Transparent,
                        focusedContainerColor = Color(0xFFEFEFEF),
                        unfocusedContainerColor = Color(0xFFEFEFEF)
                    )
                )
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when (uiState) {
                    is ClientsListUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color(0xFF111827))
                        }
                    }
                    is ClientsListUiState.Error -> {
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
                    is ClientsListUiState.Empty -> {
                        EmptyClientsState(onAddClientClick = { showAddClientSheet = true })
                    }
                    is ClientsListUiState.EmptyFilterResult -> {
                        EmptySearchState(
                            searchQuery = uiState.searchQuery,
                            onClearFilters = onClearFilters
                        )
                    }
                    is ClientsListUiState.Success -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(start = 16.dp, top = 4.dp, end = 16.dp, bottom = 96.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(uiState.clients, key = { it.clientId }) { client ->
                                ClientItemCard(
                                    summary = client,
                                    onClick = { onClientClick(client.clientId) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClientItemCard(
    summary: ClientSummary,
    onClick: () -> Unit
) {
    val outstandingColor = if (summary.outstandingAmount > 0.0) Color(0xFFDC2626) else Color(0xFF15803D)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = summary.companyName,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827)
                )
                Spacer(modifier = Modifier.height(4.dp))
                if (summary.phone.isNotBlank()) {
                    Text(
                        text = "Phone: ${summary.phone}",
                        fontSize = 13.sp,
                        color = Color(0xFF374151)
                    )
                }
                if (summary.email.isNotBlank()) {
                    Text(
                        text = summary.email,
                        fontSize = 13.sp,
                        color = Color(0xFF6B7280)
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = summary.formattedOutstandingAmount,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = outstandingColor
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "${summary.totalInvoicesCount} invoices",
                    fontSize = 12.sp,
                    color = Color(0xFF6B7280)
                )
            }
        }
    }
}

@Composable
private fun EmptyClientsState(
    onAddClientClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.PersonAdd,
                contentDescription = "No clients",
                tint = Color(0xFF9CA3AF),
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No clients yet",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111827)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Tap + Add Client or import from your phone contacts to get started.",
                fontSize = 14.sp,
                color = Color(0xFF6B7280),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onAddClientClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1E1B4B),
                    contentColor = Color.White
                )
            ) {
                Text("Add Client")
            }
        }
    }
}

@Composable
private fun EmptySearchState(
    searchQuery: String,
    onClearFilters: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "No clients match search",
                tint = Color(0xFF9CA3AF),
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = "No clients match your search",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111827)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "No results for \"${searchQuery.trim()}\". Try searching with a different name, phone, or email.",
                fontSize = 14.sp,
                color = Color(0xFF6B7280),
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onClearFilters,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF111827),
                    contentColor = Color.White
                )
            ) {
                Text("Clear search")
            }
        }
    }
}

@Composable
private fun ClientsNavigationBar(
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

@Preview(name = "Clients List Preview", showBackground = true)
@Composable
fun ClientsListPreview() {
    ClientsListScreen(
        uiState = ClientsListUiState.Success(
            listOf(
                ClientSummary(clientId = "client_abc", companyName = "ABC Studio", email = "john@example.com", totalInvoicesCount = 12, formattedOutstandingAmount = "₹2,400", phone = "+15550199", outstandingAmount = 2400.0),
                ClientSummary(clientId = "client_pixel", companyName = "Pixel Labs", email = "sam@pixel.com", totalInvoicesCount = 5, formattedOutstandingAmount = "₹0", phone = "+15550198", outstandingAmount = 0.0)
            )
        )
    )
}
