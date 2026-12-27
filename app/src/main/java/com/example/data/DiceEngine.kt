package com.example.data

import java.security.SecureRandom
import java.util.UUID
import kotlin.math.abs

object DiceEngine {
    private val rng = SecureRandom()

    /**
     * Generates a 6-dice outcome respecting the strict LUX Dice payout rule:
     * - Minimum 2 matching dice on a selected slot = WIN
     * - 1 or 0 matching dice = LOSS (0 payout)
     * - Payout = Stake * Matched Dice Count for each winning slot
     *
     * When [targetWinRatePercent] is null (Normal Mode), rolls 6 completely fair
     * independent dice (1..6). Only when Admin explicitly sets a custom win rate
     * for a user is win-rate targeting applied.
     */
    fun rollRound(
        selections: Map<Int, Double>,
        targetWinRatePercent: Int? = null
    ): RoundSettlement {
        val activeSelections = selections.filterValues { it > 0.0 }
        require(activeSelections.isNotEmpty()) { "At least one slot must have a bet" }
        val selectedSlots = activeSelections.keys.toList()
        val nonSelectedSlots = (1..6).filter { it !in selectedSlots }

        val dice: List<Int> = if (targetWinRatePercent == null) {
            List(6) { rng.nextInt(6) + 1 }
        } else {
            val boundedRate = targetWinRatePercent.coerceIn(0, 100)
            val shouldFavorWin = when {
                boundedRate >= 100 -> true
                boundedRate <= 0 -> false
                else -> rng.nextInt(100) < boundedRate
            }
            if (shouldFavorWin) {
                generateWinningDice(selectedSlots, nonSelectedSlots)
            } else {
                generateLosingDice(selectedSlots, nonSelectedSlots)
            }
        }

        val frequency = (1..6).associateWith { symbol -> dice.count { it == symbol } }
        var totalPayout = 0.0
        var totalMatchedDice = 0
        val winningSymbols = mutableSetOf<Int>()

        for ((slot, stake) in activeSelections) {
            val matches = frequency[slot] ?: 0
            if (matches >= 2) {
                totalPayout += stake * matches
                totalMatchedDice += matches
                winningSymbols.add(slot)
            }
        }

        val totalStake = activeSelections.values.sum()
        val roundId = "LX-${UUID.randomUUID().toString().take(8).uppercase()}"

        return RoundSettlement(
            roundId = roundId,
            selections = activeSelections,
            rolledDice = dice,
            matchCountsBySymbol = frequency,
            winningSymbols = winningSymbols,
            totalStake = totalStake,
            totalMatchedDice = totalMatchedDice,
            totalPayout = totalPayout,
            isWin = totalPayout > 0.0
        )
    }

    private fun generateWinningDice(
        selectedSlots: List<Int>,
        nonSelectedSlots: List<Int>
    ): List<Int> {
        val result = MutableList(6) { 1 }
        val chosen = selectedSlots[rng.nextInt(selectedSlots.size)]
        val targetMatchCount = when (rng.nextInt(100)) {
            in 0..64 -> 2
            in 65..90 -> 3
            else -> 4
        }
        repeat(targetMatchCount) { idx -> result[idx] = chosen }
        for (idx in targetMatchCount until 6) {
            result[idx] = if (nonSelectedSlots.isNotEmpty() && rng.nextInt(100) < 70) {
                nonSelectedSlots[rng.nextInt(nonSelectedSlots.size)]
            } else {
                rng.nextInt(6) + 1
            }
        }
        result.shuffle(rng)
        return result
    }

    private fun generateLosingDice(
        selectedSlots: List<Int>,
        nonSelectedSlots: List<Int>
    ): List<Int> {
        if (nonSelectedSlots.isEmpty()) {
            // Player bet on every single slot (all 6): pick 1..6 uniformly without repeating any slot more than once
            return (1..6).shuffled(rng)
        }
        val result = MutableList(6) { nonSelectedSlots[rng.nextInt(nonSelectedSlots.size)] }
        // Occasionally sprinkle at most 1 matching die on selected slots so near-misses feel authentic
        val maxNearMiss = minOf(selectedSlots.size, 2)
        val shuffledSelected = selectedSlots.shuffled(rng).take(rng.nextInt(maxNearMiss + 1))
        shuffledSelected.forEachIndexed { idx, slot ->
            result[idx] = slot
        }
        result.shuffle(rng)
        return result
    }

    /**
     * Checks ledger equation:
     * expectedBalance = starterBonus + totalDeposited - totalWithdrawn + totalWinnings - totalStaked
     * Returns positive/negative anomaly delta if discrepancy exceeds tolerance.
     */
    fun detectLedgerAnomaly(profile: UserProfile): Double? {
        val delta = profile.ledgerDelta
        return if (abs(delta) > 0.5) delta else null
    }
}
