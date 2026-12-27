package com.example.ui.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.HowToReg
import com.example.data.AccountStatus
import com.example.data.BonusOffer
import com.example.data.FraudAlert
import com.example.data.RequestStatus
import com.example.data.ResellerAccount
import com.example.data.ResellerApplication
import com.example.data.ResellerInvite
import com.example.data.ResellerTopUpRequest
import com.example.data.WalletRequest
import com.example.ui.LuxUiState
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlinx.coroutines.launch

private data class AdminNavEntry(
    val page: AdminPage,
    val labelEn: String,
    val labelBn: String,
    val icon: ImageVector
)

private val adminNavEntries = listOf(
    AdminNavEntry(AdminPage.DASHBOARD, "Dashboard", "ড্যাশবোর্ড", Icons.Rounded.Dashboard),
    AdminNavEntry(AdminPage.RESELLERS, "Resellers", "রিসেলার", Icons.Rounded.Storefront),
    AdminNavEntry(AdminPage.RESELLER_APPLICATIONS, "Reseller Apps", "রিসেলার আবেদন", Icons.Rounded.HowToReg),
    AdminNavEntry(AdminPage.USERS, "Users", "ইউজার", Icons.Rounded.Groups),
    AdminNavEntry(AdminPage.APPROVAL_CENTER, "Balance Requests", "ব্যালেন্স রিকোয়েস্ট", Icons.Rounded.NotificationsActive),
    AdminNavEntry(AdminPage.BONUS_OFFERS, "Bonus Offers", "বোনাস অফার", Icons.Rounded.CardGiftcard),
    AdminNavEntry(AdminPage.PAYMENT_ROUTING, "Payment Routing", "পেমেন্ট রাউটিং", Icons.Rounded.AccountBalance),
    AdminNavEntry(AdminPage.FRAUD_MONITORING, "Fraud Monitoring", "ফ্রড মনিটরিং", Icons.Rounded.Shield),
    AdminNavEntry(AdminPage.REPORTS, "Reports", "রিপোর্টস", Icons.Rounded.Assessment),
    AdminNavEntry(AdminPage.AUDIT_LOGS, "Audit Logs", "অডিট লগ", Icons.Rounded.History),
    AdminNavEntry(AdminPage.SYSTEM_SETTINGS, "System Settings", "সেটিংস", Icons.Rounded.Settings)
)

@Composable
fun AdminPortalRoot(
    state: LuxUiState,
    onProcessRequest: (WalletRequest, Boolean) -> Unit,
    onProcessResellerTopUpRequest: (ResellerTopUpRequest, Boolean) -> Unit = { _, _ -> },
    onProcessResellerApplication: (ResellerApplication, Boolean) -> Unit = { _, _ -> },
    onCreateReseller: (uid: String, name: String, email: String, bkash: String, nagad: String, referralCode: String, loginId: String, plainPassword: String) -> Unit,
    onUpdateReseller: (existing: ResellerAccount, name: String, email: String, bkash: String, nagad: String, referralCode: String, loginId: String, newPlainPassword: String) -> Unit,
    onDeleteResellerInvite: (ResellerInvite) -> Unit = {},
    onSetResellerActive: (ResellerAccount, Boolean) -> Unit,
    onUpdateAccountStatus: (String, AccountStatus) -> Unit,
    onUpdateUserFull: (uid: String, name: String, mobile: String, winRate: Int, customWinRate: Boolean, resellerId: String, balance: Double, status: AccountStatus, clearFraud: Boolean) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onQuickSetUserWinRate: (uid: String, winRatePercent: Int, customWinRate: Boolean) -> Unit = { _, _, _ -> },
    onAdminTopUpOwnBalance: (Double) -> Unit = {},
    onAdminTopUpResellerBalance: (ResellerAccount, Double) -> Unit = { _, _ -> },
    onAssignUserToReseller: (uid: String, resellerId: String, referralCode: String) -> Unit = { _, _, _ -> },
    onSaveBonusOffer: (existingId: String?, title: String, description: String, minDepositAmount: Double, bonusAmount: Double, mode: String, active: Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onToggleBonusOffer: (BonusOffer, Boolean) -> Unit = { _, _ -> },
    onDeleteBonusOffer: (String) -> Unit = {},
    onSendManualBonus: (BonusOffer, String?) -> Unit = { _, _ -> },
    onMarkNotificationsRead: (List<String>) -> Unit = {},
    onResolveAlert: (FraudAlert) -> Unit,
    onSavePlatformNumbers: (bkash: String, nagad: String) -> Unit,
    onSavePlatformConfig: (winRate: Int, bkash: String, nagad: String) -> Unit = { _, _, _ -> },
    onApplyWinRateToAllUsers: (Int) -> Unit = {},
    onSaveSymbolRiskControls: (Map<String, Long>, Map<String, Double>) -> Unit = { _, _ -> },
    onToggleLanguage: () -> Unit = {},
    onExitPortal: () -> Unit = {}
) {
    PortalTheme {
        val isBn = state.strings.isBn
        val scope = rememberCoroutineScope()
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val snackbarHostState = remember { SnackbarHostState() }

        var activePage by remember { mutableStateOf(AdminPage.DASHBOARD) }
        var showNotifications by remember { mutableStateOf(false) }
        var showLogoutDialog by remember { mutableStateOf(false) }

        val resellerNameMap = remember(state.adminResellers) {
            state.adminResellers.associate { it.resellerId.ifBlank { it.id } to it.displayName.ifBlank { "Reseller" } }
        }
        val liveResellers = remember(state.adminResellers, state.adminUsers, state.adminRequests) {
            state.adminResellers.map { it.toLiveItem(state.adminUsers, state.adminRequests) }
        }
        val liveUsers = remember(state.adminUsers, resellerNameMap) {
            state.adminUsers.map { it.toPortalUserItem(resellerNameMap) }
        }
        val liveApprovals = remember(state.adminRequests, resellerNameMap) {
            state.adminRequests.map { it.toApprovalItem(resellerNameMap) }
        }
        val liveFraudRecords = remember(state.fraudAlerts) {
            state.fraudAlerts.map { it.toFraudRecord() }
        }
        val txChart = remember(state.adminRequests) {
            buildLast7DaysTransactionSeries(state.adminRequests)
        }
        val activityChart = remember(state.adminUsers, state.adminRequests, state.adminBets) {
            buildLast7DaysActivitySeries(state.adminUsers, state.adminRequests, state.adminBets)
        }
        val recentActivities = remember(state.adminUsers, state.adminRequests, state.fraudAlerts) {
            buildRecentActivities(state.adminUsers, state.adminRequests, state.fraudAlerts)
        }
        val auditLogs = remember(state.adminRequests, state.adminBets) {
            buildAdminAuditLogs(state.adminRequests, state.adminBets)
        }

        val liveNotifications = remember(state.adminNotifications, state.fraudAlerts) {
            buildList {
                state.adminNotifications.forEach { n ->
                    add(
                        PortalNotification(
                            id = n.id,
                            title = n.title,
                            message = n.message,
                            time = formatTimestamp(n.createdAt),
                            unread = !n.read
                        )
                    )
                }
                state.fraudAlerts.filter { !it.resolved }.take(4).forEach { a ->
                    add(
                        PortalNotification(
                            id = "fraud_${a.id}",
                            title = "Fraud Alert (${a.severity})",
                            message = "${a.userName.ifBlank { "Player" }} • ${a.reason}",
                            time = formatTimestamp(a.createdAt),
                            unread = true
                        )
                    )
                }
            }
        }

        val pendingApprovalsCount = liveApprovals.count { it.status == "Pending" } +
            state.adminResellerTopUpRequests.count { it.parsedStatus == RequestStatus.PENDING }
        val pendingAppsCount = state.adminResellerApplications.count { it.parsedStatus == RequestStatus.PENDING }
        val unresolvedFraudCount = liveFraudRecords.count { !it.resolved }
        val unreadNotifCount = liveNotifications.count { it.unread }

        val sidebarContent: @Composable (Boolean) -> Unit = { closeDrawerOnClick ->
            AdminSidebar(
                activePage = activePage,
                isBn = isBn,
                pendingCount = pendingApprovalsCount,
                pendingAppsCount = pendingAppsCount,
                onSelect = { page ->
                    activePage = page
                    if (closeDrawerOnClick) scope.launch { drawerState.close() }
                },
                onLogoutClick = {
                    if (closeDrawerOnClick) scope.launch { drawerState.close() }
                    showLogoutDialog = true
                }
            )
        }

        val pageBody: @Composable () -> Unit = {
            when (activePage) {
                AdminPage.DASHBOARD -> AdminOverviewPage(
                    isBn = isBn,
                    adminBalance = state.profile?.balance ?: 0.0,
                    resellers = liveResellers,
                    users = liveUsers,
                    requests = state.adminRequests,
                    txChart = txChart,
                    activityChart = activityChart,
                    recentActivities = recentActivities,
                    unresolvedFraudCount = unresolvedFraudCount,
                    onAdminTopUpOwnBalance = onAdminTopUpOwnBalance,
                    onNavigate = { activePage = it }
                )
                AdminPage.RESELLERS -> AdminResellersPage(
                    isBn = isBn,
                    resellers = liveResellers,
                    pendingInvites = state.adminResellerInvites,
                    users = liveUsers,
                    allRequests = state.adminRequests,
                    onCreateReseller = onCreateReseller,
                    onUpdateReseller = onUpdateReseller,
                    onDeleteInvite = onDeleteResellerInvite,
                    onToggleStatus = onSetResellerActive,
                    onTopUpResellerBalance = onAdminTopUpResellerBalance,
                    onAssignUserToReseller = onAssignUserToReseller
                )
                AdminPage.USERS -> AdminUsersPage(
                    isBn = isBn,
                    users = liveUsers,
                    resellers = liveResellers,
                    bets = state.adminBets,
                    defaultWinRatePercent = state.platformConfig.defaultWinRatePercent.toInt().coerceIn(0, 100),
                    onUpdateAccountStatus = onUpdateAccountStatus,
                    onUpdateUserFull = onUpdateUserFull,
                    onQuickSetWinRate = onQuickSetUserWinRate
                )
                AdminPage.APPROVAL_CENTER -> AdminApprovalCenterPage(
                    isBn = isBn,
                    adminBalance = state.profile?.balance ?: 0.0,
                    itemsList = liveApprovals,
                    resellerTopUpRequests = state.adminResellerTopUpRequests,
                    onApprove = { item -> onProcessRequest(item.liveRequest, true) },
                    onReject = { item -> onProcessRequest(item.liveRequest, false) },
                    onProcessResellerTopUp = onProcessResellerTopUpRequest
                )
                AdminPage.BONUS_OFFERS -> AdminBonusOffersPage(
                    isBn = isBn,
                    offers = state.bonusOffers,
                    users = liveUsers,
                    onSaveOffer = onSaveBonusOffer,
                    onToggleOffer = onToggleBonusOffer,
                    onDeleteOffer = onDeleteBonusOffer,
                    onSendManualBonus = onSendManualBonus
                )
                AdminPage.RESELLER_APPLICATIONS -> AdminResellerApplicationsPage(
                    isBn = isBn,
                    applications = state.adminResellerApplications,
                    onProcessApplication = onProcessResellerApplication
                )
                AdminPage.PAYMENT_ROUTING -> AdminPaymentRoutingPage(
                    platformConfig = state.platformConfig,
                    resellers = liveResellers,
                    recentRequests = state.adminRequests,
                    onSavePlatformNumbers = onSavePlatformNumbers
                )
                AdminPage.FRAUD_MONITORING -> AdminFraudMonitoringPage(
                    records = liveFraudRecords,
                    onResolveRecord = onResolveAlert
                )
                AdminPage.REPORTS -> AdminReportsPage(
                    txChart = txChart,
                    activityChart = activityChart,
                    resellers = liveResellers
                )
                AdminPage.AUDIT_LOGS -> AdminAuditLogsPage(logs = auditLogs)
                AdminPage.SYSTEM_SETTINGS -> AdminSystemSettingsPage(
                    isBn = isBn,
                    adminEmail = state.profile?.email.orEmpty(),
                    platformConfig = state.platformConfig,
                    users = liveUsers,
                    onSavePlatformConfig = onSavePlatformConfig,
                    onApplyWinRateToAllUsers = onApplyWinRateToAllUsers,
                    onUpdateUserFull = onUpdateUserFull,
                    onSaveSymbolRiskControls = onSaveSymbolRiskControls,
                    onToggleLanguage = onToggleLanguage
                )
            }
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(PortalColors.Background)
        ) {
            val isDesktop = maxWidth >= 840.dp

            if (isDesktop) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.width(232.dp).fillMaxHeight().background(PortalColors.DeepNavy)) {
                        sidebarContent(false)
                    }
                    Scaffold(
                        containerColor = PortalColors.Background,
                        contentWindowInsets = WindowInsets.navigationBars,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            AdminTopBar(
                                page = activePage,
                                isBn = isBn,
                                showMenuButton = false,
                                notificationCount = unreadNotifCount,
                                onMenuClick = {},
                                onNotificationsClick = { showNotifications = true },
                                onProfileClick = { activePage = AdminPage.SYSTEM_SETTINGS }
                            )
                        }
                    ) { padding ->
                        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                            pageBody()
                        }
                    }
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(
                            drawerContainerColor = PortalColors.DeepNavy,
                            modifier = Modifier.width(256.dp)
                        ) {
                            sidebarContent(true)
                        }
                    }
                ) {
                    Scaffold(
                        containerColor = PortalColors.Background,
                        contentWindowInsets = WindowInsets.navigationBars,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            AdminTopBar(
                                page = activePage,
                                isBn = isBn,
                                showMenuButton = true,
                                notificationCount = unreadNotifCount,
                                onMenuClick = { scope.launch { drawerState.open() } },
                                onNotificationsClick = { showNotifications = true },
                                onProfileClick = { activePage = AdminPage.SYSTEM_SETTINGS }
                            )
                        },
                        bottomBar = {
                            NavigationBar(
                                containerColor = PortalColors.DeepNavy,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                listOf(
                                    AdminNavEntry(AdminPage.DASHBOARD, "Home", "হোম", Icons.Rounded.Dashboard),
                                    AdminNavEntry(AdminPage.RESELLERS, "Resellers", "রিসেলার", Icons.Rounded.Storefront),
                                    AdminNavEntry(AdminPage.USERS, "Users", "ইউজার", Icons.Rounded.Groups),
                                    AdminNavEntry(AdminPage.APPROVAL_CENTER, "Approvals", "অ্যাপ্রুভাল", Icons.Rounded.NotificationsActive)
                                ).forEach { entry ->
                                    val selected = activePage == entry.page
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { activePage = entry.page },
                                        icon = { Icon(entry.icon, contentDescription = entry.labelEn) },
                                        label = { Text(if (isBn) entry.labelBn else entry.labelEn, fontSize = 10.sp, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = PortalColors.DeepNavy,
                                            selectedTextColor = PortalColors.Golden,
                                            indicatorColor = PortalColors.Golden,
                                            unselectedIconColor = PortalColors.TextOnNavyMuted,
                                            unselectedTextColor = PortalColors.TextOnNavyMuted
                                        )
                                    )
                                }
                                NavigationBarItem(
                                    selected = false,
                                    onClick = { scope.launch { drawerState.open() } },
                                    icon = { Icon(Icons.Rounded.Menu, contentDescription = "More menu") },
                                    label = { Text(if (isBn) "মেনু" else "More", fontSize = 10.sp, maxLines = 1) },
                                    colors = NavigationBarItemDefaults.colors(
                                        unselectedIconColor = PortalColors.TextOnNavyMuted,
                                        unselectedTextColor = PortalColors.TextOnNavyMuted
                                    )
                                )
                            }
                        }
                    ) { padding ->
                        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
                            pageBody()
                        }
                    }
                }
            }
        }

        if (showNotifications) {
            NotificationCenterDialog(
                title = "Admin Notifications",
                notifications = liveNotifications,
                onMarkAllRead = {
                    onMarkNotificationsRead(state.adminNotifications.filter { !it.read }.map { it.id })
                },
                onDismiss = { showNotifications = false }
            )
        }

        if (showLogoutDialog) {
            AlertDialog(
                onDismissRequest = { showLogoutDialog = false },
                containerColor = PortalColors.SurfaceWhite,
                titleContentColor = PortalColors.DeepNavy,
                textContentColor = PortalColors.TextPrimary,
                shape = RoundedCornerShape(18.dp),
                title = { Text("Exit Admin Dashboard?", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold) },
                text = { Text("Return to the main Luck Six app screen safely without affecting your login session.", color = PortalColors.TextSecondary, fontSize = 13.sp) },
                confirmButton = {
                    Button(
                        onClick = { showLogoutDialog = false; onExitPortal() },
                        colors = ButtonDefaults.buttonColors(containerColor = PortalColors.DeepNavy, contentColor = Color.White),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(48.dp)
                    ) { Text("Return to App", fontWeight = FontWeight.Bold) }
                },
                dismissButton = {
                    TextButton(onClick = { showLogoutDialog = false }, modifier = Modifier.height(48.dp)) {
                        Text("Stay", color = PortalColors.TextSecondary)
                    }
                }
            )
        }
    }
}

@Composable
private fun AdminSidebar(
    activePage: AdminPage,
    isBn: Boolean,
    pendingCount: Int,
    pendingAppsCount: Int,
    onSelect: (AdminPage) -> Unit,
    onLogoutClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PortalColors.DeepNavy)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .verticalScroll(rememberScrollState())
            .padding(vertical = 18.dp, horizontal = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp), contentAlignment = Alignment.Center) {
            LuckSixCrestLogo(horizontal = false, subtitle = "Play • Win • Enjoy", iconSize = 54.dp)
        }

        adminNavEntries.forEach { entry ->
            val selected = activePage == entry.page
            val bg = if (selected) PortalColors.RoyalBlue else Color.Transparent
            val fg = if (selected) Color.White else PortalColors.TextOnNavyMuted
            val badgeCount = when (entry.page) {
                AdminPage.APPROVAL_CENTER -> pendingCount
                AdminPage.RESELLER_APPLICATIONS -> pendingAppsCount
                else -> 0
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(bg)
                    .clickable { onSelect(entry.page) }
                    .padding(horizontal = 12.dp)
                    .testTag("admin_nav_${entry.page.name.lowercase()}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(entry.icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
                Text(
                    text = if (isBn) entry.labelBn else entry.labelEn,
                    color = fg,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                if (badgeCount > 0) {
                    Box(
                        modifier = Modifier.clip(CircleShape).background(PortalColors.Rose).padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("$badgeCount", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onLogoutClick)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = PortalColors.RoseBright, modifier = Modifier.size(19.dp))
            Text(text = if (isBn) "লগআউট" else "Logout", color = PortalColors.RoseBright, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        }

        Spacer(modifier = Modifier.height(18.dp))
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = PortalColors.NavySurface,
            border = BorderStroke(1.dp, PortalColors.Golden.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = PortalColors.Golden, modifier = Modifier.size(34.dp))
                Text("Luck Six", color = PortalColors.Golden, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Text("Live Admin Console", color = PortalColors.TextOnNavyMuted, fontSize = 10.sp)
            }
        }
    }
}

@Composable
private fun AdminTopBar(
    page: AdminPage,
    isBn: Boolean,
    showMenuButton: Boolean,
    notificationCount: Int,
    onMenuClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Surface(
        color = PortalColors.SurfaceWhite,
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showMenuButton) {
                IconButton(onClick = onMenuClick) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Open menu", tint = PortalColors.DeepNavy)
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isBn) page.titleBn else page.titleEn,
                    color = PortalColors.DeepNavy,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isBn) page.subtitleBn else page.subtitleEn,
                    color = PortalColors.TextMuted,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(PortalColors.EmeraldSoft)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.size(6.dp).clip(CircleShape).background(PortalColors.EmeraldBright))
                    Text("Live", color = PortalColors.Emerald, fontWeight = FontWeight.Bold, fontSize = 10.sp)
                }
            }
            NotificationBellButton(count = notificationCount, onDark = false, onClick = onNotificationsClick)
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(PortalColors.DeepNavy)
                    .clickable(onClick = onProfileClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Person, contentDescription = "Admin profile", tint = PortalColors.Golden, modifier = Modifier.size(20.dp))
            }
        }
    }
}
