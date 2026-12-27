package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.math.abs
import kotlin.math.round
import kotlin.random.Random

private fun round2(v: Double): Double = round(v * 100.0) / 100.0

class LuxRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun mapError(error: Throwable, op: OperationType, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exception = firestoreError ?: (error as? Exception)
        if (exception != null) {
            handleFirestoreError(exception, op, path)
        }
    }

    suspend fun lookupResellerByReferralCode(code: String): Pair<String, String>? {
        val clean = code.trim()
        if (!clean.matches(Regex("^[0-9]{6}$"))) return null
        return try {
            val snap = db.collection("reseller_codes").document(clean).get().await()
            if (!snap.exists()) return null
            val active = snap.getBoolean("active") ?: false
            val resellerId = snap.getString("resellerId").orEmpty()
            val displayName = snap.getString("displayName").orEmpty()
            if (active && resellerId.isNotBlank()) resellerId to displayName else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "reseller_codes/$clean")
            null
        }
    }

    suspend fun findFirstActiveReseller(): Triple<String, String, String>? {
        return try {
            val snap = db.collection("reseller_codes")
                .whereEqualTo("active", true)
                .limit(1)
                .get()
                .await()
            val doc = snap.documents.firstOrNull() ?: return null
            val resellerId = doc.getString("resellerId").orEmpty()
            val displayName = doc.getString("displayName").orEmpty()
            val code = doc.id
            if (resellerId.isNotBlank() && code.matches(Regex("^[0-9]{6}$"))) {
                Triple(resellerId, displayName, code)
            } else null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "reseller_codes")
            null
        }
    }

    suspend fun ensureUserProfile(
        user: FirebaseUser,
        referralCode: String = "",
        regUsername: String = "",
        regDisplayName: String = "",
        regMobileNumber: String = "",
        regEmail: String = "",
        regPlainPassword: String = ""
    ): Result<UserProfile> {
        val path = "users/${user.uid}"
        return try {
            val docRef = db.collection("users").document(user.uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(id = user.uid, userId = user.uid)
                publishUserDirectorySafe(
                    uid = user.uid,
                    displayName = existing.displayName.ifBlank { user.displayName ?: "Player" },
                    active = existing.parsedAccountStatus == AccountStatus.ACTIVE
                )
                return Result.success(existing)
            }
            val isBootstrapAdmin = user.isEmailVerified &&
                user.email.equals(ADMIN_BOOTSTRAP_EMAIL, ignoreCase = true)
            val initialRole = if (isBootstrapAdmin) UserRole.ADMIN.name else UserRole.USER.name
            val cleanUsername = regUsername.trim().take(40)
            val initialName = (regDisplayName.trim().takeIf { it.isNotBlank() }
                ?: cleanUsername.takeIf { it.isNotBlank() }
                ?: user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "LUX Player").take(60)
            val initialMobile = (regMobileNumber.trim().takeIf { it.isNotBlank() }
                ?: user.phoneNumber.orEmpty()).take(20)
            val initialEmail = (regEmail.trim().takeIf { it.isNotBlank() }
                ?: user.email.orEmpty()).take(120)

            val cleanCode = referralCode.trim()
            val linkedReseller = if (!isBootstrapAdmin && cleanCode.matches(Regex("^[0-9]{6}$"))) {
                lookupResellerByReferralCode(cleanCode)?.let { Triple(it.first, it.second, cleanCode) }
            } else null
            // If no referral code was entered (or invalid), auto-assign to the first active reseller
            val resolvedReseller = linkedReseller ?: if (!isBootstrapAdmin) {
                findFirstActiveReseller()
            } else null

            val assignedResellerId = resolvedReseller?.first.orEmpty()
            val savedCode = resolvedReseller?.third.orEmpty()

            val payload = mutableMapOf<String, Any>(
                "userId" to user.uid,
                "username" to cleanUsername,
                "displayName" to initialName,
                "mobileNumber" to initialMobile,
                "email" to initialEmail,
                "role" to initialRole,
                "balance" to STARTER_BONUS_AMOUNT,
                "starterBonus" to STARTER_BONUS_AMOUNT,
                "totalDeposited" to 0.0,
                "totalWithdrawn" to 0.0,
                "totalStaked" to 0.0,
                "totalWinnings" to 0.0,
                "totalBonusReceived" to 0.0,
                "totalBetsPlaced" to 0L,
                "winRatePercent" to DEFAULT_WIN_RATE_PERCENT.toLong(),
                "customWinRate" to false,
                "assignedResellerId" to assignedResellerId,
                "referralCode" to savedCode,
                "fraudFlag" to false,
                "fraudReason" to "",
                "accountStatus" to AccountStatus.ACTIVE.name,
                "language" to AppLanguage.EN.code,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (regPlainPassword.isNotBlank()) {
                val salt = PasswordHasher.generateSaltHex()
                val hash = PasswordHasher.hashPassword(regPlainPassword.trim(), salt)
                payload["passwordSalt"] = salt
                payload["passwordHash"] = hash
                payload["registrationCompleted"] = true
            } else if (isBootstrapAdmin) {
                payload["registrationCompleted"] = true
            }
            docRef.set(payload).await()
            publishUserDirectorySafe(uid = user.uid, displayName = initialName, active = true)
            val created = docRef.get().await()
                .toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: UserProfile(
                    id = user.uid,
                    userId = user.uid,
                    username = cleanUsername,
                    displayName = initialName,
                    mobileNumber = initialMobile,
                    email = initialEmail,
                    role = initialRole,
                    assignedResellerId = assignedResellerId,
                    referralCode = savedCode,
                    registrationCompleted = regPlainPassword.isNotBlank() || isBootstrapAdmin,
                    language = AppLanguage.EN.code
                )
            Result.success(created)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completeUserRegistration(
        username: String,
        mobileNumber: String,
        email: String,
        plainPassword: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "users/$uid"
        return try {
            val cleanUsername = username.trim().take(40)
            require(cleanUsername.length >= 2) { "Enter a username (at least 2 characters)" }
            val cleanMobile = mobileNumber.trim().take(20)
            val cleanEmail = email.trim().take(120)
            val hasValidMobile = cleanMobile.filter { it.isDigit() }.length >= 10
            val hasValidEmail = cleanEmail.contains("@")
            require(hasValidMobile || hasValidEmail) { "Enter a valid mobile number or email" }
            require(plainPassword.trim().length >= 6) { "Password must be at least 6 characters" }
            val salt = PasswordHasher.generateSaltHex()
            val hash = PasswordHasher.hashPassword(plainPassword.trim(), salt)
            db.collection("users").document(uid).update(
                mapOf(
                    "username" to cleanUsername,
                    "displayName" to cleanUsername.take(60),
                    "mobileNumber" to cleanMobile,
                    "email" to cleanEmail,
                    "passwordSalt" to salt,
                    "passwordHash" to hash,
                    "registrationCompleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            publishUserDirectorySafe(uid = uid, displayName = cleanUsername.take(60), active = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyUserLogin(
        uid: String,
        identifier: String,
        plainPassword: String
    ): Result<UserProfile> {
        val path = "users/$uid"
        return try {
            val snap = db.collection("users").document(uid).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("Account not registered yet. Please use the Register tab."))
            }
            val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Profile could not be loaded."))
            if (profile.passwordHash.isBlank() || profile.passwordSalt.isBlank()) {
                // Legacy Google-only account — allow login cleanly
                return Result.success(profile)
            }
            val idTrim = identifier.trim()
            val idDigits = idTrim.filter { it.isDigit() }
            val profileDigits = profile.mobileNumber.filter { it.isDigit() }
            val matchesId = idTrim.isBlank() ||
                idTrim.equals(profile.email, ignoreCase = true) ||
                idTrim.equals(profile.username, ignoreCase = true) ||
                idTrim.equals(profile.displayName, ignoreCase = true) ||
                (idDigits.length >= 6 && profileDigits.isNotEmpty() && idDigits == profileDigits)
            if (!matchesId) {
                return Result.failure(IllegalStateException("Username, Mobile Number, or Email does not match this account."))
            }
            if (!PasswordHasher.verify(plainPassword.trim(), profile.passwordSalt, profile.passwordHash)) {
                return Result.failure(IllegalStateException("Incorrect password."))
            }
            Result.success(profile)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        val path = "users/$userId"
        return db.collection("users").document(userId)
            .snapshots()
            .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                if (auth.currentUser?.uid == userId) mapError(error, OperationType.GET, path)
                throw error
            }
    }

    fun observePlatformConfig(): Flow<PlatformConfig?> {
        val path = "config/platform"
        return db.collection("config").document("platform")
            .snapshots()
            .map { it.toObject(PlatformConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                if (auth.currentUser != null) mapError(error, OperationType.GET, path)
                throw error
            }
    }

    fun observeUserBets(userId: String): Flow<List<BetRecord>> {
        val path = "bets"
        return db.collection("bets")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(BetRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .take(40)
            }
            .catch { error ->
                if (auth.currentUser?.uid == userId) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeUserWalletRequests(userId: String): Flow<List<WalletRequest>> {
        val path = "wallet_requests"
        return db.collection("wallet_requests")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WalletRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                if (auth.currentUser?.uid == userId) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeResellerAccount(resellerId: String): Flow<ResellerAccount?> {
        val path = "resellers/$resellerId"
        return db.collection("resellers").document(resellerId)
            .snapshots()
            .map { it.toObject(ResellerAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                if (auth.currentUser?.uid == resellerId) mapError(error, OperationType.GET, path)
                throw error
            }
    }

    fun observeResellerWalletRequests(resellerId: String): Flow<List<WalletRequest>> {
        val path = "wallet_requests"
        return db.collection("wallet_requests")
            .whereEqualTo("resellerId", resellerId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WalletRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                if (auth.currentUser?.uid == resellerId) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeResellerUsers(resellerId: String): Flow<List<UserProfile>> {
        val path = "users"
        return db.collection("users")
            .whereEqualTo("assignedResellerId", resellerId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayName.lowercase() }
            }
            .catch { error ->
                if (auth.currentUser?.uid == resellerId) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    // --- Admin Streams (token-verified admin only) ---
    fun observeAllUsersForAdmin(): Flow<List<UserProfile>> {
        val path = "users"
        return db.collection("users")
            .orderBy("displayName", Query.Direction.ASCENDING)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
            .catch { error ->
                if (auth.currentUser != null) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllWalletRequestsForAdmin(): Flow<List<WalletRequest>> {
        val path = "wallet_requests"
        return db.collection("wallet_requests")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(WalletRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                if (auth.currentUser != null) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeFraudAlertsForAdmin(): Flow<List<FraudAlert>> {
        val path = "fraud_alerts"
        return db.collection("fraud_alerts")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(FraudAlert::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareBy<FraudAlert> { it.resolved }.thenByDescending { it.createdAt?.seconds ?: 0L })
            }
            .catch { error ->
                if (auth.currentUser != null) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllResellersForAdmin(): Flow<List<ResellerAccount>> {
        val path = "resellers"
        return db.collection("resellers")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ResellerAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayName.lowercase() }
            }
            .catch { error ->
                if (auth.currentUser != null) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllResellerInvitesForAdmin(): Flow<List<ResellerInvite>> {
        val path = "reseller_invites"
        return db.collection("reseller_invites")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ResellerInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.displayName.lowercase() }
            }
            .catch { error ->
                if (auth.currentUser != null) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllBetsForAdmin(): Flow<List<BetRecord>> {
        val path = "bets"
        return db.collection("bets")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(BetRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .take(200)
            }
            .catch { error ->
                if (auth.currentUser != null) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeUserResellerApplications(userId: String): Flow<List<ResellerApplication>> {
        val path = "reseller_applications"
        return db.collection("reseller_applications")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ResellerApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                if (auth.currentUser?.uid == userId) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllResellerApplicationsForAdmin(): Flow<List<ResellerApplication>> {
        val path = "reseller_applications"
        return db.collection("reseller_applications")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ResellerApplication::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<ResellerApplication> {
                            when (it.parsedStatus) {
                                RequestStatus.PENDING -> 0
                                RequestStatus.APPROVED -> 1
                                RequestStatus.REJECTED -> 2
                            }
                        }.thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }
            .catch { error ->
                if (auth.currentUser != null) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeResellerPublic(resellerId: String): Flow<ResellerPublicInfo?> {
        val path = "reseller_public/$resellerId"
        return db.collection("reseller_public").document(resellerId)
            .snapshots()
            .map { it.toObject(ResellerPublicInfo::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                if (auth.currentUser != null) mapError(error, OperationType.GET, path)
                throw error
            }
    }

    fun observeBonusOffers(): Flow<List<BonusOffer>> {
        val path = "bonus_offers"
        return db.collection("bonus_offers")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(BonusOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<BonusOffer> { it.active }.thenBy { it.minDepositAmount })
            }
            .catch { error ->
                if (auth.currentUser != null) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeNotificationsForAdmin(): Flow<List<AppNotification>> {
        val path = "notifications"
        return db.collection("notifications")
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.targetRole.equals("ADMIN", ignoreCase = true) }
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .take(80)
            }
            .catch { error ->
                if (auth.currentUser != null) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeNotificationsForReseller(resellerId: String): Flow<List<AppNotification>> {
        val path = "notifications"
        return db.collection("notifications")
            .whereEqualTo("targetUserId", resellerId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
                    .take(60)
            }
            .catch { error ->
                if (auth.currentUser?.uid == resellerId) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun markNotificationRead(notifId: String): Result<Unit> {
        val path = "notifications/$notifId"
        return try {
            requireUserId()
            if (notifId.isBlank()) return Result.success(Unit)
            db.collection("notifications").document(notifId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun markAllNotificationsRead(notifIds: List<String>): Result<Unit> {
        val path = "notifications"
        return try {
            requireUserId()
            val cleanIds = notifIds.filter { it.isNotBlank() }.distinct()
            for (chunk in cleanIds.chunked(400)) {
                val batch = db.batch()
                chunk.forEach { id ->
                    batch.update(db.collection("notifications").document(id), "read", true)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    private fun mirrorResellerPublic(
        batch: com.google.firebase.firestore.WriteBatch,
        resellerId: String,
        displayName: String,
        bkashNumber: String,
        nagadNumber: String,
        referralCode: String,
        active: Boolean
    ) {
        val payload = mutableMapOf<String, Any>(
            "resellerId" to resellerId,
            "displayName" to displayName.trim().take(60).ifBlank { "Reseller" },
            "bkashNumber" to bkashNumber.trim().take(20),
            "nagadNumber" to nagadNumber.trim().take(20),
            "active" to active,
            "updatedAt" to FieldValue.serverTimestamp()
        )
        val cleanCode = referralCode.trim()
        if (cleanCode.matches(Regex("^[0-9]{6}$"))) {
            payload["referralCode"] = cleanCode
        }
        batch.set(db.collection("reseller_public").document(resellerId), payload)
    }

    // --- Mutations ---

    suspend fun updateProfile(
        displayName: String,
        mobileNumber: String,
        language: AppLanguage
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanName = displayName.trim().take(60)
            require(cleanName.isNotEmpty()) { "Display name is required" }
            val cleanMobile = mobileNumber.trim().take(20)
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "mobileNumber" to cleanMobile,
                    "language" to language.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            publishUserDirectorySafe(uid = uid, displayName = cleanName, active = true)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguage(language: AppLanguage): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            db.collection("users").document(uid).update(
                mapOf(
                    "language" to language.code,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun settleGameRound(settlement: RoundSettlement): Result<Double> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val userRef = db.collection("users").document(uid)
            val betRef = db.collection("bets").document()
            path = userRef.path

            val newBalance = db.runTransaction { tx ->
                val snap = tx.get(userRef)
                val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("User profile not found")
                val before = round2(profile.balance)
                val stake = round2(settlement.totalStake)
                val payout = round2(settlement.totalPayout)
                if (before + 0.001 < stake) {
                    throw IllegalStateException("Insufficient balance")
                }
                val after = round2((before - stake + payout).coerceAtLeast(0.0))

                val selectionMap = settlement.selections.mapKeys { it.key.toString() }
                val betPayload = mapOf(
                    "userId" to uid,
                    "roundId" to settlement.roundId.take(64),
                    "selections" to selectionMap,
                    "totalStake" to stake,
                    "rolledDice" to settlement.rolledDice.map { it.toLong() },
                    "matchedCount" to settlement.totalMatchedDice.toLong(),
                    "payout" to payout,
                    "outcome" to if (settlement.isWin) "WIN" else "LOSS",
                    "balanceBefore" to before,
                    "balanceAfter" to after,
                    "createdAt" to FieldValue.serverTimestamp()
                )
                tx.set(betRef, betPayload)
                tx.update(
                    userRef,
                    mapOf(
                        "balance" to after,
                        "totalStaked" to round2(profile.totalStaked + stake),
                        "totalWinnings" to round2(profile.totalWinnings + payout),
                        "totalBetsPlaced" to profile.totalBetsPlaced + 1L,
                        "lastBetId" to betRef.id,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                after
            }.await()

            Result.success(newBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun flagLedgerAnomalyIfDetected(profile: UserProfile): Result<Boolean> {
        val delta = DiceEngine.detectLedgerAnomaly(profile) ?: return Result.success(false)
        if (profile.fraudFlag) return Result.success(true)
        var path = "fraud_alerts"
        return try {
            val uid = requireUserId()
            val alertRef = db.collection("fraud_alerts").document()
            val userRef = db.collection("users").document(uid)
            val reason = "Auto-detected balance mismatch: delta=${"%.2f".format(delta)}"
            val severity = if (abs(delta) >= 500.0) "CRITICAL" else "HIGH"
            path = alertRef.path

            val batch = db.batch()
            batch.set(
                alertRef,
                mapOf(
                    "userId" to uid,
                    "userName" to profile.displayName.take(60).ifBlank { "Player" },
                    "userMobile" to profile.mobileNumber.take(20),
                    "reason" to reason.take(200),
                    "deltaAmount" to delta,
                    "severity" to severity,
                    "resolved" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                userRef,
                mapOf(
                    "fraudFlag" to true,
                    "fraudReason" to reason.take(200),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(true)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitWalletRequest(
        profile: UserProfile,
        type: WalletRequestType,
        method: PaymentMethod,
        accountNumber: String,
        transactionId: String,
        amount: Double,
        receiverType: ReceiverType = ReceiverType.ADMIN,
        resellerCodeOverride: String = ""
    ): Result<Unit> {
        var path = "wallet_requests"
        return try {
            val uid = requireUserId()
            val roundedAmount = round2(amount)
            require(roundedAmount in 1.0..500000.0) { "Amount must be between 1 and 500,000" }
            val cleanAccount = accountNumber.trim().take(20)
            require(cleanAccount.length >= 6) { "Enter a valid sender/account mobile number" }
            val cleanTrx = transactionId.trim().take(60)
            if (type == WalletRequestType.WITHDRAW && profile.balance < roundedAmount) {
                throw IllegalStateException("Insufficient balance for withdrawal")
            }

            var targetResellerId = ""
            var targetResellerCode = ""
            if (receiverType == ReceiverType.RESELLER) {
                val cleanOverride = resellerCodeOverride.trim()
                if (cleanOverride.matches(Regex("^[0-9]{6}$"))) {
                    val found = lookupResellerByReferralCode(cleanOverride)
                        ?: throw IllegalStateException("Reseller code $cleanOverride not found or inactive")
                    targetResellerId = found.first
                    targetResellerCode = cleanOverride
                } else if (profile.assignedResellerId.isNotBlank()) {
                    targetResellerId = profile.assignedResellerId
                } else {
                    val firstReseller = findFirstActiveReseller()
                        ?: throw IllegalStateException("No active reseller available yet. Please try again later.")
                    targetResellerId = firstReseller.first
                    targetResellerCode = firstReseller.third
                }
            }

            val ref = db.collection("wallet_requests").document()
            path = ref.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "userName" to profile.displayName.take(60).ifBlank { "Player" },
                "userMobile" to profile.mobileNumber.take(20),
                "resellerId" to targetResellerId,
                "receiverType" to receiverType.name,
                "type" to type.name,
                "method" to method.name,
                "accountNumber" to cleanAccount,
                "transactionId" to cleanTrx,
                "amount" to roundedAmount,
                "bonusApplied" to 0.0,
                "status" to RequestStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (targetResellerCode.isNotEmpty()) {
                payload["targetResellerCode"] = targetResellerCode
            }

            val reqLabel = if (type == WalletRequestType.DEPOSIT) "Deposit" else "Withdraw"
            val notifTitle = "New $reqLabel Request (৳${"%.0f".format(roundedAmount)})".take(100)
            val destLabel = if (targetResellerId.isNotBlank()) "Reseller" else "Admin"
            val notifMsg = "${profile.displayName.ifBlank { "Player" }} requested $reqLabel ৳${"%.0f".format(roundedAmount)} via ${method.name} ($destLabel).".take(280)

            val batch = db.batch()
            batch.set(ref, payload)
            // Always notify Admin on every deposit or withdraw request
            val adminNotifRef = db.collection("notifications").document()
            batch.set(
                adminNotifRef,
                mapOf(
                    "targetRole" to "ADMIN",
                    "targetUserId" to "",
                    "senderUserId" to uid,
                    "title" to notifTitle,
                    "message" to notifMsg,
                    "type" to type.name,
                    "relatedRequestId" to ref.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            // Also notify the targeted Reseller if routed to them
            if (targetResellerId.isNotBlank()) {
                val resellerNotifRef = db.collection("notifications").document()
                batch.set(
                    resellerNotifRef,
                    mapOf(
                        "targetRole" to "RESELLER",
                        "targetUserId" to targetResellerId,
                        "senderUserId" to uid,
                        "title" to notifTitle,
                        "message" to notifMsg,
                        "type" to type.name,
                        "relatedRequestId" to ref.id,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitResellerApplication(
        profile: UserProfile,
        name: String,
        phone: String,
        note: String
    ): Result<Unit> {
        var path = "reseller_applications"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim().take(60)
            val cleanPhone = phone.trim().take(20)
            val cleanNote = note.trim().take(300)
            require(cleanName.length >= 2) { "Enter your full name" }
            require(cleanPhone.filter { it.isDigit() }.length >= 10) { "Enter a valid phone number" }
            val ref = db.collection("reseller_applications").document()
            path = ref.path
            val payload = mapOf(
                "userId" to uid,
                "userName" to cleanName,
                "phoneNumber" to cleanPhone,
                "currentUserId" to uid,
                "email" to profile.email.take(120),
                "note" to cleanNote,
                "status" to RequestStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.set(ref, payload)
            val adminNotifRef = db.collection("notifications").document()
            batch.set(
                adminNotifRef,
                mapOf(
                    "targetRole" to "ADMIN",
                    "targetUserId" to "",
                    "senderUserId" to uid,
                    "title" to "New Reseller Application".take(100),
                    "message" to "$cleanName ($cleanPhone) applied to become a Reseller.".take(280),
                    "type" to "INFO",
                    "relatedRequestId" to ref.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminProcessResellerApplication(
        app: ResellerApplication,
        approve: Boolean
    ): Result<String> {
        val path = "reseller_applications/${app.id}"
        return try {
            val adminUid = requireUserId()
            require(app.id.isNotBlank() && app.userId.isNotBlank()) { "Invalid application record" }
            val appRef = db.collection("reseller_applications").document(app.id)
            val userRef = db.collection("users").document(app.userId)
            val resellerRef = db.collection("resellers").document(app.userId)

            val existingReseller = resellerRef.get().await()
            val existingUser = userRef.get().await()
            val batch = db.batch()
            val newStatus = if (approve) RequestStatus.APPROVED.name else RequestStatus.REJECTED.name
            batch.update(
                appRef,
                mapOf(
                    "status" to newStatus,
                    "reviewedBy" to adminUid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            var resultMsg = "Application rejected"
            if (approve) {
                if (existingUser.exists()) {
                    batch.update(
                        userRef,
                        mapOf(
                            "role" to UserRole.RESELLER.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (existingReseller.exists()) {
                    batch.update(
                        resellerRef,
                        mapOf(
                            "active" to true,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    val prevName = existingReseller.getString("displayName").orEmpty().ifBlank { app.userName }
                    val prevBkash = existingReseller.getString("bkashNumber").orEmpty().ifBlank { app.phoneNumber }
                    val prevNagad = existingReseller.getString("nagadNumber").orEmpty().ifBlank { app.phoneNumber }
                    val prevCode = existingReseller.getString("referralCode").orEmpty()
                    mirrorResellerPublic(batch, app.userId, prevName, prevBkash, prevNagad, prevCode, true)
                    resultMsg = "${app.userName} promoted & reactivated as Reseller"
                } else {
                    val code = Random.nextInt(100000, 999999).toString()
                    val loginId = "R${Random.nextInt(10000, 99999)}"
                    val safeEmail = app.email.trim().take(120).takeIf { it.length >= 3 && it.contains("@") }
                        ?: "${app.userId.take(8)}@luxsix.app"
                    val safeName = app.userName.trim().take(60).ifBlank { "Reseller" }
                    val safePhone = app.phoneNumber.trim().take(20)
                    batch.set(
                        resellerRef,
                        mapOf(
                            "resellerId" to app.userId,
                            "displayName" to safeName,
                            "email" to safeEmail,
                            "bkashNumber" to safePhone,
                            "nagadNumber" to safePhone,
                            "balance" to 0.0,
                            "referralCode" to code,
                            "loginId" to loginId,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    mirrorResellerPublic(batch, app.userId, safeName, safePhone, safePhone, code, true)
                    batch.set(
                        db.collection("reseller_codes").document(code),
                        mapOf(
                            "resellerId" to app.userId,
                            "displayName" to safeName,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                    resultMsg = "$safeName approved as Reseller! Code: $code, ID: $loginId"
                }
            }
            val userNotifRef = db.collection("notifications").document()
            batch.set(
                userNotifRef,
                mapOf(
                    "targetRole" to if (approve) "RESELLER" else "USER",
                    "targetUserId" to app.userId,
                    "senderUserId" to adminUid,
                    "title" to if (approve) "Reseller Approved!" else "Reseller Application Rejected",
                    "message" to if (approve) {
                        "Your Reseller request has been approved! Reseller Portal is now unlocked."
                    } else {
                        "Your Reseller application was rejected by Admin."
                    },
                    "type" to "INFO",
                    "relatedRequestId" to app.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(resultMsg)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun processWalletRequest(
        request: WalletRequest,
        approve: Boolean,
        note: String = "",
        isAdminOperator: Boolean = false
    ): Result<WalletProcessOutcome> {
        var path = "wallet_requests/${request.id}"
        return try {
            val operatorUid = requireUserId()
            require(request.id.isNotBlank()) { "Request ID missing" }
            val reqRef = db.collection("wallet_requests").document(request.id)
            val userRef = db.collection("users").document(request.userId)
            val isDeposit = request.parsedType == WalletRequestType.DEPOSIT
            val newStatus = if (approve) RequestStatus.APPROVED.name else RequestStatus.REJECTED.name

            // Find best matching active AUTO deposit bonus offer before transaction
            val autoBonus = if (approve && isDeposit) {
                try {
                    val offersSnap = db.collection("bonus_offers").get().await()
                    offersSnap.toObjects(BonusOffer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .filter { it.active && it.isAuto && it.minDepositAmount <= request.amount + 0.001 }
                        .maxByOrNull { it.bonusAmount }
                        ?.bonusAmount ?: 0.0
                } catch (_: Exception) {
                    0.0
                }
            } else 0.0

            val appliedBonus = round2(autoBonus)
            val shouldSettleReseller = approve && !isAdminOperator && request.resellerId.isNotBlank()
            val resellerRef = if (shouldSettleReseller) {
                db.collection("resellers").document(request.resellerId)
            } else null
            val shouldSettleAdmin = approve && isAdminOperator && request.userId != operatorUid
            val adminRef = if (shouldSettleAdmin) {
                db.collection("users").document(operatorUid)
            } else null

            val updatedAdminBalance: Double? = db.runTransaction { tx ->
                // All tx.get() calls MUST happen before any tx.update()
                val reqSnap = tx.get(reqRef)
                val currentStatus = reqSnap.getString("status") ?: RequestStatus.PENDING.name
                if (currentStatus != RequestStatus.PENDING.name) {
                    throw IllegalStateException("Request already processed")
                }
                val userSnap = tx.get(userRef)
                val targetUser = userSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Target user not found")
                val resellerSnap = if (resellerRef != null) tx.get(resellerRef) else null
                val adminSnap = if (adminRef != null) tx.get(adminRef) else null

                // Reseller balance gate: ONLY Admin can approve with 0 balance!
                if (resellerRef != null && resellerSnap != null) {
                    val resellerBal = round2(resellerSnap.getDouble("balance") ?: 0.0)
                    if (isDeposit) {
                        if (resellerBal + 0.001 < request.amount) {
                            throw IllegalStateException("Insufficient reseller balance (৳${"%.0f".format(resellerBal)}). Send a balance request to Admin.")
                        }
                        tx.update(
                            resellerRef,
                            mapOf(
                                "balance" to round2(resellerBal - request.amount),
                                "lastSettledRequestId" to request.id,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    } else {
                        tx.update(
                            resellerRef,
                            mapOf(
                                "balance" to round2((resellerBal + request.amount).coerceAtMost(100_000_000.0)),
                                "lastSettledRequestId" to request.id,
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }

                // Admin wallet settlement: deduct on DEPOSIT approval (clamped at 0 so Admin can still approve), credit on WITHDRAW approval
                var nextAdminBal: Double? = null
                if (adminRef != null && adminSnap != null && adminSnap.exists()) {
                    val adminBal = round2(adminSnap.getDouble("balance") ?: 0.0)
                    val computedAdminBal = if (isDeposit) {
                        round2((adminBal - request.amount).coerceAtLeast(0.0))
                    } else {
                        round2((adminBal + request.amount).coerceAtMost(100_000_000.0))
                    }
                    nextAdminBal = computedAdminBal
                    tx.update(
                        adminRef,
                        mapOf(
                            "balance" to computedAdminBal,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }

                if (approve) {
                    val updatedBalance = if (isDeposit) {
                        round2(targetUser.balance + request.amount + appliedBonus)
                    } else {
                        if (targetUser.balance + 0.001 < request.amount) {
                            throw IllegalStateException("User balance insufficient for withdrawal approval")
                        }
                        round2((targetUser.balance - request.amount).coerceAtLeast(0.0))
                    }
                    val userUpdates = mutableMapOf<String, Any>(
                        "balance" to updatedBalance,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                    if (isDeposit) {
                        userUpdates["totalDeposited"] = round2(targetUser.totalDeposited + request.amount)
                        if (appliedBonus > 0.0) {
                            userUpdates["totalBonusReceived"] = round2(targetUser.totalBonusReceived + appliedBonus)
                        }
                    } else {
                        userUpdates["totalWithdrawn"] = round2(targetUser.totalWithdrawn + request.amount)
                    }
                    tx.update(userRef, userUpdates)
                }

                tx.update(
                    reqRef,
                    mapOf(
                        "status" to newStatus,
                        "processedBy" to operatorUid,
                        "bonusApplied" to (if (approve && isDeposit) appliedBonus else 0.0),
                        "note" to note.trim().take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                nextAdminBal
            }.await()

            Result.success(
                WalletProcessOutcome(
                    bonusApplied = if (approve && isDeposit) appliedBonus else 0.0,
                    updatedAdminBalance = updatedAdminBalance
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminTopUpOwnBalance(amount: Double): Result<Double> {
        var path = "users"
        return try {
            val adminUid = requireUserId()
            val cleanAmount = round2(amount)
            require(cleanAmount > 0.0 && cleanAmount <= 100_000_000.0) { "Enter a valid top-up amount" }
            val ref = db.collection("users").document(adminUid)
            path = ref.path
            val updated = db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) throw IllegalStateException("Admin profile not found")
                val currentBal = round2(snap.getDouble("balance") ?: 0.0)
                val currentDep = round2(snap.getDouble("totalDeposited") ?: 0.0)
                val nextBal = round2((currentBal + cleanAmount).coerceAtMost(100_000_000.0))
                val nextDep = round2(currentDep + cleanAmount)
                tx.update(
                    ref,
                    mapOf(
                        "balance" to nextBal,
                        "totalDeposited" to nextDep,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                nextBal
            }.await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminTopUpResellerBalance(
        resellerId: String,
        amountDelta: Double
    ): Result<Double> {
        val path = "resellers/$resellerId"
        return try {
            requireUserId()
            require(resellerId.isNotBlank()) { "Reseller ID required" }
            val cleanDelta = round2(amountDelta)
            val ref = db.collection("resellers").document(resellerId)
            val updated = db.runTransaction { tx ->
                val snap = tx.get(ref)
                if (!snap.exists()) throw IllegalStateException("Reseller account not found")
                val current = round2(snap.getDouble("balance") ?: 0.0)
                val nextBal = round2((current + cleanDelta).coerceIn(0.0, 100_000_000.0))
                tx.update(
                    ref,
                    mapOf(
                        "balance" to nextBal,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                nextBal
            }.await()
            Result.success(updated)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminAssignUserToReseller(
        targetUserId: String,
        resellerId: String,
        referralCode: String = ""
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "User ID required" }
            val cleanReseller = resellerId.trim().take(128)
            val cleanCode = if (cleanReseller.isBlank()) "" else referralCode.trim().takeIf { it.matches(Regex("^[0-9]{6}$")) }.orEmpty()
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "assignedResellerId" to cleanReseller,
                    "referralCode" to cleanCode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSaveBonusOffer(
        existingId: String?,
        title: String,
        description: String,
        minDepositAmount: Double,
        bonusAmount: Double,
        mode: String,
        active: Boolean
    ): Result<Unit> {
        val col = db.collection("bonus_offers")
        val ref = if (!existingId.isNullOrBlank()) col.document(existingId) else col.document()
        val path = ref.path
        return try {
            requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Offer title is required" }
            val cleanBonus = round2(bonusAmount)
            require(cleanBonus > 0.0 && cleanBonus <= 500000.0) { "Bonus amount must be greater than 0" }
            val cleanMin = round2(minDepositAmount.coerceIn(0.0, 1000000.0))
            val cleanMode = if (mode.equals("MANUAL", ignoreCase = true)) "MANUAL" else "AUTO"
            if (!existingId.isNullOrBlank()) {
                ref.update(
                    mapOf(
                        "title" to cleanTitle,
                        "description" to description.trim().take(240),
                        "minDepositAmount" to cleanMin,
                        "bonusAmount" to cleanBonus,
                        "mode" to cleanMode,
                        "active" to active,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "title" to cleanTitle,
                        "description" to description.trim().take(240),
                        "minDepositAmount" to cleanMin,
                        "bonusAmount" to cleanBonus,
                        "mode" to cleanMode,
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminToggleBonusOffer(offer: BonusOffer, active: Boolean): Result<Unit> {
        val path = "bonus_offers/${offer.id}"
        return try {
            requireUserId()
            require(offer.id.isNotBlank()) { "Offer ID missing" }
            db.collection("bonus_offers").document(offer.id).update(
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminDeleteBonusOffer(offerId: String): Result<Unit> {
        val path = "bonus_offers/$offerId"
        return try {
            requireUserId()
            require(offerId.isNotBlank()) { "Offer ID missing" }
            db.collection("bonus_offers").document(offerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSendManualBonus(
        offer: BonusOffer,
        targetUserId: String?
    ): Result<Int> {
        val path = "users"
        return try {
            val adminUid = requireUserId()
            val bonusAmt = round2(offer.bonusAmount)
            require(bonusAmt > 0.0) { "Bonus amount must be > 0" }
            val targets: List<UserProfile> = if (!targetUserId.isNullOrBlank()) {
                val snap = db.collection("users").document(targetUserId).get().await()
                val user = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: throw IllegalStateException("Target user not found")
                listOf(user)
            } else {
                val snap = db.collection("users").get().await()
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .filter { it.parsedRole == UserRole.USER }
            }
            if (targets.isEmpty()) return Result.success(0)

            for (chunk in targets.chunked(180)) {
                val batch = db.batch()
                chunk.forEach { user ->
                    val uid = user.userId.ifBlank { user.id }
                    if (uid.isNotBlank()) {
                        batch.update(
                            db.collection("users").document(uid),
                            mapOf(
                                "balance" to round2((user.balance + bonusAmt).coerceAtMost(100_000_000.0)),
                                "totalBonusReceived" to round2(user.totalBonusReceived + bonusAmt),
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        batch.set(
                            db.collection("notifications").document(),
                            mapOf(
                                "targetRole" to "USER",
                                "targetUserId" to uid,
                                "senderUserId" to adminUid,
                                "title" to "Bonus Credited: ৳${"%.0f".format(bonusAmt)}".take(100),
                                "message" to "${offer.title} — Admin sent you ৳${"%.0f".format(bonusAmt)} bonus!".take(280),
                                "type" to "BONUS",
                                "read" to false,
                                "createdAt" to FieldValue.serverTimestamp()
                            )
                        )
                    }
                }
                batch.commit().await()
            }
            Result.success(targets.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserRisk(
        targetUserId: String,
        winRatePercent: Int,
        assignedResellerId: String
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "User ID required" }
            val boundedRate = winRatePercent.coerceIn(0, 100).toLong()
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "winRatePercent" to boundedRate,
                    "customWinRate" to true,
                    "assignedResellerId" to assignedResellerId.trim().take(128),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserFull(
        targetUserId: String,
        displayName: String,
        mobileNumber: String,
        winRatePercent: Int,
        customWinRate: Boolean,
        assignedResellerId: String,
        newBalance: Double,
        accountStatus: AccountStatus,
        clearFraudFlag: Boolean
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "User ID required" }
            val updates = mutableMapOf<String, Any>(
                "displayName" to displayName.trim().take(60).ifBlank { "Player" },
                "mobileNumber" to mobileNumber.trim().take(20),
                "winRatePercent" to winRatePercent.coerceIn(0, 100).toLong(),
                "customWinRate" to customWinRate,
                "assignedResellerId" to assignedResellerId.trim().take(128),
                "balance" to newBalance.coerceIn(0.0, 100_000_000.0),
                "accountStatus" to accountStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (clearFraudFlag) {
                updates["fraudFlag"] = false
                updates["fraudReason"] = ""
            }
            db.collection("users").document(targetUserId).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminApplyWinRateToAllUsers(winRatePercent: Int): Result<Int> {
        val path = "users"
        return try {
            requireUserId()
            val bounded = winRatePercent.coerceIn(0, 100).toLong()
            val snap = db.collection("users").get().await()
            val chunks = snap.documents.chunked(400)
            for (chunk in chunks) {
                val batch = db.batch()
                chunk.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf(
                            "winRatePercent" to bounded,
                            "customWinRate" to false,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
            }
            Result.success(snap.size())
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminResolveFraudAlert(alert: FraudAlert): Result<Unit> {
        val path = "fraud_alerts/${alert.id}"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.update(
                db.collection("fraud_alerts").document(alert.id),
                mapOf(
                    "resolved" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(alert.userId),
                mapOf(
                    "fraudFlag" to false,
                    "fraudReason" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminCreateReseller(
        resellerUid: String,
        displayName: String,
        email: String,
        bkashNumber: String,
        nagadNumber: String,
        referralCode: String = "",
        loginId: String = "",
        plainPassword: String = ""
    ): Result<Boolean> {
        val cleanUid = resellerUid.trim()
        val cleanEmail = email.trim().lowercase().take(120)
        val cleanName = displayName.trim().take(60).ifBlank { "Reseller" }
        val cleanCode = referralCode.trim().takeIf { it.matches(Regex("^[0-9]{6}$")) }.orEmpty()
        val cleanLoginId = loginId.trim().take(64)
        require(cleanEmail.contains("@")) { "Valid Gmail address is required" }
        val salt = if (plainPassword.isNotBlank()) PasswordHasher.generateSaltHex() else ""
        val hash = if (plainPassword.isNotBlank()) PasswordHasher.hashPassword(plainPassword.trim(), salt) else ""

        return if (cleanUid.isNotBlank() && cleanUid.matches(Regex("^[a-zA-Z0-9_\\-]+$"))) {
            // Direct creation linked to existing Google UID
            val path = "resellers/$cleanUid"
            try {
                requireUserId()
                val batch = db.batch()
                val resellerPayload = mutableMapOf<String, Any>(
                    "resellerId" to cleanUid,
                    "displayName" to cleanName,
                    "email" to cleanEmail,
                    "bkashNumber" to bkashNumber.trim().take(20),
                    "nagadNumber" to nagadNumber.trim().take(20),
                    "balance" to 0.0,
                    "active" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (cleanCode.isNotEmpty()) {
                    resellerPayload["referralCode"] = cleanCode
                    batch.set(
                        db.collection("reseller_codes").document(cleanCode),
                        mapOf(
                            "resellerId" to cleanUid,
                            "displayName" to cleanName,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                if (cleanLoginId.isNotEmpty()) resellerPayload["loginId"] = cleanLoginId
                if (hash.isNotEmpty()) {
                    resellerPayload["passwordSalt"] = salt
                    resellerPayload["passwordHash"] = hash
                }
                batch.set(db.collection("resellers").document(cleanUid), resellerPayload)
                mirrorResellerPublic(batch, cleanUid, cleanName, bkashNumber, nagadNumber, cleanCode, true)
                val userRef = db.collection("users").document(cleanUid)
                val userSnap = userRef.get().await()
                if (userSnap.exists()) {
                    batch.update(
                        userRef,
                        mapOf(
                            "role" to UserRole.RESELLER.name,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
                Result.success(true) // directly activated
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, path)
                Result.failure(e)
            }
        } else {
            // Pre-provision by Gmail invite (no UID needed!)
            val inviteId = "inv_${normalizeInviteEmailKey(cleanEmail)}"
            val path = "reseller_invites/$inviteId"
            try {
                requireUserId()
                val batch = db.batch()
                val invitePayload = mutableMapOf<String, Any>(
                    "email" to cleanEmail,
                    "displayName" to cleanName,
                    "referralCode" to cleanCode,
                    "loginId" to cleanLoginId,
                    "bkashNumber" to bkashNumber.trim().take(20),
                    "nagadNumber" to nagadNumber.trim().take(20),
                    "active" to true,
                    "claimedByUid" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (hash.isNotEmpty()) {
                    invitePayload["passwordSalt"] = salt
                    invitePayload["passwordHash"] = hash
                }
                batch.set(db.collection("reseller_invites").document(inviteId), invitePayload)
                if (cleanCode.isNotEmpty()) {
                    batch.set(
                        db.collection("reseller_codes").document(cleanCode),
                        mapOf(
                            "resellerId" to inviteId,
                            "displayName" to cleanName,
                            "active" to true,
                            "createdAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                batch.commit().await()
                Result.success(false) // pending first login by Gmail
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.CREATE, path)
                Result.failure(e)
            }
        }
    }

    suspend fun adminDeleteResellerInvite(invite: ResellerInvite): Result<Unit> {
        val id = invite.id.ifBlank { "inv_${normalizeInviteEmailKey(invite.email)}" }
        val path = "reseller_invites/$id"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.delete(db.collection("reseller_invites").document(id))
            if (invite.referralCode.matches(Regex("^[0-9]{6}$"))) {
                batch.delete(db.collection("reseller_codes").document(invite.referralCode))
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateReseller(
        existing: ResellerAccount,
        displayName: String,
        email: String,
        bkashNumber: String,
        nagadNumber: String,
        referralCode: String,
        loginId: String,
        newPlainPassword: String
    ): Result<Unit> {
        val cleanUid = existing.resellerId.ifBlank { existing.id }.trim()
        val cleanName = displayName.trim().take(60).ifBlank { "Reseller" }
        val cleanCode = referralCode.trim().takeIf { it.matches(Regex("^[0-9]{6}$")) }.orEmpty()
        val cleanLoginId = loginId.trim().take(64)
        val path = "resellers/$cleanUid"
        return try {
            requireUserId()
            require(cleanUid.isNotBlank()) { "Reseller UID missing" }
            val batch = db.batch()
            val updates = mutableMapOf<String, Any>(
                "displayName" to cleanName,
                "email" to email.trim().take(120).ifBlank { existing.email.ifBlank { "reseller@lux.app" } },
                "bkashNumber" to bkashNumber.trim().take(20),
                "nagadNumber" to nagadNumber.trim().take(20),
                "referralCode" to cleanCode,
                "loginId" to cleanLoginId,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (newPlainPassword.isNotBlank()) {
                val salt = PasswordHasher.generateSaltHex()
                val hash = PasswordHasher.hashPassword(newPlainPassword.trim(), salt)
                updates["passwordSalt"] = salt
                updates["passwordHash"] = hash
            }
            batch.update(db.collection("resellers").document(cleanUid), updates)
            mirrorResellerPublic(batch, cleanUid, cleanName, bkashNumber, nagadNumber, cleanCode, existing.active)
            if (existing.referralCode.isNotBlank() && existing.referralCode != cleanCode) {
                batch.delete(db.collection("reseller_codes").document(existing.referralCode))
            }
            if (cleanCode.isNotEmpty()) {
                batch.set(
                    db.collection("reseller_codes").document(cleanCode),
                    mapOf(
                        "resellerId" to cleanUid,
                        "displayName" to cleanName,
                        "active" to existing.active,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSetResellerActive(reseller: ResellerAccount, active: Boolean): Result<Unit> {
        val cleanUid = reseller.resellerId.ifBlank { reseller.id }.trim()
        val path = "resellers/$cleanUid"
        return try {
            requireUserId()
            require(cleanUid.isNotBlank()) { "Reseller UID missing" }
            val batch = db.batch()
            batch.update(
                db.collection("resellers").document(cleanUid),
                mapOf(
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            mirrorResellerPublic(
                batch, cleanUid, reseller.displayName, reseller.bkashNumber,
                reseller.nagadNumber, reseller.referralCode, active
            )
            if (reseller.referralCode.matches(Regex("^[0-9]{6}$"))) {
                batch.set(
                    db.collection("reseller_codes").document(reseller.referralCode),
                    mapOf(
                        "resellerId" to cleanUid,
                        "displayName" to reseller.displayName.take(60).ifBlank { "Reseller" },
                        "active" to active,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun resellerUpdateOwnProfile(
        displayName: String,
        bkashNumber: String,
        nagadNumber: String
    ): Result<Unit> {
        val uid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val path = "resellers/$uid"
        return try {
            val cleanName = displayName.trim().take(60)
            val cleanBkash = bkashNumber.trim().take(20)
            val cleanNagad = nagadNumber.trim().take(20)
            require(cleanName.isNotEmpty()) { "Display name is required" }
            val currentSnap = db.collection("resellers").document(uid).get().await()
            val refCode = currentSnap.getString("referralCode").orEmpty()
            val active = currentSnap.getBoolean("active") ?: true
            val batch = db.batch()
            batch.update(
                db.collection("resellers").document(uid),
                mapOf(
                    "displayName" to cleanName,
                    "bkashNumber" to cleanBkash,
                    "nagadNumber" to cleanNagad,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            mirrorResellerPublic(batch, uid, cleanName, cleanBkash, cleanNagad, refCode, active)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyResellerLogin(
        uid: String,
        loginIdOrUid: String,
        plainPassword: String,
        userEmail: String = ""
    ): Result<ResellerAccount> {
        val path = "resellers/$uid"
        return try {
            val snap = db.collection("resellers").document(uid).get().await()
            if (snap.exists()) {
                val acct = snap.toObject(ResellerAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: return Result.failure(IllegalStateException("Reseller account data missing."))
                if (!acct.active) {
                    return Result.failure(IllegalStateException("This reseller account is suspended."))
                }
                val enteredId = loginIdOrUid.trim()
                val expectedId = acct.loginId.trim()
                val idMatches = (expectedId.isNotEmpty() && enteredId.equals(expectedId, ignoreCase = true)) ||
                    enteredId.equals(acct.resellerId, ignoreCase = true) ||
                    (acct.referralCode.isNotEmpty() && enteredId == acct.referralCode)
                if (!idMatches) {
                    return Result.failure(IllegalStateException("Invalid Reseller ID."))
                }
                if (acct.passwordHash.isBlank() || acct.passwordSalt.isBlank()) {
                    return Result.failure(IllegalStateException("Admin has not set a password for this reseller yet."))
                }
                if (!PasswordHasher.verify(plainPassword.trim(), acct.passwordSalt, acct.passwordHash)) {
                    return Result.failure(IllegalStateException("Incorrect reseller password."))
                }
                return Result.success(acct)
            }

            // Not yet claimed: check Admin-created Gmail invite!
            val cleanEmail = userEmail.trim().lowercase()
            if (cleanEmail.isBlank() || !cleanEmail.contains("@")) {
                return Result.failure(IllegalStateException("No reseller account linked to this Google account."))
            }
            val inviteId = "inv_${normalizeInviteEmailKey(cleanEmail)}"
            val inviteSnap = db.collection("reseller_invites").document(inviteId).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(IllegalStateException("No reseller account or invite found for $cleanEmail."))
            }
            val invite = inviteSnap.toObject(ResellerInvite::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Reseller invite data is invalid."))
            if (!invite.active) {
                return Result.failure(IllegalStateException("This reseller invite has been suspended by Admin."))
            }
            val enteredId = loginIdOrUid.trim()
            val idMatches = (invite.loginId.isNotBlank() && enteredId.equals(invite.loginId.trim(), ignoreCase = true)) ||
                (invite.referralCode.isNotBlank() && enteredId == invite.referralCode.trim())
            if (!idMatches) {
                return Result.failure(IllegalStateException("Invalid Reseller ID provided by Admin."))
            }
            if (invite.passwordHash.isBlank() || invite.passwordSalt.isBlank()) {
                return Result.failure(IllegalStateException("Admin has not set a password for this reseller invite."))
            }
            if (!PasswordHasher.verify(plainPassword.trim(), invite.passwordSalt, invite.passwordHash)) {
                return Result.failure(IllegalStateException("Incorrect reseller password."))
            }

            // Atomically claim reseller account!
            val batch = db.batch()
            val resellerRef = db.collection("resellers").document(uid)
            val resellerPayload = mutableMapOf<String, Any>(
                "resellerId" to uid,
                "displayName" to invite.displayName.take(60).ifBlank { "Reseller" },
                "email" to cleanEmail,
                "bkashNumber" to invite.bkashNumber.take(20),
                "nagadNumber" to invite.nagadNumber.take(20),
                "balance" to 0.0,
                "referralCode" to invite.referralCode,
                "loginId" to invite.loginId,
                "passwordHash" to invite.passwordHash,
                "passwordSalt" to invite.passwordSalt,
                "inviteId" to inviteId,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            batch.set(resellerRef, resellerPayload)
            mirrorResellerPublic(
                batch, uid, invite.displayName, invite.bkashNumber,
                invite.nagadNumber, invite.referralCode, true
            )
            batch.update(
                db.collection("reseller_invites").document(inviteId),
                mapOf(
                    "claimedByUid" to uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (invite.referralCode.matches(Regex("^[0-9]{6}$"))) {
                batch.update(
                    db.collection("reseller_codes").document(invite.referralCode),
                    mapOf(
                        "resellerId" to uid,
                        "displayName" to invite.displayName.take(60).ifBlank { "Reseller" },
                        "active" to true,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val userRef = db.collection("users").document(uid)
            val userSnap = userRef.get().await()
            if (userSnap.exists()) {
                batch.update(
                    userRef,
                    mapOf(
                        "role" to UserRole.RESELLER.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()

            Result.success(
                ResellerAccount(
                    id = uid,
                    resellerId = uid,
                    displayName = invite.displayName,
                    email = cleanEmail,
                    bkashNumber = invite.bkashNumber,
                    nagadNumber = invite.nagadNumber,
                    referralCode = invite.referralCode,
                    loginId = invite.loginId,
                    passwordHash = invite.passwordHash,
                    passwordSalt = invite.passwordSalt,
                    active = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    suspend fun adminSavePlatformConfig(
        defaultWinRate: Int,
        bkashNumber: String,
        nagadNumber: String
    ): Result<Unit> {
        val path = "config/platform"
        return try {
            requireUserId()
            db.collection("config").document("platform").set(
                mapOf(
                    "defaultWinRatePercent" to defaultWinRate.coerceIn(0, 100).toLong(),
                    "defaultBkashNumber" to bkashNumber.trim().take(20),
                    "defaultNagadNumber" to nagadNumber.trim().take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                com.google.firebase.firestore.SetOptions.merge()
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminUpdateUserAccountStatus(
        targetUserId: String,
        status: AccountStatus
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "User ID required" }
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "accountStatus" to status.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminSaveSymbolRiskControls(
        maxPayoutLimits: Map<String, Long>,
        oddsAdjustment: Map<String, Double>
    ): Result<Unit> {
        val path = "config/platform"
        return try {
            requireUserId()
            val ref = db.collection("config").document("platform")
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "symbolMaxPayoutLimits" to maxPayoutLimits.filterKeys { it in listOf("1", "2", "3", "4", "5", "6") },
                        "symbolOddsAdjustment" to oddsAdjustment.filterKeys { it in listOf("1", "2", "3", "4", "5", "6") },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "defaultWinRatePercent" to DEFAULT_WIN_RATE_PERCENT.toLong(),
                        "defaultBkashNumber" to "01700000000",
                        "defaultNagadNumber" to "01800000000",
                        "symbolMaxPayoutLimits" to maxPayoutLimits.filterKeys { it in listOf("1", "2", "3", "4", "5", "6") },
                        "symbolOddsAdjustment" to oddsAdjustment.filterKeys { it in listOf("1", "2", "3", "4", "5", "6") },
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- User-to-User P2P Transfer & Directory ---

    private suspend fun publishUserDirectorySafe(uid: String, displayName: String, active: Boolean) {
        val short = userShortId(uid)
        if (short.length < 4) return
        try {
            db.collection("user_directory").document(short).set(
                mapOf(
                    "shortId" to short,
                    "userId" to uid,
                    "displayName" to displayName.trim().take(60).ifBlank { "Player" },
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Non-blocking best-effort directory sync
        }
    }

    suspend fun lookupUserByShortId(rawShortId: String): Result<UserDirectoryEntry> {
        val clean = rawShortId.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "")
        if (clean.length < 4 || clean.length > 16) {
            return Result.failure(IllegalArgumentException("Enter a valid 6-character User ID"))
        }
        val path = "user_directory/$clean"
        return try {
            val snap = db.collection("user_directory").document(clean).get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalStateException("User ID $clean not found"))
            }
            val entry = snap.toObject(UserDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: return Result.failure(IllegalStateException("Recipient record invalid"))
            if (!entry.active) {
                return Result.failure(IllegalStateException("Recipient account is currently inactive"))
            }
            Result.success(entry)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            Result.failure(e)
        }
    }

    fun observeUserTransfers(userId: String): Flow<List<BalanceTransfer>> {
        val sentFlow = db.collection("transfers")
            .whereEqualTo("senderId", userId)
            .snapshots()
            .map { snap -> snap.toObjects(BalanceTransfer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                if (auth.currentUser?.uid == userId) mapError(error, OperationType.LIST, "transfers")
                throw error
            }
        val receivedFlow = db.collection("transfers")
            .whereEqualTo("recipientId", userId)
            .snapshots()
            .map { snap -> snap.toObjects(BalanceTransfer::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .catch { error ->
                if (auth.currentUser?.uid == userId) mapError(error, OperationType.LIST, "transfers")
                throw error
            }
        return combine(sentFlow, receivedFlow) { sent, received ->
            (sent + received)
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
                .take(50)
        }
    }

    suspend fun sendUserTransfer(
        senderProfile: UserProfile,
        recipientShortId: String,
        amount: Double,
        note: String = ""
    ): Result<BalanceTransfer> {
        val senderUid = try { requireUserId() } catch (e: Exception) { return Result.failure(e) }
        val cleanAmount = round2(amount)
        if (cleanAmount < 1.0 || cleanAmount > 100_000.0) {
            return Result.failure(IllegalArgumentException("Enter a valid transfer amount (৳1 - ৳100,000)"))
        }
        val recipientResult = lookupUserByShortId(recipientShortId)
        val recipient = recipientResult.getOrElse { return Result.failure(it) }
        if (recipient.userId == senderUid) {
            return Result.failure(IllegalArgumentException("You cannot send money to your own account"))
        }

        val senderRef = db.collection("users").document(senderUid)
        val recipientRef = db.collection("users").document(recipient.userId)
        val transferRef = db.collection("transfers").document()
        val notifRef = db.collection("notifications").document()
        val path = transferRef.path

        return try {
            // Confirm fresh own balance before submitting atomic batch
            val senderSnap = senderRef.get().await()
            val freshSender = senderSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                ?: senderProfile
            if (freshSender.balance + 0.001 < cleanAmount) {
                return Result.failure(IllegalStateException("Insufficient balance — please Deposit first."))
            }

            val senderName = freshSender.displayName.take(60).ifBlank { "Player" }
            val senderShort = userShortId(senderUid)
            val cleanNote = note.trim().take(120)

            val transferPayload = mutableMapOf<String, Any>(
                "senderId" to senderUid,
                "senderName" to senderName,
                "senderShortId" to senderShort,
                "recipientId" to recipient.userId,
                "recipientName" to recipient.displayName.take(60).ifBlank { "Player" },
                "recipientShortId" to recipient.shortId,
                "amount" to cleanAmount,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (cleanNote.isNotEmpty()) {
                transferPayload["note"] = cleanNote
            }

            val batch = db.batch()
            batch.set(transferRef, transferPayload)
            batch.update(
                senderRef,
                mapOf(
                    "balance" to FieldValue.increment(-cleanAmount),
                    "totalSent" to FieldValue.increment(cleanAmount),
                    "lastTransferId" to transferRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                recipientRef,
                mapOf(
                    "balance" to FieldValue.increment(cleanAmount),
                    "totalReceived" to FieldValue.increment(cleanAmount),
                    "lastTransferId" to transferRef.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "targetRole" to "USER",
                    "targetUserId" to recipient.userId,
                    "senderUserId" to senderUid,
                    "title" to "Received ৳${"%.0f".format(cleanAmount)}".take(100),
                    "message" to "$senderName ($senderShort) sent you ৳${"%.0f".format(cleanAmount)}.".take(280),
                    "type" to "INFO",
                    "relatedRequestId" to transferRef.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()

            Result.success(
                BalanceTransfer(
                    id = transferRef.id,
                    senderId = senderUid,
                    senderName = senderName,
                    senderShortId = senderShort,
                    recipientId = recipient.userId,
                    recipientName = recipient.displayName,
                    recipientShortId = recipient.shortId,
                    amount = cleanAmount,
                    note = cleanNote
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun adminQuickSetWinRate(
        targetUserId: String,
        winRatePercent: Int,
        customWinRate: Boolean
    ): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            requireUserId()
            require(targetUserId.isNotBlank()) { "User ID required" }
            db.collection("users").document(targetUserId).update(
                mapOf(
                    "winRatePercent" to winRatePercent.coerceIn(0, 100).toLong(),
                    "customWinRate" to customWinRate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Reseller Wallet Top-Up Requests (Reseller -> Admin Approval) ---

    fun observeResellerTopUpRequests(resellerId: String): Flow<List<ResellerTopUpRequest>> {
        val path = "reseller_topup_requests"
        return db.collection(path)
            .whereEqualTo("resellerId", resellerId)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ResellerTopUpRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .catch { error ->
                if (auth.currentUser?.uid == resellerId) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    fun observeAllResellerTopUpRequestsForAdmin(): Flow<List<ResellerTopUpRequest>> {
        val path = "reseller_topup_requests"
        return db.collection(path)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(ResellerTopUpRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(
                        compareBy<ResellerTopUpRequest> {
                            if (it.parsedStatus == RequestStatus.PENDING) 0 else 1
                        }.thenByDescending { it.createdAt?.seconds ?: 0L }
                    )
            }
            .catch { error ->
                if (auth.currentUser != null) mapError(error, OperationType.LIST, path)
                throw error
            }
    }

    suspend fun submitResellerTopUpRequest(
        reseller: ResellerAccount,
        amount: Double,
        method: PaymentMethod,
        accountNumber: String,
        transactionId: String,
        note: String
    ): Result<String> {
        val path = "reseller_topup_requests"
        return try {
            val uid = requireUserId()
            val cleanAmount = round2(amount)
            require(cleanAmount > 0.0 && cleanAmount <= 10_000_000.0) { "Enter a valid amount." }
            val cleanAccount = accountNumber.trim().take(20)
            require(cleanAccount.length >= 6) { "Enter a valid sender number (min 6 chars)." }
            val cleanTrx = transactionId.trim().take(60)
            val cleanNote = note.trim().take(200)
            val safeName = reseller.displayName.trim().take(60).ifBlank { "Reseller" }

            val reqRef = db.collection(path).document()
            val notifRef = db.collection("notifications").document()
            val batch = db.batch()
            batch.set(
                reqRef,
                mapOf(
                    "resellerId" to uid,
                    "resellerName" to safeName,
                    "resellerLoginId" to reseller.loginId.trim().take(64),
                    "resellerEmail" to reseller.email.trim().take(120),
                    "method" to method.name,
                    "accountNumber" to cleanAccount,
                    "transactionId" to cleanTrx,
                    "amount" to cleanAmount,
                    "note" to cleanNote,
                    "status" to RequestStatus.PENDING.name,
                    "processedBy" to "",
                    "adminNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.set(
                notifRef,
                mapOf(
                    "targetRole" to "ADMIN",
                    "targetUserId" to "",
                    "senderUserId" to uid,
                    "title" to "Reseller Top-Up Request".take(100),
                    "message" to "$safeName requested ৳${"%.0f".format(cleanAmount)} via ${method.name}.".take(280),
                    "type" to "DEPOSIT",
                    "relatedRequestId" to reqRef.id,
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(reqRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun adminProcessResellerTopUpRequest(
        request: ResellerTopUpRequest,
        approve: Boolean,
        adminNote: String = ""
    ): Result<Double> {
        val path = "reseller_topup_requests/${request.id}"
        return try {
            val adminUid = requireUserId()
            require(request.id.isNotBlank()) { "Request ID missing" }
            val reqRef = db.collection("reseller_topup_requests").document(request.id)
            val resellerRef = db.collection("resellers").document(request.resellerId)
            val newStatus = if (approve) RequestStatus.APPROVED.name else RequestStatus.REJECTED.name

            val updatedBalance = db.runTransaction { tx ->
                val reqSnap = tx.get(reqRef)
                val status = reqSnap.getString("status") ?: RequestStatus.PENDING.name
                if (status != RequestStatus.PENDING.name) {
                    throw IllegalStateException("Request already processed")
                }
                val resellerSnap = tx.get(resellerRef)
                if (!resellerSnap.exists()) {
                    throw IllegalStateException("Reseller account not found")
                }
                val currentBal = round2(resellerSnap.getDouble("balance") ?: 0.0)
                val nextBal = if (approve) {
                    round2((currentBal + request.amount).coerceAtMost(100_000_000.0))
                } else {
                    currentBal
                }
                if (approve) {
                    tx.update(
                        resellerRef,
                        mapOf(
                            "balance" to nextBal,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
                tx.update(
                    reqRef,
                    mapOf(
                        "status" to newStatus,
                        "processedBy" to adminUid,
                        "adminNote" to adminNote.trim().take(200),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                nextBal
            }.await()

            try {
                db.collection("notifications").document().set(
                    mapOf(
                        "targetRole" to "RESELLER",
                        "targetUserId" to request.resellerId,
                        "senderUserId" to adminUid,
                        "title" to if (approve) "Top-Up Approved!" else "Top-Up Rejected",
                        "message" to if (approve) {
                            "Admin approved your ৳${"%.0f".format(request.amount)} wallet top-up. New balance: ৳${"%.0f".format(updatedBalance)}.".take(280)
                        } else {
                            "Admin rejected your ৳${"%.0f".format(request.amount)} wallet top-up request.".take(280)
                        },
                        "type" to if (approve) "DEPOSIT" else "INFO",
                        "relatedRequestId" to request.id,
                        "read" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } catch (_: Exception) {
                // Notification failure does not roll back approved balance
            }
            Result.success(updatedBalance)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
