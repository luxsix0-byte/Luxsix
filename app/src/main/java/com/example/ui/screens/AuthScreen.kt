package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material.icons.rounded.ConfirmationNumber
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.example.R
import com.example.data.AppLanguage
import com.example.data.DiceSymbol
import com.example.ui.components.DiceSymbolGlyph
import com.example.ui.stringsFor
import com.example.ui.theme.CardWhiteLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuxAmber
import com.example.ui.theme.LuxBorderSubtle
import com.example.ui.theme.LuxCyan
import com.example.ui.theme.LuxEmerald
import com.example.ui.theme.LuxMagenta
import com.example.ui.theme.LuxObsidian
import com.example.ui.theme.LuxPurple
import com.example.ui.theme.LuxRed
import com.example.ui.theme.LuxSurface
import com.example.ui.theme.LuxSurfaceHigh
import com.example.ui.theme.LuxTextPrimary
import com.example.ui.theme.LuxTextSecondary
import com.example.ui.theme.appBodyFont
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

tailrec fun Context?.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val activity = context.findActivity() ?: run {
        onUnauthenticated()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onUnauthenticated()
        return
    }
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            onUnauthenticated()
        }
    }
}

fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val activity = context.findActivity() ?: run {
        onAuthError("Unable to launch Google Sign-In without an Activity context")
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Exception) {
        onAuthError("Google Sign-In configuration missing")
        return
    }
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId).build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val cred = credentialManager.getCredential(activity, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, null)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w("Auth", "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e("Auth", "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed")
        }
    }
}

fun signOutUser(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onComplete: () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                credentialManager.clearCredentialState(ClearCredentialStateRequest())
            } catch (e: Exception) {
                Log.w("Auth", "Failed to clear credential state: ${e.message}")
            } finally {
                Firebase.auth.signOut()
                onComplete()
            }
        }
    }
}

private enum class AuthTab { LOGIN, REGISTER, RESELLER }

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    onReferralCodeSelected: (String) -> Unit = {},
    onResellerCredentialsSelected: (loginId: String, password: String) -> Unit = { _, _ -> },
    onUserRegistrationSelected: (username: String, mobile: String, email: String, password: String) -> Unit = { _, _, _, _ -> },
    onUserLoginSelected: (identifier: String, password: String) -> Unit = { _, _ -> },
    externalError: String? = null,
    autoSignInEnabled: Boolean = true
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // Default language is ALWAYS English
    var language by remember { mutableStateOf(AppLanguage.EN) }
    val strings = stringsFor(language)
    var activeTab by remember { mutableStateOf(if (!autoSignInEnabled) AuthTab.LOGIN else AuthTab.REGISTER) }
    var isLoading by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var hideExternalError by remember(externalError) { mutableStateOf(false) }

    // Register fields (New User)
    var regUsername by remember { mutableStateOf("") }
    var regContact by remember { mutableStateOf("") }
    var regPassword by remember { mutableStateOf("") }
    var regConfirmPassword by remember { mutableStateOf("") }
    var regReferralCode by remember { mutableStateOf("") }
    var regPwVisible by remember { mutableStateOf(false) }

    // Login fields (Returning User)
    var loginIdentifier by remember { mutableStateOf("") }
    var loginPassword by remember { mutableStateOf("") }
    var loginPwVisible by remember { mutableStateOf(false) }

    // Reseller fields (Admin-issued ID + Password)
    var resellerId by remember { mutableStateOf("") }
    var resellerPassword by remember { mutableStateOf("") }
    var resellerPwVisible by remember { mutableStateOf(false) }

    val displayedError = localError ?: if (!hideExternalError) externalError else null

    LaunchedEffect(Unit) {
        if (autoSignInEnabled && externalError.isNullOrBlank()) {
            kotlinx.coroutines.delay(450L)
            attemptAutoSignIn(
                context = context,
                credentialManager = CredentialManager.create(context),
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val fieldAccent = when (activeTab) {
        AuthTab.RESELLER -> LuxAmber
        AuthTab.REGISTER -> LuxEmerald
        AuthTab.LOGIN -> LuxCyan
    }
    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = fieldAccent,
        unfocusedBorderColor = LuxBorderSubtle,
        focusedTextColor = LuxTextPrimary,
        unfocusedTextColor = LuxTextPrimary,
        focusedLabelColor = fieldAccent,
        unfocusedLabelColor = LuxTextSecondary,
        cursorColor = fieldAccent,
        focusedContainerColor = LuxSurface,
        unfocusedContainerColor = LuxSurface
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LuxObsidian)
            .drawWithCache {
                val topGlow = Brush.radialGradient(
                    colors = listOf(LuxCyan.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.2f, size.height * 0.15f),
                    radius = size.width * 0.85f
                )
                val bottomGlow = Brush.radialGradient(
                    colors = listOf(LuxMagenta.copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.78f),
                    radius = size.width * 0.75f
                )
                onDrawBehind {
                    drawCircle(brush = topGlow)
                    drawCircle(brush = bottomGlow)
                }
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Language Toggle Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                Surface(
                    modifier = Modifier
                        .testTag("auth_language_toggle")
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            language = if (language == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
                        },
                    shape = RoundedCornerShape(50),
                    color = LuxSurfaceHigh,
                    border = BorderStroke(1.dp, LuxBorderSubtle)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Translate,
                            contentDescription = "Language",
                            tint = LuxCyan,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (language == AppLanguage.BN) "বাংলা | EN" else "EN | বাং",
                            color = LuxTextPrimary,
                            style = MaterialTheme.typography.labelMedium,
                            fontFamily = appBodyFont(language == AppLanguage.BN)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Neon LX Crest
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(CircleShape)
                        .background(LuxSurface)
                        .border(
                            width = 3.dp,
                            brush = Brush.sweepGradient(listOf(LuxCyan, LuxEmerald, LuxPurple, LuxMagenta, LuxCyan)),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "LX",
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        color = LuxEmerald
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = strings.signInTitle,
                    color = LuxTextPrimary,
                    fontFamily = appBodyFont(strings.isBn),
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = strings.signInSubtitle,
                    color = LuxTextSecondary,
                    fontFamily = appBodyFont(strings.isBn),
                    fontSize = 12.sp,
                    lineHeight = 17.sp,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(14.dp))

                // 6 mini suit preview cards
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(LuxSurface)
                        .border(
                            width = 1.5.dp,
                            brush = Brush.horizontalGradient(listOf(LuxCyan, LuxPurple, LuxMagenta)),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    DiceSymbol.entries.forEach { symbol ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(CardWhiteLight),
                            contentAlignment = Alignment.Center
                        ) {
                            DiceSymbolGlyph(symbol = symbol, size = 22.dp)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 3-Tab Segmented Bar: Register | Login | Reseller
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = LuxSurface,
                    border = BorderStroke(1.dp, LuxBorderSubtle)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        AuthSegmentTab(
                            label = if (strings.isBn) "রেজিস্টার" else "Register",
                            icon = Icons.Rounded.PersonAdd,
                            selected = activeTab == AuthTab.REGISTER,
                            accent = LuxEmerald,
                            isBn = strings.isBn,
                            testTag = "auth_tab_register",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                activeTab = AuthTab.REGISTER
                                onResellerCredentialsSelected("", "")
                                onUserLoginSelected("", "")
                                localError = null
                                hideExternalError = true
                            }
                        )
                        AuthSegmentTab(
                            label = if (strings.isBn) "লগইন" else "Login",
                            icon = Icons.Rounded.Person,
                            selected = activeTab == AuthTab.LOGIN,
                            accent = LuxCyan,
                            isBn = strings.isBn,
                            testTag = "auth_tab_user",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                activeTab = AuthTab.LOGIN
                                onResellerCredentialsSelected("", "")
                                onUserRegistrationSelected("", "", "", "")
                                localError = null
                                hideExternalError = true
                            }
                        )
                        AuthSegmentTab(
                            label = if (strings.isBn) "রিসেলার" else "Reseller",
                            icon = Icons.Rounded.Storefront,
                            selected = activeTab == AuthTab.RESELLER,
                            accent = LuxAmber,
                            isBn = strings.isBn,
                            testTag = "auth_tab_reseller",
                            modifier = Modifier.weight(1f),
                            onClick = {
                                activeTab = AuthTab.RESELLER
                                onUserRegistrationSelected("", "", "", "")
                                onUserLoginSelected("", "")
                                localError = null
                                hideExternalError = true
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                when (activeTab) {
                    AuthTab.REGISTER -> {
                        // New User Registration Form: Username + Mobile/Email + Create Password + Confirm Password + Referral Code (Optional)
                        OutlinedTextField(
                            value = regUsername,
                            onValueChange = { regUsername = it; localError = null; hideExternalError = true },
                            label = { Text(if (strings.isBn) "ইউজারনেম *" else "Username *", fontSize = 12.sp) },
                            placeholder = { Text(if (strings.isBn) "যেমন: rahim123" else "e.g. rahim123", color = LuxTextSecondary.copy(alpha = 0.6f)) },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = LuxEmerald, modifier = Modifier.size(20.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("reg_name_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = regContact,
                            onValueChange = { regContact = it.trim(); localError = null; hideExternalError = true },
                            label = { Text(if (strings.isBn) "মোবাইল নম্বর / ইমেইল *" else "Mobile Number / Email *", fontSize = 12.sp) },
                            placeholder = { Text("01XXXXXXXXX or name@gmail.com", color = LuxTextSecondary.copy(alpha = 0.6f), fontSize = 12.5.sp) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (regContact.contains("@")) Icons.Rounded.Email else Icons.Rounded.Phone,
                                    contentDescription = null,
                                    tint = LuxEmerald,
                                    modifier = Modifier.size(20.dp)
                                )
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("reg_mobile_email_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = regPassword,
                            onValueChange = { regPassword = it; localError = null; hideExternalError = true },
                            label = { Text(if (strings.isBn) "পাসওয়ার্ড তৈরি করুন (ন্যূনতম ৬ অক্ষর) *" else "Create Password (min 6 chars) *", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = LuxEmerald, modifier = Modifier.size(20.dp)) },
                            trailingIcon = {
                                IconButton(onClick = { regPwVisible = !regPwVisible }) {
                                    Icon(
                                        imageVector = if (regPwVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle password",
                                        tint = LuxTextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (regPwVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("reg_password_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = regConfirmPassword,
                            onValueChange = { regConfirmPassword = it; localError = null; hideExternalError = true },
                            label = { Text(if (strings.isBn) "পাসওয়ার্ড নিশ্চিত করুন *" else "Confirm Password *", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = LuxEmerald, modifier = Modifier.size(20.dp)) },
                            visualTransformation = if (regPwVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("reg_confirm_password_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = regReferralCode,
                            onValueChange = { raw ->
                                val digits = raw.filter { it.isDigit() }.take(6)
                                regReferralCode = digits
                                onReferralCodeSelected(digits)
                                localError = null
                                hideExternalError = true
                            },
                            label = { Text(if (strings.isBn) "রেফারেল কোড (ঐচ্ছিক - ৬ অঙ্ক)" else "Referral Code (Optional - 6 digits)", fontSize = 12.sp) },
                            placeholder = { Text("000000", fontFamily = JetBrainsMonoFontFamily, color = LuxTextSecondary.copy(alpha = 0.6f)) },
                            leadingIcon = { Icon(Icons.Rounded.ConfirmationNumber, contentDescription = null, tint = LuxCyan, modifier = Modifier.size(20.dp)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("referral_code_input")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                val contactClean = regContact.trim()
                                val isEmail = contactClean.contains("@") && contactClean.contains(".")
                                val digitsOnly = contactClean.filter { it.isDigit() }
                                val isMobile = digitsOnly.length in 10..15 && !isEmail
                                when {
                                    regUsername.trim().length < 2 -> localError = if (strings.isBn) "সঠিক ইউজারনেম দিন (কমপক্ষে ২ অক্ষর)।" else "Enter a valid username (at least 2 chars)."
                                    !isEmail && !isMobile -> localError = if (strings.isBn) "সঠিক মোবাইল নম্বর অথবা ইমেইল ঠিকানা দিন।" else "Enter a valid mobile number or email address."
                                    regPassword.trim().length < 6 -> localError = if (strings.isBn) "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।" else "Password must be at least 6 characters."
                                    regPassword != regConfirmPassword -> localError = if (strings.isBn) "দুইবার দেওয়া পাসওয়ার্ড মেলেনি!" else "Passwords do not match!"
                                    regReferralCode.isNotEmpty() && regReferralCode.length != 6 -> localError = if (strings.isBn) "রেফার কোড অবশ্যই ৬ অঙ্কের হতে হবে।" else "Referral code must be exactly 6 digits (or blank)."
                                    else -> {
                                        localError = null
                                        hideExternalError = true
                                        isLoading = true
                                        onReferralCodeSelected(regReferralCode)
                                        onResellerCredentialsSelected("", "")
                                        onUserLoginSelected("", "")
                                        onUserRegistrationSelected(
                                            regUsername.trim(),
                                            if (isMobile) digitsOnly else "",
                                            if (isEmail) contactClean.lowercase() else "",
                                            regPassword.trim()
                                        )
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = CredentialManager.create(context),
                                            onAuthSuccess = {
                                                isLoading = false
                                                onAuthSuccess()
                                            },
                                            onAuthError = { msg ->
                                                isLoading = false
                                                localError = msg
                                            },
                                            scope = scope,
                                            onAuthCancelled = { isLoading = false }
                                        )
                                    }
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LuxEmerald, contentColor = LuxObsidian),
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("register_submit_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = LuxObsidian, strokeWidth = 2.5.dp)
                            } else {
                                Icon(Icons.Rounded.PersonAdd, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (strings.isBn) "অ্যাকাউন্ট তৈরি করুন (Google)" else "Create Account with Google",
                                    fontFamily = appBodyFont(strings.isBn),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }

                    AuthTab.LOGIN -> {
                        OutlinedTextField(
                            value = loginIdentifier,
                            onValueChange = { loginIdentifier = it.trim(); localError = null; hideExternalError = true },
                            label = { Text(if (strings.isBn) "ইউজারনেম, মোবাইল নম্বর বা ইমেইল" else "Username, Mobile Number or Email", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = LuxCyan, modifier = Modifier.size(20.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("user_login_id_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = loginPassword,
                            onValueChange = { loginPassword = it; localError = null; hideExternalError = true },
                            label = { Text(if (strings.isBn) "পাসওয়ার্ড" else "Password", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = LuxCyan, modifier = Modifier.size(20.dp)) },
                            trailingIcon = {
                                IconButton(onClick = { loginPwVisible = !loginPwVisible }) {
                                    Icon(
                                        imageVector = if (loginPwVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle password",
                                        tint = LuxTextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (loginPwVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("user_login_password_input")
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Primary Login Button (Username / Mobile / Email + Password)
                        Button(
                            onClick = {
                                if (loginIdentifier.isBlank() || loginPassword.isBlank()) {
                                    localError = if (strings.isBn) {
                                        "ইউজারনেম/মোবাইল/ইমেইল এবং পাসওয়ার্ড দুটিই লিখুন।"
                                    } else {
                                        "Enter both Username/Mobile/Email and Password."
                                    }
                                    return@Button
                                }
                                localError = null
                                hideExternalError = true
                                isLoading = true
                                onReferralCodeSelected("")
                                onResellerCredentialsSelected("", "")
                                onUserRegistrationSelected("", "", "", "")
                                onUserLoginSelected(loginIdentifier.trim(), loginPassword.trim())
                                if (Firebase.auth.currentUser != null) {
                                    isLoading = false
                                    onAuthSuccess()
                                } else {
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = CredentialManager.create(context),
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            localError = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = { isLoading = false }
                                    )
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LuxEmerald, contentColor = LuxObsidian),
                            modifier = Modifier.fillMaxWidth().height(52.dp).testTag("user_credentials_login_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = LuxObsidian, strokeWidth = 2.5.dp)
                            } else {
                                Icon(Icons.AutoMirrored.Rounded.Login, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (strings.isBn) "লগইন করুন" else "Login",
                                    fontFamily = appBodyFont(strings.isBn),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        // Secondary Sign in with Google button (direct Google login for Admin & Google accounts)
                        OutlinedButton(
                            onClick = {
                                localError = null
                                hideExternalError = true
                                isLoading = true
                                onReferralCodeSelected("")
                                onResellerCredentialsSelected("", "")
                                onUserRegistrationSelected("", "", "", "")
                                onUserLoginSelected("", "")
                                onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = CredentialManager.create(context),
                                    onAuthSuccess = {
                                        isLoading = false
                                        onAuthSuccess()
                                    },
                                    onAuthError = { msg ->
                                        isLoading = false
                                        localError = msg
                                    },
                                    scope = scope,
                                    onAuthCancelled = { isLoading = false }
                                )
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.2.dp, LuxCyan.copy(alpha = 0.7f)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = LuxCyan),
                            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("google_sign_in_button")
                        ) {
                            Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.signInWithGoogle,
                                fontFamily = appBodyFont(strings.isBn),
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 14.sp
                            )
                        }
                    }

                    AuthTab.RESELLER -> {
                        OutlinedTextField(
                            value = resellerId,
                            onValueChange = { resellerId = it.trim(); localError = null; hideExternalError = true },
                            label = { Text(if (strings.isBn) "রিসেলার আইডি (অ্যাডমিন প্রদত্ত)" else "Reseller ID (Admin Issued)", fontSize = 12.sp) },
                            placeholder = { Text("e.g. R1001 or 6-digit code", color = LuxTextSecondary.copy(alpha = 0.6f), fontSize = 13.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Badge, contentDescription = null, tint = LuxAmber, modifier = Modifier.size(20.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("reseller_login_id_input")
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = resellerPassword,
                            onValueChange = { resellerPassword = it; localError = null; hideExternalError = true },
                            label = { Text(if (strings.isBn) "রিসেলার পাসওয়ার্ড" else "Reseller Password", fontSize = 12.sp) },
                            leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = LuxAmber, modifier = Modifier.size(20.dp)) },
                            trailingIcon = {
                                IconButton(onClick = { resellerPwVisible = !resellerPwVisible }) {
                                    Icon(
                                        imageVector = if (resellerPwVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                        contentDescription = "Toggle password",
                                        tint = LuxTextSecondary
                                    )
                                }
                            },
                            visualTransformation = if (resellerPwVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                            shape = RoundedCornerShape(14.dp),
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth().testTag("reseller_login_password_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = LuxAmber.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, LuxAmber.copy(alpha = 0.35f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(Icons.Rounded.Info, contentDescription = null, tint = LuxAmber, modifier = Modifier.size(18.dp).padding(top = 1.dp))
                                Text(
                                    text = if (strings.isBn) {
                                        "রিসেলার আইডি শুধুমাত্র অ্যাডমিন তৈরি করতে পারেন।\n১. অ্যাডমিনের দেওয়া Reseller ID ও Password লিখুন।\n২. আপনার নিবন্ধিত Gmail (Google Account) দিয়ে সাইন ইন করুন।"
                                    } else {
                                        "Reseller IDs are created by Admin only.\n1. Enter the Reseller ID & Password given by Admin.\n2. Tap below and select your linked Gmail (Google Account)."
                                    },
                                    color = LuxTextSecondary,
                                    fontFamily = appBodyFont(strings.isBn),
                                    fontSize = 11.5.sp,
                                    lineHeight = 16.sp
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Button(
                            onClick = {
                                if (resellerId.isBlank() || resellerPassword.isBlank()) {
                                    localError = if (strings.isBn) "রিসেলার আইডি এবং পাসওয়ার্ড দুটিই লিখুন।" else "Enter both Reseller ID and Password."
                                    return@Button
                                }
                                localError = null
                                hideExternalError = true
                                isLoading = true
                                onReferralCodeSelected("")
                                onUserRegistrationSelected("", "", "", "")
                                onUserLoginSelected("", "")
                                onResellerCredentialsSelected(resellerId.trim(), resellerPassword.trim())
                                if (Firebase.auth.currentUser != null) {
                                    isLoading = false
                                    onAuthSuccess()
                                } else {
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = CredentialManager.create(context),
                                        onAuthSuccess = {
                                            isLoading = false
                                            onAuthSuccess()
                                        },
                                        onAuthError = { msg ->
                                            isLoading = false
                                            localError = msg
                                        },
                                        scope = scope,
                                        onAuthCancelled = { isLoading = false }
                                    )
                                }
                            },
                            enabled = !isLoading,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = LuxAmber, contentColor = LuxObsidian),
                            modifier = Modifier.fillMaxWidth().height(54.dp).testTag("reseller_sign_in_button")
                        ) {
                            if (isLoading) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), color = LuxObsidian, strokeWidth = 2.5.dp)
                            } else {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (strings.isBn) "রিসেলার হিসেবে লগইন করুন" else "Sign in as Reseller",
                                    fontFamily = appBodyFont(strings.isBn),
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }
                    }
                }

                if (displayedError != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = LuxRed.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, LuxRed.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = displayedError,
                            color = LuxRed,
                            fontFamily = appBodyFont(strings.isBn),
                            fontSize = 12.5.sp,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.VerifiedUser, contentDescription = null, tint = LuxCyan, modifier = Modifier.size(16.dp))
                    Text(
                        text = strings.signInNote,
                        color = LuxTextSecondary,
                        fontFamily = appBodyFont(strings.isBn),
                        fontSize = 12.sp
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}

/**
 * Shown automatically after Google Sign-In if a brand-new player has not yet
 * entered Mobile Number, Gmail, and Password to complete registration.
 */
@Composable
fun CompleteRegistrationScreen(
    initialName: String,
    initialEmail: String,
    initialMobile: String,
    isBn: Boolean,
    onSubmit: (username: String, mobile: String, email: String, password: String) -> Unit,
    onSignOut: () -> Unit
) {
    var username by remember(initialName) { mutableStateOf(initialName) }
    var contact by remember(initialMobile, initialEmail) {
        mutableStateOf(initialMobile.ifBlank { initialEmail })
    }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    var pwVisible by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = LuxEmerald,
        unfocusedBorderColor = LuxBorderSubtle,
        focusedTextColor = LuxTextPrimary,
        unfocusedTextColor = LuxTextPrimary,
        focusedLabelColor = LuxEmerald,
        unfocusedLabelColor = LuxTextSecondary,
        cursorColor = LuxEmerald,
        focusedContainerColor = LuxSurface,
        unfocusedContainerColor = LuxSurface
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(LuxObsidian)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .imePadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (isBn) "রেজিস্ট্রেশন সম্পন্ন করুন" else "Complete Your Registration",
                color = LuxEmerald,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                textAlign = TextAlign.Center
            )
            Text(
                text = if (isBn) {
                    "আপনার ইউজারনেম, মোবাইল নম্বর বা ইমেইল এবং পাসওয়ার্ড সেট করুন।"
                } else {
                    "Set your username, mobile number or email, and create a password to continue."
                },
                color = LuxTextSecondary,
                fontSize = 13.sp,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
            OutlinedTextField(
                value = username,
                onValueChange = { username = it; err = null },
                label = { Text(if (isBn) "ইউজারনেম *" else "Username *") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = contact,
                onValueChange = { contact = it.trim(); err = null },
                label = { Text(if (isBn) "মোবাইল নম্বর / ইমেইল *" else "Mobile Number / Email *") },
                placeholder = { Text("01XXXXXXXXX or name@gmail.com") },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = password,
                onValueChange = { password = it; err = null },
                label = { Text(if (isBn) "পাসওয়ার্ড তৈরি করুন (ন্যূনতম ৬ অক্ষর) *" else "Create Password (min 6 chars) *") },
                visualTransformation = if (pwVisible) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { pwVisible = !pwVisible }) {
                        Icon(if (pwVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility, contentDescription = "Toggle password", tint = LuxTextSecondary)
                    }
                },
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = confirm,
                onValueChange = { confirm = it; err = null },
                label = { Text(if (isBn) "পাসওয়ার্ড নিশ্চিত করুন *" else "Confirm Password *") },
                visualTransformation = if (pwVisible) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                colors = fieldColors,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
            if (err != null) {
                Text(err!!, color = LuxRed, fontSize = 12.5.sp, textAlign = TextAlign.Center)
            }
            Spacer(modifier = Modifier.height(6.dp))
            Button(
                onClick = {
                    val clean = contact.trim()
                    val isEmail = clean.contains("@") && clean.contains(".")
                    val digits = clean.filter { it.isDigit() }
                    val isMobile = digits.length in 10..15 && !isEmail
                    when {
                        username.trim().length < 2 -> err = if (isBn) "ইউজারনেম কমপক্ষে ২ অক্ষরের দিন।" else "Enter a valid username (min 2 chars)."
                        !isEmail && !isMobile -> err = if (isBn) "সঠিক মোবাইল নম্বর বা ইমেইল দিন।" else "Enter a valid mobile number or email."
                        password.trim().length < 6 -> err = if (isBn) "পাসওয়ার্ড কমপক্ষে ৬ অক্ষরের হতে হবে।" else "Password must be at least 6 characters."
                        password != confirm -> err = if (isBn) "দুইবার দেওয়া পাসওয়ার্ড মেলেনি!" else "Passwords do not match!"
                        else -> onSubmit(
                            username.trim(),
                            if (isMobile) digits else initialMobile,
                            if (isEmail) clean.lowercase() else initialEmail,
                            password.trim()
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = LuxEmerald, contentColor = LuxObsidian),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                Text("Save & Start Playing", fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
            TextButton(onClick = onSignOut, modifier = Modifier.height(48.dp)) {
                Text("Sign Out", color = LuxTextSecondary)
            }
        }
    }
}

@Composable
private fun AuthSegmentTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    isBn: Boolean,
    testTag: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag(testTag),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) accent.copy(alpha = 0.18f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, accent) else null
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) accent else LuxTextSecondary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                color = if (selected) accent else LuxTextSecondary,
                fontFamily = appBodyFont(isBn),
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = 11.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
