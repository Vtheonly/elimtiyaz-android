package com.example

import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.navigation.compose.rememberNavController
import com.example.core.Permission
import com.example.core.Role
import com.example.core.Session
import com.example.ui.designsystem.theme.ElImtiyazTheme
import com.example.ui.features.main.visibleHubTabs
import com.example.ui.features.personnel.PersonnelTabs
import com.example.ui.navigation.LocalSession
import com.example.ui.navigation.Routes
import com.example.ui.navigation.rbacGate
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class StaffNavigationTest {
    @get:Rule val ui = createComposeRule()
    private fun staff(role: Role) = Session(
        role.code, "school", "", "trial", null, role,
        Permission.DEFAULT_ROLE_PERMISSIONS.getValue(role), "", null, Long.MAX_VALUE, "fr",
    )

    @Test fun switchFromManagerAuditToTeacherHome() {
        val active = mutableStateOf(staff(Role.MANAGER))
        val teacher = staff(Role.TEACHER)
        assertEquals(listOf("personnel"), visibleHubTabs(teacher).map { it.route })
        ui.setContent {
            ElImtiyazTheme { PersonnelTabs(active.value) { Text("route " + it.name) } }
        }
        ui.onNodeWithText("route DIRECTORY").assertIsDisplayed()
        for ((index, tab, route) in listOf(Triple(1, "Activité", "ACTIVITY"), Triple(2, "Audit", "AUDIT"))) {
            ui.onNodeWithTag("el_scrollable_tab_row").performScrollToIndex(index)
            ui.onNodeWithText(tab).performClick()
            ui.onNodeWithText("route $route").assertIsDisplayed()
        }
        ui.runOnIdle { active.value = teacher }
        ui.onNodeWithText("route WORKSPACE").assertIsDisplayed()
        ui.onNodeWithText("Employés").assertDoesNotExist()
        ui.onNodeWithText("Audit").assertDoesNotExist()
        ui.onNodeWithText("Session").performClick()
        ui.onNodeWithText("route SESSION").assertIsDisplayed()
    }

    @Test fun directDirectoryRouteDeniesTeacher() {
        ui.setContent {
            ElImtiyazTheme {
                CompositionLocalProvider(LocalSession provides staff(Role.TEACHER)) {
                    rbacGate(rememberNavController(), Routes.PersonnelDetail::class) { Text("restricted") }
                }
            }
        }
        ui.onNodeWithText("Permission insuffisante").assertIsDisplayed()
        ui.onNodeWithText("restricted").assertDoesNotExist()
    }
}
