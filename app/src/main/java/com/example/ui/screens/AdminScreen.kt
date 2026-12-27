package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.data.AccountStatus
import com.example.data.BonusOffer
import com.example.data.FraudAlert
import com.example.data.ResellerAccount
import com.example.data.ResellerApplication
import com.example.data.ResellerInvite
import com.example.data.ResellerTopUpRequest
import com.example.data.WalletRequest
import com.example.ui.LuxUiState
import com.example.ui.portal.AdminPortalRoot

/**
 * Entry point for the Luck Six Fintech Admin Dashboard UI.
 * Wired to live Firestore state and real admin actions.
 */
@Composable
fun AdminScreen(
    state: LuxUiState,
    onProcessRequest: (WalletRequest, Boolean) -> Unit,
    onProcessResellerTopUpRequest: (ResellerTopUpRequest, Boolean) -> Unit = { _, _ -> },
    onProcessResellerApplication: (ResellerApplication, Boolean) -> Unit = { _, _ -> },
    onResolveAlert: (FraudAlert) -> Unit,
    onCreateReseller: (uid: String, name: String, email: String, bkash: String, nagad: String, referralCode: String, loginId: String, plainPassword: String) -> Unit,
    onUpdateReseller: (existing: ResellerAccount, name: String, email: String, bkash: String, nagad: String, referralCode: String, loginId: String, newPlainPassword: String) -> Unit,
    onDeleteResellerInvite: (ResellerInvite) -> Unit = {},
    onSetResellerActive: (ResellerAccount, Boolean) -> Unit,
    onSavePlatformNumbers: (bkash: String, nagad: String) -> Unit,
    onSavePlatformConfig: (winRate: Int, bkash: String, nagad: String) -> Unit = { _, _, _ -> },
    onApplyWinRateToAllUsers: (Int) -> Unit = {},
    onSaveSymbolRiskControls: (Map<String, Long>, Map<String, Double>) -> Unit = { _, _ -> },
    onUpdateAccountStatus: (uid: String, status: AccountStatus) -> Unit = { _, _ -> },
    onUpdateUserFull: (uid: String, name: String, mobile: String, winRate: Int, customWinRate: Boolean, resellerId: String, balance: Double, status: AccountStatus, clearFraud: Boolean) -> Unit = { _, _, _, _, _, _, _, _, _ -> },
    onQuickSetUserWinRate: (uid: String, winRatePercent: Int, customWinRate: Boolean) -> Unit = { _, _, _ -> },
    onAdminTopUpOwnBalance: (Double) -> Unit = {},
    onAdminTopUpResellerBalance: (ResellerAccount, Double) -> Unit = { _, _ -> },
    onAssignUserToReseller: (uid: String, resellerId: String, referralCode: String) -> Unit = { _, _, _ -> },
    onSaveBonusOffer: (existingId: String?, title: String, description: String, minDepositAmount: Double, bonusAmount: Double, mode: String, active: Boolean) -> Unit = { _, _, _, _, _, _, _ -> },
    onToggleBonusOffer: (BonusOffer, Boolean) -> Unit = { _, _ -> },
    onDeleteBonusOffer: (String) -> Unit = {},
    onSendManualBonus: (BonusOffer, String?) -> Unit = { _, _ -> },
    onMarkNotificationsRead: (List<String>) -> Unit = {},
    onToggleLanguage: () -> Unit = {},
    onExitPortal: () -> Unit = {}
) {
    AdminPortalRoot(
        state = state,
        onProcessRequest = onProcessRequest,
        onProcessResellerTopUpRequest = onProcessResellerTopUpRequest,
        onProcessResellerApplication = onProcessResellerApplication,
        onCreateReseller = onCreateReseller,
        onUpdateReseller = onUpdateReseller,
        onDeleteResellerInvite = onDeleteResellerInvite,
        onSetResellerActive = onSetResellerActive,
        onUpdateAccountStatus = onUpdateAccountStatus,
        onUpdateUserFull = onUpdateUserFull,
        onQuickSetUserWinRate = onQuickSetUserWinRate,
        onAdminTopUpOwnBalance = onAdminTopUpOwnBalance,
        onAdminTopUpResellerBalance = onAdminTopUpResellerBalance,
        onAssignUserToReseller = onAssignUserToReseller,
        onSaveBonusOffer = onSaveBonusOffer,
        onToggleBonusOffer = onToggleBonusOffer,
        onDeleteBonusOffer = onDeleteBonusOffer,
        onSendManualBonus = onSendManualBonus,
        onMarkNotificationsRead = onMarkNotificationsRead,
        onResolveAlert = onResolveAlert,
        onSavePlatformNumbers = onSavePlatformNumbers,
        onSavePlatformConfig = onSavePlatformConfig,
        onApplyWinRateToAllUsers = onApplyWinRateToAllUsers,
        onSaveSymbolRiskControls = onSaveSymbolRiskControls,
        onToggleLanguage = onToggleLanguage,
        onExitPortal = onExitPortal
    )
}
