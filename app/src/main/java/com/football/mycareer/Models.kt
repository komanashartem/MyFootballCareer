package com.football.mycareer

enum class TournamentType {
    LEAGUE, CUP, CHAMPIONS_LEAGUE, EUROPA_LEAGUE, CONFERENCE_LEAGUE,
    NATIONAL_QUALIFIERS, WORLD_CUP, CONTINENTAL_CUP, PLAYOFF_PROMOTION
}

data class Club(
    val id: String,
    val name: String,
    val country: String,
    val division: Int, // 1..4
    val rating: Int, // 50..95
    val logoUrl: String = "",
    val primaryColor: Long = 0xFF1E88E5
)

data class NationalTeam(
    val id: String,
    val name: String,
    val confederation: String, // UEFA, CONMEBOL, etc.
    val rating: Int, // 55..94
    val flagEmoji: String
)

data class RealStar(
    val name: String,
    val clubName: String,
    val age: Int,
    val rating: Int
)

data class SeasonPlayerStats(
    val seasonYear: String,
    val clubName: String,
    val division: Int,
    val matches: Int = 0,
    val goals: Int = 0,
    val assists: Int = 0,
    val yellowCards: Int = 0,
    val redCards: Int = 0,
    val marketValueMillions: Double = 0.5
)

data class TrophyRecord(
    val seasonYear: String,
    val title: String,
    val isIndividual: Boolean
)

data class FriendPlayer(
    val id: Int, // 1 or 2
    val name: String,
    val age: Int = 17,
    val marketValueMillions: Double = 0.5,
    val seasonMatches: Int = 0,
    val seasonGoals: Int = 0,
    val seasonAssists: Int = 0,
    val leagueYellows: Int = 0,
    val euroYellows: Int = 0,
    val nationalYellows: Int = 0,
    val seasonReds: Int = 0,
    val careerHistory: List<SeasonPlayerStats> = emptyList(),
    val trophies: List<TrophyRecord> = emptyList()
)

data class LeagueRow(
    val clubId: String,
    val clubName: String,
    val rating: Int,
    val played: Int = 0,
    val won: Int = 0,
    val drawn: Int = 0,
    val lost: Int = 0,
    val goalsFor: Int = 0,
    val goalsAgainst: Int = 0,
    val points: Int = 0,
    val lastFive: List<String> = emptyList() // "W", "D", "L"
)

data class MatchFixture(
    val id: String,
    val tournament: TournamentType,
    val tournamentTitle: String,
    val stageName: String, // "Тур 1", "1/8 финала", "Финал"
    val homeClubId: String,
    val homeClubName: String,
    val awayClubId: String,
    val awayClubName: String,
    val isUserMatch: Boolean,
    val isKnockout: Boolean = false,
    val isPlayed: Boolean = false,
    val homeGoals: Int = 0,
    val awayGoals: Int = 0,
    val penaltySummary: String = "",
    val friend1Goals: Int = 0,
    val friend1Assists: Int = 0,
    val friend2Goals: Int = 0,
    val friend2Assists: Int = 0
)

data class TransferOffer(
    val id: String,
    val club: Club,
    val isLoan: Boolean,
    val hasBuyOption: Boolean,
    val isRenewal: Boolean = false,
    val buyoutFeeMillions: Double,
    val initialWageK: Int,
    val initialYears: Int
)

data class AwardResult(
    val awardName: String, // "Золотой мяч", "Golden Boy", "Золотая бутса", "Премия Пушкаша"
    val isUserNominated: Boolean,
    val winnerName: String,
    val winnerClub: String,
    val top10: List<Pair<String, Int>> // Имя (Клуб) -> Очки/Голы
)

data class CareerSaveSlot(
    val slotIndex: Int, // 0..4
    val isEmpty: Boolean = true,
    val difficultyStars: Int = 3,
    val seasonYear: String = "2026/27",
    val friend1: FriendPlayer = FriendPlayer(1, "Игрок 1"),
    val friend2: FriendPlayer = FriendPlayer(2, "Игрок 2"),
    val currentClubId: String = "",
    val currentClubName: String = "",
    val currentCountry: String = "",
    val currentDivision: Int = 1,
    val parentClubId: String = "", // Если в аренде
    val parentClubName: String = "",
    val isOnLoan: Boolean = false,
    val loanHasBuyOption: Boolean = false,
    val contractYearsLeft: Int = 2,
    val wageWeeklyK: Int = 5,
    val nationalTeamId: String = "",
    val nationalTeamName: String = "",
    val isCalledUpToNational: Boolean = false,
    val suspendedTournament: TournamentType? = null,
    val leagueTable: List<LeagueRow> = emptyList(),
    val euroTable: List<LeagueRow> = emptyList(),
    val nationalTable: List<LeagueRow> = emptyList(),
    val schedule: List<MatchFixture> = emptyList(),
    val currentMatchIndex: Int = 0,
    val isSeasonFinished: Boolean = false,
    val seasonAwards: List<AwardResult> = emptyList(),
    val transferOffers: List<TransferOffer> = emptyList()
)
