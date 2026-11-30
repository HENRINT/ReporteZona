package com.example.reportezona.presentation.navigation

sealed class Screen(val route: String) {
    object Login : Screen("login")
    object Register : Screen("register")
    object Incidents : Screen("incidents")
    object Contact : Screen("contact")
}
