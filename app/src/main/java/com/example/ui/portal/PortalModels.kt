package com.example.ui.portal

import com.example.data.AccountStatus
import com.example.data.BetRecord
import com.example.data.FraudAlert
import com.example.data.PaymentMethod
import com.example.data.RequestStatus
import com.example.data.ResellerAccount
import com.example.data.UserProfile
import com.example.data.WalletRequest
import com.example.data.WalletRequestType
import com.google.firebase.Timestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.random.Random

enum class AdminPage(val titleEn: String, val titleBn: String, val subtitleEn: String, val subtitleBn: String) {
    DASHBOARD("Admin Dashboard", "অ্যাডমিন ড্যাশবোর্ড", "Live System Control Panel", "লাইভ সিস্টেম কন্ট্রোল প্যানেল"),
    RESELLERS("Resellers", "রিসেলার ম্যানেজমেন্ট", "Manage resellers, login IDs & codes", "রিসেলার, লগইন আইডি ও রেফার কোড"),
    USERS("Users", "ইউজার ম্যানেজমেন্ট", "Monitor players & account status", "প্লেয়ার ও অ্যাকাউন্ট স্ট্যাটাস"),
    APPROVAL_CENTER("Balance Requests", "ব্যালেন্স রিকোয়েস্ট", "Review Admin & Reseller deposits/withdrawals", "অ্যাডমিন ও রিসেলার ব্যালেন্স রিকোয়েস্ট যাচাই"),
    BONUS_OFFERS("Bonus Offers", "বোনাস অফার", "Create Auto & Manual deposit bonuses", "অটো ও ম্যানুয়াল ডিপোজিট বোনাস অফার"),
    RESELLER_APPLICATIONS("Reseller Applications", "রিসেলার আবেদন", "Approve or reject reseller requests", "রিসেলার আবেদন অনুমোদন বা বাতিল"),
    PAYMENT_ROUTING("Payment Routing", "পেমেন্ট রাউটিং", "Configure official bKash & Nagad", "অফিসিয়াল বিকাশ ও নগদ নম্বর"),
    FRAUD_MONITORING("Fraud Monitoring", "ফ্রড মনিটরিং", "Real-time balance anomaly alerts", "রিয়েল-টাইম ব্যালেন্স অ্যালার্ট"),
    REPORTS("Reports", "রিপোর্টস", "Live transaction & activity analytics", "লাইভ লেনদেন ও পরিসংখ্যান"),
    AUDIT_LOGS("Audit Logs", "অডিট লগ", "Processed financial & bet records", "সম্পন্ন আর্থিক ও বেট রেকর্ড"),
    SYSTEM_SETTINGS("System Settings", "সিস্টেম সেটিংস", "Win rates, platform numbers & profile", "উইন রেট, পেমেন্ট নম্বর ও প্রোফাইল")
}

enum class ResellerPage(val titleEn: String, val titleBn: String) {
    DASHBOARD("Reseller Dashboard", "রিসেলার ড্যাশবোর্ড"),
    MY_USERS("My Users", "আমার ইউজার"),
    DEPOSITS("Deposits", "ডিপোজিট"),
    WITHDRAWALS("Withdrawals", "উইথড্র"),
    WALLET_PAYMENTS("Wallet & Payments", "ওয়ালেট ও পেমেন্ট"),
    PROFILE("Profile", "প্রোফাইল"),
    SUPPORT("Support", "সাপোর্ট")
}

enum class ApprovalTab(val labelEn: String, val labelBn: String) {
    DEPOSIT("Deposits", "ডিপোজিট"),
    WITHDRAWAL("Withdrawals", "উইথড্র")
}

data class ResellerLiveItem(
    val uid: String,
    val name: String,
    val email: String,
    val referralCode: String,
    val loginId: String,
    val hasPassword: Boolean,
    val bkashNumber: String,
    val nagadNumber: String,
    val balance: Double = 0.0,
    val assignedUsers: Int,
    val activeUsers: Int,
    val totalDeposits: Double,
    val totalWithdrawals: Double,
    val active: Boolean,
    val source: ResellerAccount
) {
    val status: String get() = if (active) "Active" else "Suspended"
}

data class PortalUserItem(
    val uid: String,
    val shortId: String,
    val name: String,
    val resellerId: String,
    val resellerName: String,
    val referralCode: String,
    val balance: Double,
    val totalDeposited: Double,
    val totalWithdrawn: Double,
    val totalBetsPlaced: Long,
    val fraudFlag: Boolean,
    val accountStatus: AccountStatus,
    val status: String,
    val winRatePercent: Int,
    val customWinRate: Boolean,
    val registeredDate: String,
    val contact: String,
    val source: UserProfile
)

data class ApprovalItem(
    val id: String,
    val docId: String,
    val tab: ApprovalTab,
    val userId: String,
    val userName: String,
    val resellerId: String,
    val resellerName: String,
    val receiverType: String,
    val amount: Double,
    val bonusApplied: Double = 0.0,
    val method: String,
    val accountNumber: String,
    val transactionId: String,
    val requestDate: String,
    val status: String,
    val detailNote: String,
    val liveRequest: WalletRequest
)

data class FraudRecord(
    val id: String,
    val userLabel: String,
    val description: String,
    val deltaAmount: Double,
    val severity: String,
    val timestamp: String,
    val resolved: Boolean,
    val source: FraudAlert
)

data class AuditLogRow(
    val id: String,
    val timestamp: String,
    val actor: String,
    val action: String,
    val target: String,
    val delta: String,
    val reason: String,
    val status: String
)

data class RecentActivityRow(
    val time: String,
    val activity: String,
    val details: String,
    val status: String,
    val category: String
)

data class PortalNotification(
    val id: String,
    val title: String,
    val message: String,
    val time: String,
    val unread: Boolean = true
)

data class ResellerProfileInfo(
    val id: String,
    val displayName: String,
    val email: String,
    val loginId: String,
    val referralCode: String,
    val bkashNumber: String,
    val nagadNumber: String,
    val balance: Double = 0.0,
    val active: Boolean
) {
    val status: String get() = if (active) "Active" else "Suspended"
}

data class ChartSeriesData(
    val labels: List<String>,
    val primarySeries: List<Float>,
    val secondarySeries: List<Float>,
    val yMax: Float,
    val ySuffix: String
)

fun generateSixDigitCode(existing: Set<String> = emptySet()): String {
    repeat(50) {
        val code = Random.nextInt(100000, 999999).toString()
        if (code !in existing) return code
    }
    return Random.nextInt(100000, 999999).toString()
}

fun isValidBdPhone(raw: String): Boolean {
    val digits = raw.filter { it.isDigit() }
    return digits.length == 11 && digits.startsWith("01")
}

fun formatTaka(amount: Double): String {
    val rounded = amount.toLong()
    val isNeg = rounded < 0
    val str = kotlin.math.abs(rounded).toString()
    val sb = StringBuilder()
    var count = 0
    for (i in str.length - 1 downTo 0) {
        sb.append(str[i])
        count++
        if (count == 3 && i != 0) {
            sb.append(',')
            count = 0
        }
    }
    val prefix = if (isNeg) "-৳ " else "৳ "
    return "$prefix${sb.reverse()}"
}

fun formatCompactTaka(amount: Double): String {
    return when {
        amount >= 1_000_000 -> "৳ %.2fM".format(amount / 1_000_000.0)
        amount >= 1_000 -> "৳ %.1fK".format(amount / 1_000.0)
        else -> formatTaka(amount)
    }
}

fun formatTimestamp(ts: Timestamp?): String {
    if (ts == null) return "Live"
    val fmt = SimpleDateFormat("dd MMM, HH:mm", Locale.US)
    return fmt.format(ts.toDate())
}

fun WalletRequest.toApprovalItem(resellerNameMap: Map<String, String> = emptyMap()): ApprovalItem {
    val tab = if (parsedType == WalletRequestType.DEPOSIT) ApprovalTab.DEPOSIT else ApprovalTab.WITHDRAWAL
    val methodText = if (parsedMethod == PaymentMethod.BKASH) "bKash" else "Nagad"
    val statusText = when (parsedStatus) {
        RequestStatus.APPROVED -> "Approved"
        RequestStatus.REJECTED -> "Rejected"
        RequestStatus.PENDING -> "Pending"
    }
    val recType = parsedReceiverType.name
    val rName = when {
        resellerId.isBlank() -> "Direct Admin"
        resellerNameMap.containsKey(resellerId) -> resellerNameMap[resellerId].orEmpty()
        else -> resellerId.takeLast(6).uppercase()
    }
    return ApprovalItem(
        id = id.takeLast(8).uppercase().ifBlank { "REQ" },
        docId = id,
        tab = tab,
        userId = userId.takeLast(6).uppercase(),
        userName = userName.ifBlank { "Player" },
        resellerId = resellerId.ifBlank { "ADMIN" },
        resellerName = rName,
        receiverType = recType,
        amount = amount,
        bonusApplied = bonusApplied,
        method = methodText,
        accountNumber = accountNumber,
        transactionId = transactionId,
        requestDate = formatTimestamp(createdAt),
        status = statusText,
        detailNote = note.ifBlank {
            if (tab == ApprovalTab.DEPOSIT) "$methodText deposit request" else "$methodText withdrawal request"
        },
        liveRequest = this
    )
}

fun UserProfile.toPortalUserItem(resellerNameMap: Map<String, String> = emptyMap()): PortalUserItem {
    val rName = when {
        assignedResellerId.isBlank() -> "Direct"
        resellerNameMap.containsKey(assignedResellerId) -> resellerNameMap[assignedResellerId].orEmpty()
        else -> assignedResellerId.takeLast(6).uppercase()
    }
    return PortalUserItem(
        uid = userId.ifBlank { id },
        shortId = userId.ifBlank { id }.takeLast(6).uppercase(),
        name = displayName.ifBlank { "Player" },
        resellerId = assignedResellerId,
        resellerName = rName,
        referralCode = referralCode,
        balance = balance,
        totalDeposited = totalDeposited,
        totalWithdrawn = totalWithdrawn,
        totalBetsPlaced = totalBetsPlaced,
        fraudFlag = fraudFlag,
        accountStatus = parsedAccountStatus,
        status = parsedAccountStatus.name.lowercase().replaceFirstChar { it.uppercase() },
        winRatePercent = winRatePercent.toInt().coerceIn(0, 100),
        customWinRate = customWinRate,
        registeredDate = formatTimestamp(createdAt),
        contact = mobileNumber.ifBlank { email.ifBlank { "—" } },
        source = this
    )
}

fun ResellerAccount.toLiveItem(
    allUsers: List<UserProfile>,
    allRequests: List<WalletRequest>
): ResellerLiveItem {
    val uid = resellerId.ifBlank { id }
    val assigned = allUsers.filter { it.assignedResellerId == uid }
    val activeUsers = assigned.count { it.parsedAccountStatus == AccountStatus.ACTIVE }
    val approvedReqs = allRequests.filter { it.resellerId == uid && it.parsedStatus == RequestStatus.APPROVED }
    val totalDep = approvedReqs.filter { it.parsedType == WalletRequestType.DEPOSIT }.sumOf { it.amount }
    val totalWd = approvedReqs.filter { it.parsedType == WalletRequestType.WITHDRAW }.sumOf { it.amount }
    return ResellerLiveItem(
        uid = uid,
        name = displayName.ifBlank { "Reseller" },
        email = email,
        referralCode = referralCode,
        loginId = loginId,
        hasPassword = passwordHash.isNotBlank() && passwordSalt.isNotBlank(),
        bkashNumber = bkashNumber,
        nagadNumber = nagadNumber,
        balance = balance,
        assignedUsers = assigned.size,
        activeUsers = activeUsers,
        totalDeposits = totalDep,
        totalWithdrawals = totalWd,
        active = active,
        source = this
    )
}

fun FraudAlert.toFraudRecord(): FraudRecord = FraudRecord(
    id = id.takeLast(8).uppercase(),
    userLabel = "${userName.ifBlank { "Player" }} (${userId.takeLast(6).uppercase()})",
    description = reason,
    deltaAmount = deltaAmount,
    severity = severity.lowercase().replaceFirstChar { it.uppercase() },
    timestamp = formatTimestamp(createdAt),
    resolved = resolved,
    source = this
)

/**
 * Buckets real WalletRequest records across the last 7 days (oldest → today).
 */
fun buildLast7DaysTransactionSeries(requests: List<WalletRequest>): ChartSeriesData {
    val dayFmt = SimpleDateFormat("EEE", Locale.US)
    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val keys = mutableListOf<String>()
    val labels = mutableListOf<String>()
    for (offset in 6 downTo 0) {
        val c = cal.clone() as Calendar
        c.add(Calendar.DAY_OF_YEAR, -offset)
        keys.add(keyFmt.format(c.time))
        labels.add(dayFmt.format(c.time))
    }

    val depositsByDay = keys.associateWith { 0.0 }.toMutableMap()
    val withdrawsByDay = keys.associateWith { 0.0 }.toMutableMap()
    requests.forEach { req ->
        val date = req.createdAt?.toDate() ?: Date()
        val k = keyFmt.format(date)
        if (k in depositsByDay) {
            if (req.parsedType == WalletRequestType.DEPOSIT) {
                depositsByDay[k] = (depositsByDay[k] ?: 0.0) + req.amount
            } else {
                withdrawsByDay[k] = (withdrawsByDay[k] ?: 0.0) + req.amount
            }
        }
    }

    val depVals = keys.map { (depositsByDay[it] ?: 0.0).toFloat() }
    val wdVals = keys.map { (withdrawsByDay[it] ?: 0.0).toFloat() }
    val rawMax = maxOf(depVals.maxOrNull() ?: 0f, wdVals.maxOrNull() ?: 0f)
    val useK = rawMax >= 1000f
    val scaledDep = if (useK) depVals.map { it / 1000f } else depVals
    val scaledWd = if (useK) wdVals.map { it / 1000f } else wdVals
    val maxScaled = maxOf(scaledDep.maxOrNull() ?: 0f, scaledWd.maxOrNull() ?: 0f)
    val yMax = when {
        maxScaled <= 0f -> 100f
        else -> (maxScaled * 1.25f).coerceAtLeast(10f)
    }

    return ChartSeriesData(
        labels = labels,
        primarySeries = scaledDep,
        secondarySeries = scaledWd,
        yMax = yMax,
        ySuffix = if (useK) "K" else ""
    )
}

/**
 * Buckets real user signups & wallet/bet counts over the last 7 days.
 */
fun buildLast7DaysActivitySeries(
    users: List<UserProfile>,
    requests: List<WalletRequest>,
    bets: List<BetRecord>
): ChartSeriesData {
    val dayFmt = SimpleDateFormat("EEE", Locale.US)
    val keyFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    val keys = mutableListOf<String>()
    val labels = mutableListOf<String>()
    for (offset in 6 downTo 0) {
        val c = cal.clone() as Calendar
        c.add(Calendar.DAY_OF_YEAR, -offset)
        keys.add(keyFmt.format(c.time))
        labels.add(dayFmt.format(c.time))
    }

    val signupsByDay = keys.associateWith { 0f }.toMutableMap()
    val txByDay = keys.associateWith { 0f }.toMutableMap()

    users.forEach { u ->
        val d = u.createdAt?.toDate() ?: return@forEach
        val k = keyFmt.format(d)
        if (k in signupsByDay) signupsByDay[k] = (signupsByDay[k] ?: 0f) + 1f
    }
    requests.forEach { r ->
        val d = r.createdAt?.toDate() ?: return@forEach
        val k = keyFmt.format(d)
        if (k in txByDay) txByDay[k] = (txByDay[k] ?: 0f) + 1f
    }
    bets.forEach { b ->
        val d = b.createdAt?.toDate() ?: return@forEach
        val k = keyFmt.format(d)
        if (k in txByDay) txByDay[k] = (txByDay[k] ?: 0f) + 1f
    }

    val aVals = keys.map { signupsByDay[it] ?: 0f }
    val bVals = keys.map { txByDay[it] ?: 0f }
    val rawMax = maxOf(aVals.maxOrNull() ?: 0f, bVals.maxOrNull() ?: 0f)
    val yMax = maxOf(rawMax * 1.25f, 10f)
    return ChartSeriesData(
        labels = labels,
        primarySeries = aVals,
        secondarySeries = bVals,
        yMax = yMax,
        ySuffix = ""
    )
}

fun buildRecentActivities(
    users: List<UserProfile>,
    requests: List<WalletRequest>,
    alerts: List<FraudAlert>
): List<RecentActivityRow> {
    data class TimedRow(val seconds: Long, val row: RecentActivityRow)
    val items = mutableListOf<TimedRow>()
    users.take(6).forEach { u ->
        val sec = u.createdAt?.seconds ?: 0L
        items.add(
            TimedRow(
                sec,
                RecentActivityRow(
                    time = formatTimestamp(u.createdAt),
                    activity = "User Registered",
                    details = "${u.displayName.ifBlank { "Player" }} (${u.userId.takeLast(6).uppercase()})",
                    status = u.parsedAccountStatus.name.lowercase().replaceFirstChar { it.uppercase() },
                    category = "user"
                )
            )
        )
    }
    requests.take(10).forEach { r ->
        val sec = r.updatedAt?.seconds ?: r.createdAt?.seconds ?: 0L
        val isDep = r.parsedType == WalletRequestType.DEPOSIT
        val statusLabel = when (r.parsedStatus) {
            RequestStatus.APPROVED -> "Approved"
            RequestStatus.REJECTED -> "Rejected"
            RequestStatus.PENDING -> "Pending"
        }
        items.add(
            TimedRow(
                sec,
                RecentActivityRow(
                    time = formatTimestamp(r.updatedAt ?: r.createdAt),
                    activity = "${if (isDep) "Deposit" else "Withdrawal"} $statusLabel",
                    details = "${r.userName.ifBlank { "Player" }} • ${formatTaka(r.amount)}",
                    status = statusLabel,
                    category = if (isDep) "deposit" else "withdraw"
                )
            )
        )
    }
    alerts.take(5).forEach { a ->
        val sec = a.createdAt?.seconds ?: 0L
        items.add(
            TimedRow(
                sec,
                RecentActivityRow(
                    time = formatTimestamp(a.createdAt),
                    activity = if (a.resolved) "Alert Resolved" else "Fraud Alert",
                    details = "${a.userName.ifBlank { "Player" }} • ${formatTaka(a.deltaAmount)}",
                    status = if (a.resolved) "Verified" else "High",
                    category = "reseller"
                )
            )
        )
    }
    return items.sortedByDescending { it.seconds }.take(12).map { it.row }
}

fun buildAdminAuditLogs(
    requests: List<WalletRequest>,
    bets: List<BetRecord>
): List<AuditLogRow> {
    data class TimedLog(val sec: Long, val row: AuditLogRow)
    val logs = mutableListOf<TimedLog>()
    requests.filter { it.parsedStatus != RequestStatus.PENDING }.forEach { r ->
        val sec = r.updatedAt?.seconds ?: r.createdAt?.seconds ?: 0L
        val isDep = r.parsedType == WalletRequestType.DEPOSIT
        val sign = if (isDep) "+" else "-"
        logs.add(
            TimedLog(
                sec,
                AuditLogRow(
                    id = r.id.takeLast(8).uppercase(),
                    timestamp = formatTimestamp(r.updatedAt ?: r.createdAt),
                    actor = if (r.processedBy.isNotBlank()) r.processedBy.takeLast(6).uppercase() else "Admin",
                    action = "${r.parsedStatus.name}_${r.parsedType.name}",
                    target = "${r.userName.ifBlank { "Player" }} (${r.userId.takeLast(6).uppercase()})",
                    delta = if (r.parsedStatus == RequestStatus.APPROVED) "$sign${formatTaka(r.amount)}" else "—",
                    reason = r.note.ifBlank { "${r.method} ${r.transactionId}".trim() },
                    status = if (r.parsedStatus == RequestStatus.APPROVED) "Approved" else "Rejected"
                )
            )
        )
    }
    bets.take(40).forEach { b ->
        val sec = b.createdAt?.seconds ?: 0L
        val net = b.payout - b.totalStake
        logs.add(
            TimedLog(
                sec,
                AuditLogRow(
                    id = b.id.takeLast(8).uppercase(),
                    timestamp = formatTimestamp(b.createdAt),
                    actor = b.userId.takeLast(6).uppercase(),
                    action = "GAME_${b.outcome}",
                    target = b.roundId.ifBlank { "Round" },
                    delta = "${if (net >= 0) "+" else ""}${formatTaka(net)}",
                    reason = "Stake ${formatTaka(b.totalStake)} • Matches: ${b.matchedCount}",
                    status = if (b.outcome == "WIN") "Success" else "Info"
                )
            )
        )
    }
    return logs.sortedByDescending { it.sec }.map { it.row }
}
