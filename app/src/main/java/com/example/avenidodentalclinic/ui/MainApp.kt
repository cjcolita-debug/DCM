package com.example.avenidodentalclinic.ui

import android.util.Log
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.*
import androidx.navigation.navArgument
import com.example.avenidodentalclinic.domain.model.UserRole
import com.example.avenidodentalclinic.ui.auth.AuthViewModel
import com.example.avenidodentalclinic.ui.auth.LoginScreen
import com.example.avenidodentalclinic.ui.auth.RegisterScreen
import com.example.avenidodentalclinic.ui.billing.AddInvoiceScreen
import com.example.avenidodentalclinic.ui.billing.BillingScreen
import com.example.avenidodentalclinic.ui.components.ComingSoonScreen
import com.example.avenidodentalclinic.ui.dashboard.DashboardScreen
import com.example.avenidodentalclinic.ui.dashboard.StaffDashboardScreen
import com.example.avenidodentalclinic.ui.patient.AddPatientScreen
import com.example.avenidodentalclinic.ui.patient.AddTreatmentRecordScreen
import com.example.avenidodentalclinic.ui.patient.PatientProfileScreen
import com.example.avenidodentalclinic.ui.patient.PatientListScreen
import com.example.avenidodentalclinic.ui.patient.PatientProfileViewModel
import com.example.avenidodentalclinic.ui.notifications.NotificationsScreen
import com.example.avenidodentalclinic.ui.notifications.NotificationsViewModel
import com.example.avenidodentalclinic.ui.settings.SettingsScreen
import com.example.avenidodentalclinic.ui.staff.StaffManagementScreen
import com.example.avenidodentalclinic.ui.treatment.AddTreatmentScreen
import com.example.avenidodentalclinic.ui.treatment.TreatmentListScreen

@Composable
fun MainApp(
    viewModel: AuthViewModel = hiltViewModel(),
    notificationsViewModel: NotificationsViewModel = hiltViewModel()
) {
    val navController = rememberNavController()
    val currentUser by viewModel.currentUser.collectAsState()
    val unreadNotificationsCount by notificationsViewModel.unreadCount.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }

    val currentRoute = currentDestination?.route
    val showBottomBar = currentUser != null && 
        currentRoute != null && 
        !currentRoute.startsWith("coming_soon") && 
        currentRoute in listOf(
            Screen.Dashboard.route,
            Screen.PatientList.route,
            Screen.Notifications.route,
            Screen.Reports.route,
            "treatments",
            Screen.Settings.route
        )

    val SkyBlue = Color(0xFF2196F3)
    val LightSkyBlue = Color(0xFFE3F2FD)

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = Color.White,
                    tonalElevation = 8.dp
                ) {
                    val items = listOf(
                        NavigationItem("Home", Screen.Dashboard.route, Icons.Default.Home),
                        NavigationItem("Patients", Screen.PatientList.route, Icons.Default.People),
                        NavigationItem("Treatments", "treatments", Icons.Default.MedicalServices),
                        NavigationItem("Notifications", Screen.Notifications.route, Icons.Default.Notifications),
                        NavigationItem("Settings", Screen.Settings.route, Icons.Default.Settings)
                    )

                    items.forEach { item ->
                        val isSelected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                        NavigationBarItem(
                            icon = { 
                                BadgedBox(
                                    badge = {
                                        if (item.route == Screen.Notifications.route && unreadNotificationsCount > 0) {
                                            Badge {
                                                Text(unreadNotificationsCount.toString())
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        item.icon, 
                                        contentDescription = item.title,
                                        tint = if (isSelected) SkyBlue else Color.Black
                                    )
                                }
                            },
                            label = { 
                                Text(
                                    item.title,
                                    color = if (isSelected) SkyBlue else Color.Black,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                ) 
                            },
                            selected = isSelected,
                            onClick = {
                                navController.navigate(item.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = LightSkyBlue,
                                selectedIconColor = SkyBlue,
                                unselectedIconColor = Color.Black,
                                selectedTextColor = SkyBlue,
                                unselectedTextColor = Color.Black
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = if (currentUser == null) Screen.Login.route else Screen.Dashboard.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Login.route) {
                LoginScreen(
                    onLoginSuccess = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    },
                    onNavigateToRegister = {
                        navController.navigate(Screen.Register.route)
                    }
                )
            }
            composable(Screen.Register.route) {
                RegisterScreen(
                    onRegisterSuccess = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Register.route) { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        navController.navigate(Screen.Login.route)
                    }
                )
            }
            composable(Screen.Dashboard.route) {
                if (currentUser?.role == UserRole.STAFF) {
                    StaffDashboardScreen(
                        currentUser = currentUser,
                        onAddPatient = { navController.navigate("add_patient") },
                        onAddTreatment = { navController.navigate("add_treatment") },
                        onPatientClick = { patientId ->
                            navController.navigate(Screen.PatientProfile.createRoute(patientId))
                        }
                    )
                } else {
                    DashboardScreen(
                        onAddPatient = { navController.navigate("add_patient") },
                        onAddTreatment = { navController.navigate("add_treatment") },
                        onPatientClick = { patientId ->
                            Log.d("Navigation", "Dashboard: Navigating to patient profile with ID: $patientId")
                            navController.navigate(Screen.PatientProfile.createRoute(patientId))
                        },
                        onManageStaff = {
                            navController.navigate(Screen.StaffManagement.route)
                        }
                    )
                }
            }
            
            // Patients
            composable(Screen.PatientList.route) {
                PatientListScreen(
                    onPatientClick = { patientId ->
                        Log.d("Navigation", "PatientList: Navigating to patient profile with ID: $patientId")
                        navController.navigate(Screen.PatientProfile.createRoute(patientId))
                    },
                    onAddPatientClick = {
                        navController.navigate("add_patient")
                    }
                )
            }
            composable("add_patient") {
                AddPatientScreen(onSuccess = { navController.popBackStack() }, onBack = { navController.popBackStack() })
            }
            
            composable(
                route = Screen.PatientProfile.route,
                arguments = listOf(navArgument("patientId") { type = NavType.StringType })
            ) {
                PatientProfileScreen(
                    onBack = { navController.popBackStack() },
                    onEditPatient = { id -> navController.navigate(Screen.EditPatient.createRoute(id)) },
                    onAddTreatment = { id -> navController.navigate(Screen.AddTreatmentRecord.createRoute(id)) },
                    onAddCharge = { id -> navController.navigate(Screen.AddInvoice.createRoute(id)) },
                    currentUser = currentUser
                )
            }
            
            composable(
                route = Screen.EditPatient.route,
                arguments = listOf(navArgument("patientId") { type = NavType.StringType })
            ) { backStackEntry ->
                val patientId = backStackEntry.arguments?.getString("patientId")
                AddPatientScreen(
                    patientId = patientId,
                    onSuccess = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(
                route = Screen.AddTreatmentRecord.route,
                arguments = listOf(navArgument("patientId") { type = NavType.StringType })
            ) { backStackEntry ->
                val patientProfileViewModel: PatientProfileViewModel = hiltViewModel(backStackEntry)
                val patient by patientProfileViewModel.patient.collectAsState()
                
                patient?.let {
                    AddTreatmentRecordScreen(
                        patient = it,
                        onSuccess = { navController.popBackStack() },
                        onBack = { navController.popBackStack() },
                        detailViewModel = patientProfileViewModel
                    )
                }
            }

            // Treatments
            composable("treatments") {
                TreatmentListScreen(onAddTreatment = { navController.navigate("add_treatment") })
            }
            composable("add_treatment") {
                AddTreatmentScreen(onSuccess = { navController.popBackStack() }, onBack = { navController.popBackStack() })
            }

            // Notifications
            composable(Screen.Notifications.route) {
                NotificationsScreen()
            }

            // Billing
            composable(Screen.Billing.route) {
                BillingScreen(
                    onAddInvoice = { navController.navigate(Screen.AddInvoice.createRoute()) },
                    currentUser = currentUser
                )
            }
            composable(
                route = Screen.AddInvoice.route,
                arguments = listOf(navArgument("patientId") { 
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                })
            ) { backStackEntry ->
                val patientId = backStackEntry.arguments?.getString("patientId")
                AddInvoiceScreen(
                    patientId = patientId,
                    onSuccess = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            composable(Screen.Settings.route) {
                SettingsScreen(
                    currentUser = currentUser,
                    onSignOut = {
                        viewModel.logout()
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    },
                    onManageStaff = {
                        navController.navigate(Screen.StaffManagement.route)
                    }
                )
            }
            composable(Screen.StaffManagement.route) {
                if (currentUser?.role != UserRole.ADMIN) {
                    // Block unauthorized manual navigation URL access
                    LaunchedEffect(Unit) {
                        navController.popBackStack()
                    }
                } else {
                    StaffManagementScreen(
                        onBack = { navController.popBackStack() }
                    )
                }
            }
            composable(Screen.ComingSoon.route) { backStackEntry ->
                val featureName = backStackEntry.arguments?.getString("featureName") ?: "Feature"
                ComingSoonScreen(
                    featureName = featureName,
                    onBack = {
                        navController.navigate(Screen.Dashboard.route) {
                            popUpTo(Screen.Dashboard.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Reports.route) { 
                ComingSoonScreen(featureName = "Reports", onBack = { navController.popBackStack() })
            }
        }
    }
}

data class NavigationItem(val title: String, val route: String, val icon: ImageVector)
