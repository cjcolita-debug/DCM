package com.example.avenidodentalclinic.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.BuildConfig
import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.ui.theme.ThemeViewModel
import com.example.avenidodentalclinic.util.Resource
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentUser: User?,
    onSignOut: () -> Unit,
    onManageStaff: (() -> Unit)? = null,
    onOpenBilling: (() -> Unit)? = null,
    onOpenReports: (() -> Unit)? = null,
    themeViewModel: ThemeViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showEditClinicDialog by remember { mutableStateOf(false) }
    var isSavingClinic by remember { mutableStateOf(false) }

    val darkModeEnabled by themeViewModel.isDarkMode.collectAsState()
    val emailEnabled by settingsViewModel.emailEnabled.collectAsState()
    val clinicProfile by settingsViewModel.clinicProfile.collectAsState()
    val context = LocalContext.current
    val colorScheme = MaterialTheme.colorScheme

    LaunchedEffect(Unit) {
        settingsViewModel.updateResult.collectLatest { resource ->
            when (resource) {
                is Resource.Loading -> isSavingClinic = true
                is Resource.Success -> {
                    isSavingClinic = false
                    Toast.makeText(context, "Clinic profile updated successfully", Toast.LENGTH_SHORT).show()
                    showEditClinicDialog = false
                }
                is Resource.Error -> {
                    isSavingClinic = false
                    Toast.makeText(context, resource.message ?: "Update failed", Toast.LENGTH_SHORT).show()
                }
                else -> isSavingClinic = false
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        "Settings",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.headlineSmall
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background
                )
            )
        },
        containerColor = colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Spacer(modifier = Modifier.height(4.dp))

            // 1. Clinic Profile Section
            SettingsSection(
                title = "Clinic Profile",
                action = {
                    if (currentUser?.role == UserRole.ADMIN) {
                        IconButton(
                            onClick = { showEditClinicDialog = true },
                            modifier = Modifier
                                .size(36.dp)
                                .background(colorScheme.primaryContainer, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Edit,
                                contentDescription = "Edit Clinic Profile",
                                tint = colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            ) {
                SettingsItem(
                    icon = Icons.Rounded.Store,
                    title = "Clinic Name",
                    subtitle = clinicProfile.name
                )
                SettingsItem(
                    icon = Icons.Rounded.LocationOn,
                    title = "Address",
                    subtitle = clinicProfile.address
                )
                SettingsItem(
                    icon = Icons.Rounded.Phone,
                    title = "Contact Number",
                    subtitle = clinicProfile.contactNumber
                )
            }

            // 2. Account Section
            SettingsSection(title = "Account") {
                SettingsItem(
                    icon = Icons.Rounded.Person,
                    title = "Name",
                    subtitle = currentUser?.name?.ifBlank { "Clinic User" } ?: "Clinic User"
                )
                SettingsItem(
                    icon = Icons.Rounded.Email,
                    title = "Email Address",
                    subtitle = currentUser?.email?.ifBlank { "Not set" } ?: "Not set"
                )
                SettingsItem(
                    icon = Icons.Rounded.Badge,
                    title = "Role / Position",
                    subtitle = buildString {
                        append(currentUser?.role?.name ?: "STAFF")
                        val pos = currentUser?.position?.takeIf { it.isNotBlank() }
                        if (pos != null) append(" • $pos")
                    }
                )
            }

            // 3. Clinic Operations & Administration
            SettingsSection(title = "Clinic Tools") {
                if (onOpenBilling != null) {
                    SettingsItem(
                        icon = Icons.Rounded.Payments,
                        title = "Billing & Invoices",
                        subtitle = "Manage patient invoices and payment collections",
                        onClick = onOpenBilling
                    )
                }
                if (onOpenReports != null) {
                    SettingsItem(
                        icon = Icons.Rounded.Assessment,
                        title = "Clinic Reports",
                        subtitle = "View revenue, collection rates, and top treatments",
                        onClick = onOpenReports
                    )
                }
                if (currentUser?.role == UserRole.ADMIN && onManageStaff != null) {
                    SettingsItem(
                        icon = Icons.Rounded.Group,
                        title = "Staff Account Management",
                        subtitle = "Manage staff accounts & monitor activity logs",
                        onClick = onManageStaff
                    )
                }
            }

            // 4. Appearance Section
            SettingsSection(title = "Appearance") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Dark Mode",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = colorScheme.onSurface
                        )
                    }
                    Switch(
                        checked = darkModeEnabled,
                        onCheckedChange = { themeViewModel.toggleDarkMode(it) }
                    )
                }
                SettingsItem(
                    icon = Icons.Rounded.Info,
                    title = "App Version",
                    subtitle = "${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE})"
                )
            }

            // 5. Communication Section
            SettingsSection(title = "Communication") {
                CommunicationToggle(
                    title = "Email Notifications",
                    subtitle = "Welcome & payment receipt emails",
                    icon = Icons.Rounded.Mail,
                    checked = emailEnabled,
                    onCheckedChange = { settingsViewModel.toggleEmailNotifications(it) }
                )
            }

            // Sign Out Button
            OutlinedButton(
                onClick = { showLogoutDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = colorScheme.surface,
                    contentColor = colorScheme.error
                ),
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(imageVector = Icons.AutoMirrored.Rounded.Logout, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Sign Out", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Sign Out", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to sign out of your account?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = colorScheme.error)
                ) {
                    Text("Sign Out", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }

    if (showEditClinicDialog) {
        var clinicName by remember { mutableStateOf(clinicProfile.name) }
        var address by remember { mutableStateOf(clinicProfile.address) }
        var contactNumber by remember { mutableStateOf(clinicProfile.contactNumber) }

        AlertDialog(
            onDismissRequest = { if (!isSavingClinic) showEditClinicDialog = false },
            title = { Text("Edit Clinic Profile", fontWeight = FontWeight.Bold) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    OutlinedTextField(
                        value = clinicName,
                        onValueChange = { clinicName = it },
                        label = { Text("Clinic Name *") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        enabled = !isSavingClinic
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Address *") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        enabled = !isSavingClinic
                    )
                    OutlinedTextField(
                        value = contactNumber,
                        onValueChange = { contactNumber = it },
                        label = { Text("Contact Number *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        singleLine = true,
                        enabled = !isSavingClinic
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (clinicName.isNotBlank() && address.isNotBlank() && contactNumber.isNotBlank()) {
                            settingsViewModel.updateClinicProfile(clinicName, address, contactNumber)
                        } else {
                            Toast.makeText(context, "All fields are required", Toast.LENGTH_SHORT).show()
                        }
                    },
                    enabled = !isSavingClinic,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    if (isSavingClinic) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            color = colorScheme.onPrimary,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Text("Save Changes", fontWeight = FontWeight.Bold)
                    }
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showEditClinicDialog = false },
                    enabled = !isSavingClinic
                ) {
                    Text("Cancel")
                }
            },
            shape = RoundedCornerShape(24.dp)
        )
    }
}

@Composable
fun SettingsSection(
    title: String,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp, start = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = colorScheme.onBackground,
                fontWeight = FontWeight.Bold
            )
            action?.invoke()
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)
            ) {
                content()
            }
        }
    }
}

@Composable
fun SettingsItem(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null
) {
    val colorScheme = MaterialTheme.colorScheme
    Surface(
        onClick = { onClick?.invoke() },
        color = Color.Transparent,
        enabled = onClick != null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colorScheme.onSurfaceVariant
                    )
                }
            }
            if (onClick != null) {
                Icon(
                    imageVector = Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
fun CommunicationToggle(
    title: String,
    subtitle: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colorScheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(colorScheme.primaryContainer, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = colorScheme.onSurfaceVariant
                )
            }
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange
        )
    }
}
