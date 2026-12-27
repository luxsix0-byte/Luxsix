package com.example.ui.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.PaymentMethod
import com.example.data.ResellerTopUpRequest
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun ResellerUsersPage(users: List<PortalUserItem>) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var page by remember { mutableIntStateOf(0) }
    var detailUser by remember { mutableStateOf<PortalUserItem?>(null) }

    val filtered = remember(users, search, filter) {
        users.filter { u ->
            val q = search.isBlank() || u.name.contains(search, true) || u.shortId.contains(search, true) || u.contact.contains(search, true)
            val s = filter == "All" || u.status.equals(filter, true)
            q && s
        }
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
                color = PortalColors.GoldenSoft,
                border = BorderStroke(1.dp, PortalColors.Golden.copy(alpha = 0.55f))
            ) {
                Row(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = PortalColors.GoldenDark, modifier = Modifier.size(18.dp))
                    Text("Only players linked to your reseller ID or 6-digit referral code appear here.", color = PortalColors.DeepNavy, fontSize = 11.5.sp)
                }
            }
        }
        item {
            PortalSearchField(query = search, onQueryChange = { search = it; page = 0 }, placeholder = "Search assigned users...")
        }
        item {
            PortalFilterRow(options = listOf("All", "Active", "Suspended"), selected = filter, onSelect = { filter = it; page = 0 })
        }
        if (itemsPage.isEmpty()) {
            item {
                PortalCard {
                    Text("No assigned users have registered yet.", color = PortalColors.TextMuted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
                }
            }
        } else {
            items(itemsPage, key = { it.uid }) { u ->
                PortalCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.name, color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            Text("${u.shortId} • Joined ${u.registeredDate}", color = PortalColors.TextMuted, fontSize = 11.sp)
                            if (u.referralCode.isNotBlank()) {
                                Text("Ref code: ${u.referralCode}", color = PortalColors.RoyalBlue, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.5.sp)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(formatTaka(u.balance), color = PortalColors.Emerald, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            StatusPill(u.status)
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = { detailUser = u },
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, PortalColors.BorderStrong),
                        contentPadding = PaddingValues(horizontal = 8.dp),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Text("View Details", color = PortalColors.DeepNavy, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        item {
            PaginationBar(currentPage = safePage, totalPages = totalPages, totalItems = filtered.size, onPageChange = { page = it })
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    detailUser?.let { u ->
        AlertDialog(
            onDismissRequest = { detailUser = null },
            containerColor = PortalColors.SurfaceWhite,
            titleContentColor = PortalColors.DeepNavy,
            textContentColor = PortalColors.TextPrimary,
            shape = RoundedCornerShape(18.dp),
            title = { Text("Assigned User Details", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailPair("Name", u.name)
                    DetailPair("User ID", u.shortId)
                    DetailPair("Wallet Balance", formatTaka(u.balance))
                    DetailPair("Deposited", formatTaka(u.totalDeposited))
                    DetailPair("Withdrawn", formatTaka(u.totalWithdrawn))
                    DetailPair("Registered", u.registeredDate)
                    DetailPair("Contact", u.contact)
                    DetailPair("Status", u.status)
                }
            },
            confirmButton = {
                Button(onClick = { detailUser = null }, colors = ButtonDefaults.buttonColors(containerColor = PortalColors.DeepNavy, contentColor = Color.White), modifier = Modifier.height(48.dp)) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun ResellerRequestsPage(
    title: String,
    isBn: Boolean,
    requests: List<ApprovalItem>,
    resellerBalance: Double = 0.0,
    isDepositTab: Boolean = false,
    onApprove: (ApprovalItem) -> Unit,
    onReject: (ApprovalItem) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("Pending") }
    var pendingApprove by remember { mutableStateOf<ApprovalItem?>(null) }
    var pendingReject by remember { mutableStateOf<ApprovalItem?>(null) }

    val filtered = remember(requests, search, filter) {
        requests.filter { r ->
            val q = search.isBlank() || r.userName.contains(search, true) || r.transactionId.contains(search, true) || r.accountNumber.contains(search, true)
            val s = filter == "All" || r.status.equals(filter, true)
            q && s
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (filter == "Pending") "$title • Pending Requests" else title,
                color = PortalColors.DeepNavy,
                fontFamily = SpaceGroteskFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp
            )
        }
        item {
            PortalSearchField(query = search, onQueryChange = { search = it }, placeholder = "Search user, TrxID or account number...")
        }
        item {
            PortalFilterRow(options = listOf("Pending", "All", "Approved", "Rejected"), selected = filter, onSelect = { filter = it })
        }
        if (filtered.isEmpty()) {
            item {
                PortalCard { Text("No matching live requests.", color = PortalColors.TextMuted, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp)) }
            }
        } else {
            items(filtered, key = { it.docId.ifBlank { it.id } }) { req ->
                val mColor = if (req.method.equals("bKash", true)) PortalColors.BkashPink else PortalColors.NagadOrange
                PortalCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(req.userName, color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            Text("${req.method} • ${req.accountNumber}", color = mColor, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            if (req.transactionId.isNotBlank()) {
                                Text("TrxID: ${req.transactionId}", color = PortalColors.TextSecondary, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                            }
                            Text(req.requestDate, color = PortalColors.TextMuted, fontSize = 10.5.sp)
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(formatTaka(req.amount), color = PortalColors.DeepNavy, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            if (req.bonusApplied > 0.0) {
                                Surface(shape = RoundedCornerShape(50), color = PortalColors.GoldenSoft) {
                                    Text(
                                        text = "+${formatTaka(req.bonusApplied)} bonus",
                                        color = PortalColors.GoldenDark,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            StatusPill(req.status)
                        }
                    }
                    if (req.status == "Pending") {
                        val insufficientBalance = isDepositTab && (resellerBalance + 0.001 < req.amount)
                        if (insufficientBalance) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PortalColors.RoseSoft,
                                border = BorderStroke(1.dp, PortalColors.Rose.copy(alpha = 0.45f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (isBn) "পর্যাপ্ত ব্যালেন্স নেই (${formatTaka(resellerBalance)}) — অ্যাডমিনকে ব্যালেন্স যোগ করতে বলুন।" else "Insufficient balance (${formatTaka(resellerBalance)}) — Ask Admin to add balance.",
                                    color = PortalColors.Rose,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { pendingReject = req },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, PortalColors.Rose),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = PortalColors.Rose, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Reject", color = PortalColors.Rose, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { pendingApprove = req },
                                enabled = !insufficientBalance,
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PortalColors.Emerald,
                                    contentColor = Color.White,
                                    disabledContainerColor = PortalColors.SurfaceMuted,
                                    disabledContentColor = PortalColors.TextMuted
                                ),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Approve", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    pendingApprove?.let { item ->
        ApprovalConfirmModal(item = item, isBn = isBn, onConfirm = { onApprove(item); pendingApprove = null }, onDismiss = { pendingApprove = null })
    }
    pendingReject?.let { item ->
        RejectConfirmModal(item = item, isBn = isBn, onConfirm = { onReject(item); pendingReject = null }, onDismiss = { pendingReject = null })
    }
}

@Composable
fun ResellerWalletPaymentsPage(
    isBn: Boolean = false,
    profile: ResellerProfileInfo,
    depositsVolume: Double,
    withdrawalsVolume: Double,
    pendingVolume: Double,
    topUpRequests: List<ResellerTopUpRequest> = emptyList(),
    onSubmitTopUpRequest: (amount: Double, method: PaymentMethod, accountNumber: String, transactionId: String, note: String) -> Unit = { _, _, _, _, _ -> }
) {
    var showTopUpRequestDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = PortalColors.DeepNavy,
                border = BorderStroke(1.dp, PortalColors.Golden.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(if (isBn) "ওয়ালেট ব্যালেন্স" else "Wallet Balance", color = PortalColors.TextOnNavyMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (isBn) "ব্যালেন্স বাড়াতে অ্যাডমিনের কাছে রিকোয়েস্ট পাঠান" else "Send a top-up request to Admin to add balance",
                                color = PortalColors.TextOnNavyMuted,
                                fontSize = 10.sp
                            )
                        }
                        Text(
                            text = formatTaka(profile.balance),
                            color = PortalColors.Golden,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 19.sp
                        )
                    }
                    Button(
                        onClick = { showTopUpRequestDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PortalColors.Golden, contentColor = PortalColors.DeepNavy),
                        modifier = Modifier.fillMaxWidth().height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isBn) "ব্যালেন্স অ্যাড রিকোয়েস্ট পাঠান" else "Request Balance Top-Up",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
        item {
            PortalCard {
                SectionHeaderRow(
                    if (isBn) "আমার টপ-আপ রিকোয়েস্ট (${topUpRequests.size})" else "My Top-Up Requests (${topUpRequests.size})",
                    Icons.Rounded.AccountBalanceWallet,
                    PortalColors.RoyalBlue
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (topUpRequests.isEmpty()) {
                    Text(
                        text = if (isBn) "এখনো কোনো ব্যালেন্স রিকোয়েস্ট পাঠানো হয়নি।" else "No top-up requests submitted yet.",
                        color = PortalColors.TextMuted,
                        fontSize = 12.5.sp
                    )
                } else {
                    topUpRequests.forEach { req ->
                        val mColor = if (req.parsedMethod == PaymentMethod.BKASH) PortalColors.BkashPink else PortalColors.NagadOrange
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${req.parsedMethod.labelEn} • ${req.accountNumber}",
                                    color = mColor,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                                if (req.transactionId.isNotBlank()) {
                                    Text("TrxID: ${req.transactionId}", color = PortalColors.TextSecondary, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                                }
                                if (req.note.isNotBlank()) {
                                    Text(req.note, color = PortalColors.TextMuted, fontSize = 10.5.sp)
                                }
                                Text(formatTimestamp(req.createdAt), color = PortalColors.TextMuted, fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(formatTaka(req.amount), color = PortalColors.DeepNavy, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                StatusPill(req.parsedStatus.name.lowercase().replaceFirstChar { it.uppercase() })
                            }
                        }
                        HorizontalDivider(color = PortalColors.BorderLight.copy(alpha = 0.6f))
                    }
                }
            }
        }
        item {
            PortalCard {
                SectionHeaderRow("Financial Volume Overview", Icons.Rounded.AccountBalanceWallet, PortalColors.RoyalBlue)
                Spacer(modifier = Modifier.height(10.dp))
                WeeklySummaryDonutChart(
                    deposits = depositsVolume,
                    withdrawals = withdrawalsVolume,
                    pending = pendingVolume,
                    totalLabel = formatCompactTaka(depositsVolume + withdrawalsVolume + pendingVolume)
                )
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PortalCard(modifier = Modifier.weight(1f), backgroundColor = PortalColors.EmeraldSoft) {
                    Text("Approved Deposits", color = PortalColors.TextSecondary, fontSize = 11.sp)
                    Text(formatTaka(depositsVolume), color = PortalColors.Emerald, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
                PortalCard(modifier = Modifier.weight(1f), backgroundColor = PortalColors.OrangeSoft) {
                    Text("Approved Withdrawals", color = PortalColors.TextSecondary, fontSize = 11.sp)
                    Text(formatTaka(withdrawalsVolume), color = PortalColors.Orange, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                }
            }
        }
        item {
            PortalCard {
                SectionHeaderRow("My Payment Numbers", Icons.Rounded.Security, PortalColors.Purple)
                Spacer(modifier = Modifier.height(8.dp))
                PaymentMethodStrip("bKash Number", profile.bkashNumber.ifBlank { "Not set" }, PortalColors.BkashPink)
                Spacer(modifier = Modifier.height(8.dp))
                PaymentMethodStrip("Nagad Number", profile.nagadNumber.ifBlank { "Not set" }, PortalColors.NagadOrange)
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }

    if (showTopUpRequestDialog) {
        ResellerTopUpRequestDialog(
            isBn = isBn,
            initialNumber = profile.bkashNumber,
            onDismiss = { showTopUpRequestDialog = false },
            onSubmit = { amount, method, accountNumber, trxId, note ->
                onSubmitTopUpRequest(amount, method, accountNumber, trxId, note)
                showTopUpRequestDialog = false
            }
        )
    }
}

@Composable
fun ResellerTopUpRequestDialog(
    isBn: Boolean,
    initialNumber: String = "",
    onDismiss: () -> Unit,
    onSubmit: (amount: Double, method: PaymentMethod, accountNumber: String, transactionId: String, note: String) -> Unit
) {
    var amountText by remember { mutableStateOf("") }
    var method by remember { mutableStateOf(PaymentMethod.BKASH) }
    var accountNumber by remember { mutableStateOf(initialNumber) }
    var trxId by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PortalColors.SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = if (isBn) "অ্যাডমিনের কাছে ব্যালেন্স রিকোয়েস্ট" else "Request Wallet Balance",
                color = PortalColors.DeepNavy,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isBn) "অ্যাডমিন অ্যাপ্রুভ করলেই আপনার রিসেলার ওয়ালেটে টাকা যোগ হবে।" else "Balance will be credited once Admin approves your request.",
                    color = PortalColors.TextSecondary,
                    fontSize = 11.5.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(PaymentMethod.BKASH, PaymentMethod.NAGAD).forEach { m ->
                        val selected = method == m
                        val tint = if (m == PaymentMethod.BKASH) PortalColors.BkashPink else PortalColors.NagadOrange
                        Surface(
                            onClick = { method = m },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) tint else PortalColors.SurfaceMuted,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = m.labelEn,
                                    color = if (selected) Color.White else PortalColors.TextSecondary,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '.' }; err = null },
                    label = { Text(if (isBn) "টাকার পরিমাণ (৳) *" else "Amount (৳) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = accountNumber,
                    onValueChange = { accountNumber = it.filter { ch -> ch.isDigit() || ch == '+' }; err = null },
                    label = { Text(if (isBn) "সেন্ডার নম্বর *" else "Sender / Account Number *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = trxId,
                    onValueChange = { trxId = it; err = null },
                    label = { Text(if (isBn) "TrxID / রেফারেন্স" else "TrxID / Reference") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it; err = null },
                    label = { Text(if (isBn) "নোট (ঐচ্ছিক)" else "Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (err != null) {
                    Text(err!!, color = PortalColors.Rose, fontSize = 11.5.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountText.toDoubleOrNull()
                    when {
                        amt == null || amt <= 0.0 -> err = "Enter a valid positive amount."
                        accountNumber.trim().length < 6 -> err = "Enter a valid sender number (min 6 digits)."
                        else -> onSubmit(amt, method, accountNumber.trim(), trxId.trim(), note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.RoyalBlue, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (isBn) "রিকোয়েস্ট পাঠান" else "Send Request", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Cancel", color = PortalColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun PaymentMethodStrip(label: String, number: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Column {
                Text(label, color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(number, color = PortalColors.DeepNavy, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            StatusPill(if (number == "Not set") "Pending" else "Active")
        }
    }
}

@Composable
fun ResellerProfilePage(
    profile: ResellerProfileInfo,
    onEditProfile: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            PortalCard {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(modifier = Modifier.size(50.dp).clip(CircleShape).background(PortalColors.DeepNavy), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = PortalColors.Golden, modifier = Modifier.size(28.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.displayName, color = PortalColors.DeepNavy, fontFamily = SpaceGroteskFontFamily, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                        Text("Login ID: ${profile.loginId.ifBlank { profile.id.takeLast(6) }}", color = PortalColors.RoyalBlue, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    }
                    StatusPill(profile.status)
                }
                HorizontalDivider(color = PortalColors.BorderLight, modifier = Modifier.padding(vertical = 10.dp))
                DetailPair("Email", profile.email.ifBlank { "—" })
                DetailPair("Referral Code", profile.referralCode.ifBlank { "—" })
                DetailPair("bKash Number", profile.bkashNumber.ifBlank { "Not set" })
                DetailPair("Nagad Number", profile.nagadNumber.ifBlank { "Not set" })
                Spacer(modifier = Modifier.height(12.dp))
                OutlinedButton(
                    onClick = onEditProfile,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, PortalColors.RoyalBlue),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Edit Profile & Payment Numbers", color = PortalColors.RoyalBlue, fontWeight = FontWeight.Bold)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
fun ResellerSupportPage() {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            PortalCard {
                SectionHeaderRow("Reseller Operations Support", Icons.Rounded.SupportAgent, PortalColors.RoyalBlue)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Need help with a pending request, password reset, or payment number update? Contact the Luck Six Admin directly.", color = PortalColors.TextSecondary, fontSize = 13.sp)
                Spacer(modifier = Modifier.height(10.dp))
                DetailPair("Security Rule", "Never share your OTP or PIN")
                DetailPair("Password Reset", "Ask Admin to update via Resellers tab")
            }
        }
    }
}
