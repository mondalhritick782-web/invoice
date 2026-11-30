package com.businesspilot.feature.dashboard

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Receipt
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
import java.time.LocalTime

@Composable
fun DashboardRoute(
    viewModel: DashboardViewModel,
    onProfileClick: () -> Unit = {},
    onFilterInvoicesClick: (InvoiceStatus) -> Unit = {},
    onInvoiceClick: (String) -> Unit = {},
    onReviewRemindersClick: (String?) -> Unit = {},
    onNavTabSelected: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    DashboardScreen(
        uiState = uiState,
        onProfileClick = onProfileClick,
        onFilterInvoicesClick = onFilterInvoicesClick,
        onInvoiceClick = onInvoiceClick,
        onReviewRemindersClick = onReviewRemindersClick,
        onNavTabSelected = onNavTabSelected
    )
}

@Composable
fun DashboardScreen(
    uiState: DashboardUiState,
    onProfileClick: () -> Unit = {},
    onFilterInvoicesClick: (InvoiceStatus) -> Unit = {},
    onInvoiceClick: (String) -> Unit = {},
    onReviewRemindersClick: (String?) -> Unit = {},
    onNavTabSelected: (String) -> Unit = {},
    onRetryClick: () -> Unit = {}
) {
    var selectedTab by remember { mutableStateOf("Home") }

    Scaffold(
        containerColor = Color(0xFFF8F9FB),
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
                    DashboardEmptyState(onProfileClick = onProfileClick)
                }
                is DashboardUiState.Success -> {
                    DashboardContent(
                        summary = uiState.summary,
                        onProfileClick = onProfileClick,
                        onFilterInvoicesClick = onFilterInvoicesClick,
                        onInvoiceClick = onInvoiceClick,
                        onReviewRemindersClick = onReviewRemindersClick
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
    onReviewRemindersClick: (String?) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TopHeaderRow(onProfileClick = onProfileClick)
        }

        item {
            HeroSummaryCard(outstandingAmount = summary.outstandingAmount)
        }

        item {
            StatusMetricRow(
                overdueAmount = summary.overdueAmount,
                dueSoonAmount = summary.dueSoonAmount,
                paidAmount = summary.paidAmount,
                onFilterInvoicesClick = onFilterInvoicesClick
            )
        }

        if (summary.activities.isNotEmpty()) {
            item {
                PaymentActivitySection(
                    activities = summary.activities,
                    onInvoiceClick = onInvoiceClick
                )
            }
        }

        item {
            AiRecommendationCard(
                recommendation = summary.aiRecommendation,
                oldestOverdueInvoiceId = summary.oldestOverdueInvoiceId,
                onReviewRemindersClick = onReviewRemindersClick
            )
        }
    }
}

@Composable
fun TopHeaderRow(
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
                text = "Your Payment Overview",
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
    outstandingAmount: String
) {
    val gradientBrush = Brush.linearGradient(
        colors = listOf(
            Color(0xFFE8ECF2),
            Color(0xFFF4F6F9)
        ),
        start = Offset.Zero,
        end = Offset(1000f, 1000f)
    )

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
                    text = "OUTSTANDING AMOUNT",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF374151),
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = outstandingAmount,
                        fontSize = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF111827)
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
                        contentDescription = "Trending Up",
                        tint = Color(0xFF111827),
                        modifier = Modifier.size(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StatusMetricRow(
    overdueAmount: String,
    dueSoonAmount: String,
    paidAmount: String,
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
            containerColor = Color(0xFFFDE8E8),
            contentColor = Color(0xFF991B1B),
            onClick = { onFilterInvoicesClick(InvoiceStatus.OVERDUE) }
        )

        MetricCard(
            modifier = Modifier.weight(1f),
            label = "Due Soon",
            amount = dueSoonAmount,
            containerColor = Color(0xFFFEF3C7),
            contentColor = Color(0xFF92400E),
            onClick = { onFilterInvoicesClick(InvoiceStatus.DUE_SOON) }
        )

        MetricCard(
            modifier = Modifier.weight(1f),
            label = "Paid",
            amount = paidAmount,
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
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = amount,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = contentColor
            )
        }
    }
}

@Composable
fun PaymentActivitySection(
    activities: List<PaymentActivity>,
    onInvoiceClick: (String) -> Unit
) {
    Column {
        Text(
            text = "PAYMENT ACTIVITY",
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF6B7280),
            letterSpacing = 0.8.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )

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
                        onClick = { onInvoiceClick(activity.id) }
                    )
                    if (index < activities.size - 1) {
                        HorizontalDivider(color = Color(0xFFF3F4F6))
                    }
                }
            }
        }
    }
}

@Composable
fun ActivityRowItem(
    activity: PaymentActivity,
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
                text = activity.invoiceNumber,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF111827)
            )
            Spacer(modifier = Modifier.height(2.dp))
            val subtitleColor = when (activity.status) {
                InvoiceStatus.OVERDUE -> Color(0xFFDC2626)
                InvoiceStatus.DUE_SOON -> Color(0xFFD97706)
                InvoiceStatus.PAID -> Color(0xFF166534)
                InvoiceStatus.UNPAID -> Color(0xFF6B7280)
            }
            Text(
                text = activity.statusSubtitle,
                fontSize = 12.sp,
                fontWeight = FontWeight.Normal,
                color = subtitleColor
            )
        }

        Text(
            text = activity.amountFormatted,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF111827)
        )
    }
}

@Composable
fun AiRecommendationCard(
    recommendation: String,
    oldestOverdueInvoiceId: String?,
    onReviewRemindersClick: (String?) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE6F4F1))
    ) {
        Column(
            modifier = Modifier
                .padding(16.dp)
                .fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = "AI Sparkle",
                    tint = Color(0xFF111827),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "AI RECOMMENDATION",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF111827),
                    letterSpacing = 0.8.sp
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = recommendation,
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal,
                color = Color(0xFF1F2937),
                lineHeight = 20.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = { onReviewRemindersClick(oldestOverdueInvoiceId) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF111827),
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "Review Reminders",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold
                )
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
    onProfileClick: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            TopHeaderRow(onProfileClick = onProfileClick)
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
                        text = "Create your first invoice to start tracking payments and receiving AI chasing recommendations.",
                        fontSize = 14.sp,
                        color = Color(0xFF6B7280),
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                }
            }
        }
    }
}

private fun getGreetingText(): String {
    val hour = LocalTime.now().hour
    return when (hour) {
        in 5..11 -> "GOOD MORNING"
        in 12..16 -> "GOOD AFTERNOON"
        else -> "GOOD EVENING"
    }
}

// ==========================================
// PREVIEWS
// ==========================================

private val sampleDashboardSummary = DashboardSummary(
    outstandingAmount = "$8,450",
    overdueAmount = "$3,200",
    dueSoonAmount = "$1,250",
    paidAmount = "$4,000",
    activities = listOf(
        PaymentActivity(
            id = "104",
            invoiceNumber = "Invoice #104",
            statusSubtitle = "12 days overdue",
            status = InvoiceStatus.OVERDUE,
            amountFormatted = "$1,200"
        ),
        PaymentActivity(
            id = "108",
            invoiceNumber = "Invoice #108",
            statusSubtitle = "Due tomorrow",
            status = InvoiceStatus.DUE_SOON,
            amountFormatted = "$1,250"
        ),
        PaymentActivity(
            id = "109",
            invoiceNumber = "Invoice #109",
            statusSubtitle = "Paid yesterday",
            status = InvoiceStatus.PAID,
            amountFormatted = "$2,000"
        )
    ),
    aiRecommendation = "3 invoices need attention. Start with your oldest overdue invoice.",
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
