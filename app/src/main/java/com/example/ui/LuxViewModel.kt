package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AccountStatus
import com.example.data.ADMIN_BOOTSTRAP_EMAIL
import com.example.data.AppLanguage
import com.example.data.AppNotification
import com.example.data.BalanceTransfer
import com.example.data.BetRecord
import com.example.data.BonusOffer
import com.example.data.DEFAULT_WIN_RATE_PERCENT
import com.example.data.DiceEngine
import com.example.data.FraudAlert
import com.example.data.LuxRepository
import com.example.data.PaymentMethod
import com.example.data.PlatformConfig
import com.example.data.ReceiverType
import com.example.data.ResellerAccount
import com.example.data.ResellerApplication
import com.example.data.ResellerInvite
import com.example.data.ResellerPublicInfo
import com.example.data.ResellerTopUpRequest
import com.example.data.RoundSettlement
import com.example.data.UserProfile
import com.example.data.UserRole
import com.example.data.WalletRequest
import com.example.data.WalletRequestType
import com.example.security.SecurityGuard
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.NonCancellable
import kotlin.math.round
import kotlin.random.Random

private fun round2(v: Double): Double = round(v * 100.0) / 100.0

enum class AppDestination {
    GAME,
    WALLET,
    PROFILE,
    RESELLER,
    ADMIN
}

enum class GamePhase {
    BETTING,
    ROLLING,
    RESULT
}

data class LuxUiState(
    val isLoading: Boolean = true,
    val profile: UserProfile? = null,
    val language: AppLanguage = AppLanguage.EN,
    val activeTab: AppDestination = AppDestination.GAME,
    val platformConfig: PlatformConfig = PlatformConfig(),
    val assignedReseller: ResellerAccount? = null,
    val assignedResellerPublic: ResellerPublicInfo? = null,
    val bonusOffers: List<BonusOffer> = emptyList(),
    val userBets: List<BetRecord> = emptyList(),
    val userWalletRequests: List<WalletRequest> = emptyList(),
    val userTransfers: List<BalanceTransfer> = emptyList(),
    val userResellerApplications: List<ResellerApplication> = emptyList(),
    // P2P transfer lookup state
    val transferRecipientName: String? = null,
    val transferRecipientShortId: String? = null,
    val transferRecipientError: String? = null,
    val isLookingUpRecipient: Boolean = false,
    val isSendingTransfer: Boolean = false,
    val securityBlockedReason: String? = null,
    // Reseller state
    val resellerRequests: List<WalletRequest> = emptyList(),
    val resellerTopUpRequests: List<ResellerTopUpRequest> = emptyList(),
    val resellerUsers: List<UserProfile> = emptyList(),
    val resellerNotifications: List<AppNotification> = emptyList(),
    // Admin state
    val adminUsers: List<UserProfile> = emptyList(),
    val adminRequests: List<WalletRequest> = emptyList(),
    val adminResellerTopUpRequests: List<ResellerTopUpRequest> = emptyList(),
    val fraudAlerts: List<FraudAlert> = emptyList(),
    val adminResellers: List<ResellerAccount> = emptyList(),
    val adminResellerInvites: List<ResellerInvite> = emptyList(),
    val adminResellerApplications: List<ResellerApplication> = emptyList(),
    val adminBets: List<BetRecord> = emptyList(),
    val adminNotifications: List<AppNotification> = emptyList(),
    // Game board state
    val selectedChip: Int = 100,
    val betsBySlot: Map<Int, Double> = emptyMap(),
    val phase: GamePhase = GamePhase.BETTING,
    val secondsLeft: Int = 10,
    val rollingPreviewDice: List<Int> = listOf(1, 2, 3, 4, 5, 6),
    val lastResult: RoundSettlement? = null,
    val activeSweepSlot: Int = 0,
    val isSoundMuted: Boolean = false,
    // Registration completion prompt for brand new Google-only sign-ins
    val needsRegistrationCompletion: Boolean = false,
    // Feedback messages
    val feedbackMessage: String? = null,
    val errorMessage: String? = null
) {
    val totalBet: Double get() = betsBySlot.values.sum()
    val effectiveRole: UserRole get() {
        val email = Firebase.auth.currentUser?.email
        val verified = Firebase.auth.currentUser?.isEmailVerified == true
        if (verified && email.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true)) return UserRole.ADMIN
        return profile?.parsedRole ?: UserRole.USER
    }
    val strings: AppStrings get() = stringsFor(language)
}

class LuxViewModel(
    private val repository: LuxRepository,
    private val currentUserId: String,
    private val pendingReferralCode: String = "",
    private val pendingResellerLoginId: String = "",
    private val pendingResellerPassword: String = "",
    private val pendingRegUsername: String = "",
    private val pendingRegDisplayName: String = "",
    private val pendingRegMobile: String = "",
    private val pendingRegEmail: String = "",
    private val pendingRegPassword: String = "",
    private val pendingUserLoginId: String = "",
    private val pendingUserLoginPassword: String = "",
    private val onResellerLoginFailed: (String) -> Unit = {},
    private val securityGuardCheck: () -> SecurityGuard.Report = { SecurityGuard.evaluate(null) }
) : ViewModel() {

    private val _uiState = MutableStateFlow(LuxUiState())
    val uiState: StateFlow<LuxUiState> = _uiState.asStateFlow()

    private val soundManager = GameSoundManager()
    private var rollingJob: Job? = null
    private var bettingTimerJob: Job? = null
    private var resellerPublicJob: Job? = null
    private var observedResellerPublicId: String = ""
    private var roleListenersStartedFor: UserRole? = null
    @Volatile private var inFlightRoundSettlement: Boolean = false
    @Volatile private var lastSettledBetsCount: Long = -1L

    init {
        val report = securityGuardCheck()
        if (!report.isSafe) {
            _uiState.update { it.copy(securityBlockedReason = report.primaryReason ?: "Security check failed") }
        }
        bootstrapSession()
    }

    private fun bootstrapSession() {
        val user = Firebase.auth.currentUser ?: return
        viewModelScope.launch {
            if (pendingResellerLoginId.isNotBlank() || pendingResellerPassword.isNotBlank()) {
                val verifyResult = repository.verifyResellerLogin(
                    uid = user.uid,
                    loginIdOrUid = pendingResellerLoginId,
                    plainPassword = pendingResellerPassword,
                    userEmail = user.email.orEmpty()
                )
                val acct = verifyResult.getOrElse { err ->
                    val msg = err.localizedMessage ?: "Invalid Reseller ID or Password."
                    onResellerLoginFailed(msg)
                    return@launch
                }
                _uiState.update { state ->
                    state.copy(
                        assignedReseller = acct,
                        activeTab = AppDestination.RESELLER,
                        feedbackMessage = "Welcome back, ${acct.displayName}!"
                    )
                }
            } else if (pendingUserLoginPassword.isNotBlank()) {
                val verifyUser = repository.verifyUserLogin(
                    uid = user.uid,
                    identifier = pendingUserLoginId,
                    plainPassword = pendingUserLoginPassword
                )
                verifyUser.onFailure { err ->
                    val msg = err.localizedMessage ?: "Invalid Gmail/Mobile or Password."
                    onResellerLoginFailed(msg)
                    return@launch
                }
            }

            val ensured = repository.ensureUserProfile(
                user = user,
                referralCode = pendingReferralCode,
                regUsername = pendingRegUsername,
                regDisplayName = pendingRegDisplayName,
                regMobileNumber = pendingRegMobile,
                regEmail = pendingRegEmail,
                regPlainPassword = pendingRegPassword
            )
            ensured.onSuccess { profile ->
                val isAdminEmail = user.isEmailVerified && user.email.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true)
                val isResellerAuth = pendingResellerLoginId.isNotBlank() || profile.parsedRole == UserRole.RESELLER
                val needsReg = !isAdminEmail && !isResellerAuth && !profile.registrationCompleted && profile.passwordHash.isBlank()
                if (needsReg) {
                    _uiState.update { it.copy(needsRegistrationCompletion = true) }
                }
                if (pendingReferralCode.length == 6 && profile.referralCode == pendingReferralCode && profile.assignedResellerId.isNotBlank()) {
                    _uiState.update { state ->
                        val msg = if (state.language == AppLanguage.BN) {
                            "রিসেলার রেফার কোড ($pendingReferralCode) সফলভাবে যুক্ত হয়েছে!"
                        } else {
                            "Linked to reseller via code $pendingReferralCode!"
                        }
                        state.copy(feedbackMessage = msg)
                    }
                } else if (pendingReferralCode.length == 6 && profile.assignedResellerId.isBlank()) {
                    _uiState.update { state ->
                        val msg = if (state.language == AppLanguage.BN) {
                            "রেফার কোডটি সঠিক নয় বা নিষ্ক্রিয় ছিল — সাধারণ অ্যাকাউন্ট তৈরি হয়েছে।"
                        } else {
                            "Referral code was invalid or inactive — registered without reseller link."
                        }
                        state.copy(feedbackMessage = msg)
                    }
                }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to load profile", isLoading = false) }
            }
            startCoreListeners()
        }
    }

    private fun startCoreListeners() {
        viewModelScope.launch {
            repository.observeUserProfile(currentUserId)
                .catch { error -> handleStreamError("profile", error) }
                .collect { profile ->
                    if (profile != null) {
                        val lang = profile.parsedLanguage
                        val skipBalanceOverwrite = inFlightRoundSettlement ||
                            (lastSettledBetsCount >= 0L && profile.totalBetsPlaced < lastSettledBetsCount)
                        _uiState.update { state ->
                            if (skipBalanceOverwrite && state.profile != null) {
                                state.copy(
                                    isLoading = false,
                                    language = lang,
                                    profile = profile.copy(
                                        balance = state.profile.balance,
                                        totalStaked = state.profile.totalStaked,
                                        totalWinnings = state.profile.totalWinnings,
                                        totalBetsPlaced = state.profile.totalBetsPlaced
                                    )
                                )
                            } else {
                                if (profile.totalBetsPlaced > lastSettledBetsCount) {
                                    lastSettledBetsCount = profile.totalBetsPlaced
                                }
                                state.copy(
                                    isLoading = false,
                                    profile = profile,
                                    language = lang
                                )
                            }
                        }
                        // Ledger integrity check for auto-fraud red alert (only when settled)
                        if (!skipBalanceOverwrite && !profile.fraudFlag && DiceEngine.detectLedgerAnomaly(profile) != null) {
                            repository.flagLedgerAnomalyIfDetected(profile)
                        }
                        // Start role-gated listeners once role resolves (or live-promotes to RESELLER!)
                        val effRole = _uiState.value.effectiveRole
                        if (roleListenersStartedFor != effRole) {
                            roleListenersStartedFor = effRole
                            startRoleSpecificListeners(effRole)
                        }
                        // Dynamically observe assigned reseller's safe public bKash/Nagad info!
                        val assignedId = profile.assignedResellerId.trim()
                        if (assignedId != observedResellerPublicId) {
                            observedResellerPublicId = assignedId
                            resellerPublicJob?.cancel()
                            if (assignedId.isBlank()) {
                                _uiState.update { it.copy(assignedResellerPublic = null) }
                            } else {
                                resellerPublicJob = viewModelScope.launch {
                                    repository.observeResellerPublic(assignedId)
                                        .catch { handleStreamError("reseller_public", it) }
                                        .collect { info ->
                                            _uiState.update { it.copy(assignedResellerPublic = info) }
                                        }
                                }
                            }
                        }
                    }
                }
        }

        viewModelScope.launch {
            repository.observePlatformConfig()
                .catch { error -> handleStreamError("config", error) }
                .collect { cfg ->
                    if (cfg != null) _uiState.update { it.copy(platformConfig = cfg) }
                }
        }

        viewModelScope.launch {
            repository.observeUserBets(currentUserId)
                .catch { error -> handleStreamError("bets", error) }
                .collect { bets -> _uiState.update { it.copy(userBets = bets) } }
        }

        viewModelScope.launch {
            repository.observeUserWalletRequests(currentUserId)
                .catch { error -> handleStreamError("wallet_requests", error) }
                .collect { reqs -> _uiState.update { it.copy(userWalletRequests = reqs) } }
        }

        viewModelScope.launch {
            repository.observeUserTransfers(currentUserId)
                .catch { error -> handleStreamError("user_transfers", error) }
                .collect { transfers -> _uiState.update { it.copy(userTransfers = transfers) } }
        }

        viewModelScope.launch {
            repository.observeUserResellerApplications(currentUserId)
                .catch { error -> handleStreamError("user_reseller_apps", error) }
                .collect { apps -> _uiState.update { it.copy(userResellerApplications = apps) } }
        }

        viewModelScope.launch {
            repository.observeBonusOffers()
                .catch { error -> handleStreamError("bonus_offers", error) }
                .collect { offers -> _uiState.update { it.copy(bonusOffers = offers) } }
        }
    }

    private fun startRoleSpecificListeners(role: UserRole) {
        if (role == UserRole.RESELLER) {
            viewModelScope.launch {
                repository.observeResellerAccount(currentUserId)
                    .catch { handleStreamError("reseller_self", it) }
                    .collect { acct -> _uiState.update { it.copy(assignedReseller = acct) } }
            }
            viewModelScope.launch {
                repository.observeResellerWalletRequests(currentUserId)
                    .catch { handleStreamError("reseller_requests", it) }
                    .collect { reqs -> _uiState.update { it.copy(resellerRequests = reqs) } }
            }
            viewModelScope.launch {
                repository.observeResellerUsers(currentUserId)
                    .catch { handleStreamError("reseller_users", it) }
                    .collect { users -> _uiState.update { it.copy(resellerUsers = users) } }
            }
            viewModelScope.launch {
                repository.observeResellerTopUpRequests(currentUserId)
                    .catch { handleStreamError("reseller_topup_requests", it) }
                    .collect { list -> _uiState.update { it.copy(resellerTopUpRequests = list) } }
            }
            viewModelScope.launch {
                repository.observeNotificationsForReseller(currentUserId)
                    .catch { handleStreamError("reseller_notifications", it) }
                    .collect { list -> _uiState.update { it.copy(resellerNotifications = list) } }
            }
        }
        if (role == UserRole.ADMIN) {
            viewModelScope.launch {
                repository.observeAllUsersForAdmin()
                    .catch { handleStreamError("admin_users", it) }
                    .collect { users -> _uiState.update { it.copy(adminUsers = users) } }
            }
            viewModelScope.launch {
                repository.observeAllWalletRequestsForAdmin()
                    .catch { handleStreamError("admin_requests", it) }
                    .collect { reqs -> _uiState.update { it.copy(adminRequests = reqs) } }
            }
            viewModelScope.launch {
                repository.observeFraudAlertsForAdmin()
                    .catch { handleStreamError("fraud_alerts", it) }
                    .collect { alerts -> _uiState.update { it.copy(fraudAlerts = alerts) } }
            }
            viewModelScope.launch {
                repository.observeAllResellersForAdmin()
                    .catch { handleStreamError("admin_resellers", it) }
                    .collect { list -> _uiState.update { it.copy(adminResellers = list) } }
            }
            viewModelScope.launch {
                repository.observeAllResellerInvitesForAdmin()
                    .catch { handleStreamError("admin_reseller_invites", it) }
                    .collect { list -> _uiState.update { it.copy(adminResellerInvites = list) } }
            }
            viewModelScope.launch {
                repository.observeAllBetsForAdmin()
                    .catch { handleStreamError("admin_bets", it) }
                    .collect { bets -> _uiState.update { it.copy(adminBets = bets) } }
            }
            viewModelScope.launch {
                repository.observeAllResellerApplicationsForAdmin()
                    .catch { handleStreamError("admin_reseller_apps", it) }
                    .collect { apps -> _uiState.update { it.copy(adminResellerApplications = apps) } }
            }
            viewModelScope.launch {
                repository.observeAllResellerTopUpRequestsForAdmin()
                    .catch { handleStreamError("admin_reseller_topup_requests", it) }
                    .collect { list -> _uiState.update { it.copy(adminResellerTopUpRequests = list) } }
            }
            viewModelScope.launch {
                repository.observeNotificationsForAdmin()
                    .catch { handleStreamError("admin_notifications", it) }
                    .collect { list -> _uiState.update { it.copy(adminNotifications = list) } }
            }
        }
    }

    private fun handleStreamError(stream: String, error: Throwable) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val root = firestoreError ?: error
        Log.w(TAG, "Stream $stream failed", root)
        _uiState.update { it.copy(isLoading = false, errorMessage = root.localizedMessage ?: "Connection error") }
    }

    // --- Navigation & Language ---

    fun selectTab(tab: AppDestination) {
        val role = _uiState.value.effectiveRole
        val allowed = when (tab) {
            AppDestination.RESELLER -> role == UserRole.RESELLER || role == UserRole.ADMIN
            AppDestination.ADMIN -> role == UserRole.ADMIN
            else -> true
        }
        if (allowed) {
            _uiState.update { it.copy(activeTab = tab) }
        }
    }

    fun toggleLanguage() {
        val next = if (_uiState.value.language == AppLanguage.BN) AppLanguage.EN else AppLanguage.BN
        _uiState.update { it.copy(language = next) }
        viewModelScope.launch {
            repository.updateLanguage(next)
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedbackMessage = null, errorMessage = null) }
    }

    // --- Game Board Actions ---

    fun toggleSound() {
        val nextMuted = !_uiState.value.isSoundMuted
        soundManager.isMuted = nextMuted
        _uiState.update { it.copy(isSoundMuted = nextMuted) }
    }

    fun selectChip(amount: Int) {
        if (_uiState.value.phase == GamePhase.ROLLING) return
        val clean = amount.coerceIn(1, 100_000)
        soundManager.playChipSelect()
        _uiState.update { it.copy(selectedChip = clean) }
    }

    fun setCustomStake(amount: Int) {
        val state = _uiState.value
        if (state.phase == GamePhase.ROLLING) return
        val balance = state.profile?.balance ?: 0.0
        if (amount <= 0) {
            _uiState.update { it.copy(errorMessage = state.strings.invalidAmount) }
            return
        }
        if (amount.toDouble() > balance && balance > 0.0) {
            _uiState.update { it.copy(errorMessage = state.strings.insufficientBalance) }
            return
        }
        soundManager.playChipSelect()
        _uiState.update { it.copy(selectedChip = amount.coerceIn(1, 100_000)) }
    }

    private fun startBettingCountdown() {
        bettingTimerJob?.cancel()
        bettingTimerJob = viewModelScope.launch {
            var remaining = 10
            while (remaining > 0 && _uiState.value.phase == GamePhase.BETTING) {
                _uiState.update { it.copy(secondsLeft = remaining) }
                delay(1000L)
                remaining -= 1
            }
            if (_uiState.value.phase == GamePhase.BETTING) {
                _uiState.update { it.copy(secondsLeft = 0) }
            }
        }
    }

    fun tapSlot(slotId: Int) {
        val state = _uiState.value
        if (state.phase == GamePhase.ROLLING) return
        val balance = state.profile?.balance ?: 0.0
        val wasResult = state.phase == GamePhase.RESULT
        val baseBets = if (wasResult) emptyMap() else state.betsBySlot
        val nextTotal = baseBets.values.sum() + state.selectedChip
        if (nextTotal > balance) {
            _uiState.update { it.copy(errorMessage = state.strings.insufficientBalance) }
            return
        }
        soundManager.playBetPlace()
        val currentStake = baseBets[slotId] ?: 0.0
        _uiState.update {
            it.copy(
                phase = GamePhase.BETTING,
                lastResult = if (wasResult) null else it.lastResult,
                secondsLeft = if (wasResult) 10 else it.secondsLeft,
                betsBySlot = baseBets + (slotId to (currentStake + state.selectedChip.toDouble()))
            )
        }
        if (wasResult) {
            startBettingCountdown()
        }
    }

    fun clearBets() {
        if (_uiState.value.phase == GamePhase.ROLLING) return
        bettingTimerJob?.cancel()
        soundManager.playClear()
        _uiState.update {
            it.copy(
                betsBySlot = emptyMap(),
                phase = GamePhase.BETTING,
                lastResult = null,
                secondsLeft = 10
            )
        }
    }

    fun startNewRound() {
        if (_uiState.value.phase == GamePhase.ROLLING) return
        soundManager.playChipSelect()
        _uiState.update {
            it.copy(
                phase = GamePhase.BETTING,
                lastResult = null,
                secondsLeft = 10,
                betsBySlot = emptyMap(),
                activeSweepSlot = 0
            )
        }
        startBettingCountdown()
    }

    fun confirmAndRoll() {
        val state = _uiState.value
        val sec = securityGuardCheck()
        if (!sec.isSafe) {
            val reason = sec.primaryReason ?: "Security check failed"
            _uiState.update {
                it.copy(
                    securityBlockedReason = reason,
                    errorMessage = if (state.language == AppLanguage.BN) {
                        "নিরাপত্তা ঝুঁকি শনাক্ত হয়েছে ($reason) — খেলা বন্ধ রাখা হয়েছে।"
                    } else {
                        "Blocked for security: $reason"
                    }
                )
            }
            return
        }
        if (state.phase == GamePhase.ROLLING) return
        if (state.betsBySlot.isEmpty() || state.totalBet <= 0.0) {
            _uiState.update { it.copy(errorMessage = state.strings.selectAtLeastOne) }
            return
        }
        val balance = state.profile?.balance ?: 0.0
        if (state.totalBet > balance) {
            _uiState.update { it.copy(errorMessage = state.strings.insufficientBalance) }
            return
        }

        bettingTimerJob?.cancel()
        val selections = state.betsBySlot.toMap()
        // Normal Mode = null (pure fair random dice). Only use win-rate targeting when Admin explicitly sets customWinRate!
        val customWinRate = if (state.profile?.customWinRate == true) {
            state.profile.winRatePercent.toInt().coerceIn(0, 100)
        } else {
            null
        }
        val settled = DiceEngine.rollRound(selections, customWinRate)

        val preRoundProfile = state.profile ?: return
        val stake = round2(settled.totalStake)
        val payout = round2(settled.totalPayout)
        val stakedBalance = round2((preRoundProfile.balance - stake).coerceAtLeast(0.0))
        val settledBalance = round2((preRoundProfile.balance - stake + payout).coerceAtLeast(0.0))
        val nextBetsCount = preRoundProfile.totalBetsPlaced + 1L

        rollingJob?.cancel()
        rollingJob = viewModelScope.launch {
            inFlightRoundSettlement = true
            try {
                // Immediately deduct stake from displayed balance when the round starts!
                _uiState.update {
                    it.copy(
                        phase = GamePhase.ROLLING,
                        secondsLeft = 3,
                        lastResult = null,
                        errorMessage = null,
                        profile = it.profile?.copy(balance = stakedBalance)
                    )
                }

                // Fast ~1.3s rolling lighting animation (16 ticks of 80ms) with synced dice rattle SFX
                for (tick in 0 until 16) {
                    val secsRemaining = 3 - (tick / 6)
                    val sweep = (tick % 6) + 1
                    val preview = List(6) { Random.nextInt(1, 7) }
                    if (tick % 2 == 0) {
                        soundManager.playRollTick(tick / 2)
                    }
                    _uiState.update {
                        it.copy(
                            secondsLeft = secsRemaining.coerceIn(1, 3),
                            activeSweepSlot = sweep,
                            rollingPreviewDice = preview
                        )
                    }
                    delay(80L)
                }

                // Land all 6 dice, play Win/Loss fanfare & immediately update balance (WIN adds payout, LOSS keeps stake deducted!)
                if (settled.isWin) {
                    soundManager.playWin()
                } else {
                    soundManager.playLoss()
                }
                lastSettledBetsCount = nextBetsCount
                _uiState.update {
                    it.copy(
                        secondsLeft = 0,
                        activeSweepSlot = 0,
                        rollingPreviewDice = settled.rolledDice,
                        lastResult = settled,
                        phase = GamePhase.RESULT,
                        profile = (it.profile ?: preRoundProfile).copy(
                            balance = settledBalance,
                            totalStaked = round2(preRoundProfile.totalStaked + stake),
                            totalWinnings = round2(preRoundProfile.totalWinnings + payout),
                            totalBetsPlaced = nextBetsCount
                        )
                    )
                }

                // Commit round settlement atomically in Firestore without being interrupted
                val result = withContext(NonCancellable) {
                    repository.settleGameRound(settled)
                }
                result.onSuccess { serverBalance ->
                    val cleanServer = round2(serverBalance)
                    inFlightRoundSettlement = false
                    _uiState.update {
                        it.copy(
                            profile = it.profile?.copy(
                                balance = cleanServer,
                                totalStaked = round2(preRoundProfile.totalStaked + stake),
                                totalWinnings = round2(preRoundProfile.totalWinnings + payout),
                                totalBetsPlaced = nextBetsCount
                            )
                        )
                    }
                }.onFailure { err ->
                    inFlightRoundSettlement = false
                    lastSettledBetsCount = preRoundProfile.totalBetsPlaced
                    _uiState.update {
                        it.copy(
                            profile = preRoundProfile,
                            errorMessage = err.localizedMessage ?: "Failed to save round balance"
                        )
                    }
                }
            } catch (e: CancellationException) {
                inFlightRoundSettlement = false
                lastSettledBetsCount = preRoundProfile.totalBetsPlaced
                _uiState.update { it.copy(profile = preRoundProfile, phase = GamePhase.BETTING) }
                throw e
            }
        }
    }

    // --- Wallet Actions ---

    fun submitWalletRequest(
        type: WalletRequestType,
        method: PaymentMethod,
        accountNumber: String,
        transactionId: String,
        amountRaw: String,
        receiverType: ReceiverType = ReceiverType.ADMIN,
        resellerCodeOverride: String = ""
    ) {
        val state = _uiState.value
        val sec = securityGuardCheck()
        if (!sec.isSafe) {
            val reason = sec.primaryReason ?: "Security check failed"
            _uiState.update {
                it.copy(
                    securityBlockedReason = reason,
                    errorMessage = if (state.language == AppLanguage.BN) {
                        "নিরাপত্তা ঝুঁকি শনাক্ত হয়েছে ($reason) — লেনদেন বন্ধ রাখা হয়েছে।"
                    } else {
                        "Blocked for security: $reason"
                    }
                )
            }
            return
        }
        val profile = state.profile ?: return
        val amount = amountRaw.toDoubleOrNull()
        if (amount == null || amount < 1.0 || amount > 500000.0) {
            _uiState.update { it.copy(errorMessage = state.strings.invalidAmount) }
            return
        }
        if (accountNumber.trim().length < 6) {
            _uiState.update { it.copy(errorMessage = state.strings.invalidAccount) }
            return
        }
        if (type == WalletRequestType.DEPOSIT && transactionId.trim().isEmpty()) {
            _uiState.update { it.copy(errorMessage = state.strings.missingTrxId) }
            return
        }
        if (type == WalletRequestType.WITHDRAW && profile.balance < amount) {
            _uiState.update { it.copy(errorMessage = state.strings.insufficientBalance) }
            return
        }
        if (receiverType == ReceiverType.RESELLER &&
            profile.assignedResellerId.isBlank() &&
            !resellerCodeOverride.trim().matches(Regex("^[0-9]{6}$"))
        ) {
            _uiState.update {
                it.copy(
                    errorMessage = if (state.language == AppLanguage.BN) {
                        "রিসেলারের ৬-অঙ্কের কোড দিন অথবা রিসিভার হিসেবে Admin সিলেক্ট করুন।"
                    } else {
                        "Enter a 6-digit reseller code or choose Admin as receiver."
                    }
                )
            }
            return
        }

        viewModelScope.launch {
            repository.submitWalletRequest(
                profile = profile,
                type = type,
                method = method,
                accountNumber = accountNumber,
                transactionId = transactionId,
                amount = amount,
                receiverType = receiverType,
                resellerCodeOverride = resellerCodeOverride
            ).onSuccess {
                _uiState.update { it.copy(feedbackMessage = state.strings.requestSubmitted) }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Request failed") }
            }
        }
    }

    fun clearTransferLookup() {
        _uiState.update {
            it.copy(
                transferRecipientName = null,
                transferRecipientShortId = null,
                transferRecipientError = null,
                isLookingUpRecipient = false
            )
        }
    }

    fun lookupTransferRecipient(rawShortId: String) {
        val state = _uiState.value
        val clean = rawShortId.trim().uppercase()
        if (clean.length < 4) {
            _uiState.update {
                it.copy(
                    transferRecipientName = null,
                    transferRecipientShortId = null,
                    transferRecipientError = if (state.language == AppLanguage.BN) "সঠিক ৬-অক্ষরের ইউজার আইডি দিন" else "Enter a valid 6-character User ID"
                )
            }
            return
        }
        if (clean == state.profile?.shortId) {
            _uiState.update {
                it.copy(
                    transferRecipientName = null,
                    transferRecipientShortId = null,
                    transferRecipientError = if (state.language == AppLanguage.BN) "নিজের আইডিতে টাকা পাঠানো যাবে না" else "You cannot send money to yourself"
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isLookingUpRecipient = true, transferRecipientError = null) }
            repository.lookupUserByShortId(clean)
                .onSuccess { entry ->
                    _uiState.update {
                        it.copy(
                            isLookingUpRecipient = false,
                            transferRecipientName = entry.displayName.ifBlank { "Player" },
                            transferRecipientShortId = entry.shortId,
                            transferRecipientError = null
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isLookingUpRecipient = false,
                            transferRecipientName = null,
                            transferRecipientShortId = null,
                            transferRecipientError = err.localizedMessage ?: "User ID not found"
                        )
                    }
                }
        }
    }

    fun sendUserTransfer(recipientShortId: String, amountRaw: String, note: String = "") {
        val state = _uiState.value
        val sec = securityGuardCheck()
        if (!sec.isSafe) {
            val reason = sec.primaryReason ?: "Security check failed"
            _uiState.update {
                it.copy(
                    securityBlockedReason = reason,
                    errorMessage = if (state.language == AppLanguage.BN) {
                        "নিরাপত্তা ঝুঁকি শনাক্ত হয়েছে ($reason) — ট্রান্সফার বন্ধ রাখা হয়েছে।"
                    } else {
                        "Blocked for security: $reason"
                    }
                )
            }
            return
        }
        val profile = state.profile ?: return
        val amount = amountRaw.toDoubleOrNull()
        if (amount == null || amount < 1.0 || amount > 100_000.0) {
            _uiState.update {
                it.copy(
                    errorMessage = if (state.language == AppLanguage.BN) "সঠিক পরিমাণ লিখুন (৳১ - ৳১০০,০০০)" else "Enter a valid amount (৳1 - ৳100,000)"
                )
            }
            return
        }
        if (amount > profile.balance + 0.001) {
            _uiState.update {
                it.copy(
                    errorMessage = if (state.language == AppLanguage.BN) {
                        "পর্যাপ্ত ব্যালেন্স নেই — অনুগ্রহ করে আগে ডিপোজিট করুন।"
                    } else {
                        "Insufficient balance — please Deposit first."
                    }
                )
            }
            return
        }
        if (recipientShortId.trim().uppercase() == profile.shortId) {
            _uiState.update {
                it.copy(
                    errorMessage = if (state.language == AppLanguage.BN) "নিজের আইডিতে টাকা পাঠানো যাবে না" else "You cannot send money to yourself"
                )
            }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSendingTransfer = true) }
            repository.sendUserTransfer(profile, recipientShortId, amount, note)
                .onSuccess { tx ->
                    val msg = if (state.language == AppLanguage.BN) {
                        "${tx.recipientName} (${tx.recipientShortId})-কে ৳${"%.0f".format(tx.amount)} পাঠানো হয়েছে!"
                    } else {
                        "Sent ৳${"%.0f".format(tx.amount)} to ${tx.recipientName} (${tx.recipientShortId})!"
                    }
                    _uiState.update {
                        it.copy(
                            isSendingTransfer = false,
                            profile = it.profile?.copy(
                                balance = round2((it.profile.balance - tx.amount).coerceAtLeast(0.0)),
                                totalSent = round2(it.profile.totalSent + tx.amount)
                            ),
                            transferRecipientName = null,
                            transferRecipientShortId = null,
                            transferRecipientError = null,
                            feedbackMessage = msg
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update {
                        it.copy(
                            isSendingTransfer = false,
                            errorMessage = err.localizedMessage ?: "Transfer failed"
                        )
                    }
                }
        }
    }

    fun submitResellerApplication(name: String, phone: String, note: String) {
        val state = _uiState.value
        val profile = state.profile ?: return
        viewModelScope.launch {
            repository.submitResellerApplication(profile, name, phone, note)
                .onSuccess {
                    val msg = if (state.language == AppLanguage.BN) {
                        "রিসেলার আবেদন সফলভাবে অ্যাডমিনের কাছে পাঠানো হয়েছে!"
                    } else {
                        "Reseller application submitted! Waiting for Admin approval."
                    }
                    _uiState.update { it.copy(feedbackMessage = msg) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Application failed") }
                }
        }
    }

    fun processResellerApplication(app: ResellerApplication, approve: Boolean) {
        viewModelScope.launch {
            repository.adminProcessResellerApplication(app, approve)
                .onSuccess { msg ->
                    _uiState.update { it.copy(feedbackMessage = msg) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Action failed") }
                }
        }
    }

    // --- Profile Actions ---

    fun saveProfile(displayName: String, mobileNumber: String) {
        val state = _uiState.value
        viewModelScope.launch {
            repository.updateProfile(displayName, mobileNumber, state.language)
                .onSuccess { _uiState.update { it.copy(feedbackMessage = state.strings.profileSaved) } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Save failed") } }
        }
    }

    // --- Reseller & Admin Actions ---

    fun processWalletRequest(request: WalletRequest, approve: Boolean, note: String = "") {
        val isAdmin = _uiState.value.effectiveRole == UserRole.ADMIN
        viewModelScope.launch {
            repository.processWalletRequest(request, approve, note, isAdminOperator = isAdmin)
                .onSuccess { outcome ->
                    val msg = if (approve) {
                        val base = if (outcome.bonusApplied > 0.0) {
                            "Approved ৳${"%.0f".format(request.amount)} (+৳${"%.0f".format(outcome.bonusApplied)} bonus)"
                        } else {
                            "Approved ৳${"%.0f".format(request.amount)}"
                        }
                        if (outcome.updatedAdminBalance != null) {
                            "$base • Balance: ৳${"%.0f".format(outcome.updatedAdminBalance)}"
                        } else {
                            base
                        }
                    } else {
                        "Rejected request"
                    }
                    _uiState.update { state ->
                        val updatedProfile = if (outcome.updatedAdminBalance != null && state.profile != null) {
                            state.profile.copy(balance = outcome.updatedAdminBalance)
                        } else {
                            state.profile
                        }
                        state.copy(profile = updatedProfile, feedbackMessage = msg)
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Action failed") }
                }
        }
    }

    fun adminTopUpOwnBalance(amount: Double) {
        viewModelScope.launch {
            repository.adminTopUpOwnBalance(amount)
                .onSuccess { newBal ->
                    _uiState.update { state ->
                        val updatedProfile = state.profile?.copy(
                            balance = newBal,
                            totalDeposited = state.profile.totalDeposited + amount
                        )
                        state.copy(
                            profile = updatedProfile,
                            feedbackMessage = "Admin balance updated: ৳${"%.0f".format(newBal)}"
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Top-up failed") }
                }
        }
    }

    fun submitResellerTopUpRequest(
        amount: Double,
        method: PaymentMethod,
        accountNumber: String,
        transactionId: String,
        note: String
    ) {
        val state = _uiState.value
        val reseller = state.assignedReseller ?: run {
            _uiState.update { it.copy(errorMessage = "Reseller account not loaded yet.") }
            return
        }
        val sec = securityGuardCheck()
        if (!sec.isSafe) {
            _uiState.update { it.copy(securityBlockedReason = sec.primaryReason, errorMessage = sec.primaryReason ?: "Security check failed") }
            return
        }
        viewModelScope.launch {
            repository.submitResellerTopUpRequest(
                reseller = reseller,
                amount = amount,
                method = method,
                accountNumber = accountNumber,
                transactionId = transactionId,
                note = note
            ).onSuccess {
                val msg = if (state.language == AppLanguage.BN) {
                    "৳${"%.0f".format(amount)} ব্যালেন্স রিকোয়েস্ট অ্যাডমিনের কাছে পাঠানো হয়েছে!"
                } else {
                    "Top-up request for ৳${"%.0f".format(amount)} sent to Admin!"
                }
                _uiState.update { it.copy(feedbackMessage = msg) }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Request failed") }
            }
        }
    }

    fun adminProcessResellerTopUpRequest(request: ResellerTopUpRequest, approve: Boolean, adminNote: String = "") {
        viewModelScope.launch {
            repository.adminProcessResellerTopUpRequest(request, approve, adminNote)
                .onSuccess { newBal ->
                    val msg = if (approve) {
                        "Approved ৳${"%.0f".format(request.amount)} for ${request.resellerName} (New: ৳${"%.0f".format(newBal)})"
                    } else {
                        "Rejected top-up request from ${request.resellerName}"
                    }
                    _uiState.update { it.copy(feedbackMessage = msg) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Action failed") }
                }
        }
    }

    fun adminTopUpResellerBalance(reseller: ResellerAccount, amountDelta: Double) {
        val rid = reseller.resellerId.ifBlank { reseller.id }
        viewModelScope.launch {
            repository.adminTopUpResellerBalance(rid, amountDelta)
                .onSuccess { newBal ->
                    _uiState.update {
                        it.copy(feedbackMessage = "${reseller.displayName} balance: ৳${"%.0f".format(newBal)}")
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Reseller balance update failed") }
                }
        }
    }

    fun adminAssignUserToReseller(targetUserId: String, resellerId: String, referralCode: String = "") {
        viewModelScope.launch {
            repository.adminAssignUserToReseller(targetUserId, resellerId, referralCode)
                .onSuccess {
                    val msg = if (resellerId.isBlank()) "User unassigned from reseller" else "User assigned to reseller"
                    _uiState.update { it.copy(feedbackMessage = msg) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Assignment failed") }
                }
        }
    }

    fun saveBonusOffer(
        existingId: String?,
        title: String,
        description: String,
        minDepositAmount: Double,
        bonusAmount: Double,
        mode: String,
        active: Boolean
    ) {
        viewModelScope.launch {
            repository.adminSaveBonusOffer(existingId, title, description, minDepositAmount, bonusAmount, mode, active)
                .onSuccess {
                    val msg = if (existingId.isNullOrBlank()) "Bonus offer created" else "Bonus offer updated"
                    _uiState.update { it.copy(feedbackMessage = msg) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to save offer") }
                }
        }
    }

    fun toggleBonusOffer(offer: BonusOffer, active: Boolean) {
        viewModelScope.launch {
            repository.adminToggleBonusOffer(offer, active)
                .onSuccess {
                    val status = if (active) "activated" else "paused"
                    _uiState.update { it.copy(feedbackMessage = "${offer.title} $status") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to toggle offer") }
                }
        }
    }

    fun deleteBonusOffer(offerId: String) {
        viewModelScope.launch {
            repository.adminDeleteBonusOffer(offerId)
                .onSuccess { _uiState.update { it.copy(feedbackMessage = "Bonus offer deleted") } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to delete offer") } }
        }
    }

    fun sendManualBonus(offer: BonusOffer, targetUserId: String?) {
        viewModelScope.launch {
            repository.adminSendManualBonus(offer, targetUserId)
                .onSuccess { count ->
                    val label = if (targetUserId.isNullOrBlank()) "$count user(s)" else "selected user"
                    _uiState.update {
                        it.copy(feedbackMessage = "Sent ৳${"%.0f".format(offer.bonusAmount)} bonus to $label!")
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Bonus grant failed") }
                }
        }
    }

    fun markNotificationsRead(ids: List<String>) {
        if (ids.isEmpty()) return
        viewModelScope.launch {
            repository.markAllNotificationsRead(ids)
        }
    }

    fun updateUserRisk(targetUserId: String, winRatePercent: Int, resellerId: String) {
        viewModelScope.launch {
            repository.adminUpdateUserRisk(targetUserId, winRatePercent, resellerId)
                .onSuccess {
                    _uiState.update { it.copy(feedbackMessage = "Win rate updated to $winRatePercent%") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Update failed") }
                }
        }
    }

    fun quickSetUserWinRate(targetUserId: String, winRatePercent: Int, customWinRate: Boolean) {
        viewModelScope.launch {
            repository.adminQuickSetWinRate(targetUserId, winRatePercent, customWinRate)
                .onSuccess {
                    val msg = if (customWinRate) {
                        "Win rate set immediately to ${winRatePercent.coerceIn(0, 100)}%"
                    } else {
                        "Player reset to Normal Mode (Global ${uiState.value.platformConfig.defaultWinRatePercent}%)"
                    }
                    _uiState.update { it.copy(feedbackMessage = msg) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Win rate update failed") }
                }
        }
    }

    fun resolveFraudAlert(alert: FraudAlert) {
        viewModelScope.launch {
            repository.adminResolveFraudAlert(alert)
                .onSuccess { _uiState.update { it.copy(feedbackMessage = "Fraud alert resolved") } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed") } }
        }
    }

    fun completeRegistration(
        username: String,
        mobileNumber: String,
        email: String,
        plainPassword: String
    ) {
        viewModelScope.launch {
            repository.completeUserRegistration(username, mobileNumber, email, plainPassword)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            needsRegistrationCompletion = false,
                            feedbackMessage = "Registration complete! Welcome to LUX Dice."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Registration failed") }
                }
        }
    }

    fun updateUserFull(
        targetUserId: String,
        displayName: String,
        mobileNumber: String,
        winRatePercent: Int,
        customWinRate: Boolean,
        assignedResellerId: String,
        newBalance: Double,
        accountStatus: AccountStatus,
        clearFraudFlag: Boolean
    ) {
        viewModelScope.launch {
            repository.adminUpdateUserFull(
                targetUserId, displayName, mobileNumber, winRatePercent, customWinRate,
                assignedResellerId, newBalance, accountStatus, clearFraudFlag
            ).onSuccess {
                _uiState.update { it.copy(feedbackMessage = "User updated successfully") }
            }.onFailure { err ->
                _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "User update failed") }
            }
        }
    }

    fun applyWinRateToAllUsers(winRatePercent: Int) {
        viewModelScope.launch {
            repository.adminApplyWinRateToAllUsers(winRatePercent)
                .onSuccess { count ->
                    _uiState.update { it.copy(feedbackMessage = "Applied $winRatePercent% win rate to $count users") }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to update all users") }
                }
        }
    }

    fun createReseller(
        uid: String,
        name: String,
        email: String,
        bkash: String,
        nagad: String,
        referralCode: String = "",
        loginId: String = "",
        plainPassword: String = ""
    ) {
        viewModelScope.launch {
            // Auto-link to existing user UID if email matches and UID left blank!
            val resolvedUid = uid.trim().ifBlank {
                _uiState.value.adminUsers.firstOrNull {
                    it.email.equals(email.trim(), ignoreCase = true)
                }?.userId.orEmpty()
            }
            repository.adminCreateReseller(resolvedUid, name, email, bkash, nagad, referralCode, loginId, plainPassword)
                .onSuccess { activatedDirectly ->
                    val msg = if (activatedDirectly) {
                        "Reseller created & activated!"
                    } else {
                        "Reseller ready! They can now log in with Gmail, Reseller ID ($loginId), & password."
                    }
                    _uiState.update { it.copy(feedbackMessage = msg) }
                }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to create reseller") } }
        }
    }

    fun deleteResellerInvite(invite: ResellerInvite) {
        viewModelScope.launch {
            repository.adminDeleteResellerInvite(invite)
                .onSuccess { _uiState.update { it.copy(feedbackMessage = "Pending reseller invite removed") } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to remove invite") } }
        }
    }

    fun updateReseller(
        existing: ResellerAccount,
        name: String,
        email: String,
        bkash: String,
        nagad: String,
        referralCode: String,
        loginId: String,
        newPlainPassword: String
    ) {
        viewModelScope.launch {
            repository.adminUpdateReseller(existing, name, email, bkash, nagad, referralCode, loginId, newPlainPassword)
                .onSuccess { _uiState.update { it.copy(feedbackMessage = "Reseller updated") } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to update reseller") } }
        }
    }

    fun setResellerActive(reseller: ResellerAccount, active: Boolean) {
        viewModelScope.launch {
            repository.adminSetResellerActive(reseller, active)
                .onSuccess {
                    val label = if (active) "activated" else "suspended"
                    _uiState.update { it.copy(feedbackMessage = "${reseller.displayName} $label") }
                }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Status update failed") } }
        }
    }

    fun saveResellerOwnProfile(displayName: String, bkash: String, nagad: String) {
        viewModelScope.launch {
            repository.resellerUpdateOwnProfile(displayName, bkash, nagad)
                .onSuccess { _uiState.update { it.copy(feedbackMessage = "Reseller profile updated") } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to save profile") } }
        }
    }

    fun savePlatformConfig(defaultWinRate: Int, bkash: String, nagad: String) {
        viewModelScope.launch {
            repository.adminSavePlatformConfig(defaultWinRate, bkash, nagad)
                .onSuccess { _uiState.update { it.copy(feedbackMessage = "Platform settings saved (Win rate: ${defaultWinRate.coerceIn(0, 100)}%)") } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed") } }
        }
    }

    fun updateUserAccountStatus(targetUserId: String, status: AccountStatus) {
        viewModelScope.launch {
            repository.adminUpdateUserAccountStatus(targetUserId, status)
                .onSuccess { _uiState.update { it.copy(feedbackMessage = "User status: ${status.name}") } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed") } }
        }
    }

    fun saveSymbolRiskControls(maxPayouts: Map<String, Long>, odds: Map<String, Double>) {
        viewModelScope.launch {
            repository.adminSaveSymbolRiskControls(maxPayouts, odds)
                .onSuccess { _uiState.update { it.copy(feedbackMessage = "Symbol payout limits saved") } }
                .onFailure { err -> _uiState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed") } }
        }
    }

    override fun onCleared() {
        super.onCleared()
        rollingJob?.cancel()
        resellerPublicJob?.cancel()
        soundManager.release()
    }

    private companion object {
        const val TAG = "LuxViewModel"
    }
}
