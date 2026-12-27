package com.example.ui.portal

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
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.material.icons.rounded.Person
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.PaymentMethod
import com.example.data.RequestStatus
import com.example.data.WalletRequest
import com.example.data.WalletRequestType
import com.example.ui.LuxUiState
import kotlinx.coroutines.launch

private data class ResellerNavEntry(
    val page: ResellerPage,
    val labelEn: String,
    val labelBn: String,
    val icon: ImageVector
)

private val resellerNavEntries = listOf(
    ResellerNavEntry(ResellerPage.DASHBOARD, "Dashboard", "ড্যাশবোর্ড", Icons.Rounded.Dashboard),
    ResellerNavEntry(ResellerPage.MY_USERS, "My Users", "আমার ইউজার", Icons.Rounded.Groups),
    ResellerNavEntry(ResellerPage.DEPOSITS, "Deposits", "ডিপোজিট", Icons.Rounded.ArrowDownward),
    ResellerNavEntry(ResellerPage.WITHDRAWALS, "Withdrawals", "উইথড্র", Icons.Rounded.ArrowUpward),
    ResellerNavEntry(ResellerPage.WALLET_PAYMENTS, "Wallet & Payments", "ওয়ালেট", Icons.Rounded.AccountBalanceWallet),
    ResellerNavEntry(ResellerPage.PROFILE, "Profile", "প্রোফাইল", Icons.Rounded.Person)
)

@Composable
fun ResellerPortalRoot(
    state: LuxUiState,
    onProcessRequest: (WalletRequest, Boolean) -> Unit,
    onSubmitTopUpRequest: (amount: Double, method: PaymentMethod, accountNumber: String, transactionId: String, note: String) -> Unit = { _, _, _, _, _ -> },
    onSaveProfile: (displayName: String, bkash: String, nagad: String) -> Unit = { _, _, _ -> },
    onMarkNotificationsRead: (List<String>) -> Unit = {},
    onExitPortal: () -> Unit = {}
) {
    PortalTheme {
        val isBn = state.strings.isBn
        val scope = rememberCoroutineScope()
        val drawerState = rememberDrawerState(DrawerValue.Closed)
        val snackbarHostState = remember { SnackbarHostState() }

        var activePage by remember { mutableStateOf(ResellerPage.DASHBOARD) }
        var showEditProfile by remember { mutableStateOf(false) }
        var showNotifications by remember { mutableStateOf(false) }
        var showLogoutDialog by remember { mutableStateOf(false) }

        val acct = state.assignedReseller
        val profile = ResellerProfileInfo(
            id = acct?.resellerId?.ifBlank { acct.id } ?: state.profile?.userId.orEmpty(),
            displayName = acct?.displayName?.ifBlank { state.profile?.displayName.orEmpty() }?.ifBlank { "Reseller" } ?: "Reseller",
            email = acct?.email?.ifBlank { state.profile?.email.orEmpty() }.orEmpty(),
            loginId = acct?.loginId.orEmpty(),
            referralCode = acct?.referralCode.orEmpty(),
            bkashNumber = acct?.bkashNumber.orEmpty(),
            nagadNumber = acct?.nagadNumber.orEmpty(),
            balance = acct?.balance ?: 0.0,
            active = acct?.active ?: true
        )

        val resellerNameMap = remember(profile.id, profile.displayName) {
            if (profile.id.isNotBlank()) mapOf(profile.id to profile.displayName) else emptyMap()
        }
        val liveUsers = remember(state.resellerUsers, resellerNameMap) {
            state.resellerUsers.map { it.toPortalUserItem(resellerNameMap) }
        }
        val liveRequests = remember(state.resellerRequests, resellerNameMap) {
            state.resellerRequests.map { it.toApprovalItem(resellerNameMap) }
        }
        val depositReqs = liveRequests.filter { it.tab == ApprovalTab.DEPOSIT }
        val withdrawalReqs = liveRequests.filter { it.tab == ApprovalTab.WITHDRAWAL }
        val txChart = remember(state.resellerRequests) {
            buildLast7DaysTransactionSeries(state.resellerRequests)
        }
        val approvedReqs = state.resellerRequests.filter { it.parsedStatus == RequestStatus.APPROVED }
        val depVol = approvedReqs.filter { it.parsedType == WalletRequestType.DEPOSIT }.sumOf { it.amount }
        val wdVol = approvedReqs.filter { it.parsedType == WalletRequestType.WITHDRAW }.sumOf { it.amount }
        val pendingVol = state.resellerRequests.filter { it.parsedStatus == RequestStatus.PENDING }.sumOf { it.amount }

        val notifications = remember(state.resellerNotifications) {
            state.resellerNotifications.map { n ->
                PortalNotification(
                    id = n.id,
                    title = n.title,
                    message = n.message,
                    time = formatTimestamp(n.createdAt),
                    unread = !n.read
                )
            }
        }
        val unreadCount = notifications.count { it.unread }

        if (showEditProfile) {
            ResellerEditProfileScreen(
                initial = profile,
                onSave = { name, bkash, nagad ->
                    onSaveProfile(name, bkash, nagad)
                    showEditProfile = false
                },
                onBack = { showEditProfile = false }
            )
            return@PortalTheme
        }

        val drawerBody: @Composable (Boolean) -> Unit = { closeOnClick ->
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
                    LuckSixCrestLogo(
                        horizontal = false,
                        subtitle = "Reseller • ${profile.loginId.ifBlank { profile.id.takeLast(6) }}",
                        iconSize = 52.dp
                    )
                }
                resellerNavEntries.forEach { entry ->
                    val selected = activePage == entry.page
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (selected) PortalColors.RoyalBlue else Color.Transparent)
                            .clickable {
                                activePage = entry.page
                                if (closeOnClick) scope.launch { drawerState.close() }
                            }
                            .padding(horizontal = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(entry.icon, contentDescription = null, tint = if (selected) Color.White else PortalColors.TextOnNavyMuted, modifier = Modifier.size(19.dp))
                        Text(
                            text = if (isBn) entry.labelBn else entry.labelEn,
                            color = if (selected) Color.White else PortalColors.TextOnNavyMuted,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            if (closeOnClick) scope.launch { drawerState.close() }
                            showLogoutDialog = true
                        }
                        .padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, tint = PortalColors.RoseBright, modifier = Modifier.size(19.dp))
                    Text(if (isBn) "লগআউট" else "Logout", color = PortalColors.RoseBright, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }
        }

        val pageContent: @Composable () -> Unit = {
            when (activePage) {
                ResellerPage.DASHBOARD -> ResellerOverviewPage(
                    isBn = isBn,
                    profile = profile,
                    assignedUsers = liveUsers,
                    requests = state.resellerRequests,
                    txChart = txChart,
                    onNavigate = { activePage = it },
                    onLogoutClick = { showLogoutDialog = true }
                )
                ResellerPage.MY_USERS -> ResellerUsersPage(users = liveUsers)
                ResellerPage.DEPOSITS -> ResellerRequestsPage(
                    title = if (isBn) "ডিপোজিট রিকোয়েস্ট" else "Deposit Management",
                    isBn = isBn,
                    requests = depositReqs,
                    resellerBalance = profile.balance,
                    isDepositTab = true,
                    onApprove = { item -> onProcessRequest(item.liveRequest, true) },
                    onReject = { item -> onProcessRequest(item.liveRequest, false) }
                )
                ResellerPage.WITHDRAWALS -> ResellerRequestsPage(
                    title = if (isBn) "উইথড্র রিকোয়েস্ট" else "Withdrawal Management",
                    isBn = isBn,
                    requests = withdrawalReqs,
                    resellerBalance = profile.balance,
                    isDepositTab = false,
                    onApprove = { item -> onProcessRequest(item.liveRequest, true) },
                    onReject = { item -> onProcessRequest(item.liveRequest, false) }
                )
                ResellerPage.WALLET_PAYMENTS -> ResellerWalletPaymentsPage(
                    isBn = isBn,
                    profile = profile,
                    depositsVolume = depVol,
                    withdrawalsVolume = wdVol,
                    pendingVolume = pendingVol,
                    topUpRequests = state.resellerTopUpRequests,
                    onSubmitTopUpRequest = onSubmitTopUpRequest
                )
                ResellerPage.PROFILE -> ResellerProfilePage(
                    profile = profile,
                    onEditProfile = { showEditProfile = true }
                )
                ResellerPage.SUPPORT -> ResellerSupportPage()
            }
        }

        BoxWithConstraints(modifier = Modifier.fillMaxSize().background(PortalColors.Background)) {
            val isDesktop = maxWidth >= 840.dp
            if (isDesktop) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.width(232.dp).fillMaxHeight().background(PortalColors.DeepNavy)) {
                        drawerBody(false)
                    }
                    Scaffold(
                        containerColor = PortalColors.Background,
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            ResellerTopBanner(
                                profile = profile,
                                showMenu = false,
                                notificationCount = unreadCount,
                                onMenuClick = {},
                                onNotificationsClick = { showNotifications = true },
                                onProfileClick = { activePage = ResellerPage.PROFILE }
                            )
                        }
                    ) { padding ->
                        Box(modifier = Modifier.fillMaxSize().padding(padding)) { pageContent() }
                    }
                }
            } else {
                ModalNavigationDrawer(
                    drawerState = drawerState,
                    drawerContent = {
                        ModalDrawerSheet(drawerContainerColor = PortalColors.DeepNavy, modifier = Modifier.width(256.dp)) {
                            drawerBody(true)
                        }
                    }
                ) {
                    Scaffold(
                        containerColor = PortalColors.Background,
                        contentWindowInsets = WindowInsets.navigationBars,
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                        topBar = {
                            ResellerTopBanner(
                                profile = profile,
                                showMenu = true,
                                notificationCount = unreadCount,
                                onMenuClick = { scope.launch { drawerState.open() } },
                                onNotificationsClick = { showNotifications = true },
                                onProfileClick = { activePage = ResellerPage.PROFILE }
                            )
                        },
                        bottomBar = {
                            NavigationBar(containerColor = PortalColors.DeepNavy, windowInsets = WindowInsets.navigationBars) {
                                listOf(
                                    ResellerNavEntry(ResellerPage.DASHBOARD, "Home", "হোম", Icons.Rounded.Dashboard),
                                    ResellerNavEntry(ResellerPage.MY_USERS, "Users", "ইউজার", Icons.Rounded.Groups),
                                    ResellerNavEntry(ResellerPage.DEPOSITS, "Deposits", "ডিপোজিট", Icons.Rounded.ArrowDownward),
                                    ResellerNavEntry(ResellerPage.WITHDRAWALS, "Withdraw", "উইথড্র", Icons.Rounded.ArrowUpward),
                                    ResellerNavEntry(ResellerPage.PROFILE, "Profile", "প্রোফাইল", Icons.Rounded.Person)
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
                            }
                        }
                    ) { padding ->
                        Box(modifier = Modifier.fillMaxSize().padding(padding)) { pageContent() }
                    }
                }
            }
        }

        if (showNotifications) {
            NotificationCenterDialog(
                title = "Reseller Notifications",
                notifications = notifications,
                onMarkAllRead = {
                    onMarkNotificationsRead(state.resellerNotifications.filter { !it.read }.map { it.id })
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
                title = { Text("Exit Reseller Portal?", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold) },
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
private fun ResellerTopBanner(
    profile: ResellerProfileInfo,
    showMenu: Boolean,
    notificationCount: Int,
    onMenuClick: () -> Unit,
    onNotificationsClick: () -> Unit,
    onProfileClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(PortalColors.NavyHeaderGradient)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showMenu) {
                IconButton(onClick = onMenuClick) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Open menu", tint = Color.White)
                }
            }
            Box(modifier = Modifier.weight(1f)) {
                LuckSixCrestLogo(horizontal = true, subtitle = "Play • Win • Enjoy", iconSize = 40.dp)
            }
            NotificationBellButton(count = notificationCount, onDark = true, onClick = onNotificationsClick)
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onProfileClick)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Box(
                    modifier = Modifier.size(34.dp).clip(CircleShape).background(PortalColors.Golden),
                    contentAlignment = Alignment.Center
                ) {
                    Text(profile.displayName.take(2).uppercase(), color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Column {
                    Text(
                        text = profile.displayName.substringBefore(" "),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        maxLines = 1
                    )
                    Text(
                        text = profile.loginId.ifBlank { profile.id.takeLast(6) },
                        color = PortalColors.Golden,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .background(PortalColors.GoldGradient)
        )
    }
}
