package com.example.ui.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
fun ResellerOverviewPage(
    isBn: Boolean,
    profile: ResellerProfileInfo,
    assignedUsers: List<PortalUserItem>,
    requests: List<WalletRequest>,
    txChart: ChartSeriesData,
    onNavigate: (ResellerPage) -> Unit,
    onLogoutClick: () -> Unit
) {
    val totalUsers = assignedUsers.size
    val activeUsers = assignedUsers.count { it.accountStatus == AccountStatus.ACTIVE }
    val approvedReqs = requests.filter { it.parsedStatus == RequestStatus.APPROVED }
    val depositsVol = approvedReqs.filter { it.parsedType == WalletRequestType.DEPOSIT }.sumOf { it.amount }
    val withdrawalsVol = approvedReqs.filter { it.parsedType == WalletRequestType.WITHDRAW }.sumOf { it.amount }
    val pendingReqs = requests.filter { it.parsedStatus == RequestStatus.PENDING }
    val pendingVol = pendingReqs.sumOf { it.amount }
    val pendingCount = pendingReqs.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PortalColors.BlueGradient),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = PortalColors.Golden, modifier = Modifier.size(26.dp))
                        }
                        Column {
                            Text(
                                text = if (isBn) "রিসেলার ড্যাশবোর্ড" else "Reseller Dashboard",
                                color = PortalColors.DeepNavy,
                                fontFamily = SpaceGroteskFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp,
                                maxLines = 1
                            )
                            Text(
                                text = "Welcome, ${profile.displayName}!",
                                color = PortalColors.TextMuted,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (profile.active) PortalColors.EmeraldSoft else PortalColors.RoseSoft,
                        border = BorderStroke(1.dp, (if (profile.active) PortalColors.EmeraldBright else PortalColors.Rose).copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Box(modifier = Modifier.size(7.dp).clip(CircleShape).background(if (profile.active) PortalColors.EmeraldBright else PortalColors.Rose))
                            Text(profile.status, color = if (profile.active) PortalColors.Emerald else PortalColors.Rose, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                    }
                }

                // Live 6-digit Referral Code pill so reseller can share it immediately
                if (profile.referralCode.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PortalColors.GoldenSoft,
                        border = BorderStroke(1.dp, PortalColors.Golden.copy(alpha = 0.55f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (isBn) "আপনার ৬-অঙ্কের রেফারেল কোড" else "Your 6-Digit Referral Code",
                                color = PortalColors.DeepNavy,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = profile.referralCode,
                                color = PortalColors.DeepNavy,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp
                            )
                        }
                    }
                }

                // Prominent Reseller Wallet Balance card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = PortalColors.DeepNavy,
                    border = BorderStroke(1.dp, PortalColors.Golden.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PortalColors.Golden.copy(alpha = 0.18f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = PortalColors.Golden,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isBn) "আমার ওয়ালেট ব্যালেন্স" else "My Wallet Balance",
                                    color = PortalColors.TextOnNavyMuted,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isBn) "ডিপোজিট অ্যাপ্রুভ করলে এখান থেকে কাটা হবে; উইথড্র অ্যাপ্রুভ করলে যোগ হবে" else "Deposit approvals deduct here; withdraw approvals add here",
                                    color = PortalColors.TextOnNavyMuted,
                                    fontSize = 9.5.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = formatTaka(profile.balance),
                                color = PortalColors.Golden,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp
                            )
                            Surface(
                                onClick = { onNavigate(ResellerPage.WALLET_PAYMENTS) },
                                shape = RoundedCornerShape(10.dp),
                                color = PortalColors.Golden,
                                modifier = Modifier.height(48.dp)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp)
                                ) {
                                    Text(
                                        text = if (isBn) "টপ-আপ রিকোয়েস্ট" else "Request Top-Up",
                                        color = PortalColors.DeepNavy,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                }

                // Live 2x2 Hero KPI Grid
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ResellerHeroStatCard(
                        title = if (isBn) "মোট ইউজার" else "Total Users",
                        value = "$totalUsers",
                        icon = Icons.Rounded.Groups,
                        background = PortalColors.BlueGradient,
                        onDark = true,
                        onClick = { onNavigate(ResellerPage.MY_USERS) },
                        modifier = Modifier.weight(1f)
                    )
                    ResellerHeroStatCard(
                        title = if (isBn) "সক্রিয় ইউজার" else "Active Users",
                        value = "$activeUsers",
                        icon = Icons.Rounded.CheckCircle,
                        background = PortalColors.EmeraldGradient,
                        onDark = true,
                        onClick = { onNavigate(ResellerPage.MY_USERS) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ResellerHeroStatCard(
                        title = if (isBn) "মোট ডিপোজিট" else "Total Deposits",
                        value = formatCompactTaka(depositsVol),
                        icon = Icons.Rounded.AccountBalanceWallet,
                        background = PortalColors.LavenderTint,
                        onDark = false,
                        iconBg = PortalColors.PurpleBright,
                        onClick = { onNavigate(ResellerPage.DEPOSITS) },
                        modifier = Modifier.weight(1f)
                    )
                    ResellerHeroStatCard(
                        title = if (isBn) "মোট উইথড্র" else "Total Withdrawals",
                        value = formatCompactTaka(withdrawalsVol),
                        icon = Icons.Rounded.ArrowUpward,
                        background = PortalColors.CreamTint,
                        onDark = false,
                        iconBg = PortalColors.Orange,
                        onClick = { onNavigate(ResellerPage.WITHDRAWALS) },
                        modifier = Modifier.weight(1f)
                    )
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 680.dp
                    val totalVolLabel = formatCompactTaka(depositsVol + withdrawalsVol + pendingVol)
                    if (isWide) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            PortalCard(modifier = Modifier.weight(1.1f)) {
                                SectionHeaderRow("Daily Activity (7 Days)", Icons.Rounded.BarChart, PortalColors.RoyalBlue)
                                Spacer(modifier = Modifier.height(8.dp))
                                DualLineAreaChart(
                                    labels = txChart.labels,
                                    primarySeries = txChart.primarySeries,
                                    secondarySeries = txChart.secondarySeries,
                                    yMax = txChart.yMax,
                                    ySuffix = txChart.ySuffix,
                                    height = 170.dp
                                )
                            }
                            PortalCard(modifier = Modifier.weight(1f)) {
                                SectionHeaderRow("Summary Breakdown", Icons.Rounded.DateRange, PortalColors.RoyalBlue)
                                Spacer(modifier = Modifier.height(10.dp))
                                WeeklySummaryDonutChart(
                                    deposits = depositsVol,
                                    withdrawals = withdrawalsVol,
                                    pending = pendingVol,
                                    totalLabel = totalVolLabel
                                )
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            PortalCard {
                                SectionHeaderRow("Daily Activity (7 Days)", Icons.Rounded.BarChart, PortalColors.RoyalBlue)
                                Spacer(modifier = Modifier.height(8.dp))
                                DualLineAreaChart(
                                    labels = txChart.labels,
                                    primarySeries = txChart.primarySeries,
                                    secondarySeries = txChart.secondarySeries,
                                    yMax = txChart.yMax,
                                    ySuffix = txChart.ySuffix,
                                    height = 165.dp
                                )
                            }
                            PortalCard {
                                SectionHeaderRow("Summary Breakdown", Icons.Rounded.DateRange, PortalColors.RoyalBlue)
                                Spacer(modifier = Modifier.height(8.dp))
                                WeeklySummaryDonutChart(
                                    deposits = depositsVol,
                                    withdrawals = withdrawalsVol,
                                    pending = pendingVol,
                                    totalLabel = totalVolLabel
                                )
                            }
                        }
                    }
                }

                PortalCard {
                    SectionHeaderRow(
                        title = if (isBn) "সাম্প্রতিক লেনদেন" else "Recent Transactions",
                        icon = Icons.Rounded.Bolt,
                        iconTint = PortalColors.GoldenDark,
                        actionLabel = "View All →",
                        onAction = { onNavigate(ResellerPage.DEPOSITS) }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    HorizontalDivider(color = PortalColors.BorderLight)
                    val recent = requests.take(6)
                    if (recent.isEmpty()) {
                        Text(
                            text = if (isBn) "এখনো কোনো লেনদেন রিকোয়েস্ট আসেনি।" else "No payment requests routed to you yet.",
                            color = PortalColors.TextMuted,
                            fontSize = 12.5.sp,
                            modifier = Modifier.padding(vertical = 12.dp)
                        )
                    } else {
                        recent.forEach { req ->
                            val isDep = req.parsedType == WalletRequestType.DEPOSIT
                            val statusText = req.parsedStatus.name.lowercase().replaceFirstChar { it.uppercase() }
                            ResellerTxRow(
                                icon = if (isDep) Icons.Rounded.ArrowDownward else Icons.Rounded.ArrowUpward,
                                iconBg = if (isDep) PortalColors.EmeraldBright else PortalColors.Orange,
                                title = "${if (isDep) "Deposit" else "Withdraw"} • ${req.userName.ifBlank { "Player" }}",
                                subtitle = "${req.method} • ${formatTimestamp(req.createdAt)}",
                                amount = formatTaka(req.amount),
                                status = statusText
                            )
                            HorizontalDivider(color = PortalColors.BorderLight.copy(alpha = 0.6f))
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickTile("My Users", Icons.Rounded.Groups, PortalColors.RoyalBlue, { onNavigate(ResellerPage.MY_USERS) }, Modifier.weight(1f))
                    QuickTile("Deposits", Icons.Rounded.ArrowDownward, PortalColors.EmeraldBright, { onNavigate(ResellerPage.DEPOSITS) }, Modifier.weight(1f), badge = pendingReqs.count { it.parsedType == WalletRequestType.DEPOSIT }.coerceAtMost(99))
                    QuickTile("Withdraw", Icons.Rounded.ArrowUpward, PortalColors.Orange, { onNavigate(ResellerPage.WITHDRAWALS) }, Modifier.weight(1f), badge = pendingReqs.count { it.parsedType == WalletRequestType.WITHDRAW }.coerceAtMost(99))
                    QuickTile("Wallet", Icons.Rounded.AccountBalanceWallet, PortalColors.PurpleBright, { onNavigate(ResellerPage.WALLET_PAYMENTS) }, Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickTile("Profile", Icons.Rounded.Person, PortalColors.TealBright, { onNavigate(ResellerPage.PROFILE) }, Modifier.weight(1f))
                    QuickTile("Support", Icons.Rounded.Security, PortalColors.DeepNavy, { onNavigate(ResellerPage.SUPPORT) }, Modifier.weight(1f))
                    QuickTile("Settings", Icons.Rounded.Settings, PortalColors.Purple, { onNavigate(ResellerPage.PROFILE) }, Modifier.weight(1f))
                    QuickTile("Logout", Icons.AutoMirrored.Rounded.Logout, PortalColors.Rose, onLogoutClick, Modifier.weight(1f))
                }
            }
        }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PortalColors.DeepNavy)
                    .padding(vertical = 14.dp, horizontal = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(Icons.Rounded.WorkspacePremium, contentDescription = null, tint = PortalColors.Golden, modifier = Modifier.size(16.dp))
                    Text(
                        text = "Luck Six • Live Reseller Portal",
                        color = PortalColors.Golden,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun ResellerHeroStatCard(
    title: String,
    value: String,
    icon: ImageVector,
    background: Brush,
    onDark: Boolean,
    iconBg: Color = Color.White.copy(alpha = 0.22f),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .shadow(5.dp, RoundedCornerShape(16.dp), spotColor = PortalColors.DeepNavy.copy(alpha = 0.1f))
            .clip(RoundedCornerShape(16.dp))
            .background(background)
            .border(1.dp, if (onDark) Color.Transparent else PortalColors.BorderLight, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(iconBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = Color.White, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = value,
                    color = if (onDark) Color.White else PortalColors.DeepNavy,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = title,
                    color = if (onDark) Color.White.copy(alpha = 0.9f) else PortalColors.TextSecondary,
                    fontSize = 10.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(if (onDark) Color.White else PortalColors.SurfaceWhite),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = PortalColors.DeepNavy, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
private fun ResellerTxRow(
    icon: ImageVector,
    iconBg: Color,
    title: String,
    subtitle: String,
    amount: String,
    status: String
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(32.dp).clip(CircleShape).background(iconBg),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = PortalColors.DeepNavy, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(subtitle, color = PortalColors.TextMuted, fontSize = 10.5.sp, maxLines = 1)
        }
        Text(amount, color = PortalColors.DeepNavy, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
        StatusPill(status)
    }
}

@Composable
private fun QuickTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badge: Int = 0
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(78.dp),
        shape = RoundedCornerShape(14.dp),
        color = PortalColors.SurfaceWhite,
        border = BorderStroke(1.dp, PortalColors.BorderLight),
        shadowElevation = 3.dp
    ) {
        Box(modifier = Modifier.fillMaxSize().padding(6.dp)) {
            if (badge > 0) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .clip(CircleShape)
                        .background(PortalColors.Rose)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text("$badge", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
            }
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(9.dp)).background(tint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = label,
                    color = PortalColors.DeepNavy,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
fun ResellerEditProfileScreen(
    initial: ResellerProfileInfo,
    onSave: (displayName: String, bkash: String, nagad: String) -> Unit,
    onBack: () -> Unit
) {
    var name by remember(initial) { mutableStateOf(initial.displayName) }
    var bkash by remember(initial) { mutableStateOf(initial.bkashNumber) }
    var nagad by remember(initial) { mutableStateOf(initial.nagadNumber) }
    var err by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(PortalColors.Background)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        contentAlignment = Alignment.Center
    ) {
        PortalCard(padding = 20.dp) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(PortalColors.DeepNavy)
                    .padding(vertical = 18.dp),
                contentAlignment = Alignment.Center
            ) {
                LuckSixCrestLogo(horizontal = false, subtitle = "Reseller Profile Setup", iconSize = 52.dp)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Update Your Reseller Profile",
                color = PortalColors.DeepNavy,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
            Text(
                text = "Keep your official bKash and Nagad numbers up to date for assigned users.",
                color = PortalColors.TextMuted,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { name = it; err = null },
                label = { Text("Reseller Display Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = bkash,
                onValueChange = { bkash = it; err = null },
                label = { Text("bKash Number (01XXXXXXXXX)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = nagad,
                onValueChange = { nagad = it; err = null },
                label = { Text("Nagad Number (01XXXXXXXXX)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (err != null) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(err!!, color = PortalColors.Rose, fontSize = 12.sp)
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    when {
                        name.isBlank() -> err = "Display name is required."
                        !isValidBdPhone(bkash) -> err = "Enter a valid 11-digit bKash number."
                        !isValidBdPhone(nagad) -> err = "Enter a valid 11-digit Nagad number."
                        else -> onSave(name.trim(), bkash.trim(), nagad.trim())
                    }
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.RoyalBlue, contentColor = Color.White),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("Save Profile", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = onBack,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.SurfaceMuted, contentColor = PortalColors.TextSecondary),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Back to Dashboard")
            }
        }
    }
}
