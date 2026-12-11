package com.example.avenidodentalclinic.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.example.avenidodentalclinic.ui.notifications.NotificationsScreen
import com.example.avenidodentalclinic.ui.notifications.NotificationsViewModel
import com.example.avenidodentalclinic.ui.patient.AddPatientScreen
import com.example.avenidodentalclinic.ui.patient.AddTreatmentRecordScreen
import com.example.avenidodentalclinic.ui.patient.PatientListScreen
import com.example.avenidodentalclinic.ui.patient.PatientProfileScreen
import com.example.avenidodentalclinic.ui.patient.PatientProfileViewModel
import com.example.avenidodentalclinic.ui.reports.ReportsScreen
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
    val isAuthResolved by viewModel.isAuthResolved.collectAsState()
    val unreadNotificationsCount by notificationsViewModel.unreadCount.collectAsState()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination
    val snackbarHostState = remember { SnackbarHostState() }
    val colorScheme = MaterialTheme.colorScheme

    if (!isAuthResolved) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = colorScheme.background
        ) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = colorScheme.primary)
            }
        }
        return
    }

    val currentRoute = currentDestination?.route
    val topLevelRoutes = listOf(
        Screen.Dashboard.route,
        Screen.PatientList.route,
        "treatments",
        Screen.Notifications.route,
        Screen.Settings.route
    )

    // Keep auth navigation synchronized if session expires or account gets deactivated
    LaunchedEffect(currentUser, currentRoute) {
        val isAuthRoute = currentRoute == Screen.Login.route || currentRoute == Screen.Register.route
        if (currentUser == null && currentRoute != null && !isAuthRoute) {
            navController.navigate(Screen.Login.route) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    val showBottomBar = currentUser != null && currentRoute in topLevelRoutes

    val navigateToTopLevel: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        containerColor = colorScheme.background,
        bottomBar = {
            if (showBottomBar) {
                NavigationBar(
                    containerColor = colorScheme.surface,
                    tonalElevation = 4.dp
                ) {
                    val items = listOf(
                        NavigationItem("Home", Screen.Dashboard.route, Icons.Default.Home),
                        NavigationItem("Patients", Screen.PatientList.route, Icons.Default.People),
                        NavigationItem("Treatments", "treatments", Icons.Default.MedicalServices),
                        NavigationItem("Alerts", Screen.Notifications.route, Icons.Default.Notifications),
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
                                                Text(
                                                    if (unreadNotificationsCount > 99) "99+" else unreadNotificationsCount.toString()
                                                )
                                            }
                                        }
                                    }
                                ) {
                                    Icon(
                                        item.icon,
                                        contentDescription = item.title
                                    )
                                }
                            },
                            label = {
                                Text(
                                    item.title,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    maxLines = 1
                                )
                            },
                            selected = isSelected,
                            onClick = { navigateToTopLevel(item.route) },
                            colors = NavigationBarItemDefaults.colors(
                                indicatorColor = colorScheme.primaryContainer,
                                selectedIconColor = colorScheme.primary,
                                unselectedIconColor = colorScheme.onSurfaceVariant,
                                selectedTextColor = colorScheme.primary,
                                unselectedTextColor = colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        val initialDestination = remember {
            if (currentUser == null) Screen.Login.route else Screen.Dashboard.route
        }

        NavHost(
            navController = navController,
            startDestination = initialDestination,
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
                            popUpTo(Screen.Login.route) { inclusive = true }
                        }
                    },
                    onNavigateToLogin = {
                        navController.popBackStack()
                    }
                )
            }
            composable(Screen.Dashboard.route) {
                if (currentUser?.role == UserRole.ADMIN) {
                    DashboardScreen(
                        currentUser = currentUser,
                        unreadNotificationsCount = unreadNotificationsCount,
                        onAddPatient = { navController.navigate("add_patient") },
                        onAddTreatment = { navController.navigate("add_treatment") },
                        onOpenBilling = { navController.navigate(Screen.Billing.route) },
                        onOpenReports = { navController.navigate(Screen.Reports.route) },
                        onOpenNotifications = { navigateToTopLevel(Screen.Notifications.route) },
                        onPatientClick = { patientId ->
                            navController.navigate(Screen.PatientProfile.createRoute(patientId))
                        },
                        onManageStaff = {
                            navController.navigate(Screen.StaffManagement.route)
                        }
                    )
                } else {
                    StaffDashboardScreen(
                        currentUser = currentUser,
                        unreadNotificationsCount = unreadNotificationsCount,
                        onAddPatient = { navController.navigate("add_patient") },
                        onOpenBilling = { navController.navigate(Screen.Billing.route) },
                        onOpenReports = { navController.navigate(Screen.Reports.route) },
                        onOpenNotifications = { navigateToTopLevel(Screen.Notifications.route) },
                        onOpenPatients = { navigateToTopLevel(Screen.PatientList.route) },
                        onPatientClick = { patientId ->
                            navController.navigate(Screen.PatientProfile.createRoute(patientId))
                        }
                    )
                }
            }

            // Patients
            composable(Screen.PatientList.route) {
                PatientListScreen(
                    onPatientClick = { patientId ->
                        navController.navigate(Screen.PatientProfile.createRoute(patientId))
                    },
                    onAddPatientClick = {
                        navController.navigate("add_patient")
                    }
                )
            }
            composable("add_patient") {
                AddPatientScreen(
                    onSuccess = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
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
                val isLoading by patientProfileViewModel.isLoadingPatient.collectAsState()

                when {
                    isLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                    patient != null -> {
                        AddTreatmentRecordScreen(
                            patient = patient!!,
                            defaultDentistName = currentUser?.name ?: "",
                            onSuccess = { navController.popBackStack() },
                            onBack = { navController.popBackStack() },
                            detailViewModel = patientProfileViewModel
                        )
                    }
                    else -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("Patient not found")
                        }
                    }
                }
            }

            // Treatments
            composable("treatments") {
                TreatmentListScreen(
                    onAddTreatment = { navController.navigate("add_treatment") },
                    currentUser = currentUser
                )
            }
            composable("add_treatment") {
                if (!com.example.avenidodentalclinic.domain.model.RolePermissions.canManageTreatmentCatalog(currentUser)) {
                    LaunchedEffect(Unit) { navController.popBackStack() }
                } else {
                    AddTreatmentScreen(
                        onSuccess = { navController.popBackStack() },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Notifications
            composable(Screen.Notifications.route) {
                NotificationsScreen(
                    onPatientClick = { patientId ->
                        navController.navigate(Screen.PatientProfile.createRoute(patientId))
                    }
                )
            }

            // Billing
            composable(Screen.Billing.route) {
                BillingScreen(
                    onAddInvoice = { navController.navigate(Screen.AddInvoice.createRoute()) },
                    onBack = { navController.popBackStack() },
                    currentUser = currentUser
                )
            }
            composable(
                route = Screen.AddInvoice.route,
                arguments = listOf(
                    navArgument("patientId") {
                        type = NavType.StringType
                        nullable = true
                        defaultValue = null
                    }
                )
            ) { backStackEntry ->
                val patientId = backStackEntry.arguments?.getString("patientId")
                AddInvoiceScreen(
                    patientId = patientId,
                    onSuccess = { navController.popBackStack() },
                    onBack = { navController.popBackStack() }
                )
            }

            // Reports
            composable(Screen.Reports.route) {
                ReportsScreen(
                    onBack = { navController.popBackStack() },
                    onPatientClick = { patientId ->
                        navController.navigate(Screen.PatientProfile.createRoute(patientId))
                    }
                )
            }

            // Settings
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
                    },
                    onOpenBilling = {
                        navController.navigate(Screen.Billing.route)
                    },
                    onOpenReports = {
                        navController.navigate(Screen.Reports.route)
                    }
                )
            }

            composable(Screen.StaffManagement.route) {
                if (currentUser?.role != UserRole.ADMIN) {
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
        }
    }
}

data class NavigationItem(val title: String, val route: String, val icon: ImageVector)
