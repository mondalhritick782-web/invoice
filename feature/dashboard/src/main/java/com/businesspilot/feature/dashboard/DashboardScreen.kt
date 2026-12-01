package com.businesspilot.feature.dashboard

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarDefaults
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.businesspilot.domain.model.DashboardSummary
import com.businesspilot.domain.model.InvoiceStatus
import com.businesspilot.domain.model.PaymentActivity
import kotlinx.coroutines.launch
import java.time.LocalTime

@Composable
fun DashboardRoute(
    viewModel: DashboardViewModel,
    onProfileClick: () -> Unit = {},
    onAddInvoiceClick: () -> Unit = {},
    onFilterInvoicesClick: (InvoiceStatus) -> Unit = {},
    onInvoiceClick: (String) -> Unit = {},
    onReviewRemindersClick: (String?) -> Unit = {},
    onNavTabSelected: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreen(
        uiState = uiState,
        onProfileClick = onProfileClick,
        onAddInvoiceClick = onAddInvoiceClick,
        onFilterInvoicesClick = onFilterInvoicesClick,
        onInvoiceClick = onInvoiceClick,
        onReviewRemindersClick = onReviewRemindersClick,
        onMarkAsPaidClick = { invoiceId, isPaid -> viewModel.markAsPaid(invoiceId, isPaid) },
        onNavTabSelected = onNavTabSelected
    )
}

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onProfileClick: () -> Unit = {},
    onAddInvoiceClick: () -> Unit = {},
    onFilterInvoicesClick: (InvoiceStatus) -> Unit = {},
    onInvoiceClick: (String) -> Unit = {},
    onReviewRemindersClick: (String?) -> Unit = {},
    onMarkAsPaidClick: (String, Boolean) -> Unit = { _, _ -> },
    onNavTabSelected: (String) -> Unit = {},
    onRetryClick: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf("Home") }
    val snackbarHostState = remember { androidx.compose.material3.SnackbarHostState() }
    val scope = rememberCoroutineScope()

    Scaffold(
        containerColor = Color(0xFFF8F9FB),
        snackbarHost = { androidx.compose.material3.SnackbarHost(snackbarHostState) },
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
        },
        bottomBar = {
            DashboardNavigationBar(
                selectedTab = selectedTab,
                onTabSelected = { tab ->
                    selectedTab = tab
                    onNavTabSelected(tab)
                }
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (uiState) {
                is DashboardUiState.Loading -> {
                    DashboardLoadingState()
                }
                is DashboardUiState.Error -> {
                    DashboardErrorState(
                        message = uiState.message,
                        onRetryClick = onRetryClick
                    )
                }
                is DashboardUiState.Empty -> {
                    DashboardEmptyState(
                        onProfileClick = onProfileClick,
                        onAddInvoiceClick = onAddInvoiceClick
                    )
                }
                is DashboardUiState.Success -> {
                    DashboardContent(
                        summary = uiState.summary,
                        onProfileClick = onProfileClick,
                        onFilterInvoicesClick = onFilterInvoicesClick,
                        onInvoiceClick = onInvoiceClick,
                        onReviewRemindersClick = onReviewRemindersClick,
                        onNavTabSelected = onNavTabSelected,
                        onMarkAsPaidClick = { invoiceId ->
                            onMarkAsPaidClick(invoiceId, true)
                            scope.launch {
                                val result = snackbarHostState.showSnackbar(
                                    message = "Invoice marked as paid",
                                    actionLabel = "Undo"
                                )
                                if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                    onMarkAsPaidClick(invoiceId, false)
                                }
                            }
                        }
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardContent(
    summary: DashboardSummary,
    onProfileClick: () -> Unit,
    onFilterInvoicesClick: (InvoiceStatus) -> Unit,
    onInvoiceClick: (String) -> Unit,
    onReviewRemindersClick: (String?) -> Unit,
    onNavTabSelected: (String) -> Unit,
    onMarkAsPaidClick: ((String) -> Unit)? = null
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TopHeaderRow(
                businessName = summary.businessName,
                onProfileClick = onProfileClick
            )
        }

        item {
            HeroSummaryCard(
                outstandingAmount = summary.outstandingAmount,
                unpaidCount = summary.unpaidCount
            )
        }

        item {
            StatusMetricRow(
                overdueAmount = summary.overdueAmount,
                overdueCount = summary.overdueCount,
                dueSoonAmount = summary.dueSoonAmount,
                dueSoonCount = summary.dueSoonCount,
                paidAmount = summary.paidAmount,
                paidCount = summary.paidCount,
                onFilterInvoicesClick = onFilterInvoicesClick
            )
        }

        if (summary.overdueCount > 0 && summary.oldestOverdueInvoiceId != null) {
            item {
                ActionNeededBanner(
                    overdueCount = summary.overdueCount,
                    oldestOverdueInvoiceId = summary.oldestOverdueInvoiceId,
                    onChaseNowClick = onReviewRemindersClick
                )
            }
        }

        item {
            PaymentActivitySection(
                activities = summary.activities,
                overdueCount = summary.overdueCount,
                onInvoiceClick = onInvoiceClick,
                onViewAllClick = { onNavTabSelected("Invoices") },
                onMarkAsPaidClick = onMarkAsPaidClick
            )
        }
    }
}

@Composable
fun TopHeaderRow(
    businessName: String,
    onProfileClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = getGreetingText(),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = Color(0xFF6B7280),
                letterSpacing = 0.5.sp
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = businessName.ifBlank { "Your Payment Overview" },
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111827)
            )
        }

        Surface(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .clickable { onProfileClick() },
            shape = CircleShape,
            color = Color(0xFF111827)
        ) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.fillMaxSize()
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "User Profile",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun HeroSummaryCard(
    outstandingAmount: String,
    unpaidCount: Int
) {
    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFE8ECF2),
            Color(0xFFF4F6F9)
        ),
        start = Offset.Zero,
        end = Offset(1000f, 1000f)
    )

    val subtitleText = when (unpaidCount) {
        0 -> "All caught up!"
        1 -> "1 unpaid invoice"
        else -> "$unpaidCount unpaid invoices"
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent)
    ) {
        Box(
            modifier = Modifier
                .background(gradientBrush)
                .padding(20.dp)
                .fillMaxWidth()
        ) {
            Column {
                Text(
                    text = "TO COLLECT",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF6B7280),
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = outstandingAmount,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = subtitleText,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF4B5563)
                )
            }
        }
    }
}

@Composable
fun StatusMetricRow(
    overdueAmount: String,
    overdueCount: Int,
    dueSoonAmount: String,
    dueSoonCount: Int,
    paidAmount: String,
    paidCount: Int,
    onFilterInvoicesClick: (InvoiceStatus) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        MetricCard(
            modifier = Modifier.weight(1f),
            label = "Overdue",
            amount = overdueAmount,
            countText = "$overdueCount ${if (overdueCount == 1) "invoice" else "invoices"}",
            containerColor = Color(0xFFFDE8E8),
            contentColor = Color(0xFF991B1B),
            onClick = { onFilterInvoicesClick(InvoiceStatus.OVERDUE) }
        )

        MetricCard(
            modifier = Modifier.weight(1f),
            label = "Upcoming",
            amount = dueSoonAmount,
            countText = "$dueSoonCount ${if (dueSoonCount == 1) "invoice" else "invoices"}",
            containerColor = Color(0xFFFEF3C7),
            contentColor = Color(0xFF92400E),
            onClick = { onFilterInvoicesClick(InvoiceStatus.DUE_SOON) }
        )

        MetricCard(
            modifier = Modifier.weight(1f),
            label = "Paid",
            amount = paidAmount,
            countText = "$paidCount ${if (paidCount == 1) "invoice" else "invoices"}",
            containerColor = Color(0xFFDCFCE7),
            contentColor = Color(0xFF166534),
            onClick = { onFilterInvoicesClick(InvoiceStatus.PAID) }
        )
    }
}

@Composable
fun MetricCard(
    modifier: Modifier = Modifier,
    label: String,
    amount: String,
    countText: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor)
    ) {
        Column(
            modifier = Modifier
                .padding(14.dp)
                .fillMaxWidth()
        ) {
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = contentColor
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = amount,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = countText,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = contentColor.copy(alpha = 0.85f)
            )
        }
    }
}

@Composable
fun ActionNeededBanner(
    overdueCount: Int,
    oldestOverdueInvoiceId: String?,
    onChaseNowClick: (String?) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, Color(0xFFFECACA), RoundedCornerShape(12.dp)),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF2F2))
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 12.dp)
            ) {
                Text(
                    text = "ACTION NEEDED",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF991B1B),
                    letterSpacing = 0.5.sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                val bannerText = "$overdueCount overdue ${if (overdueCount == 1) "invoice needs" else "invoices need"} a reminder"
                Text(
                    text = bannerText,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color(0xFF7F1D1D)
                )
            }

            Button(
                onClick = { onChaseNowClick(oldestOverdueInvoiceId) },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1E1B4B),
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                modifier = Modifier.height(36.dp)
            ) {
                Text(
                    text = "Chase Now",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
fun PaymentActivitySection(
    activities: List<PaymentActivity>,
    overdueCount: Int = 0,
    onInvoiceClick: (String) -> Unit,
    onViewAllClick: () -> Unit,
    onMarkAsPaidClick: ((String) -> Unit)? = null
) {
    val sectionHeaderTitle = if (overdueCount > 0) "NEEDS ATTENTION" else "UPCOMING PAYMENTS"

    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = sectionHeaderTitle,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF6B7280),
                letterSpacing = 0.8.sp
            )

            Text(
                text = "View All",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF1E1B4B),
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .clickable { onViewAllClick() }
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }

        if (activities.isNotEmpty()) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column {
                    activities.forEachIndexed { index, activity ->
                        ActivityRowItem(
                            activity = activity,
                            onClick = { onInvoiceClick(activity.id) },
                            onMarkAsPaidClick = onMarkAsPaidClick
                        )
                        if (index < activities.size - 1) {
                            HorizontalDivider(color = Color(0xFFF3F4F6))
                        }
                    }
                }
            }
        } else {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "All caught up — no pending invoices",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF4B5563)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = onViewAllClick,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1E1B4B),
                            contentColor = Color.White
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        modifier = Modifier.height(36.dp)
                    ) {
                        Text(
                            text = "View All Invoices",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityRowItem(
    activity: PaymentActivity,
    onClick: () -> Unit,
    onMarkAsPaidClick: ((String) -> Unit)? = null
) {
    val clientNameDisplay = activity.clientName.trim().ifEmpty { activity.invoiceNumber }

    val shortInvoiceNumber = if (activity.invoiceNumber.startsWith("Invoice #", ignoreCase = true)) {
        "#" + activity.invoiceNumber.substringAfter("#").trim()
    } else if (!activity.invoiceNumber.startsWith("#")) {
        "#${activity.invoiceNumber}"
    } else {
        activity.invoiceNumber
    }

    val isPaid = activity.status == InvoiceStatus.PAID
    val subtitleText = if (isPaid) "Paid" else activity.statusSubtitle

    val statusColor = if (isPaid) {
        Color(0xFF15803D)
    } else when {
        activity.statusSubtitle.contains("Overdue", ignoreCase = true) -> Color(0xFFDC2626)
        activity.statusSubtitle.contains("Today", ignoreCase = true) || activity.statusSubtitle.contains("Tomorrow", ignoreCase = true) -> Color(0xFFD97706)
        activity.statusSubtitle.contains("Due in", ignoreCase = true) -> Color(0xFF4B5563)
        else -> Color(0xFF6B7280)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 8.dp)
        ) {
            Text(
                text = clientNameDisplay,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111827)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "$shortInvoiceNumber · ",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = Color(0xFF6B7280)
                )
                Text(
                    text = subtitleText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = statusColor
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = activity.amountFormatted,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111827)
            )

            if (isPaid) {
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color(0xFFF0FDF4),
                    shadowElevation = 0.dp,
                    tonalElevation = 0.dp
                ) {
                    Text(
                        text = "Paid",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF15803D),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            } else if (onMarkAsPaidClick != null) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFF1E1B4B)),
                    modifier = Modifier.clickable { onMarkAsPaidClick(activity.id) }
                ) {
                    Text(
                        text = "Mark Paid",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF1E1B4B),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DashboardNavigationBar(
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

@Composable
fun DashboardLoadingState() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            CircularProgressIndicator(
                color = Color(0xFF111827),
                strokeWidth = 3.dp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Loading dashboard...",
                fontSize = 14.sp,
                color = Color(0xFF6B7280)
            )
        }
    }
}

@Composable
fun DashboardErrorState(
    message: String,
    onRetryClick: () -> Unit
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
            Text(
                text = "Unable to load dashboard",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF111827)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = message,
                fontSize = 14.sp,
                color = Color(0xFF6B7280)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = onRetryClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF111827),
                    contentColor = Color.White
                )
            ) {
                Text("Retry")
            }
        }
    }
}

@Composable
fun DashboardEmptyState(
    onProfileClick: () -> Unit = {},
    onAddInvoiceClick: () -> Unit = {}
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TopHeaderRow(
                businessName = "Your Payment Overview",
                onProfileClick = onProfileClick
            )
        }
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(
                    modifier = Modifier
                        .padding(32.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Default.Receipt,
                        contentDescription = "No Invoices",
                        tint = Color(0xFF9CA3AF),
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No Invoices Yet",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111827)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "No invoices yet — add your first client & invoice to start tracking",
                        fontSize = 14.sp,
                        color = Color(0xFF6B7280),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                    Spacer(modifier = Modifier.height(24.dp))
                    Button(
                        onClick = onAddInvoiceClick,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1E1B4B),
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "Add First Invoice",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

private fun getGreetingText(): String {
    val hour = LocalTime.now().hour
    return when (hour) {
        in 5..11 -> "Good Morning"
        in 12..16 -> "Good Afternoon"
        else -> "Good Evening"
    }
}

// ==========================================
// PREVIEWS
// ==========================================

private val sampleDashboardSummary = DashboardSummary(
    outstandingAmount = "₹4,228",
    overdueAmount = "₹3,200",
    dueSoonAmount = "₹1,028",
    paidAmount = "₹4,000",
    overdueCount = 2,
    dueSoonCount = 1,
    paidCount = 3,
    unpaidCount = 3,
    businessName = "Rahul Traders",
    activities = listOf(
        PaymentActivity(
            id = "104",
            invoiceNumber = "Invoice #104",
            clientName = "Rahul Traders",
            statusSubtitle = "12d Overdue",
            status = InvoiceStatus.OVERDUE,
            amountFormatted = "₹1,728"
        ),
        PaymentActivity(
            id = "108",
            invoiceNumber = "Invoice #108",
            clientName = "Pixel Labs",
            statusSubtitle = "Due in 3d",
            status = InvoiceStatus.DUE_SOON,
            amountFormatted = "₹1,028"
        ),
        PaymentActivity(
            id = "109",
            invoiceNumber = "Invoice #109",
            clientName = "Nova Media",
            statusSubtitle = "Paid",
            status = InvoiceStatus.PAID,
            amountFormatted = "₹2,000"
        )
    ),
    oldestOverdueInvoiceId = "104"
)

@Preview(name = "Dashboard Success State", showBackground = true)
@Composable
fun DashboardScreenSuccessPreview() {
    DashboardScreen(
        uiState = DashboardUiState.Success(sampleDashboardSummary)
    )
}

@Preview(name = "Dashboard Loading State", showBackground = true)
@Composable
fun DashboardScreenLoadingPreview() {
    DashboardScreen(
        uiState = DashboardUiState.Loading
    )
}

@Preview(name = "Dashboard Empty State", showBackground = true)
@Composable
fun DashboardScreenEmptyPreview() {
    DashboardScreen(
        uiState = DashboardUiState.Empty
    )
}

@Preview(name = "Dashboard Error State", showBackground = true)
@Composable
fun DashboardScreenErrorPreview() {
    DashboardScreen(
        uiState = DashboardUiState.Error("Failed to connect to network.")
    )
}