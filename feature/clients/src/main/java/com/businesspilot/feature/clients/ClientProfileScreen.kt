package com.businesspilot.feature.clients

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Error
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.businesspilot.domain.model.ClientPaymentHistoryItem
import com.businesspilot.domain.model.ClientProfile
import com.businesspilot.domain.model.ClientSummary
import com.businesspilot.domain.model.CommunicationEvent
import com.businesspilot.domain.model.InvoiceStatus

@Composable
fun ClientProfileRoute(
    viewModel: ClientProfileViewModel,
    onBackClick: () -> Unit = {},
    onInvoiceClick: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ClientProfileScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onInvoiceClick = onInvoiceClick
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClientProfileScreen(
    uiState: ClientProfileUiState,
    onBackClick: () -> Unit = {},
    onInvoiceClick: (String) -> Unit = {}
) {
    Scaffold(
        containerColor = Color(0xFFF8F9FB),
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
                        onInvoiceClick = onInvoiceClick
                    )
                }
            }
        }
    }
}

@Composable
private fun ClientProfileContent(
    profile: ClientProfile,
    onInvoiceClick: (String) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            ClientSummaryCard(summary = profile.summary)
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
    summary: ClientSummary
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
                .padding(20.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = summary.companyName,
                fontSize = 24.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF111827)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Contact Person: ${summary.contactPerson}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF1F2937)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = "Email: ${summary.email}",
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF1F2937)
            )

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
                        color = Color(0xFF991B1B)
                    )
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
        contactPerson = "John",
        email = "john@example.com",
        totalInvoicesCount = 12,
        formattedOutstandingAmount = "$2,400"
    ),
    paymentHistory = listOf(
        ClientPaymentHistoryItem(
            invoiceId = "101",
            invoiceNumber = "Invoice #101",
            formattedDate = "Oct 10, 2026",
            formattedAmount = "$2,400",
            status = InvoiceStatus.PAID
        ),
        ClientPaymentHistoryItem(
            invoiceId = "102",
            invoiceNumber = "Invoice #102",
            formattedDate = "Oct 14, 2026",
            formattedAmount = "$2,400",
            status = InvoiceStatus.PAID
        ),
        ClientPaymentHistoryItem(
            invoiceId = "103",
            invoiceNumber = "Invoice #103",
            formattedDate = "Oct 28, 2026",
            formattedAmount = "$2,400",
            status = InvoiceStatus.OVERDUE
        )
    ),
    communicationHistory = listOf(
        CommunicationEvent(
            eventId = "evt_1",
            title = "First reminder sent",
            formattedDate = "Oct 10, 2026"
        ),
        CommunicationEvent(
            eventId = "evt_2",
            title = "Second reminder sent",
            formattedDate = "Oct 17, 2026"
        ),
        CommunicationEvent(
            eventId = "evt_3",
            title = "Client replied",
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
