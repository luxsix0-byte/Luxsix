package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.DiceSymbol
import com.example.data.UserRole
import com.example.ui.AppDestination
import com.example.ui.GamePhase
import com.example.ui.LuxUiState
import com.example.ui.components.DiceSymbolGlyph
import com.example.ui.components.drawCheckerboardBackground
import com.example.ui.theme.CardInkDark
import com.example.ui.theme.CardInkMuted
import com.example.ui.theme.CardWhiteLight
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LuxAmber
import com.example.ui.theme.LuxAmberGlow
import com.example.ui.theme.LuxBlueChip
import com.example.ui.theme.LuxBorderSubtle
import com.example.ui.theme.LuxCoralChip
import com.example.ui.theme.LuxCyan
import com.example.ui.theme.LuxEmerald
import com.example.ui.theme.LuxMagenta
import com.example.ui.theme.LuxObsidian
import com.example.ui.theme.LuxPurple
import com.example.ui.theme.LuxRed
import com.example.ui.theme.LuxRedDeep
import com.example.ui.theme.LuxSurface
import com.example.ui.theme.LuxSurfaceHigh
import com.example.ui.theme.LuxSurfaceHighest
import com.example.ui.theme.LuxTextPrimary
import com.example.ui.theme.LuxTextSecondary
import com.example.ui.theme.SuitOrange
import com.example.ui.theme.SuitOrangeTint
import com.example.ui.theme.appBodyFont
import java.text.NumberFormat
import java.util.Locale

private fun formatMoney(amount: Double): String {
    val nf = NumberFormat.getNumberInstance(Locale.US).apply {
        minimumFractionDigits = 2
        maximumFractionDigits = 2
    }
    return nf.format(amount)
}

private fun formatWhole(amount: Double): String {
    return if (amount >= 1000 && amount % 1000 == 0.0) {
        "${(amount / 1000).toInt()}k"
    } else {
        NumberFormat.getIntegerInstance(Locale.US).format(amount.toLong())
    }
}

private fun toBnDigits(input: String): String {
    val bn = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')
    return buildString {
        input.forEach { ch ->
            if (ch in '0'..'9') append(bn[ch - '0']) else append(ch)
        }
    }
}

@Composable
fun GameScreen(
    state: LuxUiState,
    onToggleLanguage: () -> Unit,
    onToggleSound: () -> Unit = {},
    onOpenWalletDeposit: () -> Unit,
    onOpenRoleConsole: (AppDestination) -> Unit,
    onOpenApplyReseller: () -> Unit = {},
    onSelectChip: (Int) -> Unit,
    onSetCustomStake: (Int) -> Unit = onSelectChip,
    onTapSlot: (Int) -> Unit,
    onClearBets: () -> Unit,
    onConfirmRoll: () -> Unit,
    onNewRound: () -> Unit
) {
    val strings = state.strings
    val role = state.effectiveRole

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // 1. Compact Top Header Bar
            GameTopHeader(
                state = state,
                role = role,
                onToggleLanguage = onToggleLanguage,
                onToggleSound = onToggleSound,
                onOpenWalletDeposit = onOpenWalletDeposit,
                onOpenRoleConsole = onOpenRoleConsole,
                onOpenApplyReseller = onOpenApplyReseller
            )

            // 2. Compact Timer Ring + Instruction Row
            TimerBannerRow(state = state)

            // 3. Top 6 Dice Preview / Landed Result Tray
            DiceTrayStrip(state = state)

            // 4. Result Banner + 2+ Match Breakdown Strip (visible after 10s rolling finishes)
            AnimatedVisibility(
                visible = state.phase == GamePhase.RESULT && state.lastResult != null,
                enter = fadeIn() + scaleIn(initialScale = 0.94f),
                exit = fadeOut()
            ) {
                state.lastResult?.let { result ->
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        ResultBannerCard(
                            isBn = strings.isBn,
                            winTitle = strings.winBanner,
                            lossTitle = strings.lossBanner,
                            matchedLabel = strings.matchedLabel,
                            newRoundLabel = strings.playAgain,
                            isWin = result.isWin,
                            payout = result.totalPayout,
                            totalStake = result.totalStake,
                            matchedCount = result.totalMatchedDice,
                            onNewRound = onNewRound
                        )
                        MatchBreakdownStrip(
                            matchCounts = result.matchCountsBySymbol,
                            winningSymbols = result.winningSymbols,
                            isBn = strings.isBn
                        )
                    }
                }
            }

            // 5. Flexible Neon 3x2 Board (fills remaining mobile viewport with ZERO vertical scroll)
            NeonSixCardBoard(
                state = state,
                onTapSlot = onTapSlot,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )

            // 5.5 Subtle Active Bonus Offer Ribbon (if any active offer exists)
            val bestOffer = state.bonusOffers.firstOrNull { it.active }
            if (bestOffer != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(onClick = onOpenWalletDeposit)
                        .testTag("game_bonus_ribbon"),
                    shape = RoundedCornerShape(10.dp),
                    color = LuxAmber.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, LuxAmber.copy(alpha = 0.55f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = LuxAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (strings.isBn) {
                                "অফার: ৳${formatWhole(bestOffer.minDepositAmount)} ডিপোজিটে ৳${formatWhole(bestOffer.bonusAmount)} বোনাস"
                            } else {
                                "Offer: Deposit ৳${formatWhole(bestOffer.minDepositAmount)} → Get ৳${formatWhole(bestOffer.bonusAmount)} bonus"
                            },
                            color = LuxAmber,
                            fontFamily = appBodyFont(strings.isBn),
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = if (strings.isBn) "ডিপোজিট ›" else "Claim ›",
                            color = LuxEmerald,
                            fontFamily = appBodyFont(strings.isBn),
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.5.sp
                        )
                    }
                }
            }

            // 6. Compact Chip Selector Row (10, 50, 100, 500, 1k) + Custom Stake Editor
            ChipSelectorSection(
                label = strings.selectChip,
                activeLabel = strings.activeChip,
                isBn = strings.isBn,
                selectedChip = state.selectedChip,
                maxBalance = state.profile?.balance ?: 0.0,
                enabled = state.phase != GamePhase.ROLLING,
                onSelectChip = onSelectChip,
                onSetCustomStake = onSetCustomStake
            )

            // 7. Compact Action Buttons: CLEAR & CONFIRM
            ActionButtonsRow(
                state = state,
                onClear = onClearBets,
                onConfirm = onConfirmRoll
            )
        }
    }
}

@Composable
private fun GameTopHeader(
    state: LuxUiState,
    role: UserRole,
    onToggleLanguage: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenWalletDeposit: () -> Unit,
    onOpenRoleConsole: (AppDestination) -> Unit,
    onOpenApplyReseller: () -> Unit
) {
    val strings = state.strings
    val roleLabel = when (role) {
        UserRole.ADMIN -> strings.roleAdmin
        UserRole.RESELLER -> strings.roleReseller
        UserRole.USER -> strings.roleUser
    }
    val balance = state.profile?.balance ?: 0.0

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .shadow(elevation = 6.dp, shape = CircleShape, spotColor = LuxCyan, ambientColor = LuxCyan)
                    .clip(CircleShape)
                    .background(LuxObsidian)
                    .border(2.dp, LuxCyan, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "LX",
                    color = LuxTextPrimary,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "LUX",
                        color = LuxTextPrimary,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when (role) {
                            UserRole.ADMIN -> LuxRedDeep
                            UserRole.RESELLER -> LuxAmber.copy(alpha = 0.18f)
                            UserRole.USER -> LuxSurfaceHighest
                        },
                        border = BorderStroke(
                            1.dp,
                            when (role) {
                                UserRole.ADMIN -> LuxRed
                                UserRole.RESELLER -> LuxAmber
                                UserRole.USER -> LuxBorderSubtle
                            }
                        )
                    ) {
                        Text(
                            text = roleLabel,
                            color = when (role) {
                                UserRole.ADMIN -> LuxRed
                                UserRole.RESELLER -> LuxAmber
                                UserRole.USER -> LuxTextSecondary
                            },
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = appBodyFont(strings.isBn),
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = formatMoney(balance),
                        color = LuxEmerald,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenWalletDeposit)
                            .testTag("header_deposit_plus_button"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .shadow(6.dp, CircleShape, spotColor = LuxEmerald)
                                .clip(CircleShape)
                                .background(LuxEmerald),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = strings.depositTab,
                                tint = LuxObsidian,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    }
                }
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LuxSurfaceHigh,
                border = BorderStroke(
                    1.dp,
                    if (state.isSoundMuted) LuxBorderSubtle else LuxEmerald.copy(alpha = 0.55f)
                )
            ) {
                IconButton(
                    onClick = onToggleSound,
                    modifier = Modifier.testTag("header_sound_toggle")
                ) {
                    Icon(
                        imageVector = if (state.isSoundMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = if (state.isSoundMuted) "Unmute sound" else "Mute sound",
                        tint = if (state.isSoundMuted) LuxTextSecondary else LuxEmerald,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Surface(
                modifier = Modifier
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onToggleLanguage)
                    .testTag("header_language_toggle"),
                shape = RoundedCornerShape(12.dp),
                color = LuxSurfaceHigh,
                border = BorderStroke(1.dp, LuxBorderSubtle)
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (strings.isBn) "EN" else "বাং",
                        color = LuxCyan,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        fontFamily = appBodyFont(!strings.isBn)
                    )
                }
            }

            if (role == UserRole.ADMIN || role == UserRole.RESELLER) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LuxSurfaceHigh,
                    border = BorderStroke(
                        1.dp,
                        if (role == UserRole.ADMIN && state.fraudAlerts.any { !it.resolved }) LuxRed else LuxBorderSubtle
                    )
                ) {
                    IconButton(
                        onClick = {
                            onOpenRoleConsole(
                                if (role == UserRole.ADMIN) AppDestination.ADMIN else AppDestination.RESELLER
                            )
                        },
                        modifier = Modifier.testTag("header_role_console_button")
                    ) {
                        Icon(
                            imageVector = when (role) {
                                UserRole.ADMIN -> Icons.Rounded.AdminPanelSettings
                                UserRole.RESELLER -> Icons.Rounded.Storefront
                                else -> Icons.Rounded.Shield
                            },
                            contentDescription = "Console",
                            tint = if (role == UserRole.ADMIN) LuxRed else LuxAmber,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            // Keep unused callback referenced safely
            @Suppress("UNUSED_EXPRESSION")
            onOpenApplyReseller
        }
    }
}

@Composable
private fun TimerBannerRow(state: LuxUiState) {
    val strings = state.strings
    val progress by animateFloatAsState(
        targetValue = (state.secondsLeft.coerceIn(0, 10)) / 10f,
        animationSpec = spring(),
        label = "timer_progress"
    )
    val ringColor = when (state.phase) {
        GamePhase.ROLLING -> LuxCyan
        GamePhase.RESULT -> if (state.lastResult?.isWin == true) LuxEmerald else LuxRed
        GamePhase.BETTING -> LuxAmberGlow
    }
    val headline = when (state.phase) {
        GamePhase.ROLLING -> strings.rolling
        GamePhase.RESULT -> strings.resultReady
        GamePhase.BETTING -> strings.placeYourBet
    }
    val secText = if (strings.isBn) "${toBnDigits(state.secondsLeft.toString())}s" else "${state.secondsLeft}s"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(ringColor.copy(alpha = 0.25f), Color.Transparent),
                            radius = size.width * 0.62f
                        )
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize().padding(3.dp)) {
                drawArc(
                    color = LuxSurfaceHighest,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = ringColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            Text(
                text = secText,
                color = ringColor,
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 14.sp
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = headline,
                color = ringColor,
                fontFamily = appBodyFont(strings.isBn),
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                letterSpacing = 0.3.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = buildAnnotatedString {
                    append(strings.minMatchesPrefix)
                    withStyle(SpanStyle(color = LuxEmerald, fontWeight = FontWeight.Bold)) {
                        append(strings.minMatchesHighlight)
                    }
                    append(strings.minMatchesSuffix)
                },
                color = LuxTextSecondary,
                fontFamily = appBodyFont(strings.isBn),
                fontSize = 11.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun DiceTrayStrip(state: LuxUiState) {
    val displayedDice = when (state.phase) {
        GamePhase.BETTING -> listOf(1, 2, 3, 4, 5, 6)
        GamePhase.ROLLING -> state.rollingPreviewDice
        GamePhase.RESULT -> state.lastResult?.rolledDice ?: state.rollingPreviewDice
    }
    val winningSymbols = state.lastResult?.winningSymbols ?: emptySet()
    val matchCounts = state.lastResult?.matchCountsBySymbol ?: emptyMap()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        displayedDice.forEachIndexed { idx, symbolId ->
            val symbol = DiceSymbol.fromId(symbolId)
            val count = matchCounts[symbolId] ?: 0
            val isResult = state.phase == GamePhase.RESULT
            val isWonBet = isResult && symbolId in winningSymbols
            val isRolledMatch = isResult && !isWonBet && count >= 2
            val isDimmed = isResult && count < 2
            val isHighlighted = when (state.phase) {
                GamePhase.BETTING -> state.betsBySlot.containsKey(symbolId)
                GamePhase.ROLLING -> idx + 1 == state.activeSweepSlot
                GamePhase.RESULT -> isWonBet || isRolledMatch
            }
            val borderColor = when {
                isWonBet -> LuxEmerald
                isRolledMatch -> LuxAmber
                state.phase == GamePhase.ROLLING && isHighlighted -> LuxCyan
                isHighlighted -> SuitOrange
                else -> LuxBorderSubtle.copy(alpha = 0.4f)
            }
            val bgColor = when {
                isWonBet -> Color(0xFFECFDF5)
                isRolledMatch -> Color(0xFFFFFBEB)
                isHighlighted && !isResult -> SuitOrangeTint
                else -> CardWhiteLight
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .alpha(if (isDimmed) 0.42f else 1f)
                    .then(
                        if (isHighlighted) {
                            Modifier.shadow(6.dp, RoundedCornerShape(10.dp), spotColor = borderColor)
                        } else Modifier
                    )
                    .clip(RoundedCornerShape(10.dp))
                    .background(bgColor)
                    .border(if (isHighlighted) 2.dp else 1.dp, borderColor, RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                DiceSymbolGlyph(symbol = symbol, size = 24.dp)
            }
        }
    }
}

@Composable
private fun MatchBreakdownStrip(
    matchCounts: Map<Int, Int>,
    winningSymbols: Set<Int>,
    isBn: Boolean
) {
    val matchedEntries = matchCounts.entries
        .filter { it.value >= 2 }
        .sortedWith(compareByDescending<Map.Entry<Int, Int>> { it.value }.thenBy { it.key })

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("match_breakdown_strip"),
        shape = RoundedCornerShape(10.dp),
        color = LuxSurfaceHigh,
        border = BorderStroke(1.dp, LuxBorderSubtle)
    ) {
        if (matchedEntries.isEmpty()) {
            Text(
                text = if (isBn) "কোনো সিম্বল ২+ বার আসেনি" else "No symbol matched 2+",
                color = LuxTextSecondary,
                fontFamily = appBodyFont(isBn),
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (isBn) "মিল:" else "Matched:",
                    color = LuxTextSecondary,
                    fontFamily = appBodyFont(isBn),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
                matchedEntries.forEach { (symbolId, count) ->
                    val symbol = DiceSymbol.fromId(symbolId)
                    val isWonBet = symbolId in winningSymbols
                    val chipAccent = if (isWonBet) LuxEmerald else LuxAmber
                    val name = if (isBn) symbol.titleBn else symbol.titleEn
                    val countText = if (isBn) "×${toBnDigits(count.toString())}" else "×$count"

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = chipAccent.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, chipAccent)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(CardWhiteLight),
                                contentAlignment = Alignment.Center
                            ) {
                                DiceSymbolGlyph(symbol = symbol, size = 16.dp)
                            }
                            Text(
                                text = name,
                                color = LuxTextPrimary,
                                fontFamily = appBodyFont(isBn),
                                fontWeight = FontWeight.Bold,
                                fontSize = 11.sp,
                                maxLines = 1
                            )
                            Surface(
                                shape = CircleShape,
                                color = chipAccent
                            ) {
                                Text(
                                    text = countText,
                                    color = LuxObsidian,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp,
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultBannerCard(
    isBn: Boolean,
    winTitle: String,
    lossTitle: String,
    matchedLabel: String,
    newRoundLabel: String,
    isWin: Boolean,
    payout: Double,
    totalStake: Double,
    matchedCount: Int,
    onNewRound: () -> Unit
) {
    val accent = if (isWin) LuxEmerald else LuxRed
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(10.dp, RoundedCornerShape(12.dp), spotColor = accent),
        shape = RoundedCornerShape(12.dp),
        color = if (isWin) LuxEmerald.copy(alpha = 0.14f) else LuxRedDeep,
        border = BorderStroke(1.5.dp, accent)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = if (isWin) Icons.Rounded.EmojiEvents else Icons.Rounded.Close,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = if (isWin) "$winTitle +৳${formatWhole(payout)}" else lossTitle,
                        color = accent,
                        fontFamily = appBodyFont(isBn),
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isWin) {
                            "$matchedLabel: ×$matchedCount • ${formatWhole(totalStake)} → ৳${formatWhole(payout)}"
                        } else {
                            if (isBn) "বাজি: ৳${formatWhole(totalStake)} • পে-আউট: ০" else "Stake: ৳${formatWhole(totalStake)} • Payout: 0"
                        },
                        color = LuxTextPrimary,
                        fontFamily = appBodyFont(isBn),
                        fontSize = 10.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Button(
                onClick = onNewRound,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = accent, contentColor = LuxObsidian),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(48.dp)
                    .testTag("new_round_button")
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(15.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = newRoundLabel,
                    fontFamily = appBodyFont(isBn),
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.5.sp
                )
            }
        }
    }
}

@Composable
private fun NeonSixCardBoard(
    state: LuxUiState,
    onTapSlot: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val neonBrush = Brush.linearGradient(
        colors = listOf(LuxCyan, LuxPurple, LuxMagenta, LuxCyan),
        start = Offset(0f, 0f),
        end = Offset(1000f, 1000f)
    )

    Box(
        modifier = modifier
            .shadow(14.dp, RoundedCornerShape(20.dp), spotColor = LuxPurple, ambientColor = LuxCyan)
            .clip(RoundedCornerShape(20.dp))
            .background(LuxSurface)
            .border(width = 2.dp, brush = neonBrush, shape = RoundedCornerShape(20.dp))
            .padding(8.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val rows = listOf(
                listOf(DiceSymbol.HEART, DiceSymbol.FLAGS, DiceSymbol.DIAMOND),
                listOf(DiceSymbol.CLUB, DiceSymbol.JAFA, DiceSymbol.SPADE)
            )
            val isResult = state.phase == GamePhase.RESULT
            rows.forEach { rowSymbols ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    rowSymbols.forEach { symbol ->
                        val stake = state.betsBySlot[symbol.id] ?: 0.0
                        val matchCount = state.lastResult?.matchCountsBySymbol?.get(symbol.id) ?: 0
                        val isWinner = isResult &&
                            state.lastResult?.winningSymbols?.contains(symbol.id) == true
                        val isRolledMatch = isResult && !isWinner && matchCount >= 2
                        val isDimmed = isResult && matchCount < 2
                        val isSweeping = state.phase == GamePhase.ROLLING && state.activeSweepSlot == symbol.id

                        PlayingDiceCard(
                            symbol = symbol,
                            stake = stake,
                            matchCount = matchCount,
                            isWinner = isWinner,
                            isRolledMatch = isRolledMatch,
                            isDimmed = isDimmed,
                            isSweeping = isSweeping,
                            isBn = state.strings.isBn,
                            matchWinLabel = state.strings.matchWinBadge,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            onClick = { onTapSlot(symbol.id) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PlayingDiceCard(
    symbol: DiceSymbol,
    stake: Double,
    matchCount: Int,
    isWinner: Boolean,
    isRolledMatch: Boolean,
    isDimmed: Boolean,
    isSweeping: Boolean,
    isBn: Boolean,
    matchWinLabel: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val hasBet = stake > 0.0
    val scale by animateFloatAsState(
        targetValue = if (isWinner || isRolledMatch || isSweeping) 1.02f else 1f,
        animationSpec = spring(),
        label = "card_scale"
    )
    val borderColor = when {
        isWinner -> LuxEmerald
        isRolledMatch -> LuxAmber
        isSweeping -> LuxCyan
        hasBet -> SuitOrange
        else -> Color(0xFFD5DCE6)
    }
    val glowColor = when {
        isWinner -> LuxEmerald
        isRolledMatch -> LuxAmber
        isSweeping -> LuxCyan
        hasBet -> SuitOrange
        else -> Color.Transparent
    }
    val numText = if (isBn) "${toBnDigits(symbol.id.toString())}." else "${symbol.id}."
    val title = if (isBn) symbol.titleBn else symbol.titleEn
    val subtitle = if (isBn) symbol.subtitleBn else symbol.subtitleEn

    BoxWithConstraints(
        modifier = modifier
            .scale(scale)
            .alpha(if (isDimmed) 0.55f else 1f)
            .then(
                if (hasBet || isWinner || isRolledMatch || isSweeping) {
                    Modifier.shadow(10.dp, RoundedCornerShape(14.dp), spotColor = glowColor, ambientColor = glowColor)
                } else Modifier
            )
            .clip(RoundedCornerShape(14.dp))
            .border(
                if (hasBet || isWinner || isRolledMatch || isSweeping) 2.5.dp else 1.5.dp,
                borderColor,
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .testTag("dice_card_${symbol.id}")
            .drawBehind {
                drawCheckerboardBackground(
                    lightColor = when {
                        isWinner -> Color(0xFFECFDF5)
                        isRolledMatch -> Color(0xFFFFFBEB)
                        hasBet -> SuitOrangeTint
                        else -> CardWhiteLight
                    },
                    checkColor = when {
                        isWinner -> Color(0xFFD1FAE5)
                        isRolledMatch -> Color(0xFFFEF3C7)
                        hasBet -> Color(0xFFFDE6D2)
                        else -> Color(0xFFEFF3F8)
                    },
                    cellsPerRow = 6
                )
            }
            .padding(horizontal = 6.dp, vertical = 6.dp)
    ) {
        val glyphSize = (minOf(maxWidth, maxHeight) * 0.44f).coerceIn(28.dp, 50.dp)
        val showMatchWinLabel = maxHeight >= 112.dp && !hasBet

        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top index + local title
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = numText,
                    color = CardInkMuted,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = JetBrainsMonoFontFamily
                )
                Text(
                    text = title,
                    color = CardInkDark,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = appBodyFont(isBn),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Responsive bold suit glyph
            DiceSymbolGlyph(
                symbol = symbol,
                size = glyphSize
            )

            // Bottom label + 2+ Match Win
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = subtitle,
                    color = CardInkDark,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = appBodyFont(isBn),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showMatchWinLabel) {
                    Text(
                        text = matchWinLabel,
                        color = CardInkMuted,
                        fontSize = 9.sp,
                        lineHeight = 10.5.sp,
                        fontFamily = appBodyFont(isBn),
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // Stake badge when user has placed a bet on this slot
        if (hasBet) {
            Surface(
                modifier = Modifier.align(Alignment.BottomCenter),
                shape = RoundedCornerShape(7.dp),
                color = if (isWinner) LuxEmerald else SuitOrange
            ) {
                Text(
                    text = "৳${formatWhole(stake)}",
                    color = if (isWinner) LuxObsidian else Color.White,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.5.sp,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                )
            }
        }

        // Floating ×N badge on EVERY card that matched 2+ times
        if ((isWinner || isRolledMatch) && matchCount >= 2) {
            val badgeColor = if (isWinner) LuxEmerald else LuxAmber
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .shadow(6.dp, CircleShape, spotColor = badgeColor),
                shape = CircleShape,
                color = badgeColor
            ) {
                Text(
                    text = if (isBn) "×${toBnDigits(matchCount.toString())}" else "×$matchCount",
                    color = LuxObsidian,
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun ChipSelectorSection(
    label: String,
    activeLabel: String,
    isBn: Boolean,
    selectedChip: Int,
    maxBalance: Double,
    enabled: Boolean,
    onSelectChip: (Int) -> Unit,
    onSetCustomStake: (Int) -> Unit
) {
    val chips = listOf(
        Triple(10, "10", LuxCoralChip),
        Triple(50, "50", LuxBlueChip),
        Triple(100, "100", LuxEmerald),
        Triple(500, "500", LuxAmber),
        Triple(1000, "1k", LuxPurple)
    )
    var showCustomDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                color = LuxTextSecondary,
                fontFamily = appBodyFont(isBn),
                fontWeight = FontWeight.SemiBold,
                fontSize = 11.sp,
                letterSpacing = 0.4.sp
            )
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(enabled = enabled) { showCustomDialog = true }
                    .testTag("custom_stake_button"),
                shape = RoundedCornerShape(10.dp),
                color = LuxSurfaceHigh,
                border = BorderStroke(1.dp, LuxEmerald.copy(alpha = 0.5f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "$activeLabel: ৳${if (selectedChip == 1000) "1k" else selectedChip}",
                        color = LuxEmerald,
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.5.sp
                    )
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = if (isBn) "কাস্টম এমাউন্ট এডিট করুন" else "Edit custom stake",
                        tint = LuxCyan,
                        modifier = Modifier.size(13.dp)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            chips.forEach { (value, display, ringColor) ->
                val isSelected = selectedChip == value
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .then(
                            if (isSelected) {
                                Modifier.shadow(10.dp, CircleShape, spotColor = ringColor, ambientColor = ringColor)
                            } else Modifier
                        )
                        .clip(CircleShape)
                        .background(if (isSelected) ringColor.copy(alpha = 0.22f) else LuxSurface)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.8.dp,
                            color = ringColor,
                            shape = CircleShape
                        )
                        .clickable(enabled = enabled) { onSelectChip(value) }
                        .testTag("chip_$value"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = display,
                        color = if (isSelected) LuxTextPrimary else ringColor.copy(alpha = 0.92f),
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }

    if (showCustomDialog) {
        var input by remember { mutableStateOf(selectedChip.toString()) }
        var error by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showCustomDialog = false },
            containerColor = LuxSurface,
            titleContentColor = LuxTextPrimary,
            title = {
                Text(
                    text = if (isBn) "কাস্টম বাজির পরিমাণ" else "Custom Stake Amount",
                    fontFamily = appBodyFont(isBn),
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isBn) {
                            "আপনার ব্যালেন্স: ৳${formatWhole(maxBalance)}"
                        } else {
                            "Your balance: ৳${formatWhole(maxBalance)}"
                        },
                        color = LuxEmerald,
                        fontFamily = appBodyFont(isBn),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    OutlinedTextField(
                        value = input,
                        onValueChange = {
                            input = it.filter { ch -> ch.isDigit() }.take(6)
                            error = null
                        },
                        label = {
                            Text(
                                text = if (isBn) "টাকার পরিমাণ (৳)" else "Amount (৳)",
                                fontFamily = appBodyFont(isBn)
                            )
                        },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        isError = error != null,
                        supportingText = error?.let { msg -> { Text(msg, color = LuxRed) } },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = LuxCyan,
                            unfocusedBorderColor = LuxBorderSubtle,
                            focusedTextColor = LuxTextPrimary,
                            unfocusedTextColor = LuxTextPrimary,
                            cursorColor = LuxEmerald
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("custom_stake_input")
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(25, 75, 250, 2000).forEach { quick ->
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        input = quick.toString()
                                        error = null
                                    },
                                shape = RoundedCornerShape(8.dp),
                                color = LuxSurfaceHigh,
                                border = BorderStroke(1.dp, LuxBorderSubtle)
                            ) {
                                Text(
                                    text = "৳$quick",
                                    color = LuxTextPrimary,
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontSize = 11.sp,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = input.toIntOrNull()
                        if (parsed == null || parsed <= 0) {
                            error = if (isBn) "সঠিক পরিমাণ দিন" else "Enter a valid amount"
                        } else if (maxBalance > 0.0 && parsed.toDouble() > maxBalance) {
                            error = if (isBn) "পর্যাপ্ত ব্যালেন্স নেই" else "Amount exceeds balance"
                        } else {
                            onSetCustomStake(parsed)
                            showCustomDialog = false
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LuxEmerald, contentColor = LuxObsidian),
                    modifier = Modifier.testTag("custom_stake_apply_button")
                ) {
                    Text(
                        text = if (isBn) "সেট করুন" else "Set Stake",
                        fontFamily = appBodyFont(isBn),
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomDialog = false }) {
                    Text(
                        text = if (isBn) "বাতিল" else "Cancel",
                        color = LuxTextSecondary,
                        fontFamily = appBodyFont(isBn)
                    )
                }
            }
        )
    }
}

@Composable
private fun ActionButtonsRow(
    state: LuxUiState,
    onClear: () -> Unit,
    onConfirm: () -> Unit
) {
    val strings = state.strings
    val isRolling = state.phase == GamePhase.ROLLING
    val isResult = state.phase == GamePhase.RESULT
    val confirmEnabled = !isRolling

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .weight(0.36f)
                .height(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = !isRolling, onClick = onClear)
                .testTag("clear_bet_button"),
            shape = RoundedCornerShape(14.dp),
            color = LuxSurfaceHigh,
            border = BorderStroke(1.dp, LuxBorderSubtle)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = strings.clear,
                    color = LuxTextPrimary,
                    fontFamily = appBodyFont(strings.isBn),
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    letterSpacing = 0.5.sp
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(0.64f)
                .height(48.dp)
                .shadow(
                    elevation = if (confirmEnabled && state.totalBet > 0) 12.dp else 4.dp,
                    shape = RoundedCornerShape(14.dp),
                    spotColor = LuxEmerald
                )
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.horizontalGradient(
                        colors = if (!confirmEnabled) {
                            listOf(LuxSurfaceHighest, LuxSurfaceHigh)
                        } else {
                            listOf(LuxEmerald, LuxCyan)
                        }
                    )
                )
                .clickable(enabled = confirmEnabled, onClick = onConfirm)
                .testTag("confirm_bet_button"),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = when {
                        isRolling -> strings.rolling
                        isResult -> if (strings.isBn) "আবার কনফার্ম" else "CONFIRM"
                        else -> strings.confirm
                    },
                    color = if (isRolling) LuxCyan else LuxObsidian,
                    fontFamily = appBodyFont(strings.isBn),
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.5.sp,
                    letterSpacing = 0.6.sp
                )
                Text(
                    text = if (isResult) {
                        if (strings.isBn) "আবার বাজি: ${formatMoney(state.totalBet)}" else "RE-BET: ${formatMoney(state.totalBet)}"
                    } else {
                        "${strings.betPrefix}: ${formatMoney(state.totalBet)}"
                    },
                    color = if (!confirmEnabled) LuxTextSecondary else LuxObsidian.copy(alpha = 0.82f),
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 10.sp
                )
            }
        }
    }
}
