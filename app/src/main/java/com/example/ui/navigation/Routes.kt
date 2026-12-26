package com.example.ui.navigation

import com.example.core.Permission
import com.example.core.Session
import com.example.core.Role
import kotlin.reflect.KClass
import kotlinx.serialization.Serializable

/**
 * Type-safe navigation routes — Navigation 2.8+ @Serializable route objects.
 *
 * Three top-level destinations:
 *   - [Splash]: shown briefly while the session is being restored
 *   - [Auth]: login + change-password
 *   - [Main]: bottom-nav host with 5 hubs
 *
 * Detail routes (student/parent/payment/expense/workflow) are pushed from
 * hub screens and carry their ID argument.
 *
 * RBAC: every guarded route is mapped to a [Permission] in [RoutePermissions].
 * The [com.example.ui.navigation.AppNavHost] wraps each guarded composable
 * in an RbacGate that redirects to [PermissionDenied] when the current
 * session lacks the permission.
 */
object Routes {
    @Serializable object Splash : Route
    @Serializable object Login : Route
    @Serializable object ChangePassword : Route
    @Serializable object Main : Route
    @Serializable object PermissionDenied : Route

    // Bottom-nav hubs (children of Main)
    @Serializable object DashboardHub : Route
    @Serializable object CrmHub : Route
    @Serializable object AcademicsHub : Route
    @Serializable object FinancialsHub : Route
    @Serializable object PersonnelHub : Route

    // CRM detail routes
    @Serializable data class StudentDetail(val studentId: String) : Route
    @Serializable data class ParentDetail(val parentId: String) : Route
    @Serializable object BatchRegistration : Route

    // Financials detail routes
    @Serializable data class PaymentDetail(val paymentId: String) : Route
    @Serializable data class ExpenseDetail(val expenseId: String) : Route
    @Serializable data class CounterPayment(
        val parentId: String? = null,
        val studentId: String? = null,
    ) : Route
    @Serializable object ExpenseSubmit : Route
    // T-545 / WORKFORCE-522 (180th→181st session): the standalone
    // Routes.ProofScanner route REMOVED — the proof capture is now an
    // in-context option inside the expense settle dialog (the expense id
    // never crosses a navigation boundary anymore).
    @Serializable object DebtDashboard : Route
    @Serializable object InstallmentSchedule : Route

    // Personnel detail routes
    @Serializable data class PersonnelDetail(val personnelId: String) : Route
    @Serializable data class Releve(val personnelId: String) : Route
    @Serializable object WorkflowMonitor : Route

    // Academics detail routes
    @Serializable data class ClassDetail(val classId: String) : Route
    @Serializable object SubjectsDirectory : Route
    @Serializable data class RollCall(val classId: String) : Route
    @Serializable data class GradeEntry(val classId: String) : Route
    @Serializable data class HomeworkPush(val classId: String) : Route
    // Vault §06.04 — One-Click Batch Promotion Engine review queue.
    @Serializable data class PromotionReview(val classId: String) : Route

    // CRM detail routes (additions)
    @Serializable object Profile : Route
    @Serializable object GlobalSearch : Route

    // Dashboard detail routes
    @Serializable object Reports : Route
    @Serializable object Alerts : Route

    // T-541 / OPS-324 (180th session): the Routing / RoutingMap / TripHistory
    // routes REMOVED with the GPS Tournées feature (the whole driver-routing
    // subsystem is retired — screens, service, Room tables, permission).

    // Chat (T-102-follow-up / ANDR-CHAT-200 — read-side + online sends v1)
    @Serializable object Chat : Route
    @Serializable data class ChatDetail(
        val channelId: String,
        val name: String = "",
        val isAnnouncement: Boolean = false,
        // T-463 / CHAT-300: the portal tag for parent/student conversations
        // (the two chat systems are labelled, never mixed).
        val isPortal: Boolean = false,
    ) : Route

    // T-463 / CHAT-300: the PORTAL↔STAFF messenger (parents/élèves
    // conversations — the CRM "Portail" tab). The internal staff messenger
    // stays at [Chat]; the two systems are separate surfaces.
    @Serializable object PortalChat : Route

    // Settings
    @Serializable object Settings : Route
    @Serializable object AuditLog : Route
}

sealed interface Route

/**
 * Per-route RBAC matrix — maps each guarded route to the [Permission]
 * required to view it. Routes NOT in this map (e.g. [Routes.Login],
 * [Routes.Main], [Routes.Settings]) are accessible to any signed-in user.
 *
 * Used by [AppNavHost] to gate navigation: when a user lands on a guarded
 * route without the required permission, they are redirected to
 * [Routes.PermissionDenied]. The bottom-bar items are also filtered by
 * this matrix in `MainScreen.HUB_TABS` (so invisible tabs cannot be
 * tapped in the first place — defense in depth).
 *
 * Wire-protocol: keyed by the route's [KClass] so the lookup survives
 * obfuscation and is type-safe at compile time.
 */
val RoutePermissions: Map<KClass<out Route>, Permission> = mapOf(
    // Bottom-nav hubs
    Routes.DashboardHub::class to Permission.VIEW_AUDIT_LOG,
    Routes.CrmHub::class to Permission.VIEW_ROSTER,
    Routes.AcademicsHub::class to Permission.VIEW_ACADEMICS,
    Routes.FinancialsHub::class to Permission.VIEW_FINANCIALS,
    // Personal workspace and self profile are staff entry points.
    // The employee directory and its detail route require VIEW_PERSONNEL.

    // Chat (T-102-follow-up): staff chat access — USE_CHAT (core/Rbak.kt)
    Routes.Chat::class to Permission.USE_CHAT,
    Routes.ChatDetail::class to Permission.USE_CHAT,
    // T-463 / CHAT-300: the portal messenger rides the same chat permission.
    Routes.PortalChat::class to Permission.USE_CHAT,

    // CRM detail routes
    Routes.StudentDetail::class to Permission.VIEW_ROSTER,
    Routes.ParentDetail::class to Permission.VIEW_ROSTER,
    Routes.BatchRegistration::class to Permission.CREATE_PARENT,
    Routes.GlobalSearch::class to Permission.VIEW_ROSTER,

    // Financials detail routes
    Routes.PaymentDetail::class to Permission.VIEW_FINANCIALS,
    Routes.ExpenseDetail::class to Permission.VIEW_FINANCIALS,
    Routes.CounterPayment::class to Permission.COLLECT_PAYMENT,
    Routes.ExpenseSubmit::class to Permission.SUBMIT_EXPENSE,
    // T-545: the ProofScanner→SETTLE_EXPENSE_PROOF mapping REMOVED with the
    // route (the settle dialog's own canSettleProof gate still guards the
    // capture + the settleProof action itself).
    Routes.DebtDashboard::class to Permission.VIEW_DEBT,
    Routes.InstallmentSchedule::class to Permission.VIEW_FINANCIALS,

    // Personnel detail routes
    Routes.PersonnelDetail::class to Permission.VIEW_PERSONNEL,
    Routes.Releve::class to Permission.VIEW_RELEVE,
    Routes.WorkflowMonitor::class to Permission.VIEW_WORKFLOW_RUNS,

    // Academics detail routes
    Routes.ClassDetail::class to Permission.VIEW_ACADEMICS,
    Routes.SubjectsDirectory::class to Permission.VIEW_ACADEMICS,
    Routes.RollCall::class to Permission.ROLL_CALL,
    Routes.GradeEntry::class to Permission.ENTER_GRADES,
    Routes.HomeworkPush::class to Permission.ASSIGN_HOMEWORK,
    Routes.PromotionReview::class to Permission.PROMOTE_STUDENT,

    // Dashboard detail routes
    Routes.Reports::class to Permission.VIEW_AUDIT_LOG,
    Routes.Alerts::class to Permission.VIEW_PERSONNEL,

    // T-541 / OPS-324: the routing route-permission mappings REMOVED with
    // the GPS Tournées feature (ACCESS_DRIVER_MODE no longer exists).

    // Settings
    Routes.AuditLog::class to Permission.VIEW_AUDIT_LOG,
)

/**
 * Look up the permission required for a given route class.
 *
 * @return The required [Permission], or `null` if the route is unguarded
 *         (accessible to any signed-in user).
 */
fun permissionFor(route: KClass<out Route>): Permission? = RoutePermissions[route]

/** Shared by direct navigation and nested staff tabs. Never infer grants from job titles. */
internal fun canOpenStaffRoute(session: Session?, route: KClass<out Route>): Boolean {
    if (session == null || session.role !in Role.STAFF_ROLES) return false
    return permissionFor(route)?.let { session.can(it) } ?: true
}
