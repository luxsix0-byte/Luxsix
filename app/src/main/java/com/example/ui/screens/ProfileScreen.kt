package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.BetRecord
import com.example.data.DiceSymbol
import com.example.ui.LuxUiState
import com.example.ui.components.DiceSymbolGlyph
import com.example.ui.theme.CardWhiteLight
import com.example.ui.theme.JetBrainsMonoFontFamily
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
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import com.example.data.RequestStatus
import com.example.data.UserRole
import com.example.ui.theme.LuxAmber
import com.example.ui.theme.appBodyFont
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun ProfileScreen(
    state: LuxUiState,
    onSaveProfile: (name: String, mobile: String) -> Unit,
    onSubmitResellerApplication: (name: String, phone: String, note: String) -> Unit = { _, _, _ -> },
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    val strings = state.strings
    val profile = state.profile
    var displayName by remember { mutableStateOf(profile?.displayName ?: "") }
    var mobileNumber by remember { mutableStateOf(profile?.mobileNumber ?: "") }
    var showApplyReseller by remember { mutableStateOf(false) }
    var profileTapCount by remember { mutableIntStateOf(0) }
    var resellerOptionUnlocked by remember { mutableStateOf(false) }

    LaunchedEffect(profile?.displayName, profile?.mobileNumber) {
        if (displayName.isBlank() && !profile?.displayName.isNullOrBlank()) {
            displayName = profile?.displayName ?: ""
        }
        if (mobileNumber.isBlank() && !profile?.mobileNumber.isNullOrBlank()) {
            mobileNumber = profile?.mobileNumber ?: ""
        }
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = null,
                            tint = LuxCyan,
                            modifier = Modifier.size(26.dp)
                        )
                        Text(
                            text = strings.profileTitle,
                            color = LuxTextPrimary,
                            fontFamily = appBodyFont(strings.isBn),
                            fontWeight = FontWeight.Bold,
                            fontSize = 22.sp
                        )
                    }

                    // Ledger Integrity Badge
                    val flagged = profile?.fraudFlag == true
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (flagged) LuxRedDeep else LuxEmerald.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, if (flagged) LuxRed else LuxEmerald)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = if (flagged) Icons.Rounded.Warning else Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = if (flagged) LuxRed else LuxEmerald,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = if (flagged) strings.ledgerFlagged else strings.ledgerSafe,
                                color = if (flagged) LuxRed else LuxEmerald,
                                fontFamily = appBodyFont(strings.isBn),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Identity Card + UID
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = LuxSurface,
                    border = BorderStroke(1.dp, LuxBorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val tapInteraction = remember { MutableInteractionSource() }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(
                                    interactionSource = tapInteraction,
                                    indication = null
                                ) {
                                    if (state.effectiveRole == UserRole.USER && !resellerOptionUnlocked) {
                                        profileTapCount += 1
                                        if (profileTapCount >= 4) {
                                            resellerOptionUnlocked = true
                                            val latestStatus = state.userResellerApplications.firstOrNull()?.parsedStatus
                                            if (latestStatus != RequestStatus.PENDING) {
                                                showApplyReseller = true
                                            }
                                        }
                                    }
                                }
                                .testTag("profile_identity_header")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(52.dp)
                                    .clip(CircleShape)
                                    .background(LuxSurfaceHigh),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = (profile?.displayName?.take(2) ?: "LX").uppercase(),
                                    color = LuxEmerald,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.email ?: "",
                                    color = LuxTextPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                )
                                Text(
                                    text = "UID: ${profile?.userId?.take(12) ?: ""}...",
                                    color = LuxTextSecondary,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        OutlinedTextField(
                            value = displayName,
                            onValueChange = { displayName = it },
                            label = { Text(strings.displayNameLabel, fontFamily = appBodyFont(strings.isBn)) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("profile_name_input")
                        )

                        OutlinedTextField(
                            value = mobileNumber,
                            onValueChange = { mobileNumber = it.filter { ch -> ch.isDigit() || ch == '+' } },
                            label = { Text(strings.mobileNumberLabel, fontFamily = appBodyFont(strings.isBn)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("profile_mobile_input")
                        )

                        Button(
                            onClick = { onSaveProfile(displayName, mobileNumber) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LuxEmerald, contentColor = LuxObsidian),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("save_profile_button")
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.saveProfile,
                                fontFamily = appBodyFont(strings.isBn),
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    }
                }

                // Instant Language Switch
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onToggleLanguage)
                        .testTag("profile_language_toggle"),
                    shape = RoundedCornerShape(14.dp),
                    color = LuxSurface,
                    border = BorderStroke(1.dp, LuxBorderSubtle)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.Translate, contentDescription = null, tint = LuxCyan)
                            Text(
                                text = strings.languageSetting,
                                color = LuxTextPrimary,
                                fontFamily = appBodyFont(strings.isBn),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = LuxCyan.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = if (strings.isBn) "বাংলা (Active)" else "English (Active)",
                                color = LuxCyan,
                                fontFamily = appBodyFont(strings.isBn),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // Apply for Reseller Card (hidden until the user taps their profile header 4 times)
                if (state.effectiveRole == UserRole.USER && resellerOptionUnlocked) {
                    val latestApp = state.userResellerApplications.firstOrNull()
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable(enabled = latestApp?.parsedStatus != RequestStatus.PENDING) {
                                showApplyReseller = true
                            }
                            .testTag("profile_apply_reseller_button"),
                        shape = RoundedCornerShape(14.dp),
                        color = LuxAmber.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, LuxAmber.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = LuxAmber)
                                Column {
                                    Text(
                                        text = if (strings.isBn) "রিসেলার হওয়ার আবেদন" else "Apply for Reseller",
                                        color = LuxAmber,
                                        fontFamily = appBodyFont(strings.isBn),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = when (latestApp?.parsedStatus) {
                                            RequestStatus.PENDING -> if (strings.isBn) "আপনার আবেদন যাচাই করা হচ্ছে..." else "Application pending Admin review"
                                            RequestStatus.APPROVED -> if (strings.isBn) "অনুমোদিত!" else "Approved!"
                                            RequestStatus.REJECTED -> if (strings.isBn) "বাতিল হয়েছে — আবার আবেদন করুন" else "Rejected — tap to apply again"
                                            null -> if (strings.isBn) "রিসেলার অ্যাকাউন্ট পেতে আবেদন করুন" else "Tap to submit your reseller request"
                                        },
                                        color = LuxTextSecondary,
                                        fontFamily = appBodyFont(strings.isBn),
                                        fontSize = 11.5.sp
                                    )
                                }
                            }
                            if (latestApp != null) {
                                val badgeColor = when (latestApp.parsedStatus) {
                                    RequestStatus.PENDING -> LuxAmber
                                    RequestStatus.APPROVED -> LuxEmerald
                                    RequestStatus.REJECTED -> LuxRed
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = badgeColor.copy(alpha = 0.18f),
                                    border = BorderStroke(1.dp, badgeColor)
                                ) {
                                    Text(
                                        text = latestApp.parsedStatus.name,
                                        color = badgeColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Stats Grid
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = strings.statsBets,
                        value = "${profile?.totalBetsPlaced ?: 0}",
                        accent = LuxCyan,
                        isBn = strings.isBn,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = strings.statsWins,
                        value = "৳${"%.0f".format(profile?.totalWinnings ?: 0.0)}",
                        accent = LuxEmerald,
                        isBn = strings.isBn,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = strings.statsDeposits,
                        value = "৳${"%.0f".format(profile?.totalDeposited ?: 0.0)}",
                        accent = LuxEmerald,
                        isBn = strings.isBn,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = strings.statsWithdraws,
                        value = "৳${"%.0f".format(profile?.totalWithdrawn ?: 0.0)}",
                        accent = LuxRed,
                        isBn = strings.isBn,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Sign Out
                OutlinedButton(
                    onClick = onSignOut,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, LuxRed),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = LuxRed),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("sign_out_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.signOut,
                        fontFamily = appBodyFont(strings.isBn),
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = strings.betHistoryTitle,
                    color = LuxTextPrimary,
                    fontFamily = appBodyFont(strings.isBn),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        if (state.userBets.isEmpty()) {
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
                    shape = RoundedCornerShape(14.dp),
                    color = LuxSurface
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.Casino, contentDescription = null, tint = LuxTextSecondary, modifier = Modifier.size(32.dp))
                        Text(
                            text = strings.noBetsYet,
                            color = LuxTextSecondary,
                            fontFamily = appBodyFont(strings.isBn),
                            fontSize = 13.sp
                        )
                    }
                }
            }
        } else {
            items(state.userBets, key = { it.id }) { bet ->
                BetHistoryCard(bet = bet, isBn = strings.isBn)
            }
        }

        item { Spacer(modifier = Modifier.height(18.dp)) }
    }

    if (showApplyReseller) {
        ApplyResellerDialog(
            state = state,
            onDismiss = { showApplyReseller = false },
            onSubmit = { name, phone, note ->
                onSubmitResellerApplication(name, phone, note)
                showApplyReseller = false
            }
        )
    }
}

@Composable
fun ApplyResellerDialog(
    state: LuxUiState,
    onDismiss: () -> Unit,
    onSubmit: (name: String, phone: String, note: String) -> Unit
) {
    val isBn = state.strings.isBn
    val profile = state.profile
    var name by remember { mutableStateOf(profile?.displayName.orEmpty()) }
    var phone by remember { mutableStateOf(profile?.mobileNumber.orEmpty()) }
    var note by remember { mutableStateOf("") }
    var err by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LuxAmber,
        unfocusedBorderColor = LuxBorderSubtle,
        focusedTextColor = LuxTextPrimary,
        unfocusedTextColor = LuxTextPrimary,
        focusedLabelColor = LuxAmber,
        unfocusedLabelColor = LuxTextSecondary,
        cursorColor = LuxAmber
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = LuxSurface,
        titleContentColor = LuxAmber,
        textContentColor = LuxTextPrimary,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = LuxAmber)
                Text(
                    text = if (isBn) "রিসেলার আবেদন ফর্ম" else "Apply for Reseller",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = profile?.userId.orEmpty(),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(if (isBn) "আপনার ইউজার আইডি" else "Current User ID") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it; err = null },
                    label = { Text(if (isBn) "নাম *" else "Full Name *") },
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("apply_reseller_name_input")
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15); err = null },
                    label = { Text(if (isBn) "ফোন নম্বর *" else "Phone Number *") },
                    placeholder = { Text("01XXXXXXXXX") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("apply_reseller_phone_input")
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(300) },
                    label = { Text(if (isBn) "সংক্ষিপ্ত নোট (ঐচ্ছিক)" else "Short Note (Optional)") },
                    minLines = 2,
                    maxLines = 3,
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth().testTag("apply_reseller_note_input")
                )
                if (err != null) {
                    Text(err!!, color = LuxRed, fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    when {
                        name.trim().length < 2 -> err = if (isBn) "আপনার নাম দিন।" else "Enter your full name."
                        phone.filter { it.isDigit() }.length < 10 -> err = if (isBn) "সঠিক ফোন নম্বর দিন।" else "Enter a valid phone number."
                        else -> onSubmit(name.trim(), phone.trim(), note.trim())
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = LuxAmber, contentColor = LuxObsidian),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.height(48.dp).testTag("apply_reseller_submit_button")
            ) {
                Text(if (isBn) "আবেদন পাঠান" else "Submit", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.height(48.dp)) {
                Text(if (isBn) "বাতিল" else "Cancel", color = LuxTextSecondary)
            }
        }
    )
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    isBn: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = LuxSurface,
        border = BorderStroke(1.dp, LuxBorderSubtle)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                color = LuxTextSecondary,
                fontFamily = appBodyFont(isBn),
                fontSize = 12.sp
            )
            Text(
                text = value,
                color = accent,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 17.sp
            )
        }
    }
}

@Composable
private fun BetHistoryCard(bet: BetRecord, isBn: Boolean) {
    val isWin = bet.outcome == "WIN"
    val fmt = remember { SimpleDateFormat("dd MMM, HH:mm", Locale.US) }

    Surface(
        modifier = Modifier.fillMaxWidth().widthIn(max = 560.dp),
        shape = RoundedCornerShape(14.dp),
        color = LuxSurface,
        border = BorderStroke(1.dp, if (isWin) LuxEmerald.copy(alpha = 0.5f) else LuxBorderSubtle)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bet.roundId,
                    color = LuxTextPrimary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text(
                    text = if (isWin) "+৳${"%.0f".format(bet.payout)} (×${bet.matchedCount})" else "-৳${"%.0f".format(bet.totalStake)}",
                    color = if (isWin) LuxEmerald else LuxRed,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    bet.rolledDice.forEach { id ->
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(CardWhiteLight),
                            contentAlignment = Alignment.Center
                        ) {
                            DiceSymbolGlyph(symbol = DiceSymbol.fromId(id.toInt()), size = 16.dp)
                        }
                    }
                }
                bet.createdAt?.toDate()?.let { d ->
                    Text(
                        text = fmt.format(d),
                        color = LuxTextSecondary,
                        fontSize = 10.sp
                    )
                }
            }
        }
    }
}
