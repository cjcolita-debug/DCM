package com.example.avenidodentalclinic.ui.patient

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.example.avenidodentalclinic.domain.model.*
import com.example.avenidodentalclinic.ui.billing.RecordPaymentDialog
import com.example.avenidodentalclinic.ui.theme.StatusPaidGreen
import com.example.avenidodentalclinic.ui.theme.StatusPartialAmber
import com.example.avenidodentalclinic.util.Resource
import com.example.avenidodentalclinic.util.ValidationUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PatientProfileScreen(
    onBack: () -> Unit,
    onEditPatient: (String) -> Unit,
    onAddTreatment: (String) -> Unit,
    onAddCharge: (String) -> Unit,
    currentUser: User?,
    viewModel: PatientProfileViewModel = hiltViewModel()
) {
    val patient by viewModel.patient.collectAsState()
    val isLoadingPatient by viewModel.isLoadingPatient.collectAsState()
    val patientDeleted by viewModel.patientDeleted.collectAsState()
    val invoices by viewModel.invoices.collectAsState()
    val payments by viewModel.payments.collectAsState()
    val treatmentRecords by viewModel.treatmentRecords.collectAsState()
    val files by viewModel.files.collectAsState()
    val fdiTeeth by viewModel.fdiTeeth.collectAsState()
    val dentitionMode by viewModel.dentitionMode.collectAsState()
    val operationState by viewModel.operationState.collectAsState()

    var showDeleteDialog by remember { mutableStateOf(false) }
    var showDeleteFileDialog by remember { mutableStateOf<PatientFile?>(null) }
    var recordToEdit by remember { mutableStateOf<TreatmentRecord?>(null) }
    var recordToDelete by remember { mutableStateOf<TreatmentRecord?>(null) }
    var showPaymentDialog by remember { mutableStateOf<Invoice?>(null) }
    var previewFile by remember { mutableStateOf<PatientFile?>(null) }
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Info", "Dental Chart", "Treatments", "Billing", "Files")

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(patientDeleted) {
        if (patientDeleted) {
            onBack()
        }
    }

    val onCallPatient = { phoneNumber: String ->
        if (phoneNumber.isNotBlank()) {
            val intent = Intent(Intent.ACTION_DIAL).apply {
                data = Uri.parse("tel:${Uri.encode(phoneNumber)}")
            }
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(context, "No app found to handle call", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "No phone number available for this patient.", Toast.LENGTH_SHORT).show()
        }
    }

    val onTextPatient = { phoneNumber: String ->
        if (phoneNumber.isNotBlank()) {
            val intent = Intent(Intent.ACTION_SENDTO).apply {
                data = Uri.parse("smsto:${Uri.encode(phoneNumber)}")
            }
            try {
                context.startActivity(intent)
            } catch (e: Exception) {
                Toast.makeText(context, "No app found to handle SMS", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "No phone number available for this patient.", Toast.LENGTH_SHORT).show()
        }
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let {
            scope.launch {
                try {
                    val bytes = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(it)?.use { stream -> stream.readBytes() }
                    }
                    if (bytes != null) {
                        val fileName = "dental_image_${System.currentTimeMillis()}.jpg"
                        viewModel.uploadFile(fileName, bytes)
                    }
                } catch (e: Exception) {
                    Toast.makeText(context, "Error reading file: ${e.message}", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        patient?.fullName?.ifBlank { "Patient Profile" } ?: "Patient Profile",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorScheme.background),
                actions = {
                    if (patient != null) {
                        IconButton(onClick = { onCallPatient(patient?.contactNumber ?: "") }) {
                            Icon(Icons.Default.Phone, contentDescription = "Call")
                        }
                        IconButton(onClick = { onTextPatient(patient?.contactNumber ?: "") }) {
                            Icon(Icons.AutoMirrored.Filled.Message, contentDescription = "Text")
                        }
                        IconButton(onClick = { onEditPatient(patient!!.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                        }
                        if (RolePermissions.canDeletePatient(currentUser)) {
                            IconButton(onClick = { showDeleteDialog = true }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = colorScheme.error)
                            }
                        }
                    }
                }
            )
        },
        containerColor = colorScheme.background
    ) { innerPadding ->
        when {
            isLoadingPatient -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            patient == null -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            Icons.Default.PersonOff,
                            contentDescription = null,
                            modifier = Modifier.size(56.dp),
                            tint = colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text("Patient record not found", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
            else -> {
                val activePatient = patient!!
                Column(modifier = Modifier.padding(innerPadding)) {
                    SecondaryScrollableTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = colorScheme.surface,
                        edgePadding = 16.dp
                    ) {
                        tabs.forEachIndexed { index, title ->
                            Tab(
                                selected = selectedTab == index,
                                onClick = { selectedTab = index },
                                text = { Text(title, fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Medium) }
                            )
                        }
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(top = 16.dp, bottom = 32.dp)
                    ) {
                        when (selectedTab) {
                            0 -> { // Info
                                item { PatientInfoSection(activePatient) }
                            }
                            1 -> { // Dental Chart
                                item {
                                    DentalChartSection(
                                        fdiTeeth = fdiTeeth,
                                        dentitionMode = dentitionMode,
                                        onSelectDentitionMode = { mode ->
                                            viewModel.selectDentitionMode(mode)
                                        },
                                        onSaveTeeth = { updates ->
                                            viewModel.updateFdiTeeth(updates, dentitionMode)
                                        },
                                        onMarkUnchartedSound = {
                                            viewModel.markUnchartedSound(dentitionMode)
                                        },
                                        readOnly = !RolePermissions.canEditDentalChart(currentUser)
                                    )
                                }
                            }
                            2 -> { // Treatments
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SectionHeader("Treatment History")
                                        if (RolePermissions.canManageTreatmentRecords(currentUser)) {
                                            Button(
                                                onClick = { onAddTreatment(activePatient.id) },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                            ) {
                                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Add Record", style = MaterialTheme.typography.labelMedium)
                                            }
                                        }
                                    }
                                }
                                if (treatmentRecords.isEmpty()) {
                                    item { EmptyState("No treatments recorded yet.") }
                                } else {
                                    items(treatmentRecords, key = { it.id }) { record ->
                                        TreatmentRecordItem(
                                            record = record,
                                            canEdit = RolePermissions.canManageTreatmentRecords(currentUser),
                                            canDelete = RolePermissions.canDeleteTreatmentRecord(currentUser) && record.amountPaid <= 0.0,
                                            onEdit = { recordToEdit = record },
                                            onDelete = { recordToDelete = record }
                                        )
                                    }
                                }
                            }
                            3 -> { // Billing
                                item {
                                    BillingSummarySection(
                                        patient = activePatient,
                                        invoices = invoices,
                                        onAddCharge = { onAddCharge(activePatient.id) },
                                        onReceivePayment = {
                                            val unpaidInvoice = invoices.firstOrNull { it.balance > 0.0 }
                                            if (unpaidInvoice != null) {
                                                showPaymentDialog = unpaidInvoice
                                            } else {
                                                Toast.makeText(context, "No unpaid invoices remaining.", Toast.LENGTH_SHORT).show()
                                            }
                                        }
                                    )
                                }

                                item { SectionHeader("Charges & Invoices") }
                                if (invoices.isEmpty()) {
                                    item { EmptyState("No charges recorded.") }
                                } else {
                                    items(invoices, key = { it.id }) { invoice ->
                                        InvoiceItem(
                                            invoice = invoice,
                                            onPayClick = if (invoice.balance > 0.0) {
                                                { showPaymentDialog = invoice }
                                            } else null
                                        )
                                    }
                                }

                                item { SectionHeader("Payment History") }
                                if (payments.isEmpty()) {
                                    item { EmptyState("No payments recorded yet.") }
                                } else {
                                    items(payments, key = { it.id }) { payment ->
                                        PaymentHistoryItem(payment)
                                    }
                                }
                            }
                            4 -> { // Files
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        SectionHeader("Patient Files & X-Rays")
                                        Button(
                                            onClick = { imagePicker.launch("image/*") },
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                            enabled = operationState !is Resource.Loading
                                        ) {
                                            if (operationState is Resource.Loading) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    color = colorScheme.onPrimary,
                                                    strokeWidth = 2.dp
                                                )
                                            } else {
                                                Icon(Icons.Default.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                                            }
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Upload", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                }
                                if (files.isEmpty()) {
                                    item { EmptyState("No files uploaded yet.") }
                                } else {
                                    val chunks = files.chunked(2)
                                    items(chunks) { rowFiles ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                                        ) {
                                            rowFiles.forEach { file ->
                                                FileCard(
                                                    file = file,
                                                    onDelete = { showDeleteFileDialog = file },
                                                    onClick = { previewFile = file },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (rowFiles.size == 1) {
                                                Spacer(modifier = Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Patient", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete this patient record? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deletePatient()
                        showDeleteDialog = false
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }

    recordToDelete?.let { record ->
        AlertDialog(
            onDismissRequest = { recordToDelete = null },
            title = { Text("Delete Treatment Record?", fontWeight = FontWeight.Bold) },
            text = {
                Text("Delete '${record.treatmentName}' (${record.date})? Any unpaid balance on its linked invoice will also be removed.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteTreatmentRecord(record)
                        recordToDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { recordToDelete = null }) { Text("Cancel") }
            }
        )
    }

    recordToEdit?.let { record ->
        EditTreatmentRecordDialog(
            record = record,
            onDismiss = { recordToEdit = null },
            onSave = { updated ->
                viewModel.updateTreatmentRecord(updated)
                recordToEdit = null
            }
        )
    }

    showDeleteFileDialog?.let { file ->
        AlertDialog(
            onDismissRequest = { showDeleteFileDialog = null },
            title = { Text("Delete File", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to delete '${file.fileName}'? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteFile(file.id, file.fileUrl)
                        showDeleteFileDialog = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colorScheme.error)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteFileDialog = null }) { Text("Cancel") }
            }
        )
    }

    previewFile?.let { file ->
        FilePreviewDialog(
            file = file,
            onDismiss = { previewFile = null }
        )
    }

    showPaymentDialog?.let { invoice ->
        RecordPaymentDialog(
            invoice = invoice,
            recordedBy = currentUser?.name?.ifBlank { currentUser.email } ?: "Staff",
            operationState = operationState,
            onDismiss = {
                showPaymentDialog = null
                viewModel.resetOperationState()
            },
            onConfirm = { payment ->
                viewModel.recordPayment(payment)
            }
        )
    }

    LaunchedEffect(operationState) {
        if (operationState is Resource.Success) {
            // Keep payment dialog open so receipt can show; otherwise toast & reset immediately
            if (showPaymentDialog == null) {
                Toast.makeText(context, operationState.message ?: "Operation successful", Toast.LENGTH_SHORT).show()
                viewModel.resetOperationState()
            } else if (operationState.message?.contains("but ") == true) {
                Toast.makeText(context, operationState.message, Toast.LENGTH_LONG).show()
            }
        } else if (operationState is Resource.Error) {
            Toast.makeText(context, (operationState as Resource.Error).message ?: "Error occurred", Toast.LENGTH_SHORT).show()
            if (showPaymentDialog == null) {
                viewModel.resetOperationState()
            }
        }
    }
}

@Composable
private fun EditTreatmentRecordDialog(
    record: TreatmentRecord,
    onDismiss: () -> Unit,
    onSave: (TreatmentRecord) -> Unit
) {
    var toothNumber by remember(record) { mutableStateOf(record.toothNumber?.toString() ?: "") }
    var dentistName by remember(record) { mutableStateOf(record.dentistName) }
    var diagnosis by remember(record) { mutableStateOf(record.diagnosis) }
    var notes by remember(record) { mutableStateOf(record.notes) }

    val toothInt = toothNumber.toIntOrNull()
    val toothError = toothNumber.isNotBlank() && (toothInt == null || !com.example.avenidodentalclinic.util.DentalChartMapper.isValidFdiNumber(toothInt))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit ${record.treatmentName}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = toothNumber,
                    onValueChange = { toothNumber = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Tooth Number (FDI, e.g. 36)") },
                    isError = toothError,
                    supportingText = if (toothError) { { Text("Enter a valid FDI tooth number (11–48, 51–85)") } } else null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dentistName,
                    onValueChange = { dentistName = it },
                    label = { Text("Attending Dentist") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = diagnosis,
                    onValueChange = { diagnosis = it },
                    label = { Text("Diagnosis") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Clinical Notes") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        record.copy(
                            toothNumber = toothInt,
                            dentistName = dentistName.trim(),
                            diagnosis = diagnosis.trim(),
                            notes = notes.trim()
                        )
                    )
                },
                enabled = !toothError
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun PatientInfoSection(patient: Patient) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = patient.fullName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = colorScheme.onSurface
            )

            if (patient.dateOfBirth.isNotBlank()) {
                InfoItem(Icons.Default.Cake, "Date of Birth", "${patient.dateOfBirth} (Age: ${patient.age ?: "N/A"})")
            } else {
                InfoItem(Icons.Default.Person, "Age", "${patient.age ?: "N/A"}")
            }
            InfoItem(Icons.Default.Wc, "Gender", patient.gender.ifBlank { "Unspecified" })
            InfoItem(Icons.Default.Phone, "Phone", patient.contactNumber.ifBlank { "Not provided" })
            if (patient.email.isNotBlank()) {
                InfoItem(Icons.Default.Email, "Email", patient.email)
            }
            InfoItem(Icons.Default.LocationOn, "Address", patient.address.ifBlank { "Not provided" })
            if (patient.emergencyContact.isNotBlank()) {
                InfoItem(Icons.Default.ContactEmergency, "Emergency Contact", patient.emergencyContact)
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

            Text("Medical History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
            Text(
                patient.medicalHistory.ifBlank { "None reported" },
                style = MaterialTheme.typography.bodyMedium,
                color = colorScheme.onSurfaceVariant
            )

            Text("Allergies", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
            Text(
                patient.allergies.ifBlank { "None reported" },
                style = MaterialTheme.typography.bodyMedium,
                color = if (patient.allergies.isNotBlank()) colorScheme.error else colorScheme.onSurfaceVariant
            )

            if (patient.currentMedications.isNotBlank()) {
                Text("Current Medications", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                Text(patient.currentMedications, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
            }

            if (patient.dentalHistory.isNotBlank()) {
                Text("Dental History", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                Text(patient.dentalHistory, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
            }

            if (patient.notes.isNotBlank()) {
                Text("General Notes", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                Text(patient.notes, style = MaterialTheme.typography.bodyMedium, color = colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun InfoItem(icon: ImageVector, label: String, value: String) {
    val colorScheme = MaterialTheme.colorScheme
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(modifier = Modifier.width(12.dp))
        Column {
            Text(label, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium, color = colorScheme.onSurface)
        }
    }
}

@Composable
fun BillingSummarySection(
    patient: Patient,
    invoices: List<Invoice>,
    onAddCharge: () -> Unit,
    onReceivePayment: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    val totalCharges = invoices.sumOf { it.total }
    val totalPaid = invoices.sumOf { it.amountPaid }
    val remainingBalance = invoices.sumOf { it.balance }.takeIf { invoices.isNotEmpty() } ?: patient.outstandingBalance

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.primary),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(modifier = Modifier.padding(22.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Billing Overview",
                    color = colorScheme.onPrimary.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelMedium
                )
                TextButton(
                    onClick = onAddCharge,
                    colors = ButtonDefaults.textButtonColors(contentColor = colorScheme.onPrimary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add Charge", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        "Remaining Balance",
                        color = colorScheme.onPrimary.copy(alpha = 0.9f),
                        style = MaterialTheme.typography.bodySmall
                    )
                    Text(
                        ValidationUtils.formatCurrency(remainingBalance),
                        color = colorScheme.onPrimary,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                }
                Button(
                    onClick = onReceivePayment,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = colorScheme.primary
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text("Receive Payment", fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = colorScheme.onPrimary.copy(alpha = 0.25f))
            Spacer(modifier = Modifier.height(14.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Total Charges", color = colorScheme.onPrimary.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall)
                    Text(ValidationUtils.formatCurrency(totalCharges), color = colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text("Total Paid", color = colorScheme.onPrimary.copy(alpha = 0.75f), style = MaterialTheme.typography.labelSmall)
                    Text(ValidationUtils.formatCurrency(totalPaid), color = colorScheme.onPrimary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun PaymentHistoryItem(payment: Payment) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.ReceiptLong, contentDescription = null, tint = colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    ValidationUtils.formatCurrency(payment.paymentAmount),
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface
                )
                Text(
                    "${payment.paymentMethod} • ${payment.treatmentName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
                if (payment.referenceNumber.isNotBlank()) {
                    Text(
                        "Ref: ${payment.referenceNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(payment.paymentDate, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                Text(payment.paymentTime, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
fun FileCard(
    file: PatientFile,
    onDelete: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp)
                    .background(colorScheme.primaryContainer.copy(alpha = 0.35f))
            ) {
                if (file.fileUrl.isNotBlank()) {
                    AsyncImage(
                        model = file.fileUrl,
                        contentDescription = file.fileName,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    Icon(
                        Icons.Default.Image,
                        contentDescription = null,
                        modifier = Modifier.align(Alignment.Center).size(48.dp),
                        tint = colorScheme.primary.copy(alpha = 0.5f)
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                        .size(30.dp)
                        .background(colorScheme.surface.copy(alpha = 0.85f), CircleShape)
                ) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = colorScheme.error, modifier = Modifier.size(16.dp))
                }
            }

            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = file.fileName,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = file.uploadDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun FilePreviewDialog(
    file: PatientFile,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable { onDismiss() }
        ) {
            AsyncImage(
                model = file.fileUrl,
                contentDescription = file.fileName,
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.Center)
                    .padding(16.dp),
                contentScale = ContentScale.Fit
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(file.fileName, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(file.uploadDate, color = Color.White.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
            }

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
            ) {
                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
            }
        }
    }
}

@Composable
fun EmptyState(message: String) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            message,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

@Composable
fun TreatmentRecordItem(
    record: TreatmentRecord,
    canEdit: Boolean = true,
    canDelete: Boolean = true,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        record.treatmentName,
                        fontWeight = FontWeight.Bold,
                        color = colorScheme.primary,
                        style = MaterialTheme.typography.titleMedium
                    )
                    val meta = buildList {
                        record.toothNumber?.let { add("Tooth #$it") }
                        if (record.dentistName.isNotBlank()) add("Dr. ${record.dentistName.removePrefix("Dr. ").trim()}")
                    }.joinToString(" • ")
                    if (meta.isNotBlank()) {
                        Text(meta, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
                    }
                }
                Text(record.date, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetailText("Original Price", ValidationUtils.formatCurrency(record.originalPrice))
                    DetailText("Discount", ValidationUtils.formatCurrency(record.discount))
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    DetailText("Amount Paid", ValidationUtils.formatCurrency(record.amountPaid))
                    DetailText(
                        "Balance",
                        ValidationUtils.formatCurrency(record.balance),
                        color = if (record.balance > 0) colorScheme.error else colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val statusColor = when (record.status) {
                    "Paid" -> StatusPaidGreen
                    "Partially Paid" -> StatusPartialAmber
                    else -> colorScheme.error
                }
                Surface(
                    color = statusColor.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = record.status,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }

                Row {
                    if (canEdit) {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit", modifier = Modifier.size(20.dp), tint = colorScheme.primary)
                        }
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete", modifier = Modifier.size(20.dp), tint = colorScheme.error)
                        }
                    }
                }
            }

            if (record.diagnosis.isNotBlank() || record.notes.isNotBlank()) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                if (record.diagnosis.isNotBlank()) {
                    Text("Diagnosis: ${record.diagnosis}", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurface)
                }
                if (record.notes.isNotBlank()) {
                    Text("Notes: ${record.notes}", style = MaterialTheme.typography.bodySmall, color = colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
fun InvoiceItem(
    invoice: Invoice,
    onPayClick: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.Receipt, contentDescription = null, tint = colorScheme.primary)
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(invoice.treatmentName, fontWeight = FontWeight.Bold, color = colorScheme.onSurface)
                Text(
                    "Total: ${ValidationUtils.formatCurrency(invoice.total)} • Bal: ${ValidationUtils.formatCurrency(invoice.balance)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = colorScheme.onSurfaceVariant
                )
                Text(invoice.date, style = MaterialTheme.typography.labelSmall, color = colorScheme.onSurfaceVariant)
            }
            if (onPayClick != null) {
                FilledTonalButton(
                    onClick = onPayClick,
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Text("Pay", fontWeight = FontWeight.Bold)
                }
            } else {
                Surface(
                    color = StatusPaidGreen.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = "Paid",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        color = StatusPaidGreen,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun DetailText(label: String, value: String, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, color = color)
    }
}

@Composable
fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.padding(top = 4.dp)
    )
}
