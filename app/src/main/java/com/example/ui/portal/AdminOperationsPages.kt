package com.example.ui.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.FraudAlert
import com.example.data.PlatformConfig
import com.example.data.WalletRequest
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun AdminPaymentRoutingPage(
    platformConfig: PlatformConfig,
    resellers: List<ResellerLiveItem>,
    recentRequests: List<WalletRequest>,
    onSavePlatformNumbers: (bkash: String, nagad: String) -> Unit
) {
    var defaultBkash by remember(platformConfig.defaultBkashNumber) { mutableStateOf(platformConfig.defaultBkashNumber) }
    var defaultNagad by remember(platformConfig.defaultNagadNumber) { mutableStateOf(platformConfig.defaultNagadNumber) }
    var err by remember { mutableStateOf<String?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            PortalCard {
                SectionHeaderRow(title = "Official Platform Payment Numbers", icon = Icons.Rounded.AccountBalance, iconTint = PortalColors.RoyalBlue)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Used for direct users who register without a 6-digit reseller referral code.",
                    color = PortalColors.TextSecondary,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedTextField(
                    value = defaultBkash,
                    onValueChange = { defaultBkash = it; err = null },
                    label = { Text("Default bKash Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = defaultNagad,
                    onValueChange = { defaultNagad = it; err = null },
                    label = { Text("Default Nagad Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(err!!, color = PortalColors.Rose, fontSize = 11.5.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = {
                        if (!isValidBdPhone(defaultBkash) || !isValidBdPhone(defaultNagad)) {
                            err = "Enter valid 11-digit bKash & Nagad numbers."
                        } else {
                            onSavePlatformNumbers(defaultBkash.trim(), defaultNagad.trim())
                        }
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PortalColors.DeepNavy, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Save Official Numbers", fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            PortalCard {
                SectionHeaderRow(title = "Reseller Payment Numbers", icon = Icons.Rounded.Shield, iconTint = PortalColors.Emerald)
                Spacer(modifier = Modifier.height(8.dp))
                if (resellers.isEmpty()) {
                    Text("No resellers registered yet.", color = PortalColors.TextMuted, fontSize = 12.5.sp)
                } else {
                    resellers.forEach { r ->
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.name, color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(
                                    text = "bKash: ${r.bkashNumber.ifBlank { "—" }} • Nagad: ${r.nagadNumber.ifBlank { "—" }}",
                                    color = PortalColors.TextSecondary,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.5.sp
                                )
                            }
                            StatusPill(r.status)
                        }
                        HorizontalDivider(color = PortalColors.BorderLight.copy(alpha = 0.6f))
                    }
                }
            }
        }

        item {
            val routed = recentRequests.take(20)
            PortalCard {
                SectionHeaderRow(title = "Live Routing History", icon = Icons.Rounded.CheckCircle, iconTint = PortalColors.Orange)
                Spacer(modifier = Modifier.height(8.dp))
                if (routed.isEmpty()) {
                    Text("No routed wallet requests yet.", color = PortalColors.TextMuted, fontSize = 12.5.sp)
                } else {
                    val resellerNames = resellers.associate { it.uid to it.name }
                    routed.forEach { req ->
                        val target = if (req.resellerId.isBlank()) "Direct Admin" else resellerNames[req.resellerId] ?: req.resellerId.takeLast(6).uppercase()
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${req.userName.ifBlank { "Player" }} → $target", color = PortalColors.DeepNavy, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                Text("${req.method} • ${formatTimestamp(req.createdAt)}", color = PortalColors.TextMuted, fontSize = 10.5.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(formatTaka(req.amount), color = PortalColors.DeepNavy, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                StatusPill(req.parsedStatus.name.lowercase().replaceFirstChar { it.uppercase() })
                            }
                        }
                        HorizontalDivider(color = PortalColors.BorderLight.copy(alpha = 0.6f))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun AdminFraudMonitoringPage(
    records: List<FraudRecord>,
    onResolveRecord: (FraudAlert) -> Unit
) {
    var filter by remember { mutableStateOf("All") }
    val filtered = remember(records, filter) {
        when (filter) {
            "Open" -> records.filter { !it.resolved }
            "Resolved" -> records.filter { it.resolved }
            else -> records
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            val openCount = records.count { !it.resolved }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (openCount > 0) PortalColors.RoseSoft else PortalColors.EmeraldSoft,
                border = BorderStroke(1.dp, (if (openCount > 0) PortalColors.Rose else PortalColors.Emerald).copy(alpha = 0.4f))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = if (openCount > 0) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        tint = if (openCount > 0) PortalColors.Rose else PortalColors.Emerald,
                        modifier = Modifier.size(22.dp)
                    )
                    Column {
                        Text(
                            text = if (openCount > 0) "$openCount Open Security Alerts" else "All Clear • 0 Open Alerts",
                            color = if (openCount > 0) PortalColors.Rose else PortalColors.Emerald,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Real-time ledger anomaly checks run automatically on every player session.",
                            color = PortalColors.TextSecondary,
                            fontSize = 11.5.sp
                        )
                    }
                }
            }
        }
        item {
            PortalFilterRow(options = listOf("All", "Open", "Resolved"), selected = filter, onSelect = { filter = it })
        }
        if (filtered.isEmpty()) {
            item {
                PortalCard {
                    Text("No fraud alerts recorded.", color = PortalColors.TextMuted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
                }
            }
        } else {
            items(filtered, key = { it.source.id.ifBlank { it.id } }) { fr ->
                PortalCard(borderColor = if (!fr.resolved) PortalColors.Rose.copy(alpha = 0.45f) else PortalColors.BorderLight) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(fr.id, color = PortalColors.DeepNavy, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                            StatusPill(if (fr.resolved) "Verified" else fr.severity)
                        }
                        Text("${fr.userLabel} • ${fr.timestamp}", color = PortalColors.RoyalBlue, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                        Text(fr.description, color = PortalColors.TextSecondary, fontSize = 12.sp)
                        Text("Delta: ${formatTaka(fr.deltaAmount)}", color = PortalColors.Rose, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        if (!fr.resolved) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Button(
                                onClick = { onResolveRecord(fr.source) },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.DeepNavy, contentColor = Color.White),
                                modifier = Modifier.align(Alignment.End).height(48.dp)
                            ) {
                                Text("Mark Reviewed", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@Composable
fun AdminReportsPage(
    txChart: ChartSeriesData,
    activityChart: ChartSeriesData,
    resellers: List<ResellerLiveItem>
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            PortalCard {
                Text("7-Day Live Deposit vs Withdrawal", color = PortalColors.DeepNavy, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(10.dp))
                DualLineAreaChart(
                    labels = txChart.labels,
                    primarySeries = txChart.primarySeries,
                    secondarySeries = txChart.secondarySeries,
                    yMax = txChart.yMax,
                    ySuffix = txChart.ySuffix
                )
            }
        }
        item {
            PortalCard {
                Text("7-Day Signups & Activity Count", color = PortalColors.DeepNavy, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(10.dp))
                WeeklyGroupedBarChart(
                    labels = activityChart.labels,
                    seriesA = activityChart.primarySeries,
                    seriesB = activityChart.secondarySeries,
                    labelA = "New Users",
                    labelB = "Tx + Bets",
                    yMax = activityChart.yMax
                )
            }
        }
        item {
            PortalCard {
                Text("Live Volume by Reseller", color = PortalColors.DeepNavy, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(modifier = Modifier.height(8.dp))
                if (resellers.isEmpty()) {
                    Text("No reseller activity yet.", color = PortalColors.TextMuted, fontSize = 12.5.sp)
                } else {
                    resellers.forEach { r ->
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text(r.name, color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("${r.assignedUsers} users", color = PortalColors.TextMuted, fontSize = 10.5.sp)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("In: ${formatTaka(r.totalDeposits)}", color = PortalColors.Emerald, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                Text("Out: ${formatTaka(r.totalWithdrawals)}", color = PortalColors.Orange, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                            }
                        }
                        HorizontalDivider(color = PortalColors.BorderLight.copy(alpha = 0.6f))
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun AdminAuditLogsPage(logs: List<AuditLogRow>) {
    var search by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(0) }
    val filtered = remember(logs, search) {
        logs.filter { search.isBlank() || it.action.contains(search, true) || it.actor.contains(search, true) || it.target.contains(search, true) }
    }
    val pageSize = 8
    val totalPages = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = page.coerceIn(0, totalPages - 1)
    val itemsPage = filtered.drop(safePage * pageSize).take(pageSize)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = PortalColors.BlueSoft,
                border = BorderStroke(1.dp, PortalColors.RoyalBlue.copy(alpha = 0.35f))
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = PortalColors.RoyalBlue, modifier = Modifier.size(18.dp))
                    Text("Live Audit Trail generated directly from processed wallet requests and game rounds.", color = PortalColors.DeepNavy, fontSize = 11.5.sp)
                }
            }
        }
        item {
            PortalSearchField(query = search, onQueryChange = { search = it; page = 0 }, placeholder = "Search actor, action or target...")
        }
        if (itemsPage.isEmpty()) {
            item {
                PortalCard {
                    Text("No processed records yet.", color = PortalColors.TextMuted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
                }
            }
        } else {
            items(itemsPage, key = { "${it.id}_${it.timestamp}_${it.action}" }) { row ->
                PortalCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(row.action, color = PortalColors.DeepNavy, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        StatusPill(row.status)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("${row.actor} → ${row.target}", color = PortalColors.TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                    Text("${row.timestamp} • Delta: ${row.delta}", color = PortalColors.RoyalBlue, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                    if (row.reason.isNotBlank()) {
                        Text(row.reason, color = PortalColors.TextMuted, fontSize = 11.5.sp)
                    }
                }
            }
        }
        item {
            PaginationBar(currentPage = safePage, totalPages = totalPages, totalItems = filtered.size, onPageChange = { page = it })
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun AdminSystemSettingsPage(
    isBn: Boolean,
    adminEmail: String,
    platformConfig: PlatformConfig,
    users: List<PortalUserItem> = emptyList(),
    onSavePlatformConfig: (winRate: Int, bkash: String, nagad: String) -> Unit = { _, _, _ -> },
    onApplyWinRateToAllUsers: (Int) -> Unit = {},
    onUpdateUserFull: (uid: String, name: String, mobile: String, winRate: Int, customWinRate: Boolean, resellerId: String, balance: Double, status: com.example.data.AccountStatus, clearFraud: Boolean) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onSaveSymbolRiskControls: (Map<String, Long>, Map<String, Double>) -> Unit = { _, _ -> },
    onToggleLanguage: () -> Unit
) {
    var winRate by remember(platformConfig.defaultWinRatePercent) {
        mutableIntStateOf(platformConfig.defaultWinRatePercent.toInt().coerceIn(0, 100))
    }
    var userSearch by remember { mutableStateOf("") }
    var selectedUser by remember { mutableStateOf<PortalUserItem?>(null) }
    var specificRate by remember { mutableIntStateOf(platformConfig.defaultWinRatePercent.toInt().coerceIn(0, 100)) }
    var specificRateText by remember { mutableStateOf(platformConfig.defaultWinRatePercent.toInt().coerceIn(0, 100).toString()) }
    val matchingUsers = remember(users, userSearch) {
        if (userSearch.isBlank()) users.take(4)
        else users.filter {
            it.name.contains(userSearch, true) ||
                it.uid.contains(userSearch, true) ||
                it.shortId.contains(userSearch, true) ||
                it.contact.contains(userSearch, true)
        }.take(5)
    }
    var winRateText by remember(platformConfig.defaultWinRatePercent) {
        mutableStateOf(platformConfig.defaultWinRatePercent.toInt().coerceIn(0, 100).toString())
    }
    var bkash by remember(platformConfig.defaultBkashNumber) { mutableStateOf(platformConfig.defaultBkashNumber) }
    var nagad by remember(platformConfig.defaultNagadNumber) { mutableStateOf(platformConfig.defaultNagadNumber) }
    var configErr by remember { mutableStateOf<String?>(null) }

    val symbolLimits = remember(platformConfig.symbolMaxPayoutLimits) {
        (1..6).associate { id ->
            val key = id.toString()
            key to mutableStateOf((platformConfig.symbolMaxPayoutLimits[key] ?: 10000L).toString())
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            PortalCard(borderColor = PortalColors.RoyalBlue.copy(alpha = 0.4f)) {
                SectionHeaderRow(
                    title = if (isBn) "গ্লোবাল উইন রেট ও গেম কন্ট্রোল" else "Global Win Rate & Game Controls",
                    icon = Icons.Rounded.Shield,
                    iconTint = PortalColors.RoyalBlue
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isBn) {
                        "সব ইউজারের জয়ের শতকরা হার (0% – 100%) এখানে সেট করুন। ০% মানে সবসময় হারবে, ১০০% মানে সবসময় জিতবে।"
                    } else {
                        "Set the default win probability (0% – 100%) for all players. 0% always loses, 100% always wins."
                    },
                    color = PortalColors.TextSecondary,
                    fontSize = 11.5.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    androidx.compose.material3.Slider(
                        value = winRate.toFloat(),
                        onValueChange = {
                            val v = it.toInt().coerceIn(0, 100)
                            winRate = v
                            winRateText = v.toString()
                        },
                        valueRange = 0f..100f,
                        colors = androidx.compose.material3.SliderDefaults.colors(
                            thumbColor = PortalColors.RoyalBlue,
                            activeTrackColor = PortalColors.RoyalBlue
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = winRateText,
                        onValueChange = { raw ->
                            val d = raw.filter { it.isDigit() }.take(3)
                            winRateText = d
                            d.toIntOrNull()?.let { winRate = it.coerceIn(0, 100) }
                        },
                        suffix = { Text("%") },
                        singleLine = true,
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                        ),
                        modifier = Modifier.width(86.dp)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = bkash,
                    onValueChange = { bkash = it; configErr = null },
                    label = { Text("Official bKash Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = nagad,
                    onValueChange = { nagad = it; configErr = null },
                    label = { Text("Official Nagad Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (configErr != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(configErr!!, color = PortalColors.Rose, fontSize = 11.5.sp)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(
                        onClick = {
                            if (bkash.isNotBlank() && !isValidBdPhone(bkash)) {
                                configErr = "Enter a valid 11-digit bKash number."
                            } else if (nagad.isNotBlank() && !isValidBdPhone(nagad)) {
                                configErr = "Enter a valid 11-digit Nagad number."
                            } else {
                                onSavePlatformConfig(winRate.coerceIn(0, 100), bkash.trim(), nagad.trim())
                            }
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PortalColors.DeepNavy, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(if (isBn) "সেভ করুন" else "Save Default", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                    Button(
                        onClick = { onApplyWinRateToAllUsers(winRate.coerceIn(0, 100)) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PortalColors.RoyalBlue, contentColor = Color.White),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Text(if (isBn) "সব ইউজারে দিন" else "Apply to All", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
        }
        item {
            // Specific User Win Rate Card
            PortalCard(borderColor = PortalColors.Purple.copy(alpha = 0.4f)) {
                SectionHeaderRow(
                    title = if (isBn) "নির্দিষ্ট ইউজারের উইন রেট (Custom %)" else "Specific User Win Rate",
                    icon = Icons.Rounded.Person,
                    iconTint = PortalColors.Purple
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isBn) {
                        "ইউজার আইডি, নাম বা ফোন নম্বর দিয়ে সার্চ করে যেকোনো ইউজারের জন্য আলাদা উইন রেট সেট করুন (যেমন 20%, 50%, 80%)।"
                    } else {
                        "Search any user by ID, name, or phone to assign a custom win rate (e.g. 20%, 50%, 80%) or reset to Normal/Global."
                    },
                    color = PortalColors.TextSecondary,
                    fontSize = 11.5.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                PortalSearchField(
                    query = userSearch,
                    onQueryChange = { userSearch = it },
                    placeholder = "Search User ID, Name or Phone..."
                )
                Spacer(modifier = Modifier.height(6.dp))
                matchingUsers.forEach { u ->
                    val isSel = selectedUser?.uid == u.uid
                    Surface(
                        onClick = {
                            selectedUser = u
                            val base = if (u.customWinRate) u.winRatePercent else platformConfig.defaultWinRatePercent.toInt()
                            specificRate = base.coerceIn(0, 100)
                            specificRateText = specificRate.toString()
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSel) PortalColors.BlueSoft else PortalColors.SurfaceMuted,
                        border = BorderStroke(1.dp, if (isSel) PortalColors.RoyalBlue else PortalColors.BorderLight),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${u.name} (${u.shortId})", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                Text(u.contact, color = PortalColors.TextMuted, fontSize = 10.5.sp)
                            }
                            Text(
                                text = "${if (u.customWinRate) u.winRatePercent else platformConfig.defaultWinRatePercent}% ${if (u.customWinRate) "(Custom)" else "(Normal)"}",
                                color = if (u.customWinRate) PortalColors.Purple else PortalColors.TextSecondary,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
                selectedUser?.let { target ->
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Selected: ${target.name} (${target.shortId})",
                        color = PortalColors.DeepNavy,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        androidx.compose.material3.Slider(
                            value = specificRate.toFloat(),
                            onValueChange = {
                                val v = it.toInt().coerceIn(0, 100)
                                specificRate = v
                                specificRateText = v.toString()
                            },
                            valueRange = 0f..100f,
                            colors = androidx.compose.material3.SliderDefaults.colors(
                                thumbColor = PortalColors.Purple,
                                activeTrackColor = PortalColors.Purple
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = specificRateText,
                            onValueChange = { raw ->
                                val d = raw.filter { it.isDigit() }.take(3)
                                specificRateText = d
                                d.toIntOrNull()?.let { specificRate = it.coerceIn(0, 100) }
                            },
                            suffix = { Text("%") },
                            singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                            ),
                            modifier = Modifier.width(82.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        androidx.compose.material3.OutlinedButton(
                            onClick = {
                                onUpdateUserFull(
                                    target.uid,
                                    target.name,
                                    target.source.mobileNumber,
                                    platformConfig.defaultWinRatePercent.toInt().coerceIn(0, 100),
                                    false,
                                    target.resellerId,
                                    target.balance,
                                    target.accountStatus,
                                    false
                                )
                                selectedUser = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, PortalColors.BorderStrong),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(if (isBn) "নরমাল করুন" else "Reset Normal", color = PortalColors.DeepNavy, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Button(
                            onClick = {
                                onUpdateUserFull(
                                    target.uid,
                                    target.name,
                                    target.source.mobileNumber,
                                    specificRate.coerceIn(0, 100),
                                    true,
                                    target.resellerId,
                                    target.balance,
                                    target.accountStatus,
                                    false
                                )
                                selectedUser = null
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PortalColors.Purple, contentColor = Color.White),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(if (isBn) "কাস্টম সেভ" else "Set Custom %", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item {
            PortalCard {
                SectionHeaderRow(
                    title = if (isBn) "সিম্বল ম্যাক্স পেআউট লিমিট" else "Symbol Max Payout Limits",
                    icon = Icons.Rounded.AccountBalance,
                    iconTint = PortalColors.Emerald
                )
                Spacer(modifier = Modifier.height(8.dp))
                com.example.data.DiceSymbol.entries.chunked(2).forEach { pair ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        pair.forEach { sym ->
                            val stateVar = symbolLimits[sym.id.toString()]!!
                            OutlinedTextField(
                                value = stateVar.value,
                                onValueChange = { stateVar.value = it.filter { ch -> ch.isDigit() }.take(7) },
                                label = { Text(sym.titleEn) },
                                prefix = { Text("৳") },
                                singleLine = true,
                                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                    keyboardType = androidx.compose.ui.text.input.KeyboardType.Number
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
                Spacer(modifier = Modifier.height(4.dp))
                Button(
                    onClick = {
                        val limits = symbolLimits.mapValues { (_, s) -> (s.value.toLongOrNull() ?: 10000L).coerceAtLeast(100L) }
                        val odds = (1..6).associate { k -> k.toString() to (platformConfig.symbolOddsAdjustment[k.toString()] ?: 2.0) }
                        onSaveSymbolRiskControls(limits, odds)
                    },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PortalColors.Emerald, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "সিম্বল লিমিট সেভ করুন" else "Save Symbol Limits", fontWeight = FontWeight.Bold)
                }
            }
        }
        item {
            PortalCard {
                SectionHeaderRow(title = "Admin Profile", icon = Icons.Rounded.Person, iconTint = PortalColors.RoyalBlue)
                Spacer(modifier = Modifier.height(8.dp))
                DetailPair("Role", "Super Admin")
                DetailPair("Email", adminEmail.ifBlank { "Verified Google Admin" })
                DetailPair("Authentication", "Google Sign-In (Verified)")
                DetailPair("Default Win Rate", "${platformConfig.defaultWinRatePercent}%")
                DetailPair("Official bKash", platformConfig.defaultBkashNumber.ifBlank { "—" })
                DetailPair("Official Nagad", platformConfig.defaultNagadNumber.ifBlank { "—" })
            }
        }
        item {
            PortalCard {
                SectionHeaderRow(title = "Display Language", icon = Icons.Rounded.Language, iconTint = PortalColors.RoyalBlue)
                Spacer(modifier = Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (isBn) "ভাষা: বাংলা (BN)" else "Language: English (EN)",
                        color = PortalColors.DeepNavy,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.sp
                    )
                    Button(
                        onClick = onToggleLanguage,
                        shape = RoundedCornerShape(8.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PortalColors.BlueSoft, contentColor = PortalColors.RoyalBlue),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Text(if (isBn) "Switch to EN" else "বাংলা", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
