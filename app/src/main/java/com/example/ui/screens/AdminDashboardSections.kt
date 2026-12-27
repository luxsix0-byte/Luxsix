package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.AccountStatus
import com.example.data.BetRecord
import com.example.data.DiceSymbol
import com.example.data.PaymentMethod
import com.example.data.PlatformConfig
import com.example.data.RequestStatus
import com.example.data.UserProfile
import com.example.data.WalletRequest
import com.example.data.WalletRequestType
import com.example.ui.components.DiceSymbolGlyph
import com.example.ui.theme.BkashPink
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuxAmber
import com.example.ui.theme.LuxBorderSubtle
import com.example.ui.theme.LuxCyan
import com.example.ui.theme.LuxEmerald
import com.example.ui.theme.LuxObsidian
import com.example.ui.theme.LuxRed
import com.example.ui.theme.LuxRedDeep
import com.example.ui.theme.LuxSurface
import com.example.ui.theme.LuxSurfaceHigh
import com.example.ui.theme.LuxSurfaceHighest
import com.example.ui.theme.LuxTextPrimary
import com.example.ui.theme.LuxTextSecondary
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.SuitOrange
import com.example.ui.theme.appBodyFont
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

private fun compactMoney(value: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return nf.format(value)
}

@Composable
fun CentralAdminHeader(isBn: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 600.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "CENTRAL ADMIN: LUX PLATFORM",
                color = LuxCyan,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                letterSpacing = 1.sp
            )
            Text(
                text = if (isBn) "সেন্ট্রাল ড্যাশবোর্ড" else "Command Overview",
                color = LuxTextPrimary,
                fontFamily = appBodyFont(isBn),
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        }
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = LuxSurfaceHigh,
            border = BorderStroke(1.dp, LuxCyan.copy(alpha = 0.65f))
        ) {
            Text(
                text = "LUX",
                color = LuxCyan,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 15.sp,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
fun AdminKpiGrid(
    users: List<UserProfile>,
    bets: List<BetRecord>,
    openAlertCount: Int,
    isBn: Boolean
) {
    val totalUsers = users.size
    val totalStaked = users.sumOf { it.totalStaked }
    val totalPayouts = users.sumOf { it.totalWinnings }
    val netRevenue = totalStaked - totalPayouts
    val totalBets = users.sumOf { it.totalBetsPlaced }.coerceAtLeast(bets.size.toLong())
    val healthyPct = if (totalUsers == 0) {
        100
    } else {
        val healthy = users.count { !it.fraudFlag && it.parsedAccountStatus == AccountStatus.ACTIVE }
        ((healthy * 100f) / totalUsers).toInt().coerceIn(0, 100)
    }

    val activitySeries = remember(users) {
        if (users.isEmpty()) listOf(0.2f, 0.35f, 0.3f, 0.55f, 0.45f, 0.72f, 0.65f, 0.85f)
        else {
            val sorted = users.mapNotNull { it.createdAt?.seconds }.sorted()
            if (sorted.size < 2) listOf(0.15f, 0.3f, 0.42f, 0.58f, 0.52f, 0.74f, 0.82f, 0.9f)
            else {
                val buckets = MutableList(8) { 0f }
                val min = sorted.first()
                val span = (sorted.last() - min).coerceAtLeast(1L)
                sorted.forEach { ts ->
                    val idx = (((ts - min) * 7) / span).toInt().coerceIn(0, 7)
                    buckets[idx] += 1f
                }
                val maxVal = buckets.maxOrNull()?.coerceAtLeast(1f) ?: 1f
                buckets.map { (it / maxVal).coerceAtLeast(0.12f) }
            }
        }
    }

    val betSeries = remember(bets) {
        if (bets.isEmpty()) listOf(0.25f, 0.4f, 0.32f, 0.6f, 0.52f, 0.78f, 0.62f, 0.5f)
        else {
            val chunk = (bets.size / 8).coerceAtLeast(1)
            (0 until 8).map { i ->
                val slice = bets.drop(i * chunk).take(chunk)
                val sum = slice.sumOf { it.totalStake }.toFloat()
                sum
            }.let { list ->
                val maxVal = list.maxOrNull()?.coerceAtLeast(1f) ?: 1f
                list.map { (it / maxVal).coerceAtLeast(0.15f) }
            }
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Global Activity
            KpiCardShell(
                title = "GLOBAL ACTIVITY",
                accent = LuxCyan,
                icon = Icons.Rounded.Public,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (isBn) "ইউজার: $totalUsers" else "Total Users: $totalUsers",
                    color = LuxCyan,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (isBn) "রেজিস্ট্রেশন" else "Registrations",
                    color = LuxTextSecondary,
                    fontSize = 10.sp
                )
                SmoothAreaChart(
                    points = activitySeries,
                    lineColor = LuxCyan,
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                )
            }

            // 2. Financial
            KpiCardShell(
                title = "FINANCIAL",
                accent = LuxEmerald,
                icon = Icons.Rounded.BarChart,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = if (isBn) "নিট রেভিনিউ" else "Net Revenue",
                    color = LuxTextSecondary,
                    fontSize = 10.sp
                )
                Text(
                    text = "৳${compactMoney(netRevenue)}",
                    color = if (netRevenue >= 0) LuxEmerald else LuxRed,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (isBn) "পে-আউট" else "Payouts",
                    color = LuxTextSecondary,
                    fontSize = 10.sp
                )
                Text(
                    text = "৳${compactMoney(totalPayouts)}",
                    color = LuxTextPrimary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 3. Platform Health
            val healthColor = when {
                openAlertCount > 0 || healthyPct < 80 -> LuxAmber
                healthyPct < 50 -> LuxRed
                else -> LuxEmerald
            }
            KpiCardShell(
                title = "PLATFORM HEALTH",
                accent = healthColor,
                icon = Icons.Rounded.VerifiedUser,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "$healthyPct%",
                    color = healthColor,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp
                )
                EqualizerBarChart(
                    barColor = healthColor,
                    ratio = healthyPct / 100f,
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                )
            }

            // 4. Active Bets
            KpiCardShell(
                title = "ACTIVE BETS",
                accent = LuxCyan,
                icon = null,
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "$totalBets",
                    color = LuxCyan,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 20.sp
                )
                SmoothAreaChart(
                    points = betSeries,
                    lineColor = LuxCyan,
                    modifier = Modifier.fillMaxWidth().height(42.dp)
                )
            }
        }
    }
}

@Composable
private fun KpiCardShell(
    title: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(16.dp), spotColor = accent.copy(alpha = 0.35f)),
        shape = RoundedCornerShape(16.dp),
        color = LuxSurface,
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.72f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.08f), Color.Transparent)
                    )
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    color = LuxTextPrimary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (icon != null) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
            content()
        }
    }
}

@Composable
private fun SmoothAreaChart(
    points: List<Float>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (points.size < 2) return@Canvas
        val w = size.width
        val h = size.height
        val stepX = w / (points.size - 1)
        val linePath = Path()
        val fillPath = Path()

        points.forEachIndexed { idx, value ->
            val x = idx * stepX
            val y = h - (value.coerceIn(0.05f, 1f) * (h * 0.85f)) - h * 0.06f
            if (idx == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, h)
                fillPath.lineTo(x, y)
            } else {
                val prevX = (idx - 1) * stepX
                val prevY = h - (points[idx - 1].coerceIn(0.05f, 1f) * (h * 0.85f)) - h * 0.06f
                val ctrlX = (prevX + x) / 2f
                linePath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
                fillPath.cubicTo(ctrlX, prevY, ctrlX, y, x, y)
            }
        }
        fillPath.lineTo(w, h)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                listOf(lineColor.copy(alpha = 0.40f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
        )
    }
}

@Composable
private fun EqualizerBarChart(
    barColor: Color,
    ratio: Float,
    modifier: Modifier = Modifier
) {
    val heights = listOf(0.45f, 0.72f, 0.56f, 0.88f, 0.64f, 0.94f, 0.7f, 0.86f, 0.58f, 0.78f)
    Canvas(modifier = modifier) {
        val count = heights.size
        val gap = 4.dp.toPx()
        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3.dp.toPx())
        heights.forEachIndexed { idx, base ->
            val h = (base * (0.5f + 0.5f * ratio.coerceIn(0.2f, 1f))) * size.height
            drawRoundRect(
                brush = Brush.verticalGradient(
                    listOf(barColor, barColor.copy(alpha = 0.25f))
                ),
                topLeft = Offset(idx * (barW + gap), size.height - h),
                size = Size(barW, h),
                cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
            )
        }
    }
}

@Composable
fun AdminUserManagementCard(
    users: List<UserProfile>,
    isBn: Boolean,
    onUpdateAccountStatus: (uid: String, status: AccountStatus) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<AccountStatus?>(null) }
    val dateFmt = remember { SimpleDateFormat("dd/MM/yy HH:mm", Locale.US) }

    val filtered = remember(users, query, filter) {
        users.filter { u ->
            val matchesFilter = filter == null || u.parsedAccountStatus == filter
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                u.displayName.lowercase().contains(q) ||
                u.mobileNumber.lowercase().contains(q) ||
                u.email.lowercase().contains(q) ||
                u.userId.lowercase().contains(q)
            matchesFilter && matchesQuery
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
        shape = RoundedCornerShape(18.dp),
        color = LuxSurface,
        border = BorderStroke(1.2.dp, LuxCyan.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "USER MANAGEMENT (${filtered.size})",
                color = LuxTextPrimary,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 0.6.sp
            )

            // Search bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(LuxObsidian)
                    .border(1.dp, LuxBorderSubtle, RoundedCornerShape(10.dp))
                    .padding(horizontal = 10.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = LuxTextSecondary, modifier = Modifier.size(18.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (query.isEmpty()) {
                        Text(
                            text = if (isBn) "নাম বা মোবাইল খুঁজুন..." else "Search by user or mobile...",
                            color = LuxTextSecondary,
                            fontFamily = appBodyFont(isBn),
                            fontSize = 12.sp
                        )
                    }
                    BasicTextField(
                        value = query,
                        onValueChange = { query = it },
                        singleLine = true,
                        textStyle = TextStyle(color = LuxTextPrimary, fontSize = 12.sp),
                        cursorBrush = SolidColor(LuxCyan),
                        modifier = Modifier.fillMaxWidth().testTag("admin_user_search_input")
                    )
                }
            }

            // Status filter chips
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(null to "ALL", AccountStatus.ACTIVE to "active", AccountStatus.SUSPENDED to "suspended", AccountStatus.BANNED to "banned")
                    .forEach { (status, label) ->
                        val active = filter == status
                        val chipColor = when (status) {
                            AccountStatus.ACTIVE -> LuxEmerald
                            AccountStatus.SUSPENDED -> LuxAmber
                            AccountStatus.BANNED -> LuxRed
                            null -> LuxCyan
                        }
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { filter = status }
                                .testTag("admin_filter_${label}"),
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) chipColor.copy(alpha = 0.22f) else LuxSurfaceHigh,
                            border = BorderStroke(1.dp, if (active) chipColor else LuxBorderSubtle)
                        ) {
                            Text(
                                text = label,
                                color = if (active) chipColor else LuxTextSecondary,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
            }

            // Compact header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("USER", color = LuxTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.4f))
                Text("STATUS", color = LuxTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                Text("ACTION", color = LuxTextSecondary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            HorizontalDivider(color = LuxBorderSubtle)

            if (filtered.isEmpty()) {
                Text(
                    text = if (isBn) "কোনো ইউজার পাওয়া যায়নি।" else "No matching users.",
                    color = LuxTextSecondary,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
            } else {
                filtered.take(20).forEach { user ->
                    val status = user.parsedAccountStatus
                    val statusColor = when (status) {
                        AccountStatus.ACTIVE -> LuxEmerald
                        AccountStatus.SUSPENDED -> LuxAmber
                        AccountStatus.BANNED -> LuxRed
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.weight(1.4f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(LuxSurfaceHighest)
                                    .border(1.dp, statusColor.copy(alpha = 0.7f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = user.displayName.take(2).uppercase().ifBlank { "LX" },
                                    color = LuxTextPrimary,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp
                                )
                            }
                            Column {
                                Text(
                                    text = user.displayName.ifBlank { "Player" },
                                    color = LuxTextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 12.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = user.updatedAt?.toDate()?.let { dateFmt.format(it) } ?: user.userId.take(8),
                                    color = LuxTextSecondary,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 9.sp,
                                    maxLines = 1
                                )
                            }
                        }

                        // Clickable status badge cycles ACTIVE -> SUSPENDED -> BANNED -> ACTIVE
                        Box(modifier = Modifier.weight(0.9f)) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable {
                                        val next = when (status) {
                                            AccountStatus.ACTIVE -> AccountStatus.SUSPENDED
                                            AccountStatus.SUSPENDED -> AccountStatus.BANNED
                                            AccountStatus.BANNED -> AccountStatus.ACTIVE
                                        }
                                        onUpdateAccountStatus(user.userId, next)
                                    },
                                shape = RoundedCornerShape(6.dp),
                                color = statusColor.copy(alpha = 0.16f)
                            ) {
                                Text(
                                    text = status.name.lowercase(),
                                    color = statusColor,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp)
                                )
                            }
                        }

                        Switch(
                            checked = status == AccountStatus.ACTIVE,
                            onCheckedChange = { enabled ->
                                onUpdateAccountStatus(
                                    user.userId,
                                    if (enabled) AccountStatus.ACTIVE else AccountStatus.SUSPENDED
                                )
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = LuxObsidian,
                                checkedTrackColor = LuxCyan,
                                uncheckedThumbColor = LuxTextSecondary,
                                uncheckedTrackColor = LuxSurfaceHighest
                            ),
                            modifier = Modifier.testTag("admin_user_toggle_${user.userId}")
                        )
                    }
                    HorizontalDivider(color = LuxBorderSubtle.copy(alpha = 0.4f))
                }
            }
        }
    }
}

@Composable
fun AdminRiskControlsCard(
    bets: List<BetRecord>,
    config: PlatformConfig,
    openAlertCount: Int,
    isBn: Boolean,
    onSaveRiskControls: (maxPayouts: Map<String, Long>, odds: Map<String, Double>) -> Unit
) {
    val maxLimits = remember(config.symbolMaxPayoutLimits) {
        mutableStateMapOf<String, String>().apply {
            (1..6).forEach { id ->
                val k = id.toString()
                put(k, (config.symbolMaxPayoutLimits[k] ?: 10000L).toString())
            }
        }
    }
    val oddsMap = remember(config.symbolOddsAdjustment) {
        mutableStateMapOf<String, Float>().apply {
            (1..6).forEach { id ->
                val k = id.toString()
                put(k, (config.symbolOddsAdjustment[k] ?: 2.0).toFloat().coerceIn(1f, 4f))
            }
        }
    }

    // Live per-symbol telemetry computed directly from admin bets stream
    val symbolCounts = remember(bets) {
        (1..6).associateWith { id ->
            val key = id.toString()
            bets.count { (it.selections[key] ?: 0.0) > 0.0 }
        }
    }
    val symbolWagered = remember(bets) {
        (1..6).associateWith { id ->
            val key = id.toString()
            bets.sumOf { it.selections[key] ?: 0.0 }
        }
    }

    val riskColor = when {
        openAlertCount >= 3 -> LuxRed
        openAlertCount > 0 -> LuxAmber
        else -> LuxEmerald
    }
    val riskText = when {
        openAlertCount >= 3 -> "Red / High"
        openAlertCount > 0 -> "Amber / Elevated"
        else -> "Green / Balanced"
    }

    Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
        shape = RoundedCornerShape(18.dp),
        color = LuxSurface,
        border = BorderStroke(1.2.dp, LuxCyan.copy(alpha = 0.55f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "RISK CONTROLS",
                color = LuxTextPrimary,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp,
                letterSpacing = 0.8.sp,
                modifier = Modifier.align(Alignment.Start)
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isCompact = maxWidth < 460.dp
                if (isCompact) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RiskGauge(
                            openAlertCount = openAlertCount,
                            riskColor = riskColor,
                            riskText = riskText
                        )
                        listOf(
                            DiceSymbol.HEART to DiceSymbol.FLAGS,
                            DiceSymbol.DIAMOND to DiceSymbol.CLUB,
                            DiceSymbol.JAFA to DiceSymbol.SPADE
                        ).forEach { (left, right) ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(left, right).forEach { sym ->
                                    val k = sym.id.toString()
                                    val border = when (sym) {
                                        DiceSymbol.FLAGS -> LuxEmerald
                                        DiceSymbol.JAFA -> SuitOrange
                                        DiceSymbol.HEART, DiceSymbol.DIAMOND -> LuxRed
                                        else -> LuxBorderSubtle
                                    }
                                    SymbolRiskTile(
                                        symbol = sym,
                                        borderColor = border,
                                        activeCount = symbolCounts[sym.id] ?: 0,
                                        wagered = symbolWagered[sym.id] ?: 0.0,
                                        maxLimit = maxLimits[k] ?: "10000",
                                        odds = oddsMap[k] ?: 2.0f,
                                        onMaxLimitChange = { maxLimits[k] = it.filter { ch -> ch.isDigit() }.take(7) },
                                        onOddsChange = { oddsMap[k] = it.coerceIn(1f, 4f) },
                                        highlightGlyph = sym == DiceSymbol.JAFA,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Top row: 1. Khutman, 2. Nishan, 3. Rutban
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(DiceSymbol.HEART, DiceSymbol.FLAGS, DiceSymbol.DIAMOND).forEach { sym ->
                                val k = sym.id.toString()
                                SymbolRiskTile(
                                    symbol = sym,
                                    borderColor = if (sym == DiceSymbol.FLAGS) LuxEmerald else LuxRed,
                                    activeCount = symbolCounts[sym.id] ?: 0,
                                    wagered = symbolWagered[sym.id] ?: 0.0,
                                    maxLimit = maxLimits[k] ?: "10000",
                                    odds = oddsMap[k] ?: 2.0f,
                                    onMaxLimitChange = { maxLimits[k] = it.filter { ch -> ch.isDigit() }.take(7) },
                                    onOddsChange = { oddsMap[k] = it.coerceIn(1f, 4f) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        RiskGauge(
                            openAlertCount = openAlertCount,
                            riskColor = riskColor,
                            riskText = riskText
                        )

                        // Bottom row: 4. Sira, 5. Jafa (highlighted orange glow!), 6. Mishka
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(DiceSymbol.CLUB, DiceSymbol.JAFA, DiceSymbol.SPADE).forEach { sym ->
                                val k = sym.id.toString()
                                SymbolRiskTile(
                                    symbol = sym,
                                    borderColor = if (sym == DiceSymbol.JAFA) SuitOrange else LuxBorderSubtle,
                                    activeCount = symbolCounts[sym.id] ?: 0,
                                    wagered = symbolWagered[sym.id] ?: 0.0,
                                    maxLimit = maxLimits[k] ?: "10000",
                                    odds = oddsMap[k] ?: 2.0f,
                                    onMaxLimitChange = { maxLimits[k] = it.filter { ch -> ch.isDigit() }.take(7) },
                                    onOddsChange = { oddsMap[k] = it.coerceIn(1f, 4f) },
                                    highlightGlyph = sym == DiceSymbol.JAFA,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = {
                    val limitsLong = (1..6).associate { id ->
                        val k = id.toString()
                        k to (maxLimits[k]?.toLongOrNull()?.coerceIn(100L, 1_000_000L) ?: 10000L)
                    }
                    val oddsDouble = (1..6).associate { id ->
                        val k = id.toString()
                        k to ((oddsMap[k] ?: 2.0f) * 10).toInt() / 10.0
                    }
                    onSaveRiskControls(limitsLong, oddsDouble)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LuxEmerald, contentColor = LuxObsidian),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_risk_controls_button")
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isBn) "রিস্ক কন্ট্রোল সংরক্ষণ করুন" else "Save Risk Controls",
                    fontFamily = appBodyFont(isBn),
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun RiskGauge(
    openAlertCount: Int,
    riskColor: Color,
    riskText: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Box(
            modifier = Modifier.size(72.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(4.dp)) {
                drawArc(
                    color = LuxSurfaceHighest,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 6.dp.toPx())
                )
                drawArc(
                    brush = Brush.sweepGradient(listOf(LuxEmerald, LuxAmber, LuxEmerald)),
                    startAngle = -90f,
                    sweepAngle = 290f,
                    useCenter = false,
                    style = Stroke(width = 6.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                text = if (openAlertCount > 0) "${openAlertCount}!" else "OK",
                color = riskColor,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 18.sp
            )
        }
        Text(
            text = "Current Risk Level",
            color = LuxTextSecondary,
            fontSize = 10.sp
        )
        Text(
            text = riskText,
            color = riskColor,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp
        )
    }
}

@Composable
private fun SymbolRiskTile(
    symbol: DiceSymbol,
    borderColor: Color,
    activeCount: Int,
    wagered: Double,
    maxLimit: String,
    odds: Float,
    onMaxLimitChange: (String) -> Unit,
    onOddsChange: (Float) -> Unit,
    highlightGlyph: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .then(
                if (highlightGlyph) {
                    Modifier.shadow(12.dp, RoundedCornerShape(12.dp), spotColor = borderColor)
                } else Modifier
            ),
        shape = RoundedCornerShape(12.dp),
        color = LuxObsidian.copy(alpha = 0.85f),
        border = BorderStroke(if (highlightGlyph) 1.6.dp else 1.dp, borderColor.copy(alpha = 0.85f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "${symbol.id}. ${symbol.titleEn}",
                color = LuxTextPrimary,
                fontWeight = FontWeight.Bold,
                fontSize = 10.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (highlightGlyph) {
                Box(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp), contentAlignment = Alignment.Center) {
                    DiceSymbolGlyph(symbol = symbol, size = 28.dp)
                }
            } else {
                Text(
                    text = "Bets: $activeCount",
                    color = LuxTextSecondary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 9.sp
                )
                Text(
                    text = "৳${"%.0f".format(wagered)}",
                    color = borderColor.takeIf { it != LuxBorderSubtle } ?: LuxTextPrimary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Text(
                text = "Max Payout",
                color = LuxTextSecondary,
                fontSize = 8.5.sp
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(6.dp))
                    .background(LuxSurfaceHigh)
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                BasicTextField(
                    value = maxLimit,
                    onValueChange = onMaxLimitChange,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    textStyle = TextStyle(
                        color = LuxTextPrimary,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp
                    ),
                    cursorBrush = SolidColor(LuxCyan),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("risk_max_limit_${symbol.id}")
                )
            }

            Text(
                text = "Odds: ${"%.1f".format(odds)}x",
                color = LuxCyan,
                fontFamily = JetBrainsMonoFontFamily,
                fontSize = 9.5.sp,
                fontWeight = FontWeight.Bold
            )
            Slider(
                value = odds,
                onValueChange = onOddsChange,
                valueRange = 1f..4f,
                colors = SliderDefaults.colors(
                    thumbColor = if (highlightGlyph) SuitOrange else LuxCyan,
                    activeTrackColor = if (highlightGlyph) SuitOrange else LuxCyan
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { onOddsChange(odds - 0.1f) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("risk_odds_minus_${symbol.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(LuxSurfaceHigh)
                            .border(1.dp, LuxBorderSubtle, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Remove, contentDescription = "Decrease odds", tint = LuxTextPrimary, modifier = Modifier.size(14.dp))
                    }
                }
                IconButton(
                    onClick = { onOddsChange(odds + 0.1f) },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("risk_odds_plus_${symbol.id}")
                ) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(LuxSurfaceHigh)
                            .border(1.dp, LuxBorderSubtle, RoundedCornerShape(6.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Increase odds", tint = LuxTextPrimary, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun AdminPendingWithdrawalsCard(
    requests: List<WalletRequest>,
    isBn: Boolean,
    onProcessRequest: (WalletRequest, Boolean) -> Unit
) {
    val pendingWithdrawals = remember(requests) {
        requests.filter {
            it.parsedType == WalletRequestType.WITHDRAW &&
                it.parsedStatus == RequestStatus.PENDING
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 600.dp),
        shape = RoundedCornerShape(18.dp),
        color = LuxSurface,
        border = BorderStroke(1.2.dp, LuxCyan.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "PENDING WITHDRAWAL REQUESTS (${pendingWithdrawals.size})",
                color = LuxTextPrimary,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                letterSpacing = 0.6.sp
            )

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isCompact = maxWidth < 460.dp
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!isCompact) {
                        Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                            Text("USER", color = LuxTextSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1.2f))
                            Text("AMOUNT", color = LuxTextSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.9f))
                            Text("METHOD", color = LuxTextSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.75f))
                            Text("ACTION", color = LuxTextSecondary, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.width(136.dp))
                        }
                        HorizontalDivider(color = LuxBorderSubtle)
                    } else {
                        HorizontalDivider(color = LuxBorderSubtle)
                    }

                    if (pendingWithdrawals.isEmpty()) {
                        Text(
                            text = if (isBn) "কোনো পেন্ডিং উইথড্র রিকোয়েস্ট নেই।" else "No pending withdrawal requests.",
                            color = LuxTextSecondary,
                            fontFamily = appBodyFont(isBn),
                            fontSize = 12.sp,
                            modifier = Modifier.padding(vertical = 10.dp)
                        )
                    } else {
                        pendingWithdrawals.forEach { req ->
                            val methodColor = if (req.parsedMethod == PaymentMethod.BKASH) BkashPink else NagadOrange
                            val methodLabel = if (req.parsedMethod == PaymentMethod.BKASH) "bKash" else "Nagad"

                            if (isCompact) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = req.userName.ifBlank { "Player" },
                                                color = LuxTextPrimary,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = req.accountNumber,
                                                color = LuxCyan,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(
                                                text = "৳${"%.0f".format(req.amount)}",
                                                color = LuxTextPrimary,
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = methodLabel,
                                                color = methodColor,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 10.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Button(
                                            onClick = { onProcessRequest(req, true) },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = LuxEmerald, contentColor = LuxObsidian),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("admin_withdraw_process_${req.id}")
                                        ) {
                                            Text("Process", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                        }
                                        Button(
                                            onClick = { onProcessRequest(req, false) },
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = LuxRedDeep, contentColor = LuxRed),
                                            border = BorderStroke(1.dp, LuxRed),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("admin_withdraw_review_${req.id}")
                                        ) {
                                            Text("Review", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            } else {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1.2f)) {
                                        Text(
                                            text = req.userName.ifBlank { "Player" },
                                            color = LuxTextPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = req.accountNumber,
                                            color = LuxCyan,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 9.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Text(
                                        text = "৳${"%.0f".format(req.amount)}",
                                        color = LuxTextPrimary,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        modifier = Modifier.weight(0.9f)
                                    )
                                    Text(
                                        text = methodLabel,
                                        color = methodColor,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 10.sp,
                                        maxLines = 1,
                                        modifier = Modifier.weight(0.75f)
                                    )
                                    Row(
                                        modifier = Modifier.width(136.dp),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Button(
                                            onClick = { onProcessRequest(req, true) },
                                            shape = RoundedCornerShape(6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = LuxEmerald, contentColor = LuxObsidian),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("admin_withdraw_process_${req.id}")
                                        ) {
                                            Text("Process", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                        }
                                        Button(
                                            onClick = { onProcessRequest(req, false) },
                                            shape = RoundedCornerShape(6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = LuxRedDeep, contentColor = LuxRed),
                                            border = BorderStroke(1.dp, LuxRed),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("admin_withdraw_review_${req.id}")
                                        ) {
                                            Text("Review", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = LuxBorderSubtle.copy(alpha = 0.35f))
                        }
                    }
                }
            }
        }
    }
}
