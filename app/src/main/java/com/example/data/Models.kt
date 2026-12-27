package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val ADMIN_BOOTSTRAP_EMAIL = "luxsix0@gmail.com"
const val STARTER_BONUS_AMOUNT = 10.0
const val DEFAULT_WIN_RATE_PERCENT = 45

enum class AppLanguage(val code: String) {
    BN("bn"),
    EN("en");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: EN
    }
}

enum class UserRole {
    USER,
    RESELLER,
    ADMIN;

    companion object {
        fun fromRaw(raw: String?): UserRole =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: USER
    }
}

enum class DiceSymbol(
    val id: Int,
    val titleEn: String,
    val subtitleEn: String,
    val titleBn: String,
    val subtitleBn: String
) {
    HEART(1, "Khutman", "Heart", "খুতমান", "হার্ট"),
    FLAGS(2, "Nishan", "Flags", "নিশান", "পতাকা"),
    DIAMOND(3, "Rutban", "Diamond", "রুতবান", "রুইতন"),
    CLUB(4, "Sira", "Club", "সিরা", "চিঁড়িতন"),
    JAFA(5, "Jafa", "Jafa", "জাফা", "জাফা"),
    SPADE(6, "Mishka", "Spade", "মিশকা", "ইস্কাবন");

    companion object {
        fun fromId(id: Int): DiceSymbol =
            entries.firstOrNull { it.id == id } ?: HEART
    }
}

enum class WalletRequestType {
    DEPOSIT,
    WITHDRAW;

    companion object {
        fun fromRaw(raw: String?): WalletRequestType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: DEPOSIT
    }
}

enum class PaymentMethod(val labelEn: String) {
    BKASH("bKash"),
    NAGAD("Nagad");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: BKASH
    }
}

enum class RequestStatus {
    PENDING,
    APPROVED,
    REJECTED;

    companion object {
        fun fromRaw(raw: String?): RequestStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class AccountStatus {
    ACTIVE,
    SUSPENDED,
    BANNED;

    companion object {
        fun fromRaw(raw: String?): AccountStatus =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: ACTIVE
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    val mobileNumber: String = "",
    val email: String = "",
    val role: String = UserRole.USER.name,
    val balance: Double = STARTER_BONUS_AMOUNT,
    val starterBonus: Double = STARTER_BONUS_AMOUNT,
    val totalDeposited: Double = 0.0,
    val totalWithdrawn: Double = 0.0,
    val totalStaked: Double = 0.0,
    val totalWinnings: Double = 0.0,
    val totalBonusReceived: Double = 0.0,
    val totalSent: Double = 0.0,
    val totalReceived: Double = 0.0,
    val lastBetId: String = "",
    val lastTransferId: String = "",
    val totalBetsPlaced: Long = 0L,
    val winRatePercent: Long = DEFAULT_WIN_RATE_PERCENT.toLong(),
    val customWinRate: Boolean = false,
    val assignedResellerId: String = "",
    val referralCode: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val registrationCompleted: Boolean = false,
    val fraudFlag: Boolean = false,
    val fraudReason: String = "",
    val accountStatus: String = AccountStatus.ACTIVE.name,
    val language: String = AppLanguage.EN.code,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedRole: UserRole get() = UserRole.fromRaw(role)
    val parsedLanguage: AppLanguage get() = AppLanguage.fromCode(language)
    val parsedAccountStatus: AccountStatus get() = AccountStatus.fromRaw(accountStatus)
    val shortId: String get() = userShortId(userId.ifBlank { id })
    val expectedBalance: Double get() =
        starterBonus + totalDeposited - totalWithdrawn + totalWinnings - totalStaked + totalBonusReceived + totalReceived - totalSent
    val ledgerDelta: Double get() = balance - expectedBalance
}

fun userShortId(uid: String): String =
    uid.trim().replace(Regex("[^a-zA-Z0-9_\\-]"), "").takeLast(6).uppercase()

@Keep
@IgnoreExtraProperties
data class UserDirectoryEntry(
    @DocumentId val id: String = "",
    val shortId: String = "",
    val userId: String = "",
    val displayName: String = "",
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BalanceTransfer(
    @DocumentId val id: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val senderShortId: String = "",
    val recipientId: String = "",
    val recipientName: String = "",
    val recipientShortId: String = "",
    val amount: Double = 0.0,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ResellerAccount(
    @DocumentId val id: String = "",
    val resellerId: String = "",
    val displayName: String = "",
    val email: String = "",
    val bkashNumber: String = "",
    val nagadNumber: String = "",
    val balance: Double = 0.0,
    val lastSettledRequestId: String = "",
    val referralCode: String = "",
    val loginId: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ResellerPublicInfo(
    @DocumentId val id: String = "",
    val resellerId: String = "",
    val displayName: String = "",
    val bkashNumber: String = "",
    val nagadNumber: String = "",
    val referralCode: String = "",
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ResellerInvite(
    @DocumentId val id: String = "",
    val email: String = "",
    val displayName: String = "",
    val referralCode: String = "",
    val loginId: String = "",
    val bkashNumber: String = "",
    val nagadNumber: String = "",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val active: Boolean = true,
    val claimedByUid: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

fun normalizeInviteEmailKey(email: String): String =
    email.trim().lowercase().replace(Regex("[^a-z0-9]"), "_")

object PasswordHasher {
    fun generateSaltHex(byteCount: Int = 16): String {
        val bytes = ByteArray(byteCount)
        java.security.SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(plainPassword: String, saltHex: String): String {
        val digest = java.security.MessageDigest.getInstance("SHA-256")
        val input = "$saltHex:$plainPassword".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verify(plainPassword: String, saltHex: String, expectedHashHex: String): Boolean {
        if (saltHex.isBlank() || expectedHashHex.isBlank() || plainPassword.isBlank()) return false
        val actual = hashPassword(plainPassword, saltHex).toByteArray(Charsets.UTF_8)
        val expected = expectedHashHex.toByteArray(Charsets.UTF_8)
        return java.security.MessageDigest.isEqual(actual, expected)
    }
}

@Keep
@IgnoreExtraProperties
data class BetRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val roundId: String = "",
    val selections: Map<String, Double> = emptyMap(),
    val totalStake: Double = 0.0,
    val rolledDice: List<Long> = emptyList(),
    val matchedCount: Long = 0L,
    val payout: Double = 0.0,
    val outcome: String = "LOSS",
    val balanceBefore: Double = 0.0,
    val balanceAfter: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class ReceiverType {
    ADMIN,
    RESELLER;

    companion object {
        fun fromRaw(raw: String?, resellerId: String = ""): ReceiverType =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) }
                ?: if (resellerId.isNotBlank()) RESELLER else ADMIN
    }
}

@Keep
@IgnoreExtraProperties
data class WalletRequest(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userMobile: String = "",
    val resellerId: String = "",
    val receiverType: String = "",
    val targetResellerCode: String = "",
    val type: String = WalletRequestType.DEPOSIT.name,
    val method: String = PaymentMethod.BKASH.name,
    val accountNumber: String = "",
    val transactionId: String = "",
    val amount: Double = 0.0,
    val bonusApplied: Double = 0.0,
    val status: String = RequestStatus.PENDING.name,
    val processedBy: String = "",
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedType: WalletRequestType get() = WalletRequestType.fromRaw(type)
    val parsedMethod: PaymentMethod get() = PaymentMethod.fromRaw(method)
    val parsedStatus: RequestStatus get() = RequestStatus.fromRaw(status)
    val parsedReceiverType: ReceiverType get() = ReceiverType.fromRaw(receiverType, resellerId)
}

@Keep
@IgnoreExtraProperties
data class BonusOffer(
    @DocumentId val id: String = "",
    val title: String = "",
    val description: String = "",
    val minDepositAmount: Double = 100.0,
    val bonusAmount: Double = 10.0,
    val mode: String = "AUTO",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isAuto: Boolean get() = mode.equals("AUTO", ignoreCase = true)
}

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val targetRole: String = "ADMIN",
    val targetUserId: String = "",
    val senderUserId: String = "",
    val title: String = "",
    val message: String = "",
    val type: String = "DEPOSIT",
    val relatedRequestId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ResellerApplication(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val phoneNumber: String = "",
    val currentUserId: String = "",
    val email: String = "",
    val note: String = "",
    val status: String = RequestStatus.PENDING.name,
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: RequestStatus get() = RequestStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class FraudAlert(
    @DocumentId val id: String = "",
    val userId: String = "",
    val userName: String = "",
    val userMobile: String = "",
    val reason: String = "",
    val deltaAmount: Double = 0.0,
    val severity: String = "HIGH",
    val resolved: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformConfig(
    @DocumentId val id: String = "",
    val defaultWinRatePercent: Long = DEFAULT_WIN_RATE_PERCENT.toLong(),
    val defaultBkashNumber: String = "01700000000",
    val defaultNagadNumber: String = "01800000000",
    val symbolMaxPayoutLimits: Map<String, Long> = (1..6).associate { it.toString() to 10000L },
    val symbolOddsAdjustment: Map<String, Double> = (1..6).associate { it.toString() to 2.0 },
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class RoundSettlement(
    val roundId: String,
    val selections: Map<Int, Double>,
    val rolledDice: List<Int>,
    val matchCountsBySymbol: Map<Int, Int>,
    val winningSymbols: Set<Int>,
    val totalStake: Double,
    val totalMatchedDice: Int,
    val totalPayout: Double,
    val isWin: Boolean
)

@Keep
@IgnoreExtraProperties
data class ResellerTopUpRequest(
    @DocumentId val id: String = "",
    val resellerId: String = "",
    val resellerName: String = "",
    val resellerLoginId: String = "",
    val resellerEmail: String = "",
    val method: String = PaymentMethod.BKASH.name,
    val accountNumber: String = "",
    val transactionId: String = "",
    val amount: Double = 0.0,
    val note: String = "",
    val status: String = RequestStatus.PENDING.name,
    val processedBy: String = "",
    val adminNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: RequestStatus get() = RequestStatus.fromRaw(status)
    val parsedMethod: PaymentMethod get() = PaymentMethod.fromRaw(method)
}

data class WalletProcessOutcome(
    val bonusApplied: Double = 0.0,
    val updatedAdminBalance: Double? = null
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
