package com.example.avenidodentalclinic.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.example.avenidodentalclinic.domain.model.User
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.ui.theme.ThemeViewModel
import com.example.avenidodentalclinic.util.Resource
import kotlinx.coroutines.flow.collectLatest

private val SkyBlue = Color(0xFF2196F3)
private val LightSkyBlue = Color(0xFFE3F2FD)
private val TextBlack = Color(0xFF1A1C1E)
private val TextGray = Color(0xFF757575)
private val BackgroundLightGray = Color(0xFFF8F9FE)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    currentUser: User?,
    onSignOut: () -> Unit,
    onManageStaff: (() -> Unit)? = null,
    themeViewModel: ThemeViewModel = hiltViewModel(),
    settingsViewModel: SettingsViewModel = hiltViewModel()
) {
    var showLogoutDialog by remember { mutableStateOf(false) }
    var showEditClinicDialog by remember { mutableStateOf(false) }
    
    val darkModeEnabled by themeViewModel.isDarkMode.collectAsState()
    val smsEnabled by settingsViewModel.smsEnabled.collectAsState()
    val emailEnabled by settingsViewModel.emailEnabled.collectAsState()
    val clinicProfile by settingsViewModel.clinicProfile.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(Unit) {
        settingsViewModel.updateResult.collectLatest { resource ->
            when (resource) {
                is Resource.Success -> {
                    Toast.makeText(context, "Clinic profile updated successfully", Toast.LENGTH_SHORT).show()
                    showEditClinicDialog = false
                }
                is Resource.Error -> {
                    Toast.makeText(context, resource.message ?: "Update failed", Toast.LENGTH_SHORT).show()
                }
                else -> {}
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        "Settings", 
                        fontWeight = FontWeight.Black,
                        style = MaterialTheme.typography.headlineMedium,
                        color = TextBlack
                    ) 
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = BackgroundLightGray
                ),
                modifier = Modifier.padding(top = 8.dp)
            )
        },
        containerColor = BackgroundLightGray
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            // 1. Clinic Profile Section
            SettingsSection(
                title = "Clinic Profile",
                action = {
                    IconButton(
                        onClick = { showEditClinicDialog = true },
                        modifier = Modifier
                            .size(36.dp)
                            .background(LightSkyBlue, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Edit Clinic Profile",
                            tint = SkyBlue,
                            modifier = Modifier.size(18.dp)
                        )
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
                    subtitle = currentUser?.name ?: "Doctor"
                )
                SettingsItem(
                    icon = Icons.Rounded.Email,
                    title = "Email Address",
                    subtitle = currentUser?.email ?: "admin@avenido.com"
                )
                SettingsItem(
                    icon = Icons.Rounded.Badge,
                    title = "Role / Position",
                    subtitle = "${currentUser?.role?.name ?: "ADMIN"} (${currentUser?.position?.ifBlank { "Staff" } ?: "Admin"})"
                )
            }

            if (currentUser?.role == UserRole.ADMIN && onManageStaff != null) {
                // Admin Management Section
                SettingsSection(title = "Administration") {
                    SettingsItem(
                        icon = Icons.Rounded.Group,
                        title = "Staff Account Management",
                        subtitle = "Manage staff accounts & monitor activity logs",
                        onClick = onManageStaff
                    )
                }
            }

            // 3. Appearance Section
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
                                .background(LightSkyBlue, RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DarkMode,
                                contentDescription = null,
                                tint = SkyBlue,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Text(text = "Dark Mode", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium, color = TextBlack)
                    }
                    Switch(
                        checked = darkModeEnabled,
                        onCheckedChange = { themeViewModel.toggleDarkMode(it) },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SkyBlue
                        )
                    )
                }
                SettingsItem(
                    icon = Icons.Rounded.Info,
                    title = "App Version",
                    subtitle = "1.2 (Build 3)"
                )
            }

            // 4. Communication Section
            SettingsSection(title = "Communication") {
                CommunicationToggle(
                    title = "SMS Notifications",
                    icon = Icons.Rounded.Sms,
                    checked = smsEnabled,
                    onCheckedChange = { settingsViewModel.toggleSmsNotifications(it) }
                )
                CommunicationToggle(
                    title = "Email Notifications",
                    icon = Icons.Rounded.Mail,
                    checked = emailEnabled,
                    onCheckedChange = { settingsViewModel.toggleEmailNotifications(it) }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Sign Out Button
            Button(
                onClick = { showLogoutDialog = true },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color.Black
                ),
                shape = RoundedCornerShape(20.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 1.dp)
            ) {
                Icon(imageVector = Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = Color.Black)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = "Sign Out", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }

            Spacer(modifier = Modifier.height(48.dp))
        }
    }

    if (showLogoutDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutDialog = false },
            title = { Text("Sign Out", fontWeight = FontWeight.Bold, color = TextBlack) },
            text = { Text("Are you sure you want to sign out?", color = TextGray) },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = Color.Black)
                ) {
                    Text("Sign Out", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showLogoutDialog = false }) {
                    Text("Cancel", color = TextGray)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(28.dp)
        )
    }

    if (showEditClinicDialog) {
        var clinicName by remember { mutableStateOf(clinicProfile.name) }
        var address by remember { mutableStateOf(clinicProfile.address) }
        var contactNumber by remember { mutableStateOf(clinicProfile.contactNumber) }
        val isLoading = settingsViewModel.updateResult.collectAsState(initial = null).value is Resource.Loading

        AlertDialog(
            onDismissRequest = { if (!isLoading) showEditClinicDialog = false },
            title = { Text("Edit Clinic Profile", fontWeight = FontWeight.Black, color = TextBlack) },
            text = {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(top = 12.dp)
                ) {
                    OutlinedTextField(
                        value = clinicName,
                        onValueChange = { clinicName = it },
                        label = { Text("Clinic Name") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        enabled = !isLoading,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SkyBlue,
                            focusedLabelColor = SkyBlue
                        )
                    )
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Address") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        enabled = !isLoading,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SkyBlue,
                            focusedLabelColor = SkyBlue
                        )
                    )
                    OutlinedTextField(
                        value = contactNumber,
                        onValueChange = { contactNumber = it },
                        label = { Text("Contact Number") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        singleLine = true,
                        enabled = !isLoading,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = SkyBlue,
                            focusedLabelColor = SkyBlue
                        )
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
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SkyBlue, contentColor = Color.White),
                    modifier = Modifier.height(48.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = Color.White,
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
                    enabled = !isLoading
                ) {
                    Text("Cancel", color = TextGray)
                }
            },
            containerColor = Color.White,
            shape = RoundedCornerShape(28.dp)
        )
    }
}

@Composable
fun SettingsSection(
    title: String,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp, start = 4.dp, end = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = TextBlack,
                fontWeight = FontWeight.Bold
            )
            action?.invoke()
        }
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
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
    Surface(
        onClick = { onClick?.invoke() },
        color = Color.Transparent,
        enabled = onClick != null
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(LightSkyBlue, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SkyBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = title, 
                    style = MaterialTheme.typography.bodyLarge, 
                    fontWeight = FontWeight.Bold,
                    color = TextBlack
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextGray
                    )
                }
            }
        }
    }
}

@Composable
fun CommunicationToggle(
    title: String,
    icon: ImageVector,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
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
                    .background(LightSkyBlue, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = SkyBlue,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Text(text = title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = TextBlack)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = SkyBlue
            )
        )
    }
}
