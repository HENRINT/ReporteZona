package com.example.reportezona.presentation.navigation

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.reportezona.presentation.screens.auth.AuthViewModel
import com.example.reportezona.presentation.screens.auth.LoginScreen
import com.example.reportezona.presentation.screens.auth.RegisterScreen
import com.example.reportezona.presentation.screens.contact.ContactScreen
import com.example.reportezona.presentation.screens.contact.ContactViewModel
import com.example.reportezona.presentation.screens.incidents.IncidentsScreen
import com.example.reportezona.presentation.screens.incidents.IncidentsViewModel

@Composable
fun AppNavGraph() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = Screen.Login.route
    ) {
        composable(Screen.Login.route) {
            val authViewModel: AuthViewModel = hiltViewModel()
            LoginScreen(
                viewModel = authViewModel,
                onNavigateToRegister = { navController.navigate(Screen.Register.route) },
                onNavigateToIncidents = {
                    navController.navigate(Screen.Incidents.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onNavigateToContact = { navController.navigate(Screen.Contact.route) }
            )
        }

        composable(Screen.Register.route) {
            val authViewModel: AuthViewModel = hiltViewModel()
            RegisterScreen(
                viewModel = authViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateToIncidents = {
                    navController.navigate(Screen.Incidents.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                }
            )
        }

        composable(Screen.Incidents.route) {
            val incidentsViewModel: IncidentsViewModel = hiltViewModel()
            IncidentsScreen(
                viewModel = incidentsViewModel,
                onNavigateToLogin = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Incidents.route) { inclusive = true }
                    }
                },
                onNavigateToContact = { navController.navigate(Screen.Contact.route) }
            )
        }

        composable(Screen.Contact.route) {
            val contactViewModel: ContactViewModel = hiltViewModel()
            ContactScreen(
                viewModel = contactViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}
