package com.example.avenidodentalclinic.ui.patient

import android.widget.Toast
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.domain.model.Patient
import com.example.avenidodentalclinic.util.Resource
import com.example.avenidodentalclinic.util.ValidationUtils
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
    var hasLoadedExisting by remember { mutableStateOf(!isEditMode) }

    // Required Information
    var fullName by remember { mutableStateOf("") }
    var selectedDobMillis by remember { mutableStateOf<Long?>(null) }
    var gender by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    // Optional Details
    var email by remember { mutableStateOf("") }
    var emergencyContact by remember { mutableStateOf("") }
    var currentMedications by remember { mutableStateOf("") }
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
    val colorScheme = MaterialTheme.colorScheme

    val age = remember(selectedDobMillis) {
        selectedDobMillis?.let { calculateAge(it) }
    }

    val dobString = remember(selectedDobMillis) {
        selectedDobMillis?.let {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date(it))
        } ?: ""
    }

    LaunchedEffect(existingPatient) {
        val p = existingPatient
        if (isEditMode && p != null && !hasLoadedExisting) {
            fullName = p.fullName
            gender = p.gender
            contact = p.contactNumber
            email = p.email
            address = p.address
            emergencyContact = p.emergencyContact
            currentMedications = p.currentMedications
            dentalHistory = p.dentalHistory
            notes = p.notes
            allergyDetails = p.allergies

            if (p.dateOfBirth.isNotBlank()) {
                runCatching {
                    val date = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).parse(p.dateOfBirth)
                    selectedDobMillis = date?.time
                }
            }

            selectedConditions.clear()
            if (p.medicalHistory.isNotBlank()) {
                val parts = p.medicalHistory.split(", ")
                parts.forEach { part ->
                    if (part.startsWith("Allergy:")) {
                        if (!selectedConditions.contains("Allergy")) selectedConditions.add("Allergy")
                        if (allergyDetails.isBlank()) {
                            allergyDetails = part.removePrefix("Allergy:").trim()
                        }
                    } else if (medicalConditions.contains(part)) {
                        selectedConditions.add(part)
                    }
                }
            }
            if (allergyDetails.isNotBlank() && !selectedConditions.contains("Allergy")) {
                selectedConditions.add("Allergy")
            }
            hasLoadedExisting = true
        }
    }

    val emailError = email.isNotBlank() && !ValidationUtils.isValidEmail(email)
    val phoneError = contact.isNotBlank() && !ValidationUtils.isValidPhone(contact)
    val isStage1Valid = fullName.isNotBlank() &&
        gender.isNotBlank() &&
        address.isNotBlank() &&
        contact.isNotBlank() &&
        !phoneError &&
        !emailError

    Scaffold(
        containerColor = colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(if (isEditMode) "Edit Patient" else "Add New Patient", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorScheme.background)
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 8.dp,
                color = colorScheme.surface
            ) {
                Button(
                    onClick = {
                        val medicalHistoryStr = selectedConditions.joinToString(", ") { condition ->
                            if (condition == "Allergy" && allergyDetails.isNotBlank()) {
                                "Allergy: ${allergyDetails.trim()}"
                            } else {
                                condition
                            }
                        }

                        val resolvedAllergies = when {
                            selectedConditions.contains("Allergy") && allergyDetails.isNotBlank() -> allergyDetails.trim()
                            selectedConditions.contains("Allergy") -> "Reported (unspecified)"
                            else -> ""
                        }

                        val patient = Patient(
                            id = patientId ?: "",
                            fullName = fullName.trim(),
                            dateOfBirth = dobString,
                            age = age ?: existingPatient?.age,
                            gender = gender,
                            contactNumber = contact.trim(),
                            email = email.trim(),
                            address = address.trim(),
                            emergencyContact = emergencyContact.trim(),
                            medicalHistory = medicalHistoryStr,
                            allergies = resolvedAllergies,
                            currentMedications = currentMedications.trim(),
                            dentalHistory = dentalHistory.trim(),
                            notes = notes.trim(),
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
                        .height(54.dp),
                    enabled = hasLoadedExisting && isStage1Valid && state !is Resource.Loading,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    if (state is Resource.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            if (isEditMode) "Save Changes" else "Save Patient",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        if (isEditMode && !hasLoadedExisting) {
            Box(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .padding(horizontal = 20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    "Required Information",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.primary
                )

                OutlinedTextField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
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
                        label = { Text("Gender *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = genderExpanded) },
                        modifier = Modifier
                            .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                            .fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                    ExposedDropdownMenu(
                        expanded = genderExpanded,
                        onDismissRequest = { genderExpanded = false }
                    ) {
                        listOf("Male", "Female", "Other").forEach { selection ->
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
                    label = { Text("Address *") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                OutlinedTextField(
                    value = contact,
                    onValueChange = { contact = it },
                    label = { Text("Contact Number *") },
                    placeholder = { Text("e.g. 09171234567") },
                    isError = phoneError,
                    supportingText = if (phoneError) {
                        { Text("Enter a valid 10 to 13-digit phone number") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Phone,
                        imeAction = ImeAction.Next
                    )
                )

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))

                Text(
                    "Optional Details",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colorScheme.primary
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                        shape = RoundedCornerShape(14.dp)
                    )

                    OutlinedTextField(
                        value = (age ?: existingPatient?.age)?.toString() ?: "",
                        onValueChange = {},
                        label = { Text("Age") },
                        modifier = Modifier.width(88.dp),
                        readOnly = true,
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email (Optional)") },
                    isError = emailError,
                    supportingText = if (emailError) {
                        { Text("Enter a valid email address") }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Email,
                        imeAction = ImeAction.Next
                    )
                )

                OutlinedTextField(
                    value = emergencyContact,
                    onValueChange = { emergencyContact = it },
                    label = { Text("Emergency Contact") },
                    placeholder = { Text("Name & Phone Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                )

                Text(
                    "Medical History",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onBackground
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    medicalConditions.forEach { condition ->
                        FilterChip(
                            selected = selectedConditions.contains(condition),
                            onClick = {
                                if (condition == "None") {
                                    selectedConditions.clear()
                                    selectedConditions.add("None")
                                    allergyDetails = ""
                                } else {
                                    selectedConditions.remove("None")
                                    if (selectedConditions.contains(condition)) {
                                        selectedConditions.remove(condition)
                                        if (condition == "Allergy") allergyDetails = ""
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
                        label = { Text("Specify Allergies") },
                        placeholder = { Text("e.g., Penicillin, Latex, Lidocaine") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp)
                    )
                }

                OutlinedTextField(
                    value = currentMedications,
                    onValueChange = { currentMedications = it },
                    label = { Text("Current Medications") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = dentalHistory,
                    onValueChange = { dentalHistory = it },
                    label = { Text("Dental History") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp)
                )

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("General Notes") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 2,
                    shape = RoundedCornerShape(14.dp)
                )

                Spacer(modifier = Modifier.height(24.dp))
            }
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
        if (state is Resource.Success) {
            Toast.makeText(
                context,
                state.message ?: if (isEditMode) "Patient updated." else "Patient saved.",
                Toast.LENGTH_LONG
            ).show()
            viewModel.resetOperationState()
            onSuccess()
        } else if (state is Resource.Error) {
            Toast.makeText(context, (state as Resource.Error).message ?: "Error occurred", Toast.LENGTH_SHORT).show()
            viewModel.resetOperationState()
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
    return age.coerceAtLeast(0)
}
