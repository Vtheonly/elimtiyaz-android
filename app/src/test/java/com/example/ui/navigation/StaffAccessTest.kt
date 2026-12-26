package com.example.ui.navigation

import com.example.core.Permission
import com.example.core.Role
import com.example.core.Session
import com.example.ui.features.personnel.PersonnelPage
import com.example.ui.features.personnel.personnelPages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StaffAccessTest {
    private fun member(role: Role) = Session(
        "actor", "school", "", "test", null, role,
        Permission.DEFAULT_ROLE_PERMISSIONS.getValue(role), "", null, Long.MAX_VALUE, "fr",
    )

    @Test fun everyStaffMemberCanOpenTheirOwnProfile() {
        Role.STAFF_ROLES.forEach { role ->
            val s = member(role)
            assertTrue(canOpenStaffRoute(s, Routes.Profile::class))
            assertTrue(personnelPages(s).contains(PersonnelPage.SESSION))
            assertEquals(s.can(Permission.VIEW_PERSONNEL), PersonnelPage.DIRECTORY in personnelPages(s))
        }
    }

    @Test fun teacherHasActionsWithoutEmployeeOrAuditAccess() {
        val teacher = member(Role.TEACHER)
        assertEquals(listOf(PersonnelPage.WORKSPACE, PersonnelPage.SESSION), personnelPages(teacher))
        assertTrue(canOpenStaffRoute(teacher, Routes.RollCall::class))
        assertTrue(canOpenStaffRoute(teacher, Routes.GradeEntry::class))
        for (role in listOf(Role.TEACHER, Role.SUPPORT_STAFF, Role.WORKER)) {
            val s = member(role)
            assertFalse(canOpenStaffRoute(s, Routes.PersonnelDetail::class))
            assertFalse(canOpenStaffRoute(s, Routes.AuditLog::class))
            assertFalse(canOpenStaffRoute(s, Routes.Releve::class))
        }
    }

    @Test fun activityAndAuditHaveSeparateGrantsAndRightsCanShrink() {
        val manager = member(Role.MANAGER)
        assertEquals(listOf(PersonnelPage.DIRECTORY, PersonnelPage.ACTIVITY, PersonnelPage.AUDIT, PersonnelPage.SESSION),
            personnelPages(manager))
        val activity = manager.copy(permissions = setOf(Permission.VIEW_RELEVE))
        val audit = manager.copy(permissions = setOf(Permission.VIEW_AUDIT_LOG))
        assertEquals(listOf(PersonnelPage.ACTIVITY, PersonnelPage.SESSION), personnelPages(activity))
        assertEquals(listOf(PersonnelPage.AUDIT, PersonnelPage.SESSION), personnelPages(audit))
        assertFalse(canOpenStaffRoute(activity, Routes.AuditLog::class))
        assertFalse(canOpenStaffRoute(audit, Routes.PersonnelDetail::class))
        assertFalse(canOpenStaffRoute(manager, Routes.PaymentDetail::class))
    }

    @Test fun missingAndPortalSessionsCannotOpenStaffRoutes() {
        assertFalse(canOpenStaffRoute(null, Routes.Profile::class))
        assertFalse(canOpenStaffRoute(null, Routes.PersonnelDetail::class))
        for (role in listOf(Role.PARENT, Role.STUDENT)) {
            val invalid = member(role).copy(permissions = Permission.entries.toSet())
            assertTrue(personnelPages(invalid).isEmpty())
            assertFalse(canOpenStaffRoute(invalid, Routes.PersonnelDetail::class))
        }
    }
}
