package com.businesspilot.feature.invoices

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.businesspilot.domain.model.InvoiceFilter
import com.businesspilot.domain.model.InvoiceListItem
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.util.CurrencyFormatter

@Composable
fun InvoicesRoute(
    viewModel: InvoicesViewModel,
    snackbarMessage: String? = null,
    onInvoiceClick: (String) -> Unit = {},
    onAddInvoiceClick: () -> Unit = {},
    onNavTabSelected: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    InvoicesScreen(
        uiState = uiState,
        snackbarMessage = snackbarMessage,
        onInvoiceClick = onInvoiceClick,
        onAddInvoiceClick = onAddInvoiceClick,
        onFilterSelected = viewModel::onFilterSelected,
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onClearFilters = viewModel::clearFilters,
        onNavTabSelected = onNavTabSelected
    )
}

@Composable
fun InvoicesScreen(
    uiState: InvoicesUiState,
    snackbarMessage: String? = null,
    onInvoiceClick: (String) -> Unit = {},
    onAddInvoiceClick: () -> Unit = {},
    onFilterSelected: (InvoiceFilter) -> Unit = {},
    onSearchQueryChanged: (String) -> Unit = {},
    onClearFilters: () -> Unit = {},
    onNavTabSelected: (String) -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf("Invoices") }
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }

    androidx.compose.runtime.LaunchedEffect(snackbarMessage) {
        if (!snackbarMessage.isNullOrBlank()) {
            snackbarHostState.showSnackbar(snackbarMessage)
        }
    }

    val currentFilter = when (uiState) {
        is InvoicesUiState.Success -> uiState.selectedFilter
        is InvoicesUiState.EmptyFilterResult -> uiState.selectedFilter
        else -> InvoiceFilter.ALL
    }

    val currentQuery = when (uiState) {
        is InvoicesUiState.Success -> uiState.searchQuery
        is InvoicesUiState.EmptyFilterResult -> uiState.searchQuery
        else -> ""
    }

    Scaffold(
        containerColor = Color(0xFFF8F9FB),
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState) },
        bottomBar = {
            InvoicesNavigationBar(
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    selectedTab = tab
                    onNavTabSelected(tab)
                }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onAddInvoiceClick,
                containerColor = Color(0xFF1E1B4B),
                contentColor = Color.White,
                icon = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "New Invoice",
                        tint = Color.White
                    )
                },
                text = {
                    Text(
                        text = "New Invoice",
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
            HeaderAndSearchSection(
                searchQuery = currentQuery,
                onSearchQueryChanged = onSearchQueryChanged,
                selectedFilter = currentFilter,
                onFilterSelected = onFilterSelected
            )

            Spacer(modifier = Modifier.height(12.dp))

            Box(modifier = Modifier.fillMaxSize()) {
                when (uiState) {
                    is InvoicesUiState.Loading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = Color(0xFF111827))
                        }
                    }
                    is InvoicesUiState.Error -> {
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
                    is InvoicesUiState.EmptyFilterResult -> {
                        EmptyFilterResultState(
                            selectedFilter = uiState.selectedFilter,
                            searchQuery = uiState.searchQuery,
                            onClearFilters = onClearFilters
                        )
                    }
                    is InvoicesUiState.Success -> {
                        InvoicesList(
                            invoices = uiState.invoices,
                            onInvoiceClick = onInvoiceClick
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeaderAndSearchSection(
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    selectedFilter: InvoiceFilter,
    onFilterSelected: (InvoiceFilter) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Invoices",
            fontSize = 28.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF111827)
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChanged,
            placeholder = {
                Text(
                    text = "Search invoices...",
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

        Spacer(modifier = Modifier.height(12.dp))

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(InvoiceFilter.entries.toTypedArray()) { filter ->
                val isSelected = filter == selectedFilter
                val backgroundColor = if (isSelected) Color(0xFF1F2937) else Color.White
                val textColor = if (isSelected) Color.White else Color(0xFF1F2937)
                val borderModifier = if (!isSelected) {
                    Modifier.border(1.dp, Color(0xFF9CA3AF), CircleShape)
                } else {
                    Modifier
                }

                Surface(
                    modifier = Modifier
                        .then(borderModifier)
                        .clip(CircleShape)
                        .clickable { onFilterSelected(filter) },
                    shape = CircleShape,
                    color = backgroundColor
                ) {
                    Text(
                        text = filter.displayName,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = textColor,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun InvoicesList(
    invoices: List<InvoiceListItem>,
    onInvoiceClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(invoices, key = { it.invoiceId }) { item ->
            InvoiceItemCard(
                item = item,
                onClick = { onInvoiceClick(item.invoiceId) }
            )
        }
    }
}

@Composable
private fun InvoiceItemCard(
    item: InvoiceListItem,
    onClick: () -> Unit
) {
    val cleanNum = item.invoiceNumber.removePrefix("Invoice #").removePrefix("Invoice#").removePrefix("#").trim()
    val subtitleNumber = "Invoice #$cleanNum"
    val primaryTitle = item.clientName.trim().ifEmpty { subtitleNumber }
    val formattedAmount = CurrencyFormatter.formatCurrencyString(item.formattedAmount)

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
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 8.dp)
            ) {
                Text(
                    text = primaryTitle,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitleNumber,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF6B7280)
                )
            }

            Column(
                horizontalAlignment = Alignment.End
            ) {
                Text(
                    text = formattedAmount,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF111827)
                )
                Spacer(modifier = Modifier.height(6.dp))
                StatusPill(
                    status = item.status,
                    badgeText = item.statusBadgeText
                )
            }
        }
    }
}

@Composable
private fun StatusPill(
    status: InvoiceStatus,
    badgeText: String
) {
    val (containerColor, textColor) = when {
        status == InvoiceStatus.PAID -> Pair(Color(0xFFDCFCE7), Color(0xFF15803D))
        status == InvoiceStatus.OVERDUE || badgeText.contains("Overdue", ignoreCase = true) -> Pair(Color(0xFFFEE2E2), Color(0xFFDC2626))
        badgeText.contains("Today", ignoreCase = true) || badgeText.contains("Tomorrow", ignoreCase = true) -> Pair(Color(0xFFFEF3C7), Color(0xFFB45309))
        else -> Pair(Color(0xFFF1F5F9), Color(0xFF475569))
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = containerColor,
        shadowElevation = 0.dp,
        tonalElevation = 0.dp
    ) {
        Text(
            text = badgeText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun EmptyFilterResultState(
    selectedFilter: InvoiceFilter,
    searchQuery: String,
    onClearFilters: () -> Unit
) {
    val trimmedQuery = searchQuery.trim()
    val titleText = when {
        trimmedQuery.isNotBlank() -> "No invoices match your search"
        selectedFilter == InvoiceFilter.OVERDUE -> "No overdue invoices"
        selectedFilter == InvoiceFilter.DUE_SOON -> "No upcoming invoices"
        selectedFilter == InvoiceFilter.PAID -> "No paid invoices"
        else -> "No invoices found"
    }

    val subtitleText = when {
        trimmedQuery.isNotBlank() -> "No results for \"$trimmedQuery\". Try searching with a different client name or invoice number."
        selectedFilter != InvoiceFilter.ALL -> "There are no ${selectedFilter.displayName.lowercase()} invoices right now."
        else -> "Try adjusting your search query or selected filter."
    }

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
                imageVector = Icons.Default.Receipt,
                contentDescription = titleText,
                tint = Color(0xFF9CA3AF),
                modifier = Modifier.size(48.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = titleText,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111827)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = subtitleText,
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
                Text("Clear filters")
            }
        }
    }
}

@Composable
private fun InvoicesNavigationBar(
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

// ==========================================
// PREVIEWS
// ==========================================

private val sampleInvoices = listOf(
    InvoiceListItem(
        invoiceId = "104",
        invoiceNumber = "Invoice #104",
        clientId = "client_abc",
        clientName = "ABC Studio",
        formattedAmount = "₹1200",
        status = InvoiceStatus.OVERDUE,
        statusBadgeText = "12d Overdue"
    ),
    InvoiceListItem(
        invoiceId = "108",
        invoiceNumber = "Invoice #108",
        clientId = "client_pixel",
        clientName = "Pixel Labs",
        formattedAmount = "₹800",
        status = InvoiceStatus.DUE_SOON,
        statusBadgeText = "Due Tomorrow"
    ),
    InvoiceListItem(
        invoiceId = "109",
        invoiceNumber = "Invoice #109",
        clientId = "client_nova",
        clientName = "Nova Media",
        formattedAmount = "₹500",
        status = InvoiceStatus.OVERDUE,
        statusBadgeText = "5d Overdue"
    ),
    InvoiceListItem(
        invoiceId = "102",
        invoiceNumber = "Invoice #102",
        clientId = "client_abc",
        clientName = "ABC Studio",
        formattedAmount = "₹2400",
        status = InvoiceStatus.PAID,
        statusBadgeText = "Paid"
    ),
    InvoiceListItem(
        invoiceId = "110",
        invoiceNumber = "Invoice #110",
        clientId = "client_craft",
        clientName = "Craft Co",
        formattedAmount = "₹1650",
        status = InvoiceStatus.UNPAID,
        statusBadgeText = "Unpaid"
    )
)

@Preview(name = "Invoices List Success - All Filters", showBackground = true)
@Composable
fun InvoicesScreenSuccessPreview() {
    InvoicesScreen(
        uiState = InvoicesUiState.Success(
            invoices = sampleInvoices,
            selectedFilter = InvoiceFilter.ALL,
            searchQuery = ""
        )
    )
}

@Preview(name = "Invoices List Empty Filtered Result", showBackground = true)
@Composable
fun InvoicesScreenEmptyFilterPreview() {
    InvoicesScreen(
        uiState = InvoicesUiState.EmptyFilterResult(
            selectedFilter = InvoiceFilter.PAID,
            searchQuery = "NonExistentClient"
        )
    )
}
