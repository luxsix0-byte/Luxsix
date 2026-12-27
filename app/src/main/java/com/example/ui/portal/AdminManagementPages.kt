package com.example.ui.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Percent
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.text.input.KeyboardType
import com.example.data.AccountStatus
import com.example.data.BetRecord
import com.example.data.PaymentMethod
import com.example.data.RequestStatus
import com.example.data.ResellerAccount
import com.example.data.ResellerApplication
import com.example.data.ResellerInvite
import com.example.data.ResellerTopUpRequest
import com.example.data.WalletRequest
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily
import kotlin.random.Random

@Composable
fun AdminResellersPage(
    isBn: Boolean,
    resellers: List<ResellerLiveItem>,
    pendingInvites: List<ResellerInvite> = emptyList(),
    users: List<PortalUserItem>,
    allRequests: List<WalletRequest> = emptyList(),
    onCreateReseller: (uid: String, name: String, email: String, bkash: String, nagad: String, referralCode: String, loginId: String, plainPassword: String) -> Unit,
    onUpdateReseller: (existing: ResellerAccount, name: String, email: String, bkash: String, nagad: String, referralCode: String, loginId: String, newPlainPassword: String) -> Unit,
    onDeleteInvite: (ResellerInvite) -> Unit = {},
    onToggleStatus: (ResellerAccount, Boolean) -> Unit,
    onTopUpResellerBalance: (ResellerAccount, Double) -> Unit = { _, _ -> },
    onAssignUserToReseller: (String, String, String) -> Unit = { _, _, _ -> }
) {
    var search by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("All") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var editingReseller by remember { mutableStateOf<ResellerLiveItem?>(null) }
    var inspectingReseller by remember { mutableStateOf<ResellerLiveItem?>(null) }
    var topUpReseller by remember { mutableStateOf<ResellerLiveItem?>(null) }
    var assignReseller by remember { mutableStateOf<ResellerLiveItem?>(null) }
    var ledgerReseller by remember { mutableStateOf<ResellerLiveItem?>(null) }

    val activeInvites = remember(pendingInvites, search) {
        pendingInvites.filter { inv ->
            inv.claimedByUid.isBlank() && (search.isBlank() ||
                inv.displayName.contains(search, true) ||
                inv.email.contains(search, true) ||
                inv.loginId.contains(search, true) ||
                inv.referralCode.contains(search, true))
        }
    }

    val filtered = remember(resellers, search, statusFilter) {
        resellers.filter { r ->
            val matchQ = search.isBlank() ||
                r.name.contains(search, true) ||
                r.email.contains(search, true) ||
                r.referralCode.contains(search, true) ||
                r.uid.contains(search, true) ||
                r.loginId.contains(search, true)
            val matchS = statusFilter == "All" || r.status.equals(statusFilter, true)
            matchQ && matchS
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBn) "রিসেলার তালিকা (${filtered.size})" else "Reseller Directory (${filtered.size})",
                    color = PortalColors.DeepNavy,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Button(
                    onClick = { showCreateDialog = true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PortalColors.RoyalBlue, contentColor = Color.White),
                    modifier = Modifier.height(48.dp).testTag("admin_add_reseller_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "নতুন রিসেলার" else "Add Reseller", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            }
        }
        item {
            PortalSearchField(query = search, onQueryChange = { search = it }, placeholder = "Search name, Gmail, login ID or 6-digit code...")
        }
        item {
            PortalFilterRow(options = listOf("All", "Active", "Suspended"), selected = statusFilter, onSelect = { statusFilter = it })
        }

        if (activeInvites.isNotEmpty()) {
            item {
                Text(
                    text = if (isBn) "পেন্ডিং Gmail ইনভাইট (${activeInvites.size})" else "Pending Gmail Invites (${activeInvites.size})",
                    color = PortalColors.Orange,
                    fontFamily = SpaceGroteskFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
            }
            items(activeInvites, key = { "inv_${it.id}" }) { inv ->
                PortalCard(borderColor = PortalColors.Orange.copy(alpha = 0.45f)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(inv.displayName.ifBlank { "Invited Reseller" }, color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            Text(
                                text = "ID: ${inv.loginId.ifBlank { "—" }} • Code: ${inv.referralCode.ifBlank { "—" }}",
                                color = PortalColors.RoyalBlue,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Gmail: ${inv.email}",
                                color = PortalColors.TextSecondary,
                                fontSize = 11.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = PortalColors.OrangeSoft
                        ) {
                            Text(
                                text = if (isBn) "অপেক্ষমান" else "Waiting Login",
                                color = PortalColors.Orange,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = if (isBn) {
                            "রিসেলার এই Gmail দিয়ে Reseller ট্যাবে আইডি (${inv.loginId}) ও পাসওয়ার্ড দিয়ে লগইন করলেই স্বয়ংক্রিয়ভাবে অ্যাক্টিভ হবে।"
                        } else {
                            "Auto-activates once they sign in via Reseller tab using this Gmail, ID (${inv.loginId}), & password."
                        },
                        color = PortalColors.TextMuted,
                        fontSize = 10.5.sp
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        OutlinedButton(
                            onClick = { onDeleteInvite(inv) },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PortalColors.Rose),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Remove invite", tint = PortalColors.Rose, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBn) "মুছে ফেলুন" else "Delete Invite", color = PortalColors.Rose, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty() && activeInvites.isEmpty()) {
            item {
                PortalCard {
                    Text(
                        text = if (isBn) {
                            "এখনো কোনো রিসেলার যুক্ত করা হয়নি। 'নতুন রিসেলার' বাটনে ট্যাপ করে নাম, Gmail, আইডি, পাসওয়ার্ড ও ৬-অঙ্কের কোড দিয়ে তৈরি করুন।"
                        } else {
                            "No resellers yet. Tap 'Add Reseller' to add one with Name, Gmail, Admin-issued Reseller ID, Password, and 6-digit referral code."
                        },
                        color = PortalColors.TextSecondary,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.uid }) { reseller ->
                PortalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier.size(42.dp).clip(CircleShape).background(PortalColors.DeepNavy),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = reseller.name.take(2).uppercase(),
                                    color = PortalColors.Golden,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Column {
                                Text(reseller.name, color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = "ID: ${reseller.loginId.ifBlank { reseller.uid.takeLast(6) }} • Code: ${reseller.referralCode.ifBlank { "—" }}",
                                    color = PortalColors.RoyalBlue,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        StatusPill(status = reseller.status)
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            Icons.Rounded.Key,
                            contentDescription = null,
                            tint = if (reseller.hasPassword) PortalColors.Emerald else PortalColors.Orange,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = if (reseller.hasPassword) "Password configured" else "Password not set (tap Edit)",
                            color = if (reseller.hasPassword) PortalColors.Emerald else PortalColors.Orange,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MiniStatTile("Balance", formatCompactTaka(reseller.balance), PortalColors.GoldenDark, Modifier.weight(1.15f))
                        MiniStatTile("Assigned", "${reseller.assignedUsers}", PortalColors.RoyalBlue, Modifier.weight(0.85f))
                        MiniStatTile("Deposits", formatCompactTaka(reseller.totalDeposits), PortalColors.Emerald, Modifier.weight(1.1f))
                        MiniStatTile("Withdraw", formatCompactTaka(reseller.totalWithdrawals), PortalColors.Orange, Modifier.weight(1.1f))
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "bKash: ${reseller.bkashNumber.ifBlank { "—" }}  •  Nagad: ${reseller.nagadNumber.ifBlank { "—" }}",
                        color = PortalColors.TextSecondary,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 10.5.sp
                    )
                    Text(
                        text = "Email: ${reseller.email}  •  UID: ${reseller.uid.take(12)}…",
                        color = PortalColors.TextMuted,
                        fontSize = 10.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { inspectingReseller = reseller },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PortalColors.BorderStrong),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Group, contentDescription = null, tint = PortalColors.DeepNavy, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Users", color = PortalColors.DeepNavy, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        OutlinedButton(
                            onClick = { editingReseller = reseller },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PortalColors.RoyalBlue),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = PortalColors.RoyalBlue, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", color = PortalColors.RoyalBlue, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        Button(
                            onClick = { onToggleStatus(reseller.source, !reseller.active) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (reseller.active) PortalColors.RoseSoft else PortalColors.EmeraldSoft,
                                contentColor = if (reseller.active) PortalColors.Rose else PortalColors.Emerald
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(
                                text = if (reseller.active) "Suspend" else "Activate",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { topUpReseller = reseller },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PortalColors.GoldenSoft, contentColor = PortalColors.DeepNavy),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = PortalColors.GoldenDark, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Top Up", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { assignReseller = reseller },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PortalColors.Emerald),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.PersonAdd, contentDescription = null, tint = PortalColors.Emerald, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Assign", color = PortalColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { ledgerReseller = reseller },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PortalColors.RoyalBlue),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = PortalColors.RoyalBlue, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Ledger", color = PortalColors.RoyalBlue, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showCreateDialog) {
        ResellerFormDialog(
            title = if (isBn) "নতুন রিসেলার তৈরি করুন" else "Add New Reseller",
            isCreating = true,
            initialUid = "",
            initialName = "",
            initialEmail = "",
            initialLoginId = "R${Random.nextInt(10000, 99999)}",
            initialCode = generateSixDigitCode(resellers.map { it.referralCode }.toSet()),
            initialBkash = "",
            initialNagad = "",
            existingCodes = resellers.map { it.referralCode }.toSet() + pendingInvites.map { it.referralCode }.toSet(),
            onDismiss = { showCreateDialog = false },
            onSubmit = { uid, name, email, loginId, password, code, bkash, nagad ->
                onCreateReseller(uid, name, email, bkash, nagad, code, loginId, password)
                showCreateDialog = false
            }
        )
    }

    editingReseller?.let { r ->
        ResellerFormDialog(
            title = if (isBn) "রিসেলার সম্পাদনা করুন" else "Edit Reseller",
            isCreating = false,
            initialUid = r.uid,
            initialName = r.name,
            initialEmail = r.email,
            initialLoginId = r.loginId,
            initialCode = r.referralCode.ifBlank { generateSixDigitCode(resellers.map { it.referralCode }.toSet()) },
            initialBkash = r.bkashNumber,
            initialNagad = r.nagadNumber,
            existingCodes = resellers.map { it.referralCode }.toSet(),
            onDismiss = { editingReseller = null },
            onSubmit = { _, name, email, loginId, newPassword, code, bkash, nagad ->
                onUpdateReseller(r.source, name, email, bkash, nagad, code, loginId, newPassword)
                editingReseller = null
            }
        )
    }

    inspectingReseller?.let { r ->
        val assigned = users.filter { it.resellerId == r.uid }
        AlertDialog(
            onDismissRequest = { inspectingReseller = null },
            containerColor = PortalColors.SurfaceWhite,
            titleContentColor = PortalColors.DeepNavy,
            textContentColor = PortalColors.TextPrimary,
            shape = RoundedCornerShape(18.dp),
            title = { Text("${r.name} • Assigned Users", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DetailPair("Login ID", r.loginId.ifBlank { "—" })
                    DetailPair("Referral Code", r.referralCode.ifBlank { "—" })
                    DetailPair("Total Deposits", formatTaka(r.totalDeposits))
                    DetailPair("Total Withdrawals", formatTaka(r.totalWithdrawals))
                    HorizontalDivider(color = PortalColors.BorderLight)
                    if (assigned.isEmpty()) {
                        Text("No users have registered with this reseller yet.", color = PortalColors.TextMuted, fontSize = 12.sp)
                    } else {
                        assigned.forEach { u ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(u.name, color = PortalColors.DeepNavy, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                    Text("${u.shortId} • ${formatTaka(u.balance)}", color = PortalColors.TextMuted, fontSize = 11.sp)
                                }
                                StatusPill(status = u.status)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = { inspectingReseller = null }, colors = ButtonDefaults.buttonColors(containerColor = PortalColors.DeepNavy, contentColor = Color.White), modifier = Modifier.height(48.dp)) {
                    Text("Close")
                }
            }
        )
    }

    topUpReseller?.let { r ->
        ResellerBalanceTopUpDialog(
            reseller = r,
            onDismiss = { topUpReseller = null },
            onApplyDelta = { delta ->
                onTopUpResellerBalance(r.source, delta)
            }
        )
    }

    assignReseller?.let { r ->
        ResellerAssignUsersDialog(
            reseller = r,
            allUsers = users,
            onAssign = { targetUid, resellerId, referralCode ->
                onAssignUserToReseller(targetUid, resellerId, referralCode)
            },
            onDismiss = { assignReseller = null }
        )
    }

    ledgerReseller?.let { r ->
        ResellerFinancialLedgerDialog(
            reseller = r,
            allRequests = allRequests,
            onDismiss = { ledgerReseller = null }
        )
    }
}

@Composable
private fun ResellerFormDialog(
    title: String,
    isCreating: Boolean,
    initialUid: String,
    initialName: String,
    initialEmail: String,
    initialLoginId: String,
    initialCode: String,
    initialBkash: String,
    initialNagad: String,
    existingCodes: Set<String>,
    onDismiss: () -> Unit,
    onSubmit: (uid: String, name: String, email: String, loginId: String, password: String, code: String, bkash: String, nagad: String) -> Unit
) {
    var uid by remember { mutableStateOf(initialUid) }
    var name by remember { mutableStateOf(initialName) }
    var email by remember { mutableStateOf(initialEmail) }
    var loginId by remember { mutableStateOf(initialLoginId) }
    var password by remember { mutableStateOf("") }
    var showPw by remember { mutableStateOf(false) }
    var code by remember { mutableStateOf(initialCode) }
    var bkash by remember { mutableStateOf(initialBkash) }
    var nagad by remember { mutableStateOf(initialNagad) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PortalColors.SurfaceWhite,
        titleContentColor = PortalColors.DeepNavy,
        textContentColor = PortalColors.TextPrimary,
        shape = RoundedCornerShape(18.dp),
        title = { Text(title, color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isCreating) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = PortalColors.BlueSoft,
                        border = BorderStroke(1.dp, PortalColors.RoyalBlue.copy(alpha = 0.25f))
                    ) {
                        Text(
                            text = "No Google UID needed! Just enter the reseller's Name, Gmail, Admin-issued ID, 6-digit code & Password. They link automatically on first login.",
                            color = PortalColors.DeepNavy,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                } else {
                    DetailPair("Google UID", uid.take(16) + if (uid.length > 16) "…" else "")
                }
                OutlinedTextField(value = name, onValueChange = { name = it; err = null }, label = { Text("Reseller Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it.trim(); err = null },
                    label = { Text("Reseller Gmail Address *") },
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = PortalColors.RoyalBlue, modifier = Modifier.size(18.dp)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = loginId,
                        onValueChange = { loginId = it.trim(); err = null },
                        label = { Text("Admin-Issued Reseller ID *") },
                        placeholder = { Text("e.g. R10001") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { loginId = "R${Random.nextInt(10000, 99999)}" }) {
                        Icon(Icons.Rounded.Autorenew, contentDescription = "Generate Reseller ID", tint = PortalColors.RoyalBlue)
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.filter { ch -> ch.isDigit() }.take(6) },
                        label = { Text("6-Digit Referral Code *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = { code = generateSixDigitCode(existingCodes) }) {
                        Icon(Icons.Rounded.Autorenew, contentDescription = "Generate code", tint = PortalColors.RoyalBlue)
                    }
                }
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it; err = null },
                    label = { Text(if (isCreating) "Login Password (min 6 chars) *" else "New Password (leave blank to keep)") },
                    singleLine = true,
                    visualTransformation = if (showPw) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showPw = !showPw }) {
                            Icon(if (showPw) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Toggle password", tint = PortalColors.TextSecondary)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(value = bkash, onValueChange = { bkash = it; err = null }, label = { Text("bKash Number (Optional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nagad, onValueChange = { nagad = it; err = null }, label = { Text("Nagad Number (Optional)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                if (isCreating) {
                    OutlinedTextField(
                        value = uid,
                        onValueChange = { uid = it.trim(); err = null },
                        label = { Text("Google UID (Optional — auto-links by Gmail)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (err != null) {
                    Text(err!!, color = PortalColors.Rose, fontSize = 11.5.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        isCreating && uid.isNotBlank() && !uid.matches(Regex("^[a-zA-Z0-9_\\-]+$")) -> err = "Google UID contains invalid characters."
                        name.isBlank() -> err = "Reseller name is required."
                        !email.contains("@") -> err = "Valid Gmail address is required."
                        loginId.isBlank() -> err = "Admin-issued Reseller ID is required."
                        code.length != 6 -> err = "Enter a valid 6-digit referral code."
                        isCreating && password.trim().length < 6 -> err = "Password must be at least 6 characters."
                        !isCreating && password.isNotBlank() && password.trim().length < 6 -> err = "New password must be at least 6 characters."
                        bkash.isNotBlank() && !isValidBdPhone(bkash) -> err = "Enter a valid 11-digit bKash number."
                        nagad.isNotBlank() && !isValidBdPhone(nagad) -> err = "Enter a valid 11-digit Nagad number."
                        else -> onSubmit(uid.trim(), name.trim(), email.trim().lowercase(), loginId.trim(), password.trim(), code, bkash.trim(), nagad.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.RoyalBlue, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (isCreating) "Create Reseller" else "Save Changes", fontWeight = FontWeight.Bold)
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
fun AdminUsersPage(
    isBn: Boolean,
    users: List<PortalUserItem>,
    resellers: List<ResellerLiveItem> = emptyList(),
    bets: List<BetRecord> = emptyList(),
    defaultWinRatePercent: Int = 45,
    onUpdateAccountStatus: (String, AccountStatus) -> Unit,
    onUpdateUserFull: (uid: String, name: String, mobile: String, winRate: Int, customWinRate: Boolean, resellerId: String, balance: Double, status: AccountStatus, clearFraud: Boolean) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onQuickSetWinRate: (uid: String, winRatePercent: Int, customWinRate: Boolean) -> Unit = { _, _, _ -> }
) {
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var page by remember { mutableIntStateOf(0) }
    var detailUser by remember { mutableStateOf<PortalUserItem?>(null) }
    var editingUser by remember { mutableStateOf<PortalUserItem?>(null) }

    data class PlayedStats(val total: Int, val wins: Int, val netProfit: Double) {
        val winPct: Int get() = if (total == 0) 0 else ((wins * 100.0) / total).toInt()
    }
    val statsByUser = remember(bets) {
        bets.groupBy { it.userId }.mapValues { (_, list) ->
            val wins = list.count { it.outcome.equals("WIN", ignoreCase = true) }
            val net = list.sumOf { it.payout - it.totalStake }
            PlayedStats(total = list.size, wins = wins, netProfit = net)
        }
    }

    val filtered = remember(users, search, filter, statsByUser) {
        users.filter { u ->
            val q = search.isBlank() ||
                u.name.contains(search, true) ||
                u.shortId.contains(search, true) ||
                u.uid.contains(search, true) ||
                u.resellerName.contains(search, true) ||
                u.contact.contains(search, true)
            val stats = statsByUser[u.uid]
            val s = when (filter) {
                "All" -> true
                "High Win" -> stats != null && stats.total >= 2 && stats.winPct >= 60
                "Custom" -> u.customWinRate
                else -> u.status.equals(filter, true)
            }
            q && s
        }
    }
    val pageSize = 8
    val totalPages = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = page.coerceIn(0, totalPages - 1)
    val pageItems = filtered.drop(safePage * pageSize).take(pageSize)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            PortalSearchField(query = search, onQueryChange = { search = it; page = 0 }, placeholder = "Search user name, UID, phone or reseller...")
        }
        item {
            PortalFilterRow(options = listOf("All", "High Win", "Custom", "Active", "Suspended", "Banned"), selected = filter, onSelect = { filter = it; page = 0 })
        }
        if (pageItems.isEmpty()) {
            item {
                PortalCard {
                    Text(
                        text = if (isBn) "কোনো ইউজার পাওয়া যায়নি।" else "No matching registered users found.",
                        color = PortalColors.TextMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        } else {
            items(pageItems, key = { it.uid }) { u ->
                val effectiveWin = if (u.customWinRate) u.winRatePercent else defaultWinRatePercent
                val played = statsByUser[u.uid] ?: PlayedStats(0, 0, 0.0)
                val isHighWinner = played.total >= 2 && played.winPct >= 60
                val isLowWinner = played.total >= 2 && played.winPct <= 25
                PortalCard(
                    borderColor = when {
                        u.fraudFlag -> PortalColors.Rose.copy(alpha = 0.55f)
                        isHighWinner -> PortalColors.Orange.copy(alpha = 0.55f)
                        else -> PortalColors.BorderLight
                    }
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(u.name, color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                            Text("${u.shortId} • Reseller: ${u.resellerName}", color = PortalColors.TextSecondary, fontSize = 11.sp)
                            Text("Joined: ${u.registeredDate} • ${u.contact}", color = PortalColors.TextMuted, fontSize = 10.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (u.customWinRate) PortalColors.BlueSoft else PortalColors.SurfaceMuted
                                ) {
                                    Text(
                                        text = if (u.customWinRate) "Custom: $effectiveWin%" else "Normal ($effectiveWin%)",
                                        color = if (u.customWinRate) PortalColors.RoyalBlue else PortalColors.TextSecondary,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                if (played.total > 0) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = when {
                                            isHighWinner -> PortalColors.RoseSoft
                                            isLowWinner -> PortalColors.OrangeSoft
                                            else -> PortalColors.EmeraldSoft
                                        }
                                    ) {
                                        Text(
                                            text = "Actual: ${played.wins}/${played.total} (${played.winPct}%)",
                                            color = when {
                                                isHighWinner -> PortalColors.Rose
                                                isLowWinner -> PortalColors.Orange
                                                else -> PortalColors.Emerald
                                            },
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (u.fraudFlag) {
                                    Surface(shape = RoundedCornerShape(50), color = PortalColors.RoseSoft) {
                                        Text("Fraud Alert", color = PortalColors.Rose, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                                    }
                                }
                            }
                            if (played.total > 0) {
                                val sign = if (played.netProfit >= 0) "+" else ""
                                Text(
                                    text = "Net P/L: $sign${formatTaka(played.netProfit)}",
                                    color = if (played.netProfit >= 0) PortalColors.Rose else PortalColors.Emerald,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(top = 2.dp)
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(formatTaka(u.balance), color = PortalColors.Emerald, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            StatusPill(status = u.status)
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    // Instant Win Rate Quick Controls
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { onQuickSetWinRate(u.uid, (effectiveWin - 5).coerceIn(0, 100), true) },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PortalColors.Rose.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("-5% Win", color = PortalColors.Rose, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onQuickSetWinRate(u.uid, (effectiveWin + 5).coerceIn(0, 100), true) },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PortalColors.Emerald.copy(alpha = 0.6f)),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("+5% Win", color = PortalColors.Emerald, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = { onQuickSetWinRate(u.uid, defaultWinRatePercent, false) },
                            enabled = u.customWinRate,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (u.customWinRate) PortalColors.RoyalBlue else PortalColors.BorderLight),
                            contentPadding = PaddingValues(horizontal = 6.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(
                                text = "Normal",
                                color = if (u.customWinRate) PortalColors.RoyalBlue else PortalColors.TextMuted,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedButton(
                            onClick = { detailUser = u },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PortalColors.BorderStrong),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, tint = PortalColors.DeepNavy, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBn) "বিস্তারিত" else "View", color = PortalColors.DeepNavy, fontSize = 11.5.sp)
                        }
                        OutlinedButton(
                            onClick = { editingUser = u },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PortalColors.RoyalBlue),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("admin_edit_user_${u.shortId}")
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = PortalColors.RoyalBlue, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBn) "এডিট" else "Edit", color = PortalColors.RoyalBlue, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                        val nextStatus = if (u.accountStatus == AccountStatus.ACTIVE) AccountStatus.SUSPENDED else AccountStatus.ACTIVE
                        Button(
                            onClick = { onUpdateAccountStatus(u.uid, nextStatus) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (u.accountStatus == AccountStatus.ACTIVE) PortalColors.RoseSoft else PortalColors.EmeraldSoft,
                                contentColor = if (u.accountStatus == AccountStatus.ACTIVE) PortalColors.Rose else PortalColors.Emerald
                            ),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text(if (u.accountStatus == AccountStatus.ACTIVE) "Suspend" else "Active", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                        }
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
            title = { Text("User Details", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailPair("Name", u.name)
                    DetailPair("Short ID", u.shortId)
                    DetailPair("Full UID", u.uid)
                    DetailPair("Assigned Reseller", u.resellerName)
                    if (u.referralCode.isNotBlank()) DetailPair("Referral Code", u.referralCode)
                    DetailPair("Win Rate", "${if (u.customWinRate) u.winRatePercent else defaultWinRatePercent}% (${if (u.customWinRate) "Custom" else "Global"})")
                    DetailPair("Wallet Balance", formatTaka(u.balance))
                    DetailPair("Total Deposited", formatTaka(u.totalDeposited))
                    DetailPair("Total Withdrawn", formatTaka(u.totalWithdrawn))
                    DetailPair("Total Bets", "${u.totalBetsPlaced}")
                    DetailPair("Status", u.status)
                    DetailPair("Contact", u.contact)
                    DetailPair("Joined", u.registeredDate)
                }
            },
            confirmButton = {
                Button(onClick = { detailUser = null }, colors = ButtonDefaults.buttonColors(containerColor = PortalColors.DeepNavy, contentColor = Color.White), modifier = Modifier.height(48.dp)) {
                    Text("Close")
                }
            }
        )
    }

    editingUser?.let { u ->
        AdminEditUserDialog(
            user = u,
            resellers = resellers,
            defaultWinRatePercent = defaultWinRatePercent,
            onDismiss = { editingUser = null },
            onSave = { name, mobile, winRate, customWin, resellerId, balance, status, clearFraud ->
                onUpdateUserFull(u.uid, name, mobile, winRate, customWin, resellerId, balance, status, clearFraud)
                editingUser = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminEditUserDialog(
    user: PortalUserItem,
    resellers: List<ResellerLiveItem>,
    defaultWinRatePercent: Int,
    onDismiss: () -> Unit,
    onSave: (name: String, mobile: String, winRate: Int, customWinRate: Boolean, resellerId: String, balance: Double, status: AccountStatus, clearFraud: Boolean) -> Unit
) {
    var name by remember { mutableStateOf(user.name) }
    var mobile by remember { mutableStateOf(user.source.mobileNumber) }
    var customWinRate by remember { mutableStateOf(user.customWinRate) }
    var winRateText by remember { mutableStateOf((if (user.customWinRate) user.winRatePercent else defaultWinRatePercent).toString()) }
    var winRateVal by remember { mutableIntStateOf(if (user.customWinRate) user.winRatePercent else defaultWinRatePercent) }
    var selectedResellerId by remember { mutableStateOf(user.resellerId) }
    var resellerMenuOpen by remember { mutableStateOf(false) }
    var balanceText by remember { mutableStateOf(user.balance.toLong().toString()) }
    var selectedStatus by remember { mutableStateOf(user.accountStatus) }
    var clearFraud by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    val selectedResellerName = remember(selectedResellerId, resellers) {
        if (selectedResellerId.isBlank()) "Direct Admin (None)"
        else resellers.firstOrNull { it.uid == selectedResellerId }?.let { "${it.name} (${it.referralCode.ifBlank { it.loginId }})" }
            ?: selectedResellerId.takeLast(6).uppercase()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PortalColors.SurfaceWhite,
        titleContentColor = PortalColors.DeepNavy,
        textContentColor = PortalColors.TextPrimary,
        shape = RoundedCornerShape(18.dp),
        title = { Text("Edit User • ${user.shortId}", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it; err = null }, label = { Text("Display Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = mobile, onValueChange = { mobile = it.filter { ch -> ch.isDigit() }.take(15); err = null }, label = { Text("Mobile Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = balanceText, onValueChange = { balanceText = it.filter { ch -> ch.isDigit() || ch == '.' }; err = null }, label = { Text("Wallet Balance (৳)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.fillMaxWidth())

                // Win Rate % Section
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PortalColors.SurfaceMuted,
                    border = BorderStroke(1.dp, PortalColors.BorderLight)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.Percent, contentDescription = null, tint = PortalColors.RoyalBlue, modifier = Modifier.size(16.dp))
                                Text("Custom Win Rate (Off = Normal)", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Switch(
                                checked = customWinRate,
                                onCheckedChange = { customWinRate = it },
                                colors = SwitchDefaults.colors(checkedTrackColor = PortalColors.RoyalBlue)
                            )
                        }
                        if (customWinRate) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Slider(
                                    value = winRateVal.toFloat(),
                                    onValueChange = {
                                        val v = it.toInt().coerceIn(0, 100)
                                        winRateVal = v
                                        winRateText = v.toString()
                                    },
                                    valueRange = 0f..100f,
                                    colors = SliderDefaults.colors(thumbColor = PortalColors.RoyalBlue, activeTrackColor = PortalColors.RoyalBlue),
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = winRateText,
                                    onValueChange = { raw ->
                                        val digits = raw.filter { it.isDigit() }.take(3)
                                        winRateText = digits
                                        digits.toIntOrNull()?.let { winRateVal = it.coerceIn(0, 100) }
                                    },
                                    suffix = { Text("%") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.width(80.dp)
                                )
                            }
                        } else {
                            Text("Normal Mode: follows global win rate ($defaultWinRatePercent%)", color = PortalColors.TextSecondary, fontSize = 11.sp)
                        }
                    }
                }

                // Assigned Reseller Dropdown
                ExposedDropdownMenuBox(
                    expanded = resellerMenuOpen,
                    onExpandedChange = { resellerMenuOpen = !resellerMenuOpen }
                ) {
                    OutlinedTextField(
                        value = selectedResellerName,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Assigned Reseller") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = resellerMenuOpen) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    )
                    ExposedDropdownMenu(expanded = resellerMenuOpen, onDismissRequest = { resellerMenuOpen = false }) {
                        DropdownMenuItem(
                            text = { Text("Direct Admin (None)") },
                            onClick = { selectedResellerId = ""; resellerMenuOpen = false }
                        )
                        resellers.forEach { r ->
                            DropdownMenuItem(
                                text = { Text("${r.name} (${r.referralCode.ifBlank { r.loginId }})") },
                                onClick = { selectedResellerId = r.uid; resellerMenuOpen = false }
                            )
                        }
                    }
                }

                // Account Status Selector
                Text("Account Status", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    AccountStatus.entries.forEach { st ->
                        val active = selectedStatus == st
                        Surface(
                            onClick = { selectedStatus = st },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) PortalColors.DeepNavy else PortalColors.SurfaceMuted,
                            border = BorderStroke(1.dp, if (active) PortalColors.DeepNavy else PortalColors.BorderLight),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(st.name.lowercase().replaceFirstChar { it.uppercase() }, color = if (active) Color.White else PortalColors.TextSecondary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (user.fraudFlag) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Clear Fraud Flag", color = PortalColors.Rose, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                        Switch(checked = clearFraud, onCheckedChange = { clearFraud = it })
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
                    val parsedBal = balanceText.toDoubleOrNull()
                    when {
                        name.isBlank() -> err = "Name cannot be empty."
                        parsedBal == null || parsedBal < 0.0 -> err = "Enter a valid balance amount."
                        else -> onSave(name.trim(), mobile.trim(), winRateVal.coerceIn(0, 100), customWinRate, selectedResellerId, parsedBal, selectedStatus, clearFraud)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.RoyalBlue, contentColor = Color.White),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp)
            ) {
                Text("Save User", fontWeight = FontWeight.Bold)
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
fun AdminApprovalCenterPage(
    isBn: Boolean,
    adminBalance: Double = 0.0,
    itemsList: List<ApprovalItem>,
    resellerTopUpRequests: List<ResellerTopUpRequest> = emptyList(),
    onApprove: (ApprovalItem) -> Unit,
    onReject: (ApprovalItem) -> Unit,
    onProcessResellerTopUp: (ResellerTopUpRequest, Boolean) -> Unit = { _, _ -> }
) {
    var activeTab by remember { mutableStateOf(ApprovalTab.DEPOSIT) }
    var showResellerTopUps by remember { mutableStateOf(false) }
    var receiverFilter by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }
    var page by remember { mutableIntStateOf(0) }
    var pendingApprove by remember { mutableStateOf<ApprovalItem?>(null) }
    var pendingReject by remember { mutableStateOf<ApprovalItem?>(null) }
    var detailItem by remember { mutableStateOf<ApprovalItem?>(null) }

    val filtered = remember(itemsList, activeTab, receiverFilter, search) {
        itemsList.filter { item ->
            val recMatch = when (receiverFilter) {
                "Admin" -> item.receiverType.equals("ADMIN", true)
                "Reseller" -> item.receiverType.equals("RESELLER", true)
                else -> true
            }
            item.tab == activeTab && recMatch && (search.isBlank() ||
                item.userName.contains(search, true) ||
                item.id.contains(search, true) ||
                item.transactionId.contains(search, true) ||
                item.resellerName.contains(search, true))
        }
    }
    val pageSize = 8
    val totalPages = ((filtered.size + pageSize - 1) / pageSize).coerceAtLeast(1)
    val safePage = page.coerceIn(0, totalPages - 1)
    val pageItems = filtered.drop(safePage * pageSize).take(pageSize)

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ApprovalTab.entries.forEach { tab ->
                    val count = itemsList.count { it.tab == tab && it.status == "Pending" }
                    val selected = !showResellerTopUps && activeTab == tab
                    Surface(
                        onClick = { showResellerTopUps = false; activeTab = tab; page = 0 },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) PortalColors.DeepNavy else PortalColors.SurfaceWhite,
                        border = BorderStroke(1.dp, if (selected) PortalColors.DeepNavy else PortalColors.BorderLight),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = if (isBn) tab.labelBn else tab.labelEn,
                                color = if (selected) Color.White else PortalColors.TextSecondary,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.5.sp
                            )
                            if (count > 0) {
                                Box(
                                    modifier = Modifier.clip(CircleShape).background(if (selected) PortalColors.Golden else PortalColors.RoseSoft).padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("$count", color = if (selected) PortalColors.DeepNavy else PortalColors.Rose, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
                val topUpPending = resellerTopUpRequests.count { it.parsedStatus == RequestStatus.PENDING }
                Surface(
                    onClick = { showResellerTopUps = true },
                    shape = RoundedCornerShape(12.dp),
                    color = if (showResellerTopUps) PortalColors.DeepNavy else PortalColors.SurfaceWhite,
                    border = BorderStroke(1.dp, if (showResellerTopUps) PortalColors.DeepNavy else PortalColors.BorderLight),
                    modifier = Modifier.height(48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = if (isBn) "রিসেলার টপ-আপ" else "Reseller Top-Up",
                            color = if (showResellerTopUps) Color.White else PortalColors.TextSecondary,
                            fontWeight = if (showResellerTopUps) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 12.5.sp
                        )
                        if (topUpPending > 0) {
                            Box(
                                modifier = Modifier.clip(CircleShape).background(if (showResellerTopUps) PortalColors.Golden else PortalColors.RoseSoft).padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text("$topUpPending", color = if (showResellerTopUps) PortalColors.DeepNavy else PortalColors.Rose, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        item {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = PortalColors.BlueSoft,
                border = BorderStroke(1.dp, PortalColors.RoyalBlue.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (isBn) {
                        "অ্যাডমিন ব্যালেন্স: ${formatTaka(adminBalance)} • ডিপোজিট অ্যাপ্রুভ করলে মাইনাস ও উইথড্র অ্যাপ্রুভ করলে অ্যাড হবে (৳০ থাকলেও অ্যাপ্রুভ করা যাবে)।"
                    } else {
                        "Admin Balance: ${formatTaka(adminBalance)} • Deposit deducts, Withdraw adds (can still approve at ৳0)."
                    },
                    color = PortalColors.DeepNavy,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                )
            }
        }
        if (showResellerTopUps) {
            if (resellerTopUpRequests.isEmpty()) {
                item {
                    PortalCard {
                        Text(
                            text = if (isBn) "এখনো কোনো রিসেলার টপ-আপ রিকোয়েস্ট আসেনি।" else "No reseller top-up requests yet.",
                            color = PortalColors.TextMuted,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                    }
                }
            } else {
                items(resellerTopUpRequests, key = { "rtup_${it.id}" }) { req ->
                    val mColor = if (req.parsedMethod == PaymentMethod.BKASH) PortalColors.BkashPink else PortalColors.NagadOrange
                    PortalCard {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(req.resellerName.ifBlank { "Reseller" }, color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 14.5.sp)
                                if (req.resellerLoginId.isNotBlank() || req.resellerEmail.isNotBlank()) {
                                    Text(
                                        text = listOf(req.resellerLoginId, req.resellerEmail).filter { it.isNotBlank() }.joinToString(" • "),
                                        color = PortalColors.TextSecondary,
                                        fontSize = 11.sp
                                    )
                                }
                                Text("${req.parsedMethod.labelEn} • ${req.accountNumber}", color = mColor, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.5.sp)
                                if (req.transactionId.isNotBlank()) {
                                    Text("TrxID: ${req.transactionId}", color = PortalColors.TextSecondary, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                                }
                                if (req.note.isNotBlank()) {
                                    Text(req.note, color = PortalColors.TextMuted, fontSize = 10.5.sp)
                                }
                                Text(formatTimestamp(req.createdAt), color = PortalColors.TextMuted, fontSize = 10.sp)
                            }
                            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(formatTaka(req.amount), color = PortalColors.DeepNavy, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                StatusPill(req.parsedStatus.name.lowercase().replaceFirstChar { it.uppercase() })
                            }
                        }
                        if (req.parsedStatus == RequestStatus.PENDING) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onProcessResellerTopUp(req, false) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, PortalColors.Rose),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, contentDescription = null, tint = PortalColors.Rose, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Reject", color = PortalColors.Rose, fontWeight = FontWeight.Bold)
                                }
                                Button(
                                    onClick = { onProcessResellerTopUp(req, true) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PortalColors.Emerald, contentColor = Color.White),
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
        } else {
        item {
            PortalFilterRow(
                options = listOf("All", "Admin", "Reseller"),
                selected = receiverFilter,
                onSelect = { receiverFilter = it; page = 0 }
            )
        }
        item {
            PortalSearchField(query = search, onQueryChange = { search = it; page = 0 }, placeholder = "Search request ID, TrxID, user or reseller...")
        }
        if (pageItems.isEmpty()) {
            item {
                PortalCard {
                    Text(
                        text = if (isBn) "এই ক্যাটাগরিতে এখনো কোনো লাইভ রিকোয়েস্ট নেই।" else "No live requests in this category yet.",
                        color = PortalColors.TextMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        } else {
            items(pageItems, key = { it.docId.ifBlank { it.id } }) { req ->
                val toAdmin = req.receiverType.equals("ADMIN", true)
                PortalCard {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(req.id, color = PortalColors.RoyalBlue, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (toAdmin) PortalColors.BlueSoft else PortalColors.OrangeSoft
                                ) {
                                    Text(
                                        text = if (toAdmin) "To: Admin" else "To: Reseller",
                                        color = if (toAdmin) PortalColors.RoyalBlue else PortalColors.Orange,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text("${req.userName} (${req.userId})", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("Target: ${req.resellerName} • ${req.requestDate}", color = PortalColors.TextMuted, fontSize = 11.sp)
                            if (req.transactionId.isNotBlank()) {
                                Text("PIN / TrxID: ${req.transactionId}", color = PortalColors.TextSecondary, fontFamily = JetBrainsMonoFontFamily, fontSize = 10.5.sp)
                            }
                        }
                        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(formatTaka(req.amount), color = PortalColors.DeepNavy, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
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
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { detailItem = req },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PortalColors.BorderStrong),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Text("Details", color = PortalColors.DeepNavy, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        }
                        if (req.status == "Pending") {
                            OutlinedButton(
                                onClick = { pendingReject = req },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, PortalColors.Rose),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = PortalColors.Rose, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Reject", color = PortalColors.Rose, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { pendingApprove = req },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.Emerald, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Approve", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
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

    pendingApprove?.let { item ->
        ApprovalConfirmModal(
            item = item,
            isBn = isBn,
            onConfirm = { onApprove(item); pendingApprove = null },
            onDismiss = { pendingApprove = null }
        )
    }
    pendingReject?.let { item ->
        RejectConfirmModal(
            item = item,
            isBn = isBn,
            onConfirm = { onReject(item); pendingReject = null },
            onDismiss = { pendingReject = null }
        )
    }
    detailItem?.let { item ->
        AlertDialog(
            onDismissRequest = { detailItem = null },
            containerColor = PortalColors.SurfaceWhite,
            titleContentColor = PortalColors.DeepNavy,
            textContentColor = PortalColors.TextPrimary,
            shape = RoundedCornerShape(18.dp),
            title = { Text("Request Details • ${item.id}", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    DetailPair("Type", item.tab.labelEn)
                    DetailPair("User", "${item.userName} (${item.userId})")
                    DetailPair("Reseller", item.resellerName)
                    DetailPair("Amount", formatTaka(item.amount))
                    DetailPair("Method", item.method)
                    if (item.accountNumber.isNotBlank()) DetailPair("Account", item.accountNumber)
                    if (item.transactionId.isNotBlank()) DetailPair("TrxID", item.transactionId)
                    DetailPair("Date", item.requestDate)
                    DetailPair("Status", item.status)
                    if (item.detailNote.isNotBlank()) {
                        HorizontalDivider(color = PortalColors.BorderLight)
                        Text(item.detailNote, color = PortalColors.TextSecondary, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { detailItem = null }, colors = ButtonDefaults.buttonColors(containerColor = PortalColors.DeepNavy, contentColor = Color.White), modifier = Modifier.height(48.dp)) {
                    Text("Close")
                }
            }
        )
    }
}

@Composable
fun AdminResellerApplicationsPage(
    isBn: Boolean,
    applications: List<ResellerApplication>,
    onProcessApplication: (ResellerApplication, Boolean) -> Unit
) {
    var filter by remember { mutableStateOf("Pending") }
    var search by remember { mutableStateOf("") }
    var confirmAction by remember { mutableStateOf<Pair<ResellerApplication, Boolean>?>(null) }

    val filtered = remember(applications, filter, search) {
        applications.filter { app ->
            val stMatch = when (filter) {
                "Pending" -> app.parsedStatus == RequestStatus.PENDING
                "Approved" -> app.parsedStatus == RequestStatus.APPROVED
                "Rejected" -> app.parsedStatus == RequestStatus.REJECTED
                else -> true
            }
            val qMatch = search.isBlank() ||
                app.userName.contains(search, true) ||
                app.phoneNumber.contains(search, true) ||
                app.userId.contains(search, true) ||
                app.email.contains(search, true)
            stMatch && qMatch
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            PortalFilterRow(
                options = listOf("Pending", "Approved", "Rejected", "All"),
                selected = filter,
                onSelect = { filter = it }
            )
        }
        item {
            PortalSearchField(
                query = search,
                onQueryChange = { search = it },
                placeholder = "Search applicant name, phone or User ID..."
            )
        }
        if (filtered.isEmpty()) {
            item {
                PortalCard {
                    Text(
                        text = if (isBn) "কোনো রিসেলার আবেদন পাওয়া যায়নি।" else "No reseller applications found in this category.",
                        color = PortalColors.TextMuted,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            }
        } else {
            items(filtered, key = { it.id.ifBlank { "${it.userId}_${it.createdAt?.seconds ?: 0L}" } }) { app ->
                val statusLabel = app.parsedStatus.name.lowercase().replaceFirstChar { it.uppercase() }
                PortalCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(app.userName.ifBlank { "Applicant" }, color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Text("Phone: ${app.phoneNumber}", color = PortalColors.RoyalBlue, fontFamily = JetBrainsMonoFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                            Text("UID: ${app.currentUserId.take(16)}${if (app.currentUserId.length > 16) "..." else ""}", color = PortalColors.TextSecondary, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp)
                            if (app.email.isNotBlank()) {
                                Text("Email: ${app.email}", color = PortalColors.TextMuted, fontSize = 11.sp)
                            }
                            if (app.note.isNotBlank()) {
                                Text("Note: ${app.note}", color = PortalColors.TextSecondary, fontSize = 11.5.sp)
                            }
                            Text(formatTimestamp(app.createdAt), color = PortalColors.TextMuted, fontSize = 10.sp)
                        }
                        StatusPill(statusLabel)
                    }
                    if (app.parsedStatus == RequestStatus.PENDING) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { confirmAction = app to false },
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, PortalColors.Rose),
                                modifier = Modifier.weight(1f).height(48.dp)
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = null, tint = PortalColors.Rose, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isBn) "বাতিল" else "Reject", color = PortalColors.Rose, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = { confirmAction = app to true },
                                shape = RoundedCornerShape(8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.Emerald, contentColor = Color.White),
                                modifier = Modifier.weight(1f).height(48.dp).testTag("admin_approve_reseller_app_${app.userId.takeLast(6)}")
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isBn) "অনুমোদন" else "Approve", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    confirmAction?.let { (app, approve) ->
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            containerColor = PortalColors.SurfaceWhite,
            titleContentColor = PortalColors.DeepNavy,
            textContentColor = PortalColors.TextPrimary,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = if (approve) "Approve Reseller Application?" else "Reject Application?",
                    color = if (approve) PortalColors.Emerald else PortalColors.Rose,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = if (approve) {
                        "${app.userName} will be promoted to RESELLER immediately and receive a unique 6-digit referral code & Login ID."
                    } else {
                        "Reject reseller application from ${app.userName} (${app.phoneNumber})?"
                    },
                    color = PortalColors.TextSecondary,
                    fontSize = 13.sp
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onProcessApplication(app, approve)
                        confirmAction = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (approve) PortalColors.Emerald else PortalColors.Rose,
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(if (approve) "Confirm Approve" else "Confirm Reject", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }, modifier = Modifier.height(48.dp)) {
                    Text("Cancel", color = PortalColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun MiniStatTile(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(PortalColors.SurfaceMuted)
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Text(label, color = PortalColors.TextMuted, fontSize = 9.5.sp, maxLines = 1)
        Text(
            value,
            color = color,
            fontFamily = JetBrainsMonoFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
