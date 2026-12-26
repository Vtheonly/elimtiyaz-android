package com.example.ui.features.personnel

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.core.Session
import com.example.ui.designsystem.components.tabs.ElScrollableTabRow
import com.example.ui.designsystem.theme.ElTheme

@Composable
fun PersonnelHubScreen(
    session: Session,
    onNavigateToPersonnelDetail: (String) -> Unit = {},
    onNavigateToReleve: (String) -> Unit = {},
    onNavigateToWorkflowMonitor: () -> Unit = {},
    onNavigateToAuditLog: () -> Unit,
    // T-541 / OPS-324 (180th session): onNavigateToRouting REMOVED with
    // the GPS Tournées feature (the "Tournées" tab + DriverRoutingEntry
    // are gone; the route destination no longer exists).
    onNavigateToProfile: () -> Unit = {},
    onNavigateToRollCall: (String) -> Unit = {},
    onNavigateToGradeEntry: (String) -> Unit = {},
) {
    PersonnelTabs(session) { page ->
        when (page) {
            PersonnelPage.WORKSPACE -> TeacherWorkspaceScreen(
                session = session,
                onNavigateToRollCall = onNavigateToRollCall,
                onNavigateToGradeEntry = onNavigateToGradeEntry,
            )
            PersonnelPage.DIRECTORY -> EmployeeDirectoryScreen(session, onNavigateToPersonnelDetail = onNavigateToPersonnelDetail)
            PersonnelPage.ACTIVITY -> ReleveScreen(session, onNavigateToReleve = onNavigateToReleve)
            PersonnelPage.AUDIT -> AuditStreamScreen(session, onNavigateToAuditLog = onNavigateToAuditLog)
            PersonnelPage.SESSION -> SignOutScreen(session, onNavigateToProfile = onNavigateToProfile)
        }
    }
}

@Composable
internal fun PersonnelTabs(session: Session, content: @Composable (PersonnelPage) -> Unit) {
    val pages = personnelPages(session)
    if (pages.isEmpty()) return
    var selectedTab by rememberSaveable(session.userId, session.tenantId, pages) { mutableIntStateOf(0) }
    val current = selectedTab.coerceIn(pages.indices)

    BackHandler(enabled = current != 0) {
        selectedTab = 0
    }

    Column(modifier = Modifier.fillMaxSize()) {
        ElScrollableTabRow(
            tabs = pages.map { it.label },
            selectedIndex = current,
            onSelected = { selectedTab = it },
        )
        Box(
            modifier = Modifier.fillMaxSize().padding(horizontal = ElTheme.spacing.lg, vertical = ElTheme.spacing.sm),
            contentAlignment = Alignment.TopStart,
        ) {
            content(pages[current])
        }
    }
}
