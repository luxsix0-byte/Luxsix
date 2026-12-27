package com.example

import android.os.Bundle
import com.example.ui.AppDestination
import com.example.ui.LuxViewModel
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.LuxRepository
import com.example.data.UserRole
import com.example.security.SecurityGuard
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.ApplyResellerDialog
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CompleteRegistrationScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ResellerScreen
import com.example.ui.screens.WalletScreen
import com.example.ui.screens.signOutUser
import com.example.ui.theme.LuxCyan
import com.example.ui.theme.LuxDiceTheme
import com.example.ui.theme.LuxEmerald
import com.example.ui.theme.LuxMagenta
import com.example.ui.theme.LuxObsidian
import com.example.ui.theme.LuxRed
import com.example.ui.theme.LuxSurface
import com.example.ui.theme.LuxSurfaceHigh
import com.example.ui.theme.LuxTextPrimary
import com.example.ui.theme.LuxTextSecondary
import com.example.ui.theme.appBodyFont
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private data class NavItemSpec(
    val destination: AppDestination,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LuxDiceTheme {
                LuxAppRoot()
            }
        }
    }
}

@Composable
private fun LuxAppRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var appLocked by remember { mutableStateOf(false) }
    var sessionNonce by remember { mutableStateOf(0) }
    var pendingReferralCode by remember { mutableStateOf("") }
    var pendingResellerLoginId by remember { mutableStateOf("") }
    var pendingResellerPassword by remember { mutableStateOf("") }
    var pendingRegName by remember { mutableStateOf("") }
    var pendingRegMobile by remember { mutableStateOf("") }
    var pendingRegEmail by remember { mutableStateOf("") }
    var pendingRegPassword by remember { mutableStateOf("") }
    var pendingUserLoginId by remember { mutableStateOf("") }
    var pendingUserLoginPassword by remember { mutableStateOf("") }
    var authErrorMessage by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser == null) {
                appLocked = false
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null || appLocked) {
        AuthScreen(
            onAuthSuccess = {
                authErrorMessage = null
                currentUser = Firebase.auth.currentUser
                appLocked = false
                sessionNonce += 1
            },
            onReferralCodeSelected = { code -> pendingReferralCode = code },
            onResellerCredentialsSelected = { loginId, password ->
                pendingResellerLoginId = loginId
                pendingResellerPassword = password
            },
            onUserRegistrationSelected = { name, mobile, email, password ->
                pendingRegName = name
                pendingRegMobile = mobile
                pendingRegEmail = email
                pendingRegPassword = password
            },
            onUserLoginSelected = { id, password ->
                pendingUserLoginId = id
                pendingUserLoginPassword = password
            },
            externalError = authErrorMessage,
            autoSignInEnabled = !appLocked
        )
    } else {
        key("${user.uid}_$sessionNonce") {
            LuxAuthenticatedShell(
                currentUserId = user.uid,
                vmKey = "${user.uid}_$sessionNonce",
                pendingReferralCode = pendingReferralCode,
                pendingResellerLoginId = pendingResellerLoginId,
                pendingResellerPassword = pendingResellerPassword,
                pendingRegName = pendingRegName,
                pendingRegMobile = pendingRegMobile,
                pendingRegEmail = pendingRegEmail,
                pendingRegPassword = pendingRegPassword,
                pendingUserLoginId = pendingUserLoginId,
                pendingUserLoginPassword = pendingUserLoginPassword,
                onAppSignOut = {
                    pendingResellerLoginId = ""
                    pendingResellerPassword = ""
                    pendingUserLoginId = ""
                    pendingUserLoginPassword = ""
                    authErrorMessage = null
                    appLocked = true
                },
                onResellerAuthFailed = { msg ->
                    pendingResellerLoginId = ""
                    pendingResellerPassword = ""
                    pendingUserLoginId = ""
                    pendingUserLoginPassword = ""
                    authErrorMessage = msg
                    appLocked = true
                }
            )
        }
    }
}

@Composable
private fun LuxAuthenticatedShell(
    currentUserId: String,
    vmKey: String = currentUserId,
    pendingReferralCode: String = "",
    pendingResellerLoginId: String = "",
    pendingResellerPassword: String = "",
    pendingRegName: String = "",
    pendingRegMobile: String = "",
    pendingRegEmail: String = "",
    pendingRegPassword: String = "",
    pendingUserLoginId: String = "",
    pendingUserLoginPassword: String = "",
    onAppSignOut: () -> Unit = {},
    onResellerAuthFailed: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: LuxViewModel = viewModel(
        key = vmKey,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LuxViewModel(
                    repository = LuxRepository(db),
                    currentUserId = currentUserId,
                    pendingReferralCode = pendingReferralCode,
                    pendingResellerLoginId = pendingResellerLoginId,
                    pendingResellerPassword = pendingResellerPassword,
                    pendingRegUsername = pendingRegName,
                    pendingRegDisplayName = pendingRegName,
                    pendingRegMobile = pendingRegMobile,
                    pendingRegEmail = pendingRegEmail,
                    pendingRegPassword = pendingRegPassword,
                    pendingUserLoginId = pendingUserLoginId,
                    pendingUserLoginPassword = pendingUserLoginPassword,
                    onResellerLoginFailed = { msg ->
                        onResellerAuthFailed(msg)
                    },
                    securityGuardCheck = { SecurityGuard.evaluate(context.applicationContext) }
                )
            }
        }
    )

    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val strings = state.strings
    val role = state.effectiveRole
    val snackbarHostState = remember { SnackbarHostState() }
    var showApplyResellerDialog by remember { mutableStateOf(false) }

    LaunchedEffect(state.feedbackMessage, state.errorMessage) {
        val msg = state.errorMessage ?: state.feedbackMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearFeedback()
        }
    }

    // Back handler returns secondary tabs to Game
    BackHandler(enabled = state.activeTab != AppDestination.GAME) {
        viewModel.selectTab(AppDestination.GAME)
    }

    // Role-strict navigation items:
    // User -> ONLY Game, Wallet, Profile
    // Reseller -> Game, Wallet, Profile, Reseller
    // Admin -> Game, Wallet, Profile, Admin
    val navItems = buildList {
        add(NavItemSpec(AppDestination.GAME, strings.navGame, Icons.Rounded.Casino, Icons.Outlined.Casino, "nav_game"))
        add(NavItemSpec(AppDestination.WALLET, strings.navWallet, Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_wallet"))
        add(NavItemSpec(AppDestination.PROFILE, strings.navProfile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile"))
        if (role == UserRole.RESELLER) {
            add(NavItemSpec(AppDestination.RESELLER, strings.navReseller, Icons.Rounded.Storefront, Icons.Outlined.Storefront, "nav_reseller"))
        }
        if (role == UserRole.ADMIN) {
            add(NavItemSpec(AppDestination.ADMIN, strings.navAdmin, Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"))
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(LuxObsidian)
            .drawWithCache {
                val topGlow = Brush.radialGradient(
                    colors = listOf(LuxCyan.copy(alpha = 0.12f), Color.Transparent),
                    center = Offset(size.width * 0.18f, size.height * 0.12f),
                    radius = size.width * 0.72f
                )
                val bottomGlow = Brush.radialGradient(
                    colors = listOf(LuxMagenta.copy(alpha = 0.10f), Color.Transparent),
                    center = Offset(size.width * 0.85f, size.height * 0.62f),
                    radius = size.width * 0.75f
                )
                onDrawBehind {
                    drawCircle(brush = topGlow)
                    drawCircle(brush = bottomGlow)
                }
            }
    ) {
        val useRail = maxWidth >= 680.dp
        val isPortalTab = state.activeTab == AppDestination.ADMIN || state.activeTab == AppDestination.RESELLER

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = if (isPortalTab) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    val isErr = data.visuals.message.contains("Insufficient", ignoreCase = true) ||
                        data.visuals.message.contains("Failed", ignoreCase = true) ||
                        data.visuals.message.contains("নেই") ||
                        data.visuals.message.contains("সঠিক")
                    Snackbar(
                        snackbarData = data,
                        containerColor = if (isErr) LuxRed else LuxSurfaceHigh,
                        contentColor = if (isErr) Color.White else LuxEmerald
                    )
                }
            },
            bottomBar = {
                if (!useRail && !isPortalTab) {
                    NavigationBar(
                        containerColor = LuxSurface.copy(alpha = 0.96f),
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = state.activeTab == item.destination
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        fontFamily = appBodyFont(strings.isBn),
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 11.sp
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = LuxEmerald,
                                    selectedTextColor = LuxEmerald,
                                    indicatorColor = LuxEmerald.copy(alpha = 0.14f),
                                    unselectedIconColor = LuxTextSecondary,
                                    unselectedTextColor = LuxTextSecondary
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && !isPortalTab) {
                    NavigationRail(
                        containerColor = LuxSurface.copy(alpha = 0.96f),
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { item ->
                            val selected = state.activeTab == item.destination
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.selectTab(item.destination) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                        contentDescription = item.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = item.label,
                                        fontFamily = appBodyFont(strings.isBn),
                                        fontSize = 11.sp
                                    )
                                },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = LuxEmerald,
                                    selectedTextColor = LuxEmerald,
                                    indicatorColor = LuxEmerald.copy(alpha = 0.16f),
                                    unselectedIconColor = LuxTextSecondary,
                                    unselectedTextColor = LuxTextSecondary
                                ),
                                modifier = Modifier.testTag(item.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (state.isLoading && state.profile == null) {
                        CircularProgressIndicator(
                            color = LuxEmerald,
                            modifier = Modifier.align(Alignment.Center)
                        )
                    } else if (state.needsRegistrationCompletion) {
                        CompleteRegistrationScreen(
                            initialName = state.profile?.displayName.orEmpty(),
                            initialEmail = state.profile?.email.orEmpty().ifBlank { Firebase.auth.currentUser?.email.orEmpty() },
                            initialMobile = state.profile?.mobileNumber.orEmpty(),
                            isBn = strings.isBn,
                            onSubmit = { name, mobile, email, password ->
                                viewModel.completeRegistration(name, mobile, email, password)
                            },
                            onSignOut = {
                                signOutUser(CredentialManager.create(context), scope)
                            }
                        )
                    } else {
                        when (state.activeTab) {
                            AppDestination.GAME -> GameScreen(
                                state = state,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onToggleSound = viewModel::toggleSound,
                                onOpenWalletDeposit = { viewModel.selectTab(AppDestination.WALLET) },
                                onOpenRoleConsole = { dest -> viewModel.selectTab(dest) },
                                onOpenApplyReseller = { showApplyResellerDialog = true },
                                onSelectChip = viewModel::selectChip,
                                onSetCustomStake = viewModel::setCustomStake,
                                onTapSlot = viewModel::tapSlot,
                                onClearBets = viewModel::clearBets,
                                onConfirmRoll = viewModel::confirmAndRoll,
                                onNewRound = viewModel::startNewRound
                            )

                            AppDestination.WALLET -> WalletScreen(
                                state = state,
                                onSubmitRequest = viewModel::submitWalletRequest,
                                onLookupRecipient = viewModel::lookupTransferRecipient,
                                onClearRecipientLookup = viewModel::clearTransferLookup,
                                onSendTransfer = viewModel::sendUserTransfer,
                                onCopyNotice = { msg ->
                                    scope.launch { snackbarHostState.showSnackbar(msg) }
                                }
                            )

                            AppDestination.PROFILE -> ProfileScreen(
                                state = state,
                                onSaveProfile = viewModel::saveProfile,
                                onSubmitResellerApplication = viewModel::submitResellerApplication,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onSignOut = {
                                    onAppSignOut()
                                }
                            )

                            AppDestination.RESELLER -> ResellerScreen(
                                state = state,
                                onProcessRequest = { req, approve ->
                                    viewModel.processWalletRequest(req, approve)
                                },
                                onSubmitTopUpRequest = viewModel::submitResellerTopUpRequest,
                                onSaveProfile = viewModel::saveResellerOwnProfile,
                                onMarkNotificationsRead = viewModel::markNotificationsRead,
                                onExitPortal = { viewModel.selectTab(AppDestination.GAME) }
                            )

                            AppDestination.ADMIN -> AdminScreen(
                                state = state,
                                onProcessRequest = { req, approve ->
                                    viewModel.processWalletRequest(req, approve)
                                },
                                onProcessResellerTopUpRequest = { req, approve ->
                                    viewModel.adminProcessResellerTopUpRequest(req, approve)
                                },
                                onProcessResellerApplication = viewModel::processResellerApplication,
                                onResolveAlert = viewModel::resolveFraudAlert,
                                onCreateReseller = viewModel::createReseller,
                                onUpdateReseller = viewModel::updateReseller,
                                onDeleteResellerInvite = viewModel::deleteResellerInvite,
                                onSetResellerActive = viewModel::setResellerActive,
                                onSavePlatformNumbers = { bkash, nagad ->
                                    viewModel.savePlatformConfig(
                                        state.platformConfig.defaultWinRatePercent.toInt(),
                                        bkash,
                                        nagad
                                    )
                                },
                                onSavePlatformConfig = viewModel::savePlatformConfig,
                                onApplyWinRateToAllUsers = viewModel::applyWinRateToAllUsers,
                                onSaveSymbolRiskControls = viewModel::saveSymbolRiskControls,
                                onUpdateAccountStatus = viewModel::updateUserAccountStatus,
                                onUpdateUserFull = viewModel::updateUserFull,
                                onQuickSetUserWinRate = viewModel::quickSetUserWinRate,
                                onAdminTopUpOwnBalance = viewModel::adminTopUpOwnBalance,
                                onAdminTopUpResellerBalance = viewModel::adminTopUpResellerBalance,
                                onAssignUserToReseller = viewModel::adminAssignUserToReseller,
                                onSaveBonusOffer = viewModel::saveBonusOffer,
                                onToggleBonusOffer = viewModel::toggleBonusOffer,
                                onDeleteBonusOffer = viewModel::deleteBonusOffer,
                                onSendManualBonus = viewModel::sendManualBonus,
                                onMarkNotificationsRead = viewModel::markNotificationsRead,
                                onToggleLanguage = viewModel::toggleLanguage,
                                onExitPortal = { viewModel.selectTab(AppDestination.GAME) }
                            )
                        }
                    }
                }
            }
        }

        if (showApplyResellerDialog) {
            ApplyResellerDialog(
                state = state,
                onDismiss = { showApplyResellerDialog = false },
                onSubmit = { name, phone, note ->
                    viewModel.submitResellerApplication(name, phone, note)
                    showApplyResellerDialog = false
                }
            )
        }
    }
}
