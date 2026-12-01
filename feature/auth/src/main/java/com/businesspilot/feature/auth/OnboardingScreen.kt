package com.businesspilot.feature.auth

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun OnboardingRoute(
    viewModel: OnboardingViewModel,
    onOnboardingCompleted: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    OnboardingScreen(
        uiState = uiState,
        onFullNameChanged = viewModel::onFullNameChanged,
        onBusinessNameChanged = viewModel::onBusinessNameChanged,
        onCurrencySelected = viewModel::onCurrencySelected,
        onPaymentDetailsChanged = viewModel::onPaymentDetailsChanged,
        onSubmitClick = {
            viewModel.submitOnboarding(onSuccess = onOnboardingCompleted)
        }
    )
}

@Composable
fun OnboardingScreen(
    uiState: OnboardingUiState,
    onFullNameChanged: (String) -> Unit = {},
    onBusinessNameChanged: (String) -> Unit = {},
    onCurrencySelected: (String) -> Unit = {},
    onPaymentDetailsChanged: (String) -> Unit = {},
    onSubmitClick: () -> Unit = {}
) {
    val currencies = listOf("USD $", "INR ₹", "EUR €", "GBP £")

    Scaffold(
        containerColor = Color(0xFFF8F9FB),
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .safeDrawingPadding()
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Welcome to Business Pilot",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF111827)
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Set up your business profile to personalize payment reminders, invoices, and tracking.",
                    fontSize = 14.sp,
                    color = Color(0xFF6B7280),
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, Color(0xFFE5E7EB), RoundedCornerShape(20.dp)),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(20.dp)
                            .fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.fullName,
                            onValueChange = onFullNameChanged,
                            label = { Text("Your Name") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF1E1B4B),
                                unfocusedBorderColor = Color(0xFFE5E7EB)
                            )
                        )

                        OutlinedTextField(
                            value = uiState.businessName,
                            onValueChange = onBusinessNameChanged,
                            label = { Text("Business / Freelance Name *") },
                            isError = uiState.businessNameError != null,
                            supportingText = uiState.businessNameError?.let { { Text(it, color = Color(0xFFDC2626)) } },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF1E1B4B),
                                unfocusedBorderColor = Color(0xFFE5E7EB)
                            )
                        )

                        Column {
                            Text(
                                text = "Default Currency",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = Color(0xFF374151),
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                currencies.forEach { currencyOption ->
                                    val isSelected = uiState.defaultCurrency == currencyOption ||
                                            currencyOption.startsWith(uiState.defaultCurrency) ||
                                            uiState.defaultCurrency.startsWith(currencyOption.take(3))

                                    val backgroundColor = if (isSelected) Color(0xFF1E1B4B) else Color(0xFFF3F4F6)
                                    val textColor = if (isSelected) Color.White else Color(0xFF1F2937)

                                    Surface(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .clickable { onCurrencySelected(currencyOption) },
                                        shape = CircleShape,
                                        color = backgroundColor
                                    ) {
                                        Text(
                                            text = currencyOption,
                                            fontSize = 13.sp,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = textColor,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = uiState.paymentDetails,
                            onValueChange = onPaymentDetailsChanged,
                            label = { Text("Payment Details (Optional)") },
                            placeholder = { Text("e.g., UPI ID, bank details, or payment link") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(90.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFF1E1B4B),
                                unfocusedBorderColor = Color(0xFFE5E7EB)
                            )
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Button(
                            onClick = onSubmitClick,
                            enabled = !uiState.isSaving,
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
                                    text = "Continue to Dashboard",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Preview(name = "Onboarding Screen Preview", showBackground = true)
@Composable
fun OnboardingScreenPreview() {
    OnboardingScreen(
        uiState = OnboardingUiState(
            fullName = "Jane Smith",
            businessName = "Acme Creative Studio",
            defaultCurrency = "INR ₹",
            paymentDetails = "UPI: janesmith@upi"
        )
    )
}
