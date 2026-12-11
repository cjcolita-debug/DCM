package com.example.avenidodentalclinic.ui.billing

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.domain.model.Invoice
import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.ui.theme.StatusPaidGreen
import com.example.avenidodentalclinic.ui.theme.StatusPartialAmber
import com.example.avenidodentalclinic.util.ValidationUtils

private enum class BillingFilter(val label: String) {
    ALL("All"),
    UNPAID("Unpaid"),
    PARTIAL("Partial"),
    PAID("Paid")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BillingScreen(
    onAddInvoice: () -> Unit,
    onBack: (() -> Unit)? = null,
    currentUser: User?,
    viewModel: BillingViewModel = hiltViewModel()
) {
    val invoices by viewModel.invoices.collectAsState()
    val operationState by viewModel.operationState.collectAsState()
    var selectedInvoice by remember { mutableStateOf<Invoice?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedFilter by remember { mutableStateOf(BillingFilter.ALL) }
    val colorScheme = MaterialTheme.colorScheme

    val totalBilled = remember(invoices) { invoices.sumOf { it.total } }
    val totalCollected = remember(invoices) { invoices.sumOf { it.amountPaid } }
    val totalOutstanding = remember(invoices) { invoices.sumOf { it.balance } }

    val filteredInvoices = remember(invoices, searchQuery, selectedFilter) {
        invoices.filter { inv ->
            val matchesQuery = searchQuery.isBlank() ||
                inv.patientName.contains(searchQuery, ignoreCase = true) ||
                inv.treatmentName.contains(searchQuery, ignoreCase = true)
            val matchesStatus = when (selectedFilter) {
                BillingFilter.ALL -> true
                BillingFilter.UNPAID -> inv.status == "UNPAID"
                BillingFilter.PARTIAL -> inv.status == "PARTIALLY_PAID"
                BillingFilter.PAID -> inv.status == "PAID"
            }
            matchesQuery && matchesStatus
        }
    }

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Billing & Invoices", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorScheme.background)
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddInvoice,
                containerColor = colorScheme.primary,
                contentColor = colorScheme.onPrimary,
                shape = CircleShape
            ) {
                Icon(Icons.Default.Add, contentDescription = "New Invoice")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
        ) {
            // Financial Summary Banner
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = colorScheme.primary)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        "Outstanding Receivables",
                        style = MaterialTheme.typography.labelMedium,
                        color = colorScheme.onPrimary.copy(alpha = 0.85f)
                    )
                    Text(
                        ValidationUtils.formatCurrency(totalOutstanding),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.onPrimary
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = colorScheme.onPrimary.copy(alpha = 0.25f))
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Total Billed", style = MaterialTheme.typography.labelSmall, color = colorScheme.onPrimary.copy(alpha = 0.75f))
                            Text(ValidationUtils.formatCurrency(totalBilled), fontWeight = FontWeight.SemiBold, color = colorScheme.onPrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Total Collected", style = MaterialTheme.typography.labelSmall, color = colorScheme.onPrimary.copy(alpha = 0.75f))
                            Text(ValidationUtils.formatCurrency(totalCollected), fontWeight = FontWeight.SemiBold, color = colorScheme.onPrimary)
                        }
                    }
                }
            }

            // Search Bar
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 6.dp),
                placeholder = { Text("Search patient or treatment...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = colorScheme.primary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Default.Close, contentDescription = "Clear")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = colorScheme.surface,
                    unfocusedContainerColor = colorScheme.surface
                )
            )

            // Status Filter Chips
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(BillingFilter.entries) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter.label) }
                    )
                }
            }

            if (filteredInvoices.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxSize().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.ReceiptLong,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            if (invoices.isEmpty()) "No invoices yet. Tap + to create an invoice." else "No invoices match your filter.",
                            color = colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 96.dp)
                ) {
                    items(filteredInvoices, key = { it.id }) { invoice ->
                        InvoiceItem(invoice, onRecordPayment = { selectedInvoice = invoice })
                    }
                }
            }
        }
    }

    selectedInvoice?.let { invoice ->
        RecordPaymentDialog(
            invoice = invoice,
            recordedBy = currentUser?.name?.ifBlank { currentUser.email } ?: "Staff",
            operationState = operationState,
            onDismiss = {
                selectedInvoice = null
                viewModel.resetOperationState()
            },
            onConfirm = { payment ->
                viewModel.recordPayment(payment)
            }
        )
    }
}

@Composable
fun InvoiceItem(invoice: Invoice, onRecordPayment: () -> Unit) {
    val colorScheme = MaterialTheme.colorScheme
    val statusColor = when (invoice.status) {
        "PAID" -> StatusPaidGreen
        "PARTIALLY_PAID" -> StatusPartialAmber
        else -> colorScheme.error
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 6.dp),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        invoice.patientName,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium,
                        color = colorScheme.onSurface
                    )
                    Text(
                        invoice.treatmentName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.14f)
                ) {
                    Text(
                        text = ValidationUtils.toDisplayPaymentStatus(invoice.status),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(modifier = Modifier.alpha(0.5f))
            Spacer(modifier = Modifier.height(12.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column {
                    Text("Total Amount", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                    Text(ValidationUtils.formatCurrency(invoice.total), fontWeight = FontWeight.SemiBold, color = colorScheme.onSurface)
                }
                Column {
                    Text("Paid", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                    Text(ValidationUtils.formatCurrency(invoice.amountPaid), color = StatusPaidGreen, fontWeight = FontWeight.SemiBold)
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text("Balance", style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                    Text(
                        ValidationUtils.formatCurrency(invoice.balance),
                        color = if (invoice.balance > 0) colorScheme.error else colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(invoice.date, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)

                if (invoice.status != "PAID" && invoice.balance > 0.0) {
                    Button(
                        onClick = onRecordPayment,
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        Text("Record Payment")
                    }
                } else {
                    Icon(Icons.Default.CheckCircle, contentDescription = "Paid", tint = StatusPaidGreen)
                }
            }
        }
    }
}
