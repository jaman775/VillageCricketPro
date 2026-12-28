package com.crickpulse.app.domain.model

/** Text available in both app languages. */
data class LText(val en: String, val bn: String = en) {
    fun get(isBangla: Boolean) = if (isBangla) bn else en
    fun matches(query: String) = en.contains(query, ignoreCase = true) || bn.contains(query)
}

enum class Format(val overs: Int) { T20(20), ODI(50), TEST(90) }
enum class MatchCategory { INTERNATIONAL, DOMESTIC, LEAGUE }
enum class MatchStatus { LIVE, UPCOMING, COMPLETED }
enum class Role { BATTER, KEEPER, ALL_ROUNDER, BOWLER }
enum class BatStyle { RIGHT, LEFT }
enum class BowlStyle { PACE, LEFT_PACE, OFF_SPIN, LEG_SPIN, NONE }
enum class DismissalKind { BOWLED, CAUGHT, LBW, RUN_OUT, STUMPED }
enum class ExtraType { WIDE, NO_BALL, BYE, LEG_BYE }
enum class SeriesType { INTERNATIONAL, ICC, DOMESTIC, LEAGUE }
enum class NewsCategory { INTERNATIONAL, BANGLADESH, INDIA, PAKISTAN, LEAGUES }
enum class ArticleArt { STADIUM, BALL, WICKET }

data class Team(
    val id: String,
    val name: LText,
    val code: String,
    val flag: String,
    val isNational: Boolean,
    val ratings: Map<Format, Int> = emptyMap()
)

data class CareerStats(
    val matches: Int,
    val runs: Int,
    val average: Double,
    val strikeRate: Double,
    val sixes: Int,
    val wickets: Int,
    val economy: Double,
    val bestWickets: Int,
    val bestRuns: Int,
    val battingRating: Int,
    val bowlingRating: Int
)

data class Player(
    val id: String,
    val teamId: String,
    val name: LText,
    val role: Role,
    val battingStyle: BatStyle,
    val bowlingStyle: BowlStyle,
    val stats: CareerStats,
    val recentScores: List<Int>
)

data class Dismissal(val kind: DismissalKind, val bowlerId: String, val fielderId: String)

data class Ball(
    val over: Int,
    val ball: Int,
    val batterId: String,
    val nonStrikerId: String,
    val bowlerId: String,
    val runs: Int,
    val extra: ExtraType? = null,
    val extraRuns: Int = 0,
    val dismissal: Dismissal? = null,
    val outPlayerId: String? = null,
    /** Batter who leaves hurt after this delivery. Not a wicket. */
    val retiredHurtId: String? = null,
    /** Provider commentary. When null the UI generates localized text. */
    val text: LText? = null
) {
    val totalRuns get() = runs + extraRuns
    val isLegal get() = extra != ExtraType.WIDE && extra != ExtraType.NO_BALL
    /** A no-ball is faced by the striker (it is scoreable); a wide is not. */
    val isFaced get() = extra != ExtraType.WIDE
    /** Runs the batters actually ran or hit, which decides who is on strike. */
    val ranRuns get() = when (extra) {
        null -> runs
        ExtraType.BYE, ExtraType.LEG_BYE -> extraRuns
        ExtraType.WIDE, ExtraType.NO_BALL -> runs + extraRuns - 1
    }
    /** Byes and leg byes are not the bowler's fault. */
    val bowlerRuns get() = if (extra == ExtraType.BYE || extra == ExtraType.LEG_BYE) 0 else totalRuns
}

data class BattingLine(
    val playerId: String,
    val runs: Int = 0,
    val balls: Int = 0,
    val fours: Int = 0,
    val sixes: Int = 0,
    val dismissal: Dismissal? = null,
    val retiredHurt: Boolean = false
) {
    val strikeRate get() = if (balls == 0) 0.0 else runs * 100.0 / balls
}

data class BowlingLine(
    val playerId: String,
    val balls: Int = 0,
    val maidens: Int = 0,
    val runs: Int = 0,
    val wickets: Int = 0
) {
    val economy get() = if (balls == 0) 0.0 else runs * 6.0 / balls
}

data class Extras(val wides: Int = 0, val noBalls: Int = 0, val byes: Int = 0, val legByes: Int = 0) {
    val total get() = wides + noBalls + byes + legByes
}

data class FallOfWicket(val wicket: Int, val score: Int, val playerId: String, val balls: Int)
data class Partnership(val batterA: String, val batterB: String, val runs: Int, val balls: Int)

data class Innings(
    val battingTeamId: String,
    val bowlingTeamId: String,
    val runs: Int,
    val wickets: Int,
    val balls: Int,
    val batting: List<BattingLine>,
    val bowling: List<BowlingLine>,
    val extras: Extras,
    val fallOfWickets: List<FallOfWicket>,
    val partnerships: List<Partnership>,
    val deliveries: List<Ball>,
    val strikerId: String?,
    val nonStrikerId: String?,
    val declared: Boolean = false,
    val followOn: Boolean = false,
    /** Legal balls bowled in the match before this innings (for Test days and sessions). */
    val startBall: Int = 0
) {
    val runRate get() = if (balls == 0) 0.0 else runs * 6.0 / balls
}

data class Toss(val winnerId: String, val choseToBat: Boolean)

sealed interface MatchResult {
    data class ByRuns(val winnerId: String, val runs: Int) : MatchResult
    data class ByWickets(val winnerId: String, val wickets: Int) : MatchResult
    data class ByInnings(val winnerId: String, val runs: Int) : MatchResult
    data object Tie : MatchResult
    data object Draw : MatchResult
    data object NoResult : MatchResult
    data class BySuperOver(val winnerId: String) : MatchResult

    val winner: String?
        get() = when (this) {
            is ByRuns -> winnerId
            is ByWickets -> winnerId
            is ByInnings -> winnerId
            is BySuperOver -> winnerId
            Tie, Draw, NoResult -> null
        }
}

data class CricketMatch(
    val id: String,
    val number: Int,
    val seriesId: String,
    val format: Format,
    val category: MatchCategory,
    val status: MatchStatus,
    val teamAId: String,
    val teamBId: String,
    val squadA: List<String>,
    val squadB: List<String>,
    val venue: LText,
    val startMillis: Long,
    val toss: Toss?,
    val innings: List<Innings>,
    val result: MatchResult?,
    val superOvers: List<Innings> = emptyList()
) {
    val allInnings: List<Innings> get() = innings + superOvers
    val current: Innings? get() = superOvers.lastOrNull() ?: innings.lastOrNull()

    /** Day (1-5) and session (1-3) of a Test, at 30 overs a session. */
    val dayAndSession: Pair<Int, Int>?
        get() {
            if (format != Format.TEST || innings.isEmpty()) return null
            val balls = (innings.sumOf { it.balls } - 1).coerceIn(0, 2699)
            return (balls / 540 + 1) to (balls % 540 / 180 + 1)
        }

    fun runsFor(teamId: String) = innings.filter { it.battingTeamId == teamId }.sumOf { it.runs }

    /** Runs needed to win is target; only defined in the final innings. */
    val target: Int?
        get() {
            if (superOvers.isNotEmpty()) return null
            val chasing = if (format == Format.TEST) 4 else 2
            if (innings.size != chasing) return null
            val batting = innings.last().battingTeamId
            val other = if (batting == teamAId) teamBId else teamAId
            val own = innings.dropLast(1).filter { it.battingTeamId == batting }.sumOf { it.runs }
            return runsFor(other) - own + 1
        }

    val ballsRemaining: Int?
        get() = if (format == Format.TEST) null else innings.lastOrNull()?.let { format.overs * 6 - it.balls }

    val requiredRunRate: Double?
        get() {
            val t = target ?: return null
            val left = ballsRemaining ?: return null
            val inn = innings.lastOrNull() ?: return null
            return if (left <= 0) null else (t - inn.runs).coerceAtLeast(0) * 6.0 / left
        }
}

/** A finished league fixture. Balls are the full quota when a side was bowled out. */
data class TeamResult(
    val teamA: String, val runsA: Int, val ballsA: Int,
    val teamB: String, val runsB: Int, val ballsB: Int,
    val noResult: Boolean = false,
    /** Set when runs alone don't decide it (super over). */
    val winnerId: String? = null
)

data class Series(
    val id: String,
    val name: LText,
    val type: SeriesType,
    val teamIds: List<String>,
    val description: LText,
    val results: List<TeamResult>
)

data class NewsArticle(
    val id: String,
    val title: LText,
    val body: LText,
    val category: NewsCategory,
    val publishedMillis: Long,
    val art: ArticleArt,
    val featured: Boolean = false
)

data class CricketData(
    val teams: List<Team>,
    val players: List<Player>,
    val matches: List<CricketMatch>,
    val series: List<Series>,
    val news: List<NewsArticle>,
    val isDemo: Boolean
) {
    private val teamMap = teams.associateBy { it.id }
    private val playerMap = players.associateBy { it.id }
    fun team(id: String): Team = teamMap[id] ?: Team(id, LText(id), id, "🏏", false)
    fun playerOrNull(id: String) = playerMap[id]
    fun match(id: String) = matches.firstOrNull { it.id == id }
}

data class PointsRow(
    val teamId: String, val played: Int, val won: Int, val lost: Int,
    val tied: Int, val noResult: Int, val points: Int, val netRunRate: Double
)
