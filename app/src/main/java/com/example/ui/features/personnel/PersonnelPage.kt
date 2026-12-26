package com.example.ui.features.personnel

import com.example.core.Role
import com.example.core.Session
import com.example.ui.navigation.Routes
import com.example.ui.navigation.canOpenStaffRoute

internal enum class PersonnelPage(val label: String) {
    WORKSPACE("Mon espace"),
    DIRECTORY("Employés"),
    ACTIVITY("Activité"),
    AUDIT("Audit"),
    SESSION("Session"),
}

internal fun personnelPages(session: Session): List<PersonnelPage> = buildList {
    if (!canOpenStaffRoute(session, Routes.PersonnelHub::class)) return@buildList
    if (session.role == Role.TEACHER) add(PersonnelPage.WORKSPACE)
    if (canOpenStaffRoute(session, Routes.PersonnelDetail::class)) add(PersonnelPage.DIRECTORY)
    if (canOpenStaffRoute(session, Routes.Releve::class)) add(PersonnelPage.ACTIVITY)
    if (canOpenStaffRoute(session, Routes.AuditLog::class)) add(PersonnelPage.AUDIT)
    add(PersonnelPage.SESSION)
}
