package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PersonSearch
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Storefront
import com.example.data.BalanceTransfer
import com.example.data.PaymentMethod
import com.example.data.ReceiverType
import com.example.data.RequestStatus
import com.example.data.WalletRequest
import com.example.data.WalletRequestType
import com.example.ui.LuxUiState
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
import com.example.ui.theme.LuxTextPrimary
import com.example.ui.theme.LuxTextSecondary
import com.example.ui.theme.NagadOrange
import com.example.ui.theme.appBodyFont
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

private enum class WalletTabMode {
    DEPOSIT,
    WITHDRAW,
    SEND
}

@Composable
fun WalletScreen(
    state: LuxUiState,
    onSubmitRequest: (
        type: WalletRequestType,
        method: PaymentMethod,
        accountNumber: String,
        transactionId: String,
        amountRaw: String,
        receiverType: ReceiverType,
        resellerCodeOverride: String
    ) -> Unit,
    onLookupRecipient: (String) -> Unit = {},
    onClearRecipientLookup: () -> Unit = {},
    onSendTransfer: (recipientShortId: String, amountRaw: String, note: String) -> Unit = { _, _, _ -> },
    onCopyNotice: (String) -> Unit
) {
    val strings = state.strings
    val context = LocalContext.current
    val hasAssignedReseller = !state.profile?.assignedResellerId.isNullOrBlank()
    var walletMode by remember { mutableStateOf(WalletTabMode.DEPOSIT) }
    val reqType = if (walletMode == WalletTabMode.WITHDRAW) WalletRequestType.WITHDRAW else WalletRequestType.DEPOSIT
    var method by remember { mutableStateOf(PaymentMethod.BKASH) }
    var receiverType by remember {
        mutableStateOf(ReceiverType.RESELLER)
    }
    var resellerCodeOverride by remember { mutableStateOf("") }
    var accountNumber by remember { mutableStateOf(state.profile?.mobileNumber ?: "") }
    var trxId by remember { mutableStateOf("") }
    var amountRaw by remember { mutableStateOf("") }
    var sendRecipientId by remember { mutableStateOf("") }
    var sendAmountRaw by remember { mutableStateOf("") }
    var sendNote by remember { mutableStateOf("") }

    val nf = remember {
        NumberFormat.getNumberInstance(Locale.US).apply {
            minimumFractionDigits = 2
            maximumFractionDigits = 2
        }
    }
    val resellerPub = state.assignedResellerPublic
    val merchantNumber = if (receiverType == ReceiverType.RESELLER) {
        if (method == PaymentMethod.BKASH) {
            resellerPub?.bkashNumber?.takeIf { it.isNotBlank() }
                ?: state.assignedReseller?.bkashNumber?.takeIf { it.isNotBlank() }
                ?: state.platformConfig.defaultBkashNumber
        } else {
            resellerPub?.nagadNumber?.takeIf { it.isNotBlank() }
                ?: state.assignedReseller?.nagadNumber?.takeIf { it.isNotBlank() }
                ?: state.platformConfig.defaultNagadNumber
        }
    } else {
        if (method == PaymentMethod.BKASH) state.platformConfig.defaultBkashNumber
        else state.platformConfig.defaultNagadNumber
    }
    val merchantOwnerLabel = if (receiverType == ReceiverType.RESELLER && resellerPub != null) {
        resellerPub.displayName.ifBlank { "Assigned Reseller" }
    } else if (receiverType == ReceiverType.RESELLER && hasAssignedReseller) {
        "Assigned Reseller"
    } else {
        "Admin Official"
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LuxCyan,
        unfocusedBorderColor = LuxBorderSubtle,
        focusedTextColor = LuxTextPrimary,
        unfocusedTextColor = LuxTextPrimary,
        focusedLabelColor = LuxCyan,
        unfocusedLabelColor = LuxTextSecondary,
        cursorColor = LuxEmerald
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(6.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = null,
                        tint = LuxEmerald,
                        modifier = Modifier.size(26.dp)
                    )
                    Text(
                        text = strings.walletTitle,
                        color = LuxTextPrimary,
                        fontFamily = appBodyFont(strings.isBn),
                        fontWeight = FontWeight.Bold,
                        fontSize = 22.sp
                    )
                }

                // Balance Hero Card
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0E262E), LuxSurfaceHigh, Color(0xFF1A1732))
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.currentBalance,
                            color = LuxTextSecondary,
                            fontFamily = appBodyFont(strings.isBn),
                            fontSize = 13.sp
                        )
                        Text(
                            text = "৳ ${nf.format(state.profile?.balance ?: 0.0)}",
                            color = LuxEmerald,
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp
                        )
                    }
                }

                // Deposit / Withdraw / Send Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LuxSurface)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val tabs = listOf(
                        Triple(WalletTabMode.DEPOSIT, strings.depositTab, Icons.Rounded.ArrowDownward),
                        Triple(WalletTabMode.WITHDRAW, strings.withdrawTab, Icons.Rounded.ArrowUpward),
                        Triple(WalletTabMode.SEND, if (strings.isBn) "পাঠান" else "Send", Icons.Rounded.Send)
                    )
                    tabs.forEach { (mode, label, icon) ->
                        val active = walletMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { walletMode = mode }
                                .testTag("wallet_type_${mode.name.lowercase()}"),
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) (if (mode == WalletTabMode.SEND) LuxCyan else LuxEmerald) else Color.Transparent
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    tint = if (active) LuxObsidian else LuxTextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = label,
                                    color = if (active) LuxObsidian else LuxTextSecondary,
                                    fontFamily = appBodyFont(strings.isBn),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                if (walletMode == WalletTabMode.SEND) {
                    val myShortId = state.profile?.shortId.orEmpty()
                    // Shareable User ID Card
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LuxSurface,
                        border = BorderStroke(1.dp, LuxCyan.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = if (strings.isBn) "আপনার ইউজার আইডি (অন্যদের দিন)" else "Your User ID (Share to Receive)",
                                    color = LuxTextSecondary,
                                    fontFamily = appBodyFont(strings.isBn),
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = myShortId.ifBlank { "—" },
                                    color = LuxCyan,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (myShortId.isNotBlank()) {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("LUX User ID", myShortId))
                                        onCopyNotice("${strings.copiedMsg}: $myShortId")
                                    }
                                },
                                modifier = Modifier.testTag("copy_my_user_id_button")
                            ) {
                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy User ID", tint = LuxCyan)
                            }
                        }
                    }

                    // P2P Transfer Form
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = LuxSurface,
                        border = BorderStroke(1.dp, LuxBorderSubtle)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = sendRecipientId,
                                    onValueChange = { raw ->
                                        sendRecipientId = raw.uppercase().filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(16)
                                        onClearRecipientLookup()
                                    },
                                    label = {
                                        Text(
                                            text = if (strings.isBn) "প্রাপকের ইউজার আইডি" else "Recipient User ID",
                                            fontFamily = appBodyFont(strings.isBn)
                                        )
                                    },
                                    placeholder = { Text("e.g. A1B2C3", fontFamily = JetBrainsMonoFontFamily) },
                                    singleLine = true,
                                    colors = fieldColors,
                                    modifier = Modifier.weight(1f).testTag("transfer_recipient_input")
                                )
                                Button(
                                    onClick = { onLookupRecipient(sendRecipientId) },
                                    enabled = sendRecipientId.length >= 4 && !state.isLookingUpRecipient,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = LuxCyan, contentColor = LuxObsidian),
                                    modifier = Modifier.height(52.dp).testTag("transfer_find_user_button")
                                ) {
                                    Icon(Icons.Rounded.PersonSearch, contentDescription = "Find User", modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(if (strings.isBn) "খুঁজুন" else "Find", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }

                            state.transferRecipientName?.let { rName ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = LuxEmerald.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, LuxEmerald.copy(alpha = 0.5f))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = LuxEmerald, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = "${if (strings.isBn) "প্রাপক:" else "Recipient:"} $rName (${state.transferRecipientShortId.orEmpty()})",
                                            color = LuxEmerald,
                                            fontFamily = appBodyFont(strings.isBn),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                    }
                                }
                            }
                            state.transferRecipientError?.let { err ->
                                Text(err, color = LuxRed, fontFamily = appBodyFont(strings.isBn), fontSize = 12.sp)
                            }

                            OutlinedTextField(
                                value = sendAmountRaw,
                                onValueChange = { sendAmountRaw = it.filter { ch -> ch.isDigit() || ch == '.' } },
                                label = { Text(strings.amountLabel, fontFamily = appBodyFont(strings.isBn)) },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth().testTag("transfer_amount_input")
                            )

                            OutlinedTextField(
                                value = sendNote,
                                onValueChange = { sendNote = it.take(120) },
                                label = {
                                    Text(
                                        text = if (strings.isBn) "নোট (ঐচ্ছিক)" else "Note (Optional)",
                                        fontFamily = appBodyFont(strings.isBn)
                                    )
                                },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth().testTag("transfer_note_input")
                            )

                            val enteredSendAmount = sendAmountRaw.toDoubleOrNull() ?: 0.0
                            val senderBalance = state.profile?.balance ?: 0.0
                            val sendInsufficient = enteredSendAmount > senderBalance + 0.001

                            if (sendInsufficient) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = LuxRed.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, LuxRed.copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = if (strings.isBn) {
                                                "পর্যাপ্ত ব্যালেন্স নেই — ডিপোজিট করুন"
                                            } else {
                                                "Insufficient balance — Deposit first"
                                            },
                                            color = LuxRed,
                                            fontFamily = appBodyFont(strings.isBn),
                                            fontWeight = FontWeight.SemiBold,
                                            fontSize = 12.sp,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Surface(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable { walletMode = WalletTabMode.DEPOSIT }
                                                .testTag("transfer_go_deposit_button"),
                                            shape = RoundedCornerShape(8.dp),
                                            color = LuxEmerald
                                        ) {
                                            Text(
                                                text = if (strings.isBn) "ডিপোজিট" else "Deposit",
                                                color = LuxObsidian,
                                                fontFamily = appBodyFont(strings.isBn),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 11.5.sp,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    if (sendInsufficient) {
                                        onCopyNotice(
                                            if (strings.isBn) "পর্যাপ্ত ব্যালেন্স নেই — অনুগ্রহ করে আগে ডিপোজিট করুন।"
                                            else "Insufficient balance — please Deposit first."
                                        )
                                        walletMode = WalletTabMode.DEPOSIT
                                    } else {
                                        onSendTransfer(sendRecipientId, sendAmountRaw, sendNote)
                                        sendAmountRaw = ""
                                        sendNote = ""
                                    }
                                },
                                enabled = !state.isSendingTransfer && sendRecipientId.length >= 4 && sendAmountRaw.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = LuxCyan, contentColor = LuxObsidian),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("transfer_send_button")
                            ) {
                                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (state.isSendingTransfer) {
                                        if (strings.isBn) "পাঠানো হচ্ছে..." else "Sending..."
                                    } else {
                                        if (strings.isBn) "টাকা পাঠান" else "Send Balance"
                                    },
                                    fontFamily = appBodyFont(strings.isBn),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = if (strings.isBn) "ট্রান্সফার হিস্ট্রি" else "Transfer History",
                        color = LuxTextPrimary,
                        fontFamily = appBodyFont(strings.isBn),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                } else {

                // bKash & Nagad Only Selector
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf(
                        Triple(PaymentMethod.BKASH, "bKash", BkashPink),
                        Triple(PaymentMethod.NAGAD, "Nagad", NagadOrange)
                    ).forEach { (m, label, brand) ->
                        val active = method == m
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(54.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { method = m }
                                .testTag("wallet_method_${m.name.lowercase()}"),
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) brand.copy(alpha = 0.2f) else LuxSurface,
                            border = BorderStroke(if (active) 2.dp else 1.dp, if (active) brand else LuxBorderSubtle)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    color = if (active) Color.White else brand,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp
                                )
                            }
                        }
                    }
                }

                // Receiver Type: Reseller Only
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (strings.isBn) "রিসিভার টাইপ" else "Receiver Type",
                        color = LuxTextSecondary,
                        fontFamily = appBodyFont(strings.isBn),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 12.sp
                    )
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("wallet_receiver_reseller"),
                        shape = RoundedCornerShape(12.dp),
                        color = LuxAmber.copy(alpha = 0.2f),
                        border = BorderStroke(2.dp, LuxAmber)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = LuxAmber,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (strings.isBn) "রিসেলার" else "Reseller",
                                color = LuxAmber,
                                fontFamily = appBodyFont(strings.isBn),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.5.sp
                            )
                        }
                    }
                    if (!hasAssignedReseller) {
                        OutlinedTextField(
                            value = resellerCodeOverride,
                            onValueChange = { resellerCodeOverride = it.filter { ch -> ch.isDigit() }.take(6) },
                            label = {
                                Text(
                                    text = if (strings.isBn) "রিসেলারের ৬-অঙ্কের কোড (ঐচ্ছিক)" else "Reseller 6-Digit Code (Optional)",
                                    fontFamily = appBodyFont(strings.isBn)
                                )
                            },
                            placeholder = { Text("000000", fontFamily = JetBrainsMonoFontFamily) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("wallet_reseller_code_input")
                        )
                    }
                }

                // Official Merchant Number Card (for Deposit)
                if (reqType == WalletRequestType.DEPOSIT) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LuxSurface,
                        border = BorderStroke(1.dp, if (method == PaymentMethod.BKASH) BkashPink else NagadOrange)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(
                                    text = "${if (method == PaymentMethod.BKASH) "bKash" else "Nagad"} ${strings.officialNumber} • $merchantOwnerLabel",
                                    color = LuxTextSecondary,
                                    fontFamily = appBodyFont(strings.isBn),
                                    fontSize = 11.sp
                                )
                                Text(
                                    text = merchantNumber,
                                    color = LuxTextPrimary,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 17.sp
                                )
                            }
                            IconButton(
                                onClick = {
                                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    cm.setPrimaryClip(ClipData.newPlainText("LUX Payment Number", merchantNumber))
                                    onCopyNotice("${strings.copiedMsg}: $merchantNumber")
                                },
                                modifier = Modifier.testTag("copy_merchant_number_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ContentCopy,
                                    contentDescription = "Copy",
                                    tint = LuxCyan
                                )
                            }
                        }
                    }
                }

                // Assigned Reseller Live Number Card (always visible if assigned to a reseller)
                if (hasAssignedReseller && resellerPub != null && (resellerPub.bkashNumber.isNotBlank() || resellerPub.nagadNumber.isNotBlank())) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = LuxAmber.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, LuxAmber.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = if (strings.isBn) {
                                    "আপনার রিসেলার: ${resellerPub.displayName}"
                                } else {
                                    "Your Reseller: ${resellerPub.displayName}"
                                },
                                color = LuxAmber,
                                fontFamily = appBodyFont(strings.isBn),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                            Text(
                                text = "bKash: ${resellerPub.bkashNumber.ifBlank { "—" }}   •   Nagad: ${resellerPub.nagadNumber.ifBlank { "—" }}",
                                color = LuxTextPrimary,
                                fontFamily = JetBrainsMonoFontFamily,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                // Active Deposit Bonus Offers
                val activeOffers = state.bonusOffers.filter { it.active }
                if (reqType == WalletRequestType.DEPOSIT && activeOffers.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (strings.isBn) "সক্রিয় ডিপোজিট বোনাস অফার" else "Active Deposit Bonus Offers",
                            color = LuxAmber,
                            fontFamily = appBodyFont(strings.isBn),
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                        activeOffers.forEach { offer ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = LuxEmerald.copy(alpha = 0.1f),
                                border = BorderStroke(1.dp, LuxEmerald.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CardGiftcard,
                                        contentDescription = null,
                                        tint = LuxAmber,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = offer.title,
                                            color = LuxTextPrimary,
                                            fontFamily = appBodyFont(strings.isBn),
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.5.sp
                                        )
                                        Text(
                                            text = "Deposit ৳${"%.0f".format(offer.minDepositAmount)} → Get +৳${"%.0f".format(offer.bonusAmount)} (${if (offer.isAuto) "Auto" else "Manual"})",
                                            color = LuxEmerald,
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontSize = 11.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Form
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = LuxSurface,
                    border = BorderStroke(1.dp, LuxBorderSubtle)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OutlinedTextField(
                            value = amountRaw,
                            onValueChange = { amountRaw = it.filter { ch -> ch.isDigit() || ch == '.' } },
                            label = { Text(strings.amountLabel, fontFamily = appBodyFont(strings.isBn)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("wallet_amount_input")
                        )

                        OutlinedTextField(
                            value = accountNumber,
                            onValueChange = { accountNumber = it.filter { ch -> ch.isDigit() || ch == '+' } },
                            label = {
                                Text(
                                    text = if (strings.isBn) "সেন্ডার নম্বর / অ্যাকাউন্ট নম্বর" else "Sender Number / Account Number",
                                    fontFamily = appBodyFont(strings.isBn)
                                )
                            },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("wallet_account_input")
                        )

                        if (reqType == WalletRequestType.DEPOSIT) {
                            OutlinedTextField(
                                value = trxId,
                                onValueChange = { trxId = it },
                                label = {
                                    Text(
                                        text = if (strings.isBn) "পিন নম্বর / TrxID" else "PIN Number / TrxID",
                                        fontFamily = appBodyFont(strings.isBn)
                                    )
                                },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth().testTag("wallet_trx_input")
                            )
                        }

                        Button(
                            onClick = {
                                onSubmitRequest(
                                    reqType,
                                    method,
                                    accountNumber,
                                    trxId,
                                    amountRaw,
                                    receiverType,
                                    resellerCodeOverride
                                )
                                amountRaw = ""
                                trxId = ""
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (method == PaymentMethod.BKASH) BkashPink else NagadOrange,
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("wallet_submit_button")
                        ) {
                            Text(
                                text = strings.submitRequest,
                                fontFamily = appBodyFont(strings.isBn),
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }

                // Transaction History Heading
                Text(
                    text = strings.recentTransactions,
                    color = LuxTextPrimary,
                    fontFamily = appBodyFont(strings.isBn),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
                } // end else (Deposit/Withdraw)
            }
        }

        if (walletMode == WalletTabMode.SEND) {
            if (state.userTransfers.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                        shape = RoundedCornerShape(16.dp),
                        color = LuxSurface
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Rounded.Send, contentDescription = null, tint = LuxTextSecondary, modifier = Modifier.size(28.dp))
                            Text(
                                text = if (strings.isBn) "এখনও কোনো ট্রান্সফার নেই।" else "No transfers yet.",
                                color = LuxTextSecondary,
                                fontFamily = appBodyFont(strings.isBn),
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            } else {
                val myUid = state.profile?.userId.orEmpty()
                items(state.userTransfers, key = { "tx_${it.id}" }) { tx ->
                    BalanceTransferRow(transfer = tx, currentUserId = myUid, isBn = strings.isBn)
                }
            }
        } else if (state.userWalletRequests.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = LuxSurface
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.HourglassTop,
                            contentDescription = null,
                            tint = LuxTextSecondary,
                            modifier = Modifier.size(32.dp)
                        )
                        Text(
                            text = strings.noTransactions,
                            color = LuxTextSecondary,
                            fontFamily = appBodyFont(strings.isBn),
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(state.userWalletRequests, key = { it.id }) { req ->
                WalletRequestRow(
                    request = req,
                    isBn = strings.isBn,
                    depositLabel = strings.depositLabel,
                    withdrawLabel = strings.withdrawLabel,
                    statusPending = strings.statusPending,
                    statusApproved = strings.statusApproved,
                    statusRejected = strings.statusRejected
                )
            }
        }

        item { Spacer(modifier = Modifier.height(18.dp)) }
    }
}

@Composable
private fun BalanceTransferRow(
    transfer: BalanceTransfer,
    currentUserId: String,
    isBn: Boolean
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }
    val isOutgoing = transfer.senderId == currentUserId
    val accent = if (isOutgoing) LuxAmber else LuxEmerald
    val counterpartName = if (isOutgoing) transfer.recipientName else transfer.senderName
    val counterpartId = if (isOutgoing) transfer.recipientShortId else transfer.senderShortId

    Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
        shape = RoundedCornerShape(14.dp),
        color = LuxSurface,
        border = BorderStroke(1.dp, LuxBorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isOutgoing) {
                        if (isBn) "পাঠানো হয়েছে • $counterpartName" else "Sent to $counterpartName"
                    } else {
                        if (isBn) "পাওয়া গেছে • $counterpartName" else "Received from $counterpartName"
                    },
                    color = LuxTextPrimary,
                    fontFamily = appBodyFont(isBn),
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp
                )
                Text(
                    text = "ID: $counterpartId${if (transfer.note.isNotBlank()) " • ${transfer.note}" else ""}",
                    color = LuxTextSecondary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp
                )
                transfer.createdAt?.toDate()?.let { d ->
                    Text(dateFmt.format(d), color = LuxTextSecondary, fontSize = 10.sp)
                }
            }
            Text(
                text = "${if (isOutgoing) "-" else "+"}৳${"%.0f".format(transfer.amount)}",
                color = accent,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp
            )
        }
    }
}

@Composable
private fun WalletRequestRow(
    request: WalletRequest,
    isBn: Boolean,
    depositLabel: String,
    withdrawLabel: String,
    statusPending: String,
    statusApproved: String,
    statusRejected: String
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }
    val statusColor = when (request.parsedStatus) {
        RequestStatus.APPROVED -> LuxEmerald
        RequestStatus.REJECTED -> LuxRed
        RequestStatus.PENDING -> LuxAmber
    }
    val statusText = when (request.parsedStatus) {
        RequestStatus.APPROVED -> statusApproved
        RequestStatus.REJECTED -> statusRejected
        RequestStatus.PENDING -> statusPending
    }
    val methodColor = if (request.parsedMethod == PaymentMethod.BKASH) BkashPink else NagadOrange

    Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
        shape = RoundedCornerShape(14.dp),
        color = LuxSurface,
        border = BorderStroke(1.dp, LuxBorderSubtle)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp), modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = if (request.parsedType == WalletRequestType.DEPOSIT) depositLabel else withdrawLabel,
                        color = LuxTextPrimary,
                        fontFamily = appBodyFont(isBn),
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = methodColor.copy(alpha = 0.22f)
                    ) {
                        Text(
                            text = if (request.parsedMethod == PaymentMethod.BKASH) "bKash" else "Nagad",
                            color = methodColor,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    val toAdmin = request.parsedReceiverType == ReceiverType.ADMIN
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = (if (toAdmin) LuxCyan else LuxAmber).copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = if (toAdmin) "To: Admin" else "To: Reseller",
                            color = if (toAdmin) LuxCyan else LuxAmber,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${request.accountNumber}${if (request.transactionId.isNotBlank()) " • ${request.transactionId}" else ""}",
                    color = LuxTextSecondary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 11.sp
                )
                request.createdAt?.toDate()?.let { d ->
                    Text(
                        text = dateFmt.format(d),
                        color = LuxTextSecondary,
                        fontSize = 10.sp
                    )
                }
            }

            Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "${if (request.parsedType == WalletRequestType.DEPOSIT) "+" else "-"}৳${"%.0f".format(request.amount)}",
                    color = if (request.parsedType == WalletRequestType.DEPOSIT) LuxEmerald else LuxTextPrimary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )
                if (request.bonusApplied > 0.0) {
                    Text(
                        text = "+৳${"%.0f".format(request.bonusApplied)} bonus",
                        color = LuxAmber,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (request.parsedStatus == RequestStatus.REJECTED) LuxRedDeep else statusColor.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, statusColor)
                ) {
                    Text(
                        text = statusText,
                        color = statusColor,
                        fontFamily = appBodyFont(isBn),
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}
