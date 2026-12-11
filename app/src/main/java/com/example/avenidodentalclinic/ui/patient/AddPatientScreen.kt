package com.example.avenidodentalclinic.ui.patient

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.util.Resource
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddPatientScreen(
    patientId: String? = null,
    onSuccess: () -> Unit,
    onBack: () -> Unit,
    viewModel: PatientViewModel = hiltViewModel()
) {
    val isEditMode = patientId != null
    val existingPatient by if (isEditMode) {
        viewModel.getPatientById(patientId!!).collectAsState(initial = null)
    } else {
        remember { mutableStateOf(null) }
    }

    // Stage 1 (Required)
    var fullName by remember { mutableStateOf("") }
    var selectedDobMillis by remember { mutableStateOf<Long?>(null) }
    var gender by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }

    // Stage 2 (Optional)
    var email by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var emergencyContact by remember { mutableStateOf("") }
    var dentalHistory by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }
    
    // Medical History Chips
    val medicalConditions = listOf("Diabetes", "Hypertension", "Asthma", "Heart Disease", "Allergy", "Pregnant", "None")
    val selectedConditions = remember { mutableStateListOf<String>() }
    var allergyDetails by remember { mutableStateOf("") }

    val state by viewModel.patientOperationState.collectAsState()
    val context = LocalContext.current
    var showDatePicker by remember { mutableStateOf(false) }
    var genderExpanded by remember { mutableStateOf(false) }

    val age = remember(selectedDobMillis) {
        selectedDobMillis?.let { calculateAge(it) }
    }
    
    val dobString = remember(selectedDobMillis) {
        selectedDobMillis?.let { 
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it))
        } ?: ""
    }

    LaunchedEffect(existingPatient) {
        existingPatient?.let { p ->
            fullName = p.fullName
            gender = p.gender
            contact = p.contactNumber
            email = p.email
            address = p.address
            emergencyContact = p.emergencyContact
            dentalHistory = p.dentalHistory
            notes = p.notes
            
            try {
                val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(p.dateOfBirth)
                selectedDobMillis = date?.time
            } catch (e: Exception) {
                // Ignore parse errors
            }

            if (p.medicalHistory.isNotBlank()) {
                selectedConditions.clear()
                val parts = p.medicalHistory.split(", ")
                parts.forEach { part ->
                    if (part.startsWith("Allergy:")) {
                        selectedConditions.add("Allergy")
                        allergyDetails = part.removePrefix("Allergy: ").trim()
                    } else if (medicalConditions.contains(part)) {
                        selectedConditions.add(part)
                    }
                }
            }
        }
    }

    val isStage1Valid = fullName.isNotBlank() && gender.isNotBlank() && address.isNotBlank() && contact.isNotBlank()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) "Edit Patient" else "Add New Patient", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Button(
                    onClick = {
                        val medicalHistoryStr = selectedConditions.joinToString(", ") { condition ->
                            if (condition == "Allergy" && allergyDetails.isNotBlank()) "Allergy: $allergyDetails" else condition
                        }
                        
                        val patient = Patient(
                            id = patientId ?: "",
                            fullName = fullName,
                            dateOfBirth = dobString,
                            age = age,
                            gender = gender,
                            contactNumber = contact,
                            email = email,
                            address = address,
                            emergencyContact = emergencyContact,
                            medicalHistory = medicalHistoryStr,
                            dentalHistory = dentalHistory,
                            notes = notes,
                            outstandingBalance = existingPatient?.outstandingBalance ?: 0.0
                        )
                        
                        if (isEditMode) {
                            viewModel.updatePatient(patient)
                        } else {
                            viewModel.addPatient(patient)
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp)
                        .height(56.dp),
                    enabled = isStage1Valid && state !is Resource.Loading,
                    shape = MaterialTheme.shapes.medium
                ) {
                    if (state is Resource.Loading) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                    } else {
                        Text(if (isEditMode) "Save Changes" else "Save Patient", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .padding(horizontal = 20.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // STAGE 1: REQUIRED
            Text("Required Information", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            
            OutlinedTextField(
                value = fullName,
                onValueChange = { fullName = it },
                label = { Text("Full Name") },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )

            ExposedDropdownMenuBox(
                expanded = genderExpanded,
                onExpandedChange = { genderExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = gender,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Gender") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded) },
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                )
                ExposedDropdownMenu(
                    expanded = genderExpanded,
                    onDismissRequest = { genderExpanded = false }
                ) {
                    listOf("Male", "Female").forEach { selection ->
                        DropdownMenuItem(
                            text = { Text(selection) },
                            onClick = {
                                gender = selection
                                genderExpanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Address") },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )

            OutlinedTextField(
                value = contact,
                onValueChange = { contact = it },
                label = { Text("Contact Number") },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )

            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

            // STAGE 2: OPTIONAL
            Text("Optional Details", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                OutlinedTextField(
                    value = dobString,
                    onValueChange = {},
                    label = { Text("Date of Birth") },
                    modifier = Modifier.weight(1f),
                    readOnly = true,
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.CalendarMonth, contentDescription = "Select Date")
                        }
                    },
                    shape = MaterialTheme.shapes.medium
                )

                OutlinedTextField(
                    value = if (selectedDobMillis != null) age?.toString() ?: "" else "",
                    onValueChange = {},
                    label = { Text("Age") },
                    modifier = Modifier.width(80.dp),
                    readOnly = true,
                    shape = MaterialTheme.shapes.medium
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = { email = it },
                label = { Text("Email (Optional)") },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )

            OutlinedTextField(
                value = emergencyContact,
                onValueChange = { emergencyContact = it },
                label = { Text("Emergency Contact") },
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium
            )

            Text("Medical History", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                medicalConditions.forEach { condition ->
                    FilterChip(
                        selected = selectedConditions.contains(condition),
                        onClick = {
                            if (condition == "None") {
                                selectedConditions.clear()
                                selectedConditions.add("None")
                            } else {
                                selectedConditions.remove("None")
                                if (selectedConditions.contains(condition)) {
                                    selectedConditions.remove(condition)
                                } else {
                                    selectedConditions.add(condition)
                                }
                            }
                        },
                        label = { Text(condition) }
                    )
                }
            }

            if (selectedConditions.contains("Allergy")) {
                OutlinedTextField(
                    value = allergyDetails,
                    onValueChange = { allergyDetails = it },
                    label = { Text("Please specify allergies") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.medium
                )
            }

            OutlinedTextField(
                value = dentalHistory,
                onValueChange = { dentalHistory = it },
                label = { Text("Dental History") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                shape = MaterialTheme.shapes.medium
            )

            OutlinedTextField(
                value = notes,
                onValueChange = { notes = it },
                label = { Text("General Notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                shape = MaterialTheme.shapes.medium
            )

            Spacer(modifier = Modifier.height(100.dp)) // Extra space for sticky button
        }
    }

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDobMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    selectedDobMillis = datePickerState.selectedDateMillis
                    showDatePicker = false
                }) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    LaunchedEffect(state) {
        if (state is Resource.Success && fullName.isNotEmpty()) {
            if (isEditMode) {
                Toast.makeText(context, state.message ?: "Patient information updated successfully.", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(context, state.message ?: "Patient saved successfully.", Toast.LENGTH_LONG).show()
            }
            onSuccess()
        } else if (state is Resource.Error) {
            Toast.makeText(context, (state as Resource.Error).message ?: "Error occurred", Toast.LENGTH_SHORT).show()
        }
    }
}

private fun calculateAge(dobMillis: Long): Int {
    val dob = Calendar.getInstance().apply { timeInMillis = dobMillis }
    val today = Calendar.getInstance()
    var age = today.get(Calendar.YEAR) - dob.get(Calendar.YEAR)
    if (today.get(Calendar.DAY_OF_YEAR) < dob.get(Calendar.DAY_OF_YEAR)) {
        age--
    }
    return age
}
