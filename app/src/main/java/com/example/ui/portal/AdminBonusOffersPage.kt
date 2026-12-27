package com.example.ui.portal

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import com.example.data.BonusOffer
import com.example.data.RequestStatus
import com.example.data.ResellerAccount
import com.example.data.UserRole
import com.example.data.WalletRequest
import com.example.data.WalletRequestType
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SpaceGroteskFontFamily

@Composable
fun AdminBonusOffersPage(
    isBn: Boolean,
    offers: List<BonusOffer>,
    users: List<PortalUserItem>,
    onSaveOffer: (existingId: String?, title: String, description: String, minDepositAmount: Double, bonusAmount: Double, mode: String, active: Boolean) -> Unit,
    onToggleOffer: (BonusOffer, Boolean) -> Unit,
    onDeleteOffer: (String) -> Unit,
    onSendManualBonus: (BonusOffer, String?) -> Unit
) {
    var showForm by remember { mutableStateOf(false) }
    var editingOffer by remember { mutableStateOf<BonusOffer?>(null) }
    var sendingOffer by remember { mutableStateOf<BonusOffer?>(null) }
    var deletingOffer by remember { mutableStateOf<BonusOffer?>(null) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isBn) "বোনাস অফার (${offers.size})" else "Deposit Bonus Offers (${offers.size})",
                        color = PortalColors.DeepNavy,
                        fontFamily = SpaceGroteskFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Text(
                        text = if (isBn) "অটো ডিপোজিট বোনাস বা ম্যানুয়ালি ইউজারকে পাঠান" else "Auto on approval or send manually to user(s)",
                        color = PortalColors.TextMuted,
                        fontSize = 11.sp
                    )
                }
                Button(
                    onClick = { editingOffer = null; showForm = true },
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PortalColors.RoyalBlue, contentColor = Color.White),
                    modifier = Modifier.height(48.dp).testTag("admin_add_bonus_btn")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isBn) "নতুন অফার" else "New Offer", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            }
        }

        if (offers.isEmpty()) {
            item {
                PortalCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.CardGiftcard, contentDescription = null, tint = PortalColors.GoldenDark, modifier = Modifier.size(34.dp))
                        Text(
                            text = if (isBn) "এখনো কোনো বোনাস অফার নেই।" else "No bonus offers created yet.",
                            color = PortalColors.DeepNavy,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp
                        )
                        Text(
                            text = if (isBn) "যেমন: ৳১০০ ডিপোজিটে ৳২০ বোনাস (Auto / Manual)" else "Example: Deposit ৳100 → Get ৳20 bonus (Auto or Manual).",
                            color = PortalColors.TextMuted,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        } else {
            items(offers, key = { it.id.ifBlank { it.title } }) { offer ->
                PortalCard(borderColor = if (offer.active) PortalColors.Emerald.copy(alpha = 0.45f) else PortalColors.BorderLight) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = if (offer.isAuto) PortalColors.BlueSoft else PortalColors.GoldenSoft
                                ) {
                                    Text(
                                        text = if (offer.isAuto) "AUTO" else "MANUAL",
                                        color = if (offer.isAuto) PortalColors.RoyalBlue else PortalColors.GoldenDark,
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = offer.title,
                                    color = PortalColors.DeepNavy,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Deposit ≥ ${formatTaka(offer.minDepositAmount)}  →  Get +${formatTaka(offer.bonusAmount)}",
                                color = PortalColors.Emerald,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            if (offer.description.isNotBlank()) {
                                Text(offer.description, color = PortalColors.TextSecondary, fontSize = 11.5.sp)
                            }
                        }
                        Switch(
                            checked = offer.active,
                            onCheckedChange = { onToggleOffer(offer, it) },
                            colors = SwitchDefaults.colors(checkedTrackColor = PortalColors.Emerald)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Button(
                            onClick = { sendingOffer = offer },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PortalColors.Golden, contentColor = PortalColors.DeepNavy),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(1.3f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (isBn) "বোনাস পাঠান" else "Grant Bonus", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { editingOffer = offer; showForm = true },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PortalColors.RoyalBlue),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.weight(0.9f).height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Edit, contentDescription = null, tint = PortalColors.RoyalBlue, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Edit", color = PortalColors.RoyalBlue, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                        }
                        OutlinedButton(
                            onClick = { deletingOffer = offer },
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, PortalColors.Rose),
                            contentPadding = PaddingValues(horizontal = 8.dp),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete offer", tint = PortalColors.Rose, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }

    if (showForm) {
        BonusOfferFormDialog(
            existing = editingOffer,
            onDismiss = { showForm = false },
            onSave = { title, desc, minDep, bonusAmt, mode, active ->
                onSaveOffer(editingOffer?.id, title, desc, minDep, bonusAmt, mode, active)
                showForm = false
            }
        )
    }

    sendingOffer?.let { offer ->
        ManualBonusSendDialog(
            offer = offer,
            users = users.filter { it.source.parsedRole == UserRole.USER },
            onDismiss = { sendingOffer = null },
            onSend = { targetUid ->
                onSendManualBonus(offer, targetUid)
                sendingOffer = null
            }
        )
    }

    deletingOffer?.let { offer ->
        AlertDialog(
            onDismissRequest = { deletingOffer = null },
            containerColor = PortalColors.SurfaceWhite,
            title = { Text("Delete Bonus Offer?", color = PortalColors.Rose, fontWeight = FontWeight.Bold) },
            text = { Text("Remove \"${offer.title}\"? Users will no longer see it.", color = PortalColors.TextSecondary) },
            confirmButton = {
                Button(
                    onClick = { onDeleteOffer(offer.id); deletingOffer = null },
                    colors = ButtonDefaults.buttonColors(containerColor = PortalColors.Rose, contentColor = Color.White),
                    modifier = Modifier.height(48.dp)
                ) { Text("Delete", fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deletingOffer = null }, modifier = Modifier.height(48.dp)) {
                    Text("Cancel", color = PortalColors.TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun BonusOfferFormDialog(
    existing: BonusOffer?,
    onDismiss: () -> Unit,
    onSave: (title: String, desc: String, minDep: Double, bonusAmt: Double, mode: String, active: Boolean) -> Unit
) {
    var title by remember { mutableStateOf(existing?.title.orEmpty()) }
    var desc by remember { mutableStateOf(existing?.description.orEmpty()) }
    var minDep by remember { mutableStateOf(existing?.minDepositAmount?.toLong()?.toString() ?: "100") }
    var bonusAmt by remember { mutableStateOf(existing?.bonusAmount?.toLong()?.toString() ?: "20") }
    var mode by remember { mutableStateOf(existing?.mode ?: "AUTO") }
    var active by remember { mutableStateOf(existing?.active ?: true) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PortalColors.SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = if (existing == null) "Create Bonus Offer" else "Edit Bonus Offer",
                color = PortalColors.DeepNavy,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; err = null },
                    label = { Text("Offer Title *") },
                    placeholder = { Text("e.g. Deposit ৳100 Get ৳20 Bonus") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = minDep,
                        onValueChange = { minDep = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Min Deposit (৳)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = bonusAmt,
                        onValueChange = { bonusAmt = it.filter { ch -> ch.isDigit() || ch == '.' } },
                        label = { Text("Bonus (৳) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description (Optional)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Mode", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf("AUTO" to "Auto on Deposit", "MANUAL" to "Manual Grant").forEach { (m, label) ->
                        val selected = mode.equals(m, true)
                        Surface(
                            onClick = { mode = m },
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) PortalColors.RoyalBlue else PortalColors.SurfaceMuted,
                            border = BorderStroke(1.dp, if (selected) PortalColors.RoyalBlue else PortalColors.BorderLight),
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(label, color = if (selected) Color.White else PortalColors.TextSecondary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Offer Active", color = PortalColors.DeepNavy, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                    Switch(checked = active, onCheckedChange = { active = it }, colors = SwitchDefaults.colors(checkedTrackColor = PortalColors.Emerald))
                }
                if (err != null) {
                    Text(err!!, color = PortalColors.Rose, fontSize = 11.5.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val m = minDep.toDoubleOrNull() ?: 0.0
                    val b = bonusAmt.toDoubleOrNull() ?: 0.0
                    when {
                        title.isBlank() -> err = "Offer title is required."
                        b <= 0.0 -> err = "Bonus amount must be greater than 0."
                        else -> onSave(title.trim(), desc.trim(), m, b, mode, active)
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.RoyalBlue, contentColor = Color.White),
                modifier = Modifier.height(48.dp)
            ) { Text("Save Offer", fontWeight = FontWeight.Bold) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text("Cancel", color = PortalColors.TextSecondary)
            }
        }
    )
}

@Composable
private fun ManualBonusSendDialog(
    offer: BonusOffer,
    users: List<PortalUserItem>,
    onDismiss: () -> Unit,
    onSend: (targetUserId: String?) -> Unit
) {
    var sendAll by remember { mutableStateOf(true) }
    var selectedUserId by remember { mutableStateOf(users.firstOrNull()?.uid.orEmpty()) }
    var search by remember { mutableStateOf("") }

    val filtered = remember(users, search) {
        users.filter {
            search.isBlank() || it.name.contains(search, true) || it.shortId.contains(search, true) || it.contact.contains(search, true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PortalColors.SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        title = { Text("Send Bonus: +${formatTaka(offer.bonusAmount)}", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(offer.title, color = PortalColors.TextSecondary, fontSize = 12.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(true to "All Users (${users.size})", false to "Single User").forEach { (all, label) ->
                        val active = sendAll == all
                        Surface(
                            onClick = { sendAll = all },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) PortalColors.DeepNavy else PortalColors.SurfaceMuted,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(label, color = if (active) Color.White else PortalColors.TextSecondary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                            }
                        }
                    }
                }
                if (!sendAll) {
                    PortalSearchField(query = search, onQueryChange = { search = it }, placeholder = "Search user...")
                    Column(
                        modifier = Modifier.heightIn(max = 220.dp).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        filtered.forEach { u ->
                            val selected = selectedUserId == u.uid
                            Surface(
                                onClick = { selectedUserId = u.uid },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) PortalColors.BlueSoft else PortalColors.SurfaceMuted,
                                border = BorderStroke(1.dp, if (selected) PortalColors.RoyalBlue else PortalColors.BorderLight),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.name, color = PortalColors.DeepNavy, fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp)
                                        Text("${u.shortId} • ${formatTaka(u.balance)}", color = PortalColors.TextMuted, fontSize = 10.5.sp)
                                    }
                                    if (selected) {
                                        Text("Selected", color = PortalColors.RoyalBlue, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(if (sendAll) null else selectedUserId) },
                enabled = sendAll || selectedUserId.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.Emerald, contentColor = Color.White),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (sendAll) "Send to All" else "Send Bonus", fontWeight = FontWeight.Bold)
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
fun ResellerBalanceTopUpDialog(
    reseller: ResellerLiveItem,
    onDismiss: () -> Unit,
    onApplyDelta: (delta: Double) -> Unit
) {
    var amountRaw by remember { mutableStateOf("1000") }
    var isAdd by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PortalColors.SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AccountBalanceWallet, contentDescription = null, tint = PortalColors.RoyalBlue)
                Text("${reseller.name} • Balance", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DetailPair("Current Balance", formatTaka(reseller.balance))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(true to "+ Add Balance", false to "- Deduct").forEach { (add, label) ->
                        val active = isAdd == add
                        Surface(
                            onClick = { isAdd = add },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) (if (add) PortalColors.Emerald else PortalColors.Rose) else PortalColors.SurfaceMuted,
                            modifier = Modifier.weight(1f).height(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(label, color = if (active) Color.White else PortalColors.TextSecondary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = amountRaw,
                    onValueChange = { amountRaw = it.filter { ch -> ch.isDigit() || ch == '.' }; err = null },
                    label = { Text("Amount (৳)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(500, 1000, 5000, 10000).forEach { preset ->
                        Surface(
                            onClick = { amountRaw = preset.toString(); err = null },
                            shape = RoundedCornerShape(8.dp),
                            color = PortalColors.BlueSoft,
                            modifier = Modifier.weight(1f).height(40.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("৳$preset", color = PortalColors.RoyalBlue, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                if (err != null) Text(err!!, color = PortalColors.Rose, fontSize = 11.5.sp)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amt = amountRaw.toDoubleOrNull()
                    if (amt == null || amt <= 0.0) {
                        err = "Enter a valid amount."
                    } else {
                        onApplyDelta(if (isAdd) amt else -amt)
                        onDismiss()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isAdd) PortalColors.Emerald else PortalColors.Rose,
                    contentColor = Color.White
                ),
                modifier = Modifier.height(48.dp)
            ) {
                Text(if (isAdd) "Add Balance" else "Deduct Balance", fontWeight = FontWeight.Bold)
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
fun ResellerAssignUsersDialog(
    reseller: ResellerLiveItem,
    allUsers: List<PortalUserItem>,
    onAssign: (targetUserId: String, resellerId: String, referralCode: String) -> Unit,
    onDismiss: () -> Unit
) {
    var search by remember { mutableStateOf("") }
    val playerUsers = remember(allUsers, search) {
        allUsers.filter { u ->
            u.source.parsedRole == UserRole.USER && (
                search.isBlank() ||
                    u.name.contains(search, true) ||
                    u.shortId.contains(search, true) ||
                    u.contact.contains(search, true)
                )
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PortalColors.SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Group, contentDescription = null, tint = PortalColors.RoyalBlue)
                Text("Assign Users → ${reseller.name}", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Checked users see ${reseller.name}'s bKash (${reseller.bkashNumber.ifBlank { "—" }}) & Nagad numbers in their Wallet.",
                    color = PortalColors.TextSecondary,
                    fontSize = 11.5.sp
                )
                PortalSearchField(query = search, onQueryChange = { search = it }, placeholder = "Search player...")
                Column(
                    modifier = Modifier.heightIn(max = 300.dp).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (playerUsers.isEmpty()) {
                        Text("No matching players found.", color = PortalColors.TextMuted, fontSize = 12.sp)
                    } else {
                        playerUsers.forEach { u ->
                            val isAssignedHere = u.resellerId == reseller.uid
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable {
                                        if (isAssignedHere) {
                                            onAssign(u.uid, "", "")
                                        } else {
                                            onAssign(u.uid, reseller.uid, reseller.referralCode)
                                        }
                                    },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isAssignedHere) PortalColors.EmeraldSoft else PortalColors.SurfaceMuted,
                                border = BorderStroke(1.dp, if (isAssignedHere) PortalColors.Emerald else PortalColors.BorderLight)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = isAssignedHere,
                                        onCheckedChange = { checked ->
                                            if (checked) onAssign(u.uid, reseller.uid, reseller.referralCode)
                                            else onAssign(u.uid, "", "")
                                        }
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.name, color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                                        Text(
                                            text = "${u.shortId} • Current: ${u.resellerName}",
                                            color = PortalColors.TextMuted,
                                            fontSize = 10.5.sp
                                        )
                                    }
                                    Text(formatTaka(u.balance), color = PortalColors.Emerald, fontFamily = JetBrainsMonoFontFamily, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.DeepNavy, contentColor = Color.White),
                modifier = Modifier.height(48.dp)
            ) { Text("Done", fontWeight = FontWeight.Bold) }
        }
    )
}

@Composable
fun ResellerFinancialLedgerDialog(
    reseller: ResellerLiveItem,
    allRequests: List<WalletRequest>,
    onDismiss: () -> Unit
) {
    val resellerReqs = remember(reseller.uid, allRequests) {
        allRequests.filter { it.resellerId == reseller.uid }
            .sortedByDescending { it.createdAt?.seconds ?: 0L }
    }
    val approvedDep = resellerReqs.filter { it.parsedStatus == RequestStatus.APPROVED && it.parsedType == WalletRequestType.DEPOSIT }
    val approvedWd = resellerReqs.filter { it.parsedStatus == RequestStatus.APPROVED && it.parsedType == WalletRequestType.WITHDRAW }
    val pendingReqs = resellerReqs.filter { it.parsedStatus == RequestStatus.PENDING }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PortalColors.SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.ReceiptLong, contentDescription = null, tint = PortalColors.RoyalBlue)
                Text("${reseller.name} • Ledger", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
        },
        text = {
            Column(
                modifier = Modifier.heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DetailPair("Wallet Balance", formatTaka(reseller.balance))
                DetailPair("Total Deposits (${approvedDep.size})", formatTaka(approvedDep.sumOf { it.amount }))
                DetailPair("Total Withdrawals (${approvedWd.size})", formatTaka(approvedWd.sumOf { it.amount }))
                DetailPair("Pending Requests", "${pendingReqs.size}")
                HorizontalDivider(color = PortalColors.BorderLight)
                Text("User Deposit / Withdraw History", color = PortalColors.DeepNavy, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                if (resellerReqs.isEmpty()) {
                    Text("No user deposit or withdrawal requests routed through this reseller yet.", color = PortalColors.TextMuted, fontSize = 11.5.sp)
                } else {
                    resellerReqs.forEach { req ->
                        val isDep = req.parsedType == WalletRequestType.DEPOSIT
                        val stLabel = req.parsedStatus.name.lowercase().replaceFirstChar { it.uppercase() }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = PortalColors.SurfaceMuted,
                            border = BorderStroke(1.dp, PortalColors.BorderLight),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${req.userName.ifBlank { "Player" }} (${req.userId.takeLast(6).uppercase()})",
                                        color = PortalColors.DeepNavy,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    Text(
                                        text = "${if (isDep) "Deposit" else "Withdraw"} • ${req.method} • ${formatTimestamp(req.createdAt)}",
                                        color = PortalColors.TextMuted,
                                        fontSize = 10.sp
                                    )
                                    if (req.bonusApplied > 0.0) {
                                        Text("+${formatTaka(req.bonusApplied)} bonus", color = PortalColors.GoldenDark, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = "${if (isDep) "+" else "-"}${formatTaka(req.amount)}",
                                        color = if (isDep) PortalColors.Emerald else PortalColors.Orange,
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                    StatusPill(stLabel)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = PortalColors.DeepNavy, contentColor = Color.White),
                modifier = Modifier.height(48.dp)
            ) { Text("Close", fontWeight = FontWeight.Bold) }
        }
    )
}
