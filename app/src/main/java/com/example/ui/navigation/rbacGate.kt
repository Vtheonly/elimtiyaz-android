package com.example.ui.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavController
import kotlin.reflect.KClass

@Composable
internal fun rbacGate(
    navController: NavController,
    routeClass: KClass<out Route>,
    content: @Composable () -> Unit,
) {
    if (canOpenStaffRoute(LocalSession.current, routeClass)) {
        content()
    } else {
        PermissionDeniedScreen(onBack = { navController.popBackStack() })
    }
}