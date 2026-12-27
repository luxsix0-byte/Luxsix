package com.example.ui.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.PauseCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccountStatus
import com.example.data.RequestStatus
import com.example.data.WalletRequest
import com.example.data.WalletRequestType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun AdminOverviewPage(
    isBn: Boolean,
    adminBalance: Double = 0.0,
    resellers: List<ResellerLiveItem>,
    users: List<PortalUserItem>,
    requests: List<WalletRequest>,
    txChart: ChartSeriesData,
    activityChart: ChartSeriesData,
    recentActivities: List<RecentActivityRow>,
    unresolvedFraudCount: Int,
    onAdminTopUpOwnBalance: (Double) -> Unit = {},
    onNavigate: (AdminPage) -> Unit
) {
    var showTopUpDialog by remember { mutableStateOf(false) }

    val totalResellers = resellers.size
    val totalUsers = users.size
    val activeUsers = users.count { it.accountStatus == AccountStatus.ACTIVE }
    val suspendedUsers = users.count { it.accountStatus != AccountStatus.ACTIVE }
    val approvedRequests = requests.filter { it.parsedStatus == RequestStatus.APPROVED }
    val totalDeposits = approvedRequests.filter { it.parsedType == WalletRequestType.DEPOSIT }.sumOf { it.amount }
    val totalWithdrawals = approvedRequests.filter { it.parsedType == WalletRequestType.WITHDRAW }.sumOf { it.amount }
    val pendingCount = requests.count { it.parsedStatus == RequestStatus.PENDING }
    val totalTransactions = totalDeposits + totalWithdrawals

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item { Spacer(modifier = Modifier.height(4.dp)) }

        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = PortalColors.DeepNavy,
                border = BorderStroke(1.dp, PortalColors.Golden.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PortalColors.Golden.copy(alpha = 0.18f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AccountBalanceWallet,
                                contentDescription = null,
                                tint = PortalColors.Golden,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column {
                            Text(
                                text = if (isBn) "অ্যাডমিন ওয়ালেট ব্যালেন্স" else "Admin Wallet Balance",
                                color = PortalColors.TextOnNavyMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = formatTaka(adminBalance),
                                color = PortalColors.Golden,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 20.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (isBn) "শুধু অ্যাডমিন আনলিমিটেড যোগ করতে পারবেন" else "Exclusive unlimited self-balance top-up",
                                color = PortalColors.TextOnNavyMuted,
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Button(
                        onClick = { showTopUpDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PortalColors.Golden,
                            contentColor = PortalColors.DeepNavy
                        ),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("admin_self_topup_btn")
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Text(
                            text = if (isBn) "টপ আপ" else "Top Up",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp
                        )
                    }
                }
            }
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 720.dp
                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        GradientKpiCard(
                            title = if (isBn) "মোট রিসেলার" else "Total Resellers",
                            value = "$totalResellers",
                            deltaText = if (isBn) "সক্রিয়: ${resellers.count { it.active }}" else "${resellers.count { it.active }} active",
                            icon = Icons.Rounded.Groups,
                            gradient = PortalColors.BlueGradient,
                            onClick = { onNavigate(AdminPage.RESELLERS) },
                            modifier = Modifier.weight(1f)
                        )
                        GradientKpiCard(
                            title = if (isBn) "মোট ইউজার" else "Total Users",
                            value = "$totalUsers",
                            deltaText = if (isBn) "লাইভ" else "Live",
                            icon = Icons.Rounded.Person,
                            gradient = PortalColors.EmeraldGradient,
                            onClick = { onNavigate(AdminPage.USERS) },
                            modifier = Modifier.weight(1f)
                        )
                        GradientKpiCard(
                            title = if (isBn) "সক্রিয় ইউজার" else "Active Users",
                            value = "$activeUsers",
                            deltaText = if (isBn) "ভেরিফায়েড" else "Active",
                            icon = Icons.Rounded.CheckCircle,
                            gradient = PortalColors.PurpleGradient,
                            onClick = { onNavigate(AdminPage.USERS) },
                            modifier = Modifier.weight(1f)
                        )
                        GradientKpiCard(
                            title = if (isBn) "সাসপেন্ডেড" else "Suspended Users",
                            value = "$suspendedUsers",
                            deltaText = if (isBn) "অ্যালার্ট: $unresolvedFraudCount" else "$unresolvedFraudCount alerts",
                            icon = Icons.Rounded.PauseCircle,
                            gradient = PortalColors.RoseGradient,
                            positiveDelta = false,
                            onClick = { onNavigate(AdminPage.USERS) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GradientKpiCard(
                                title = if (isBn) "মোট রিসেলার" else "Total Resellers",
                                value = "$totalResellers",
                                deltaText = if (isBn) "সক্রিয়: ${resellers.count { it.active }}" else "${resellers.count { it.active }} active",
                                icon = Icons.Rounded.Groups,
                                gradient = PortalColors.BlueGradient,
                                onClick = { onNavigate(AdminPage.RESELLERS) },
                                modifier = Modifier.weight(1f)
                            )
                            GradientKpiCard(
                                title = if (isBn) "মোট ইউজার" else "Total Users",
                                value = "$totalUsers",
                                deltaText = if (isBn) "লাইভ" else "Live",
                                icon = Icons.Rounded.Person,
                                gradient = PortalColors.EmeraldGradient,
                                onClick = { onNavigate(AdminPage.USERS) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            GradientKpiCard(
                                title = if (isBn) "সক্রিয় ইউজার" else "Active Users",
                                value = "$activeUsers",
                                deltaText = if (isBn) "সক্রিয়" else "Live",
                                icon = Icons.Rounded.CheckCircle,
                                gradient = PortalColors.PurpleGradient,
                                onClick = { onNavigate(AdminPage.USERS) },
                                modifier = Modifier.weight(1f)
                            )
                            GradientKpiCard(
                                title = if (isBn) "সাসপেন্ডেড" else "Suspended",
                                value = "$suspendedUsers",
                                deltaText = if (isBn) "অ্যালার্ট: $unresolvedFraudCount" else "$unresolvedFraudCount alerts",
                                icon = Icons.Rounded.PauseCircle,
                                gradient = PortalColors.RoseGradient,
                                positiveDelta = false,
                                onClick = { onNavigate(AdminPage.USERS) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 720.dp
                if (isWide) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        PastelKpiCard(
                            title = if (isBn) "মোট ডিপোজিট" else "Total Deposits",
                            value = formatTaka(totalDeposits),
                            deltaText = "${approvedRequests.count { it.parsedType == WalletRequestType.DEPOSIT }} ok",
                            icon = Icons.Rounded.AccountBalanceWallet,
                            iconBg = PortalColors.EmeraldBright,
                            cardGradient = PortalColors.MintTint,
                            onClick = { onNavigate(AdminPage.APPROVAL_CENTER) },
                            modifier = Modifier.weight(1f)
                        )
                        PastelKpiCard(
                            title = if (isBn) "মোট উইথড্র" else "Total Withdrawals",
                            value = formatTaka(totalWithdrawals),
                            deltaText = "${approvedRequests.count { it.parsedType == WalletRequestType.WITHDRAW }} ok",
                            icon = Icons.Rounded.CreditCard,
                            iconBg = PortalColors.Orange,
                            cardGradient = PortalColors.CreamTint,
                            onClick = { onNavigate(AdminPage.APPROVAL_CENTER) },
                            modifier = Modifier.weight(1f)
                        )
                        PastelKpiCard(
                            title = if (isBn) "পেন্ডিং অনুমোদন" else "Pending Approvals",
                            value = "$pendingCount",
                            deltaText = if (pendingCount > 0) "Action" else "Clear",
                            icon = Icons.Rounded.HourglassTop,
                            iconBg = PortalColors.PurpleBright,
                            cardGradient = PortalColors.SoftBlueTint,
                            positiveDelta = pendingCount == 0,
                            onClick = { onNavigate(AdminPage.APPROVAL_CENTER) },
                            modifier = Modifier.weight(1f)
                        )
                        PastelKpiCard(
                            title = if (isBn) "মোট লেনদেন" else "Total Transactions",
                            value = formatTaka(totalTransactions),
                            deltaText = "${approvedRequests.size} tx",
                            icon = Icons.Rounded.SwapHoriz,
                            iconBg = PortalColors.TealBright,
                            cardGradient = PortalColors.TealTint,
                            onClick = { onNavigate(AdminPage.REPORTS) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PastelKpiCard(
                                title = if (isBn) "মোট ডিপোজিট" else "Deposits",
                                value = formatCompactTaka(totalDeposits),
                                deltaText = "${approvedRequests.count { it.parsedType == WalletRequestType.DEPOSIT }} ok",
                                icon = Icons.Rounded.AccountBalanceWallet,
                                iconBg = PortalColors.EmeraldBright,
                                cardGradient = PortalColors.MintTint,
                                onClick = { onNavigate(AdminPage.APPROVAL_CENTER) },
                                modifier = Modifier.weight(1f)
                            )
                            PastelKpiCard(
                                title = if (isBn) "মোট উইথড্র" else "Withdrawals",
                                value = formatCompactTaka(totalWithdrawals),
                                deltaText = "${approvedRequests.count { it.parsedType == WalletRequestType.WITHDRAW }} ok",
                                icon = Icons.Rounded.CreditCard,
                                iconBg = PortalColors.Orange,
                                cardGradient = PortalColors.CreamTint,
                                onClick = { onNavigate(AdminPage.APPROVAL_CENTER) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            PastelKpiCard(
                                title = if (isBn) "পেন্ডিং অনুমোদন" else "Pending",
                                value = "$pendingCount",
                                deltaText = if (pendingCount > 0) "Action" else "Clear",
                                icon = Icons.Rounded.HourglassTop,
                                iconBg = PortalColors.PurpleBright,
                                cardGradient = PortalColors.SoftBlueTint,
                                positiveDelta = pendingCount == 0,
                                onClick = { onNavigate(AdminPage.APPROVAL_CENTER) },
                                modifier = Modifier.weight(1f)
                            )
                            PastelKpiCard(
                                title = if (isBn) "মোট লেনদেন" else "Transactions",
                                value = formatCompactTaka(totalTransactions),
                                deltaText = "${approvedRequests.size} tx",
                                icon = Icons.Rounded.SwapHoriz,
                                iconBg = PortalColors.TealBright,
                                cardGradient = PortalColors.TealTint,
                                onClick = { onNavigate(AdminPage.REPORTS) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 820.dp
                if (isWide) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        DailyTxOverviewCard(chart = txChart, modifier = Modifier.weight(1.35f))
                        WeeklyActivityCard(chart = activityChart, modifier = Modifier.weight(1.25f))
                        SystemHealthDarkCard(
                            unresolvedAlerts = unresolvedFraudCount,
                            totalUsers = totalUsers,
                            totalResellers = totalResellers,
                            pendingRequests = pendingCount,
                            modifier = Modifier.weight(0.95f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        DailyTxOverviewCard(chart = txChart, modifier = Modifier.fillMaxWidth())
                        WeeklyActivityCard(chart = activityChart, modifier = Modifier.fillMaxWidth())
                        SystemHealthDarkCard(
                            unresolvedAlerts = unresolvedFraudCount,
                            totalUsers = totalUsers,
                            totalResellers = totalResellers,
                            pendingRequests = pendingCount,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 780.dp
                val topResellers = resellers.sortedByDescending { it.totalDeposits + it.totalWithdrawals }.take(5)
                if (isWide) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        RecentActivitiesCard(
                            activities = recentActivities,
                            isBn = isBn,
                            onViewAll = { onNavigate(AdminPage.AUDIT_LOGS) },
                            modifier = Modifier.weight(1.15f)
                        )
                        TopResellersCard(
                            resellers = topResellers,
                            isBn = isBn,
                            onViewAll = { onNavigate(AdminPage.RESELLERS) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        RecentActivitiesCard(
                            activities = recentActivities,
                            isBn = isBn,
                            onViewAll = { onNavigate(AdminPage.AUDIT_LOGS) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        TopResellersCard(
                            resellers = topResellers,
                            isBn = isBn,
                            onViewAll = { onNavigate(AdminPage.RESELLERS) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "© 2026 Luck Six. Live Admin Console.",
                    color = PortalColors.TextMuted,
                    fontSize = 11.sp
                )
                Text(
                    text = "${users.size} users • ${resellers.size} resellers",
                    color = PortalColors.TextMuted,
                    fontSize = 10.5.sp
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showTopUpDialog) {
        var amountText by remember { mutableStateOf("5000") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showTopUpDialog = false },
            containerColor = PortalColors.SurfaceWhite,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = if (isBn) "অ্যাডমিন ব্যালেন্স যোগ করুন" else "Add Admin Balance",
                    color = PortalColors.DeepNavy,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    DetailPair("Current Balance", formatTaka(adminBalance))
                    Text(
                        text = if (isBn) "শুধুমাত্র অ্যাডমিন অ্যাকাউন্টে আনলিমিটেড ব্যালেন্স যোগ করা যাবে।" else "Only the Admin account can add unlimited balance to itself.",
                        color = PortalColors.TextSecondary,
                        fontSize = 11.5.sp
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' }; err = null },
                        label = { Text("Amount to Add (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        listOf(1000, 5000, 50000).forEach { preset ->
                            Surface(
                                onClick = { amountText = preset.toString(); err = null },
                                shape = RoundedCornerShape(8.dp),
                                color = PortalColors.GoldenSoft,
                                border = BorderStroke(1.dp, PortalColors.Golden.copy(alpha = 0.6f)),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "৳$preset",
                                        color = PortalColors.DeepNavy,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                    if (err != null) {
                        Text(err!!, color = PortalColors.Rose, fontSize = 11.5.sp)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val amt = amountText.toDoubleOrNull()
                        if (amt == null || amt <= 0.0) {
                            err = "Enter a valid positive amount."
                        } else {
                            onAdminTopUpOwnBalance(amt)
                            showTopUpDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PortalColors.RoyalBlue, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (isBn) "যোগ করুন" else "Add Balance", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTopUpDialog = false }, modifier = Modifier.height(48.dp)) {
                    Text("Cancel", color = PortalColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun DailyTxOverviewCard(chart: ChartSeriesData, modifier: Modifier = Modifier) {
    PortalCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.TrendingUp, contentDescription = null, tint = PortalColors.RoyalBlue, modifier = Modifier.size(19.dp))
            Text(
                text = "Daily Transaction Overview (7 Days)",
                color = PortalColors.DeepNavy,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        DualLineAreaChart(
            labels = chart.labels,
            primarySeries = chart.primarySeries,
            secondarySeries = chart.secondarySeries,
            yMax = chart.yMax,
            ySuffix = chart.ySuffix
        )
    }
}

@Composable
private fun WeeklyActivityCard(chart: ChartSeriesData, modifier: Modifier = Modifier) {
    PortalCard(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(Icons.Rounded.BarChart, contentDescription = null, tint = PortalColors.RoyalBlue, modifier = Modifier.size(19.dp))
            Text(
                text = "Weekly Activity (Live)",
                color = PortalColors.DeepNavy,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        WeeklyGroupedBarChart(
            labels = chart.labels,
            seriesA = chart.primarySeries,
            seriesB = chart.secondarySeries,
            labelA = "New Users",
            labelB = "Tx + Bets",
            yMax = chart.yMax
        )
    }
}

@Composable
private fun SystemHealthDarkCard(
    unresolvedAlerts: Int,
    totalUsers: Int,
    totalResellers: Int,
    pendingRequests: Int,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = PortalColors.DeepNavy,
        border = BorderStroke(1.dp, PortalColors.NavyHover)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(PortalColors.EmeraldBright.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Shield, contentDescription = null, tint = PortalColors.EmeraldBright, modifier = Modifier.size(18.dp))
                }
                Column {
                    Text(
                        text = "Live System Status",
                        color = PortalColors.TextOnNavy,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(if (unresolvedAlerts > 0) PortalColors.Rose else PortalColors.Emerald)
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (unresolvedAlerts > 0) "$unresolvedAlerts Alerts Active" else "Connected • Real-Time",
                            color = Color.White,
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(
                    "Registered Users: $totalUsers",
                    "Reseller Accounts: $totalResellers",
                    "Pending Queue: $pendingRequests",
                    "Fraud Alerts Open: $unresolvedAlerts",
                    "Database Sync: Live"
                ).forEach { line ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = PortalColors.EmeraldBright,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(text = line, color = PortalColors.TextOnNavy, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun RecentActivitiesCard(
    activities: List<RecentActivityRow>,
    isBn: Boolean,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    PortalCard(modifier = modifier) {
        SectionHeaderRow(
            title = if (isBn) "সাম্প্রতিক কার্যক্রম" else "Recent Activities",
            icon = Icons.Rounded.Bolt,
            iconTint = PortalColors.GoldenDark,
            actionLabel = "View All →",
            onAction = onViewAll
        )
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = PortalColors.BorderLight)
        if (activities.isEmpty()) {
            Text(
                text = if (isBn) "এখনো কোনো কার্যক্রম পাওয়া যায়নি।" else "No recent activities recorded yet.",
                color = PortalColors.TextMuted,
                fontSize = 12.5.sp,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            activities.forEach { row ->
                val (ic, icTint) = when (row.category) {
                    "user" -> Icons.Rounded.PersonAdd to PortalColors.PurpleBright
                    "deposit" -> Icons.Rounded.CreditCard to PortalColors.RoyalBlue
                    "withdraw" -> Icons.Rounded.AccountBalanceWallet to PortalColors.Orange
                    "reseller" -> Icons.Rounded.Warning to PortalColors.Rose
                    else -> Icons.Rounded.Settings to PortalColors.RoyalBlue
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(icTint.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(ic, contentDescription = null, tint = icTint, modifier = Modifier.size(15.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = row.activity,
                            color = PortalColors.DeepNavy,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${row.time} • ${row.details}",
                            color = PortalColors.TextMuted,
                            fontSize = 10.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(status = row.status)
                }
                HorizontalDivider(color = PortalColors.BorderLight.copy(alpha = 0.6f))
            }
        }
    }
}

@Composable
private fun TopResellersCard(
    resellers: List<ResellerLiveItem>,
    isBn: Boolean,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier
) {
    PortalCard(modifier = modifier) {
        SectionHeaderRow(
            title = if (isBn) "শীর্ষ রিসেলার" else "Top Resellers",
            icon = Icons.Rounded.EmojiEvents,
            iconTint = PortalColors.GoldenDark,
            actionLabel = "View All →",
            onAction = onViewAll
        )
        Spacer(modifier = Modifier.height(6.dp))
        HorizontalDivider(color = PortalColors.BorderLight)
        if (resellers.isEmpty()) {
            Text(
                text = if (isBn) "এখনো কোনো রিসেলার তৈরি করা হয়নি।" else "No resellers created yet.",
                color = PortalColors.TextMuted,
                fontSize = 12.5.sp,
                modifier = Modifier.padding(vertical = 12.dp)
            )
        } else {
            resellers.forEachIndexed { idx, r ->
                val rankColor = when (idx) {
                    0 -> PortalColors.Golden
                    1 -> Color(0xFF94A3B8)
                    else -> Color(0xFFD97742)
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(rankColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${idx + 1}",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.5.sp
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = r.name,
                            color = PortalColors.DeepNavy,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${r.assignedUsers} users • In ${formatTaka(r.totalDeposits)}",
                            color = PortalColors.TextMuted,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontSize = 10.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    StatusPill(status = r.status)
                }
                HorizontalDivider(color = PortalColors.BorderLight.copy(alpha = 0.6f))
            }
        }
    }
}
