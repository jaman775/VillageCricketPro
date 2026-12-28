package com.crickpulse.app.domain.usecase

import com.crickpulse.app.domain.model.CricketData

data class PlayerRecord(val innings: Int, val runs: Int, val balls: Int, val wickets: Int, val conceded: Int)

/** Totals from the demo matches on screen. Super overs are excluded, as in official statistics. */
class PlayerRecordUseCase {
    operator fun invoke(data: CricketData, playerId: String): PlayerRecord {
        val innings = data.matches.flatMap { it.innings }
        val batting = innings.flatMap { i -> i.batting.filter { it.playerId == playerId } }
        val bowling = innings.flatMap { i -> i.bowling.filter { it.playerId == playerId } }
        return PlayerRecord(
            batting.size, batting.sumOf { it.runs }, batting.sumOf { it.balls },
            bowling.sumOf { it.wickets }, bowling.sumOf { it.runs }
        )
    }
}
