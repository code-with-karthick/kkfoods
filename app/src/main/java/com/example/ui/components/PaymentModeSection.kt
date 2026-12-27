package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.LocalAtm
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.PaymentMethod
import com.example.ui.theme.KkOrangePrimary
import com.example.ui.theme.KkOrangeSoftContainer
import com.example.ui.theme.KkPureWhite
import com.example.ui.theme.KkVegGreen

enum class CheckoutPaymentOption(
    val title: String,
    val subtitle: String,
    val firestoreMethod: PaymentMethod,
    val icon: ImageVector,
    val tag: String,
) {
    CASH(
        title = "Cash on Delivery",
        subtitle = "Pay cash or scan QR at your doorstep",
        firestoreMethod = PaymentMethod.COD,
        icon = Icons.Rounded.LocalAtm,
        tag = "payment_mode_cash",
    ),
    UPI(
        title = "UPI Payment",
        subtitle = "Google Pay, PhonePe, Paytm or UPI ID",
        firestoreMethod = PaymentMethod.UPI,
        icon = Icons.Rounded.QrCode2,
        tag = "payment_mode_upi",
    ),
    CREDIT_CARD(
        title = "Credit Card",
        subtitle = "Visa, Mastercard, RuPay or Amex",
        firestoreMethod = PaymentMethod.CARD,
        icon = Icons.Rounded.CreditCard,
        tag = "payment_mode_credit",
    ),
    DEBIT_CARD(
        title = "Debit Card",
        subtitle = "All Indian bank ATM / Debit cards",
        firestoreMethod = PaymentMethod.CARD,
        icon = Icons.Rounded.Payments,
        tag = "payment_mode_debit",
    ),
}

val UPI_APP_OPTIONS = listOf("GPay", "PhonePe", "Paytm", "BHIM")

data class PaymentDetailsState(
    val selectedOption: CheckoutPaymentOption = CheckoutPaymentOption.UPI,
    val upiApp: String = "GPay",
    val upiId: String = "",
    val cardNumber: String = "",
    val cardExpiry: String = "",
    val cardCvv: String = "",
    val cardHolder: String = "",
) {
    val isValid: Boolean
        get() = when (selectedOption) {
            CheckoutPaymentOption.CASH -> true
            CheckoutPaymentOption.UPI -> upiId.isBlank() || (upiId.contains("@") && upiId.length >= 5)
            CheckoutPaymentOption.CREDIT_CARD,
            CheckoutPaymentOption.DEBIT_CARD -> {
                val digits = cardNumber.filter { it.isDigit() }
                digits.length in 12..19 &&
                    cardExpiry.length >= 4 &&
                    cardCvv.filter { it.isDigit() }.length in 3..4 &&
                    cardHolder.trim().length >= 2
            }
        }

    val summaryLabel: String
        get() = when (selectedOption) {
            CheckoutPaymentOption.CASH -> "Cash on Delivery"
            CheckoutPaymentOption.UPI -> if (upiId.isNotBlank()) "UPI • $upiId" else "UPI • $upiApp"
            CheckoutPaymentOption.CREDIT_CARD -> "Credit Card •••• ${cardNumber.filter { it.isDigit() }.takeLast(4)}"
            CheckoutPaymentOption.DEBIT_CARD -> "Debit Card •••• ${cardNumber.filter { it.isDigit() }.takeLast(4)}"
        }
}

@Composable
fun PaymentModeSelector(
    state: PaymentDetailsState,
    onChange: (PaymentDetailsState) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = KkOrangePrimary, modifier = Modifier.size(18.dp))
            Text(
                text = "Payment Mode",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            )
        }

        CheckoutPaymentOption.entries.forEach { option ->
            val selected = state.selectedOption == option
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) KkOrangeSoftContainer.copy(alpha = 0.55f) else KkPureWhite,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) KkOrangePrimary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onChange(state.copy(selectedOption = option)) }
                    .testTag(option.tag),
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = if (selected) KkOrangePrimary else KkOrangeSoftContainer,
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = option.title,
                                    tint = if (selected) KkPureWhite else KkOrangePrimary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = option.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                            Text(
                                text = option.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Selected",
                                tint = KkOrangePrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }

                    // Expandable UPI details
                    AnimatedVisibility(visible = selected && option == CheckoutPaymentOption.UPI) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(UPI_APP_OPTIONS) { app ->
                                    FilterChip(
                                        selected = state.upiApp == app,
                                        onClick = { onChange(state.copy(upiApp = app)) },
                                        label = { Text(app) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = KkOrangePrimary,
                                            selectedLabelColor = KkPureWhite,
                                        ),
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = state.upiId,
                                onValueChange = { onChange(state.copy(upiId = it.take(60))) },
                                label = { Text("UPI ID (optional, e.g. name@okaxis)") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("upi_id_input"),
                            )
                        }
                    }

                    // Expandable Credit / Debit Card details (masked & never persisted to Firestore)
                    AnimatedVisibility(
                        visible = selected && (option == CheckoutPaymentOption.CREDIT_CARD || option == CheckoutPaymentOption.DEBIT_CARD)
                    ) {
                        Column(
                            modifier = Modifier.padding(top = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedTextField(
                                value = state.cardNumber,
                                onValueChange = { raw ->
                                    val digits = raw.filter { it.isDigit() }.take(16)
                                    val formatted = digits.chunked(4).joinToString(" ")
                                    onChange(state.copy(cardNumber = formatted))
                                },
                                label = { Text("${option.title} Number") },
                                placeholder = { Text("1234 5678 9012 3456") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("card_number_input"),
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = state.cardExpiry,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }.take(4)
                                        val formatted = if (digits.length > 2) "${digits.take(2)}/${digits.drop(2)}" else digits
                                        onChange(state.copy(cardExpiry = formatted))
                                    },
                                    label = { Text("MM/YY") },
                                    placeholder = { Text("08/29") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("card_expiry_input"),
                                )
                                OutlinedTextField(
                                    value = state.cardCvv,
                                    onValueChange = { raw ->
                                        onChange(state.copy(cardCvv = raw.filter { it.isDigit() }.take(4)))
                                    },
                                    label = { Text("CVV") },
                                    visualTransformation = PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("card_cvv_input"),
                                )
                            }
                            OutlinedTextField(
                                value = state.cardHolder,
                                onValueChange = { onChange(state.copy(cardHolder = it.take(40))) },
                                label = { Text("Name on Card") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("card_holder_input"),
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Lock, contentDescription = null, tint = KkVegGreen, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(5.dp))
                                Text(
                                    text = "Demo checkout — card details are never stored on servers",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF475569),
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = selected && option == CheckoutPaymentOption.CASH) {
                        Text(
                            text = "No extra fee. Keep exact change or scan our rider's QR on arrival.",
                            style = MaterialTheme.typography.bodySmall,
                            color = KkVegGreen,
                            modifier = Modifier.padding(top = 8.dp),
                        )
                    }
                }
            }
        }
    }
}
