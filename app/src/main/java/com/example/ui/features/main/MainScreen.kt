package com.example.ui.features.main
import androidx.compose.runtime.saveable.listSaver
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Payments
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import com.example.core.Permission
import com.example.core.Role
import com.example.core.Session
import com.example.infrastructure.notifications.NotificationDeepLink
import com.example.session.SessionManager
import com.example.ui.designsystem.components.button.ElIconButton
import com.example.ui.designsystem.components.nav.ElBottomBar
import com.example.ui.designsystem.components.nav.ElNavDestination
import com.example.ui.designsystem.components.nav.ElScaffold
import com.example.ui.designsystem.components.nav.ElTopBar
import com.example.ui.features.academics.AcademicsHubScreen
import com.example.ui.features.crm.CrmHubScreen
import com.example.ui.features.dashboard.DashboardHubScreen
import com.example.ui.features.financials.FinancialsHubScreen
import com.example.ui.features.personnel.PersonnelHubScreen
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

@HiltViewModel
class MainViewModel @Inject constructor(
    private val sessionManager: SessionManager,
) : ViewModel() {

    val session = sessionManager.state

}

/**
 * A hub destination in the global bottom navigation.
 *
 * T-460 pass B (the T-044 route-model rewrite): every hub tab now carries a
 * stable [route] — the DS [ElBottomBar] is route-keyed (not index-keyed like
 * the legacy ModernBottomNavBar), so the tab identity survives RBAC filtering
 * (the visible list can shrink; routes stay stable).
 */
data class HubTab(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
    val requiresPermission: Permission?,
    val requiresRole: Set<Role>? = null,
)

fun deepLinkTargetTabIndex(type: String, visible: List<HubTab>): Int {
    val targetPermission = when (type) {
        "payment", "expense" -> Permission.VIEW_FINANCIALS
        "absence", "grade", "homework", "calendar" -> Permission.VIEW_ACADEMICS
        "message", "chat" -> null
        else -> null
    }
    val index = visible.indexOfFirst { it.requiresPermission == targetPermission }
    return if (index >= 0) index else 0
}

val HUB_TABS = listOf(
    HubTab("dashboard", "Tableau", Icons.Default.Dashboard, null, Role.DASHBOARD_ROLES),
    HubTab("crm", "CRM", Icons.Default.Group, Permission.VIEW_ROSTER, null),
    HubTab("academics", "Pédagogie", Icons.AutoMirrored.Filled.MenuBook, Permission.VIEW_ACADEMICS, null),
    HubTab("financials", "Finances", Icons.Default.Payments, Permission.VIEW_FINANCIALS, null),
    HubTab("personnel", "Personnel", Icons.Default.Person, null, Role.STAFF_ROLES),
)

internal fun visibleHubTabs(session: Session): List<HubTab> = HUB_TABS.filter { tab ->
    val permOk = tab.requiresPermission?.let { session.can(it) } ?: true
    val roleOk = tab.requiresRole?.let { session.role in it } ?: true
    permOk && roleOk
}

@Composable
fun MainScreen(
    session: Session?,
    onNavigateToStudent: (String) -> Unit,
    onNavigateToParent: (String) -> Unit,
    onNavigateToBatchRegistration: () -> Unit,
    onNavigateToCounterPayment: (parentId: String?, studentId: String?) -> Unit,
    // T-545 / WORKFORCE-522: onNavigateToProofScanner REMOVED — the standalone
    // scanner route is retired (the capture is in-context inside the settle
    // dialog); this was the last pre-existing lint error (WrongNavigateRouteType).
    onNavigateToDebtDashboard: () -> Unit,
    onNavigateToInstallmentSchedule: () -> Unit,
    onNavigateToExpenseSubmit: () -> Unit,
    onNavigateToExpenseDetail: (String) -> Unit,
    onNavigateToPaymentDetail: (String) -> Unit,
    onNavigateToPersonnelDetail: (String) -> Unit,
    onNavigateToReleve: (String) -> Unit,
    onNavigateToWorkflowMonitor: () -> Unit,
    onNavigateToClassDetail: (String) -> Unit,
    onNavigateToSubjectsDirectory: () -> Unit,
    onNavigateToRollCall: (String) -> Unit,
    onNavigateToGradeEntry: (String) -> Unit,
    onNavigateToHomeworkPush: (String) -> Unit,
    onNavigateToPromotionReview: (String) -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToGlobalSearch: () -> Unit,
    onNavigateToReports: () -> Unit,
    onNavigateToAlerts: () -> Unit,
    onNavigateToChat: () -> Unit = {},
    // T-463 / CHAT-300: open a PORTAL conversation (the CRM Portail tab).
    onNavigateToChatDetail: (com.example.domain.model.ChatChannel) -> Unit = {},
    // T-541 / OPS-324 (180th session): onNavigateToRouting /
    // onNavigateToRoutingMap / onNavigateToTripHistory REMOVED with the
    // GPS Tournées feature — the routing routes no longer exist.
    onNavigateToSettings: () -> Unit,
    onNavigateToAuditLog: () -> Unit,
    viewModel: MainViewModel = hiltViewModel(),
) {
    if (session == null) return

    if (session.role !in Role.STAFF_ROLES) return
    val visibleTabs = visibleHubTabs(session)

    var selectedTab by rememberSaveable(session.userId, session.tenantId, visibleTabs) { mutableIntStateOf(0) }
    val safeSelected = selectedTab.coerceAtMost(visibleTabs.lastIndex)

    
    val tabHistory = rememberSaveable(
        session.userId, session.tenantId, visibleTabs,
        saver = listSaver(
            save = { it.toList() },
            restore = { mutableStateListOf<Int>().apply { addAll(it) } }
        )
    ) { mutableStateListOf(0) }

    val selectTab: (Int) -> Unit = { index ->
        val validIndex = index.coerceIn(0, visibleTabs.lastIndex)
        if (selectedTab != validIndex) {
            tabHistory.remove(validIndex)
            tabHistory.add(validIndex)
            selectedTab = validIndex
        }
    }

    BackHandler(enabled = tabHistory.size > 1) {
        tabHistory.removeAt(tabHistory.lastIndex)
        selectedTab = tabHistory.last().coerceIn(0, visibleTabs.lastIndex)
    }

    val pendingDeepLink by NotificationDeepLink.pending.collectAsState()
    LaunchedEffect(pendingDeepLink, visibleTabs.size) {
        val link = pendingDeepLink ?: return@LaunchedEffect
        val target = deepLinkTargetTabIndex(link.type, visibleTabs).coerceIn(0, visibleTabs.lastIndex)
        if (selectedTab != target) {
            selectTab(target)
        }
        NotificationDeepLink.consume()
    }

    // ── T-460 pass B: the route-keyed DS nav chrome ───────────────────────
    // The DS ElBottomBar speaks routes (ElNavDestination.route == HubTab.route);
    // the index-based state (selectedTab / tabHistory / deep links / BackHandler)
    // is preserved untouched underneath — the route→index translation happens
    // at the bar's edge, so RBAC filtering + saveable state + the deep-link
    // contract all behave exactly as before.
    val destinations = visibleTabs.map { tab ->
        ElNavDestination(route = tab.route, label = tab.label, icon = tab.icon)
    }
    val currentRoute = visibleTabs.getOrNull(safeSelected)?.route ?: destinations.firstOrNull()?.route ?: ""
    val navigateByRoute: (String) -> Unit = { route ->
        visibleTabs.indexOfFirst { it.route == route }.takeIf { it >= 0 }?.let(selectTab)
    }

    ElScaffold(
        topBar = {
            ElTopBar(
                title = visibleTabs.getOrElse(safeSelected) { visibleTabs.first() }.label,
                actions = {
                    ElIconButton(
                        icon = Icons.Default.Person,
                        onClick = onNavigateToProfile,
                        contentDescription = "Profil",
                        background = androidx.compose.ui.graphics.Color.Transparent,
                    )
                    ElIconButton(
                        icon = Icons.Default.Dashboard,
                        onClick = onNavigateToSettings,
                        contentDescription = "Paramètres",
                        background = androidx.compose.ui.graphics.Color.Transparent,
                    )
                },
            )
        },
        bottomBar = {
            ElBottomBar(
                destinations = destinations,
                currentRoute = currentRoute,
                onNavigate = navigateByRoute,
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (visibleTabs.getOrNull(safeSelected)?.route) {
                "dashboard" -> DashboardHubScreen(
                    session = session,
                    onNavigateToStudent = onNavigateToStudent,
                    onNavigateToParent = onNavigateToParent,
                    onNavigateToCounterPayment = onNavigateToCounterPayment,
                    onNavigateToDebtDashboard = onNavigateToDebtDashboard,
                    onNavigateToBatchRegistration = onNavigateToBatchRegistration,
                    onNavigateToAcademics = {
                        val idx = visibleTabs.indexOfFirst { it.route == "academics" }
                        if (idx >= 0) selectTab(idx)
                    },
                    onNavigateToCrm = {
                        val idx = visibleTabs.indexOfFirst { it.route == "crm" }
                        if (idx >= 0) selectTab(idx)
                    },
                    onNavigateToFinancials = {
                        val idx = visibleTabs.indexOfFirst { it.route == "financials" }
                        if (idx >= 0) selectTab(idx)
                    },
                    onNavigateToPersonnel = {
                        val idx = visibleTabs.indexOfFirst { it.route == "personnel" }
                        if (idx >= 0) selectTab(idx)
                    },
                    onNavigateToGlobalSearch = onNavigateToGlobalSearch,
                    onNavigateToReports = onNavigateToReports,
                    onNavigateToAlerts = onNavigateToAlerts,
                    onNavigateToChat = onNavigateToChat,
                    onNavigateToRollCall = onNavigateToRollCall,
                    onNavigateToExpenseDetail = onNavigateToExpenseDetail,
                )
                "crm" -> CrmHubScreen(
                    session = session,
                    onNavigateToStudent = onNavigateToStudent,
                    onNavigateToParent = onNavigateToParent,
                    onNavigateToBatchRegistration = onNavigateToBatchRegistration,
                    onNavigateToPortalChat = onNavigateToChatDetail,
                )
                "academics" -> AcademicsHubScreen(
                    session = session,
                    onNavigateToClassDetail = onNavigateToClassDetail,
                    onNavigateToSubjectsDirectory = onNavigateToSubjectsDirectory,
                    onNavigateToRollCall = onNavigateToRollCall,
                    onNavigateToGradeEntry = onNavigateToGradeEntry,
                    onNavigateToHomeworkPush = onNavigateToHomeworkPush,
                    onNavigateToPromotionReview = onNavigateToPromotionReview,
                )
                "financials" -> FinancialsHubScreen(
                    session = session,
                    onNavigateToCounterPayment = onNavigateToCounterPayment,
                    onNavigateToDebtDashboard = onNavigateToDebtDashboard,
                    onNavigateToInstallmentSchedule = onNavigateToInstallmentSchedule,
                    onNavigateToExpenseSubmit = onNavigateToExpenseSubmit,
                    onNavigateToExpenseDetail = onNavigateToExpenseDetail,
                    onNavigateToPaymentDetail = onNavigateToPaymentDetail,
                )
                "personnel" -> PersonnelHubScreen(
                    session = session,
                    onNavigateToPersonnelDetail = onNavigateToPersonnelDetail,
                    onNavigateToReleve = onNavigateToReleve,
                    onNavigateToWorkflowMonitor = onNavigateToWorkflowMonitor,
                    onNavigateToAuditLog = onNavigateToAuditLog,
                    onNavigateToProfile = onNavigateToProfile,
                    onNavigateToRollCall = onNavigateToRollCall,
                    onNavigateToGradeEntry = onNavigateToGradeEntry,
                )
            }
        }
    }
}
