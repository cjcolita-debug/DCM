package com.example.avenidodentalclinic.ui.billing

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.avenidodentalclinic.domain.model.Invoice
import com.example.avenidodentalclinic.domain.model.Payment
import com.example.avenidodentalclinic.ui.theme.StatusPaidGreen
import com.example.avenidodentalclinic.util.Resource
import com.example.avenidodentalclinic.util.ValidationUtils
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecordPaymentDialog(
    invoice: Invoice,
    recordedBy: String,
    operationState: Resource<Unit> = Resource.Idle(),
    onDismiss: () -> Unit,
    onConfirm: (Payment) -> Unit
) {
    var amount by remember(invoice.id) { mutableStateOf("") }
    var method by remember(invoice.id) { mutableStateOf("Cash") }
    var reference by remember(invoice.id) { mutableStateOf("") }
    var expanded by remember { mutableStateOf(false) }
    var showReceipt by remember(invoice.id) { mutableStateOf(false) }
    var lastPayment by remember(invoice.id) { mutableStateOf<Payment?>(null) }
    val submissionId = remember(invoice.id) { UUID.randomUUID().toString() }

    val methods = listOf("Cash", "GCash", "Card", "Bank Transfer")
    val colorScheme = MaterialTheme.colorScheme

    val paymentAmount = amount.toDoubleOrNull() ?: 0.0
    val isValidAmount = paymentAmount > 0.0 && paymentAmount <= invoice.balance + 0.009
    val errorText = when {
        amount.isNotEmpty() && amount.toDoubleOrNull() == null -> "Invalid numeric amount"
        amount.isNotEmpty() && paymentAmount <= 0.0 -> "Amount must be greater than 0"
        paymentAmount > invoice.balance + 0.009 -> "Cannot exceed balance (${ValidationUtils.formatCurrency(invoice.balance)})"
        else -> null
    }

    LaunchedEffect(operationState) {
        if (operationState is Resource.Success && lastPayment != null) {
            showReceipt = true
        }
    }

    if (showReceipt && lastPayment != null) {
        val remainingAfter = (invoice.balance - lastPayment!!.paymentAmount).coerceAtLeast(0.0)
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = StatusPaidGreen,
                    modifier = Modifier.size(48.dp)
                )
            },
            title = { Text("Payment Successful", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    ReceiptItem("Patient", invoice.patientName)
                    ReceiptItem("Treatment", invoice.treatmentName)
                    ReceiptItem("Method", lastPayment!!.paymentMethod)
                    ReceiptItem("Payment", ValidationUtils.formatCurrency(lastPayment!!.paymentAmount))
                    ReceiptItem("Remaining Balance", ValidationUtils.formatCurrency(remainingAfter))
                }
            },
            confirmButton = {
                Button(onClick = onDismiss) {
                    Text("Done")
                }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = { if (operationState !is Resource.Loading) onDismiss() },
            title = { Text("Record Payment", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "${invoice.patientName} • ${invoice.treatmentName}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = colorScheme.onSurface
                    )

                    Surface(
                        color = colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("Total: ${ValidationUtils.formatCurrency(invoice.total)}", style = MaterialTheme.typography.bodySmall)
                            Text("Already Paid: ${ValidationUtils.formatCurrency(invoice.amountPaid)}", style = MaterialTheme.typography.bodySmall)
                            Text(
                                "Remaining Balance: ${ValidationUtils.formatCurrency(invoice.balance)}",
                                color = colorScheme.error,
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        AssistChip(
                            onClick = { amount = String.format(Locale.US, "%.2f", invoice.balance) },
                            label = { Text("Pay Full Balance") }
                        )
                    }

                    OutlinedTextField(
                        value = amount,
                        onValueChange = { amount = it },
                        label = { Text("Payment Amount (₱)") },
                        placeholder = { Text("0.00") },
                        isError = errorText != null,
                        supportingText = { errorText?.let { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    ExposedDropdownMenuBox(
                        expanded = expanded,
                        onExpandedChange = { expanded = it },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        OutlinedTextField(
                            value = method,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Payment Method") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        )
                        ExposedDropdownMenu(
                            expanded = expanded,
                            onDismissRequest = { expanded = false }
                        ) {
                            methods.forEach { m ->
                                DropdownMenuItem(
                                    text = { Text(m) },
                                    onClick = {
                                        method = m
                                        expanded = false
                                    }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = reference,
                        onValueChange = { reference = it },
                        label = { Text("Reference Number (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )

                    if (operationState is Resource.Error) {
                        Text(
                            text = operationState.message ?: "An error occurred",
                            color = colorScheme.error,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val now = Calendar.getInstance().time
                        val payment = Payment(
                            id = submissionId,
                            patientId = invoice.patientId,
                            patientName = invoice.patientName,
                            billingId = invoice.id,
                            treatmentId = invoice.treatmentId,
                            treatmentName = invoice.treatmentName,
                            paymentAmount = paymentAmount,
                            paymentDate = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(now),
                            paymentTime = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(now),
                            paymentMethod = method,
                            recordedBy = recordedBy,
                            referenceNumber = reference.trim()
                        )
                        lastPayment = payment
                        onConfirm(payment)
                    },
                    enabled = isValidAmount && operationState !is Resource.Loading
                ) {
                    if (operationState is Resource.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Confirm Payment")
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismiss,
                    enabled = operationState !is Resource.Loading
                ) { Text("Cancel") }
            }
        )
    }
}

@Composable
fun ReceiptItem(label: String, value: String) {
    val colorScheme = MaterialTheme.colorScheme
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
    }
}
