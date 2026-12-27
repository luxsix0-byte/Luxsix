package com.example.ui.screens

import androidx.compose.runtime.Composable
import com.example.data.PaymentMethod
import com.example.data.WalletRequest
import com.example.ui.LuxUiState
import com.example.ui.portal.ResellerPortalRoot

/**
 * Entry point for the Luck Six Fintech Reseller Portal UI.
 * Wired to live Firestore state and real reseller actions.
 */
@Composable
fun ResellerScreen(
    state: LuxUiState,
    onProcessRequest: (WalletRequest, Boolean) -> Unit,
    onSubmitTopUpRequest: (amount: Double, method: PaymentMethod, accountNumber: String, transactionId: String, note: String) -> Unit = { _, _, _, _, _ -> },
    onSaveProfile: (displayName: String, bkash: String, nagad: String) -> Unit = { _, _, _ -> },
    onMarkNotificationsRead: (List<String>) -> Unit = {},
    onExitPortal: () -> Unit = {}
) {
    ResellerPortalRoot(
        state = state,
        onProcessRequest = onProcessRequest,
        onSubmitTopUpRequest = onSubmitTopUpRequest,
        onSaveProfile = onSaveProfile,
        onMarkNotificationsRead = onMarkNotificationsRead,
        onExitPortal = onExitPortal
    )
}
