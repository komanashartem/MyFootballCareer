package com.football.mycareer

import android.content.Context
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import kotlin.math.roundToInt
import kotlin.random.Random

object CareerEngine {

    private const val PREFS_NAME = "my_football_career_saves_v1"
    private const val KEY_SLOTS = "career_slots_json"
    private val gson = Gson()

    fun loadSlots(context: Context): MutableList<CareerSaveSlot> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val json = prefs.getString(KEY_SLOTS, null)
        if (json.isNullOrBlank()) {
            return MutableList(5) { idx -> CareerSaveSlot(slotIndex = idx, isEmpty = true) }
        }
        return try {
            val type = object : TypeToken<List<CareerSaveSlot>>() {}.type
            val loaded: List<CareerSaveSlot> = gson.fromJson(json, type)
            val result = MutableList(5) { idx -> CareerSaveSlot(slotIndex = idx, isEmpty = true) }
            loaded.forEach { if (it.slotIndex in 0..4) result[it.slotIndex] = it }
            result
        } catch (e: Exception) {
            MutableList(5) { idx -> CareerSaveSlot(slotIndex = idx, isEmpty = true) }
        }
    }

    fun saveSlots(context: Context, slots: List<CareerSaveSlot>) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_SLOTS, gson.toJson(slots)).apply()
    }

    fun saveSingleSlot(context: Context, updatedSlot: CareerSaveSlot) {
        val slots = loadSlots(context)
        if (updatedSlot.slotIndex in 0..4) {
            slots[updatedSlot.slotIndex] = updatedSlot
            saveSlots(context, slots)
        }
    }

    fun calculateAttacks(userClubRating: Int, opponentRating: Int, difficultyStars: Int): Pair<Int, Int> {
        val diff = userClubRating - opponentRating
        val difficultyShift = (difficultyStars - 3) * 1.1
        val baseUser = 6.0 + (diff / 4.5) - difficultyShift
        val baseOpp = 6.0 - (diff / 4.5) + difficultyShift

        val userAttacks = baseUser.roundToInt().coerceIn(2, 13)
        val oppAttacks = baseOpp.roundToInt().coerceIn(2, 13)
        return Pair(userAttacks, oppAttacks)
    }

    fun createNewCareer(
        slotIndex: Int,
        friend1Name: String,
        friend2Name: String,
        difficultyStars: Int,
        startingClub: Club,
        nationalTeam: NationalTeam
    ): CareerSaveSlot {
        val f1 = FriendPlayer(
            id = 1,
            name = friend1Name.ifBlank { "Игрок 1" },
            age = 17,
            marketValueMillions = 0.5
        )
        val f2 = FriendPlayer(
            id = 2,
            name = friend2Name.ifBlank { "Игрок 2" },
            age = 17,
            marketValueMillions = 0.5
        )

        val calledUp = nationalTeam.rating <= 72 && difficultyStars <= 3
        val baseSlot = CareerSaveSlot(
            slotIndex = slotIndex,
            isEmpty = false,
            difficultyStars = difficultyStars,
            seasonYear = "2026/27",
            friend1 = f1,
            friend2 = f2,
            currentClubId = startingClub.id,
            currentClubName = startingClub.name,
            currentCountry = startingClub.country,
            currentDivision = startingClub.division,
            contractYearsLeft = 2,
            wageWeeklyK = 4,
            nationalTeamId = nationalTeam.id,
            nationalTeamName = nationalTeam.name,
            isCalledUpToNational = calledUp
        )
        return generateSeasonScheduleAndTables(baseSlot)
    }

    fun generateSeasonScheduleAndTables(slot: CareerSaveSlot): CareerSaveSlot {
        val divisionClubs = FootballData.allClubs.filter {
            it.country == slot.currentCountry && it.division == slot.currentDivision
        }.toMutableList()

        if (divisionClubs.none { it.id == slot.currentClubId }) {
            divisionClubs.add(
                Club(slot.currentClubId, slot.currentClubName, slot.currentCountry, slot.currentDivision, 68)
            )
        }

        val leagueTable = divisionClubs.map {
            LeagueRow(clubId = it.id, clubName = it.name, rating = it.rating)
        }

        val schedule = mutableListOf<MatchFixture>()
        val otherLeagueClubs = divisionClubs.filter { it.id != slot.currentClubId }.shuffled()
        val opponents = if (otherLeagueClubs.size >= 5) {
            otherLeagueClubs.take(5)
        } else {
            List(5) { idx -> otherLeagueClubs[idx % otherLeagueClubs.size] }
        }

        opponents.forEachIndexed { idx, opp ->
            val isHome = idx % 2 == 0
            schedule.add(
                MatchFixture(
                    id = "lg_${idx + 1}",
                    tournament = TournamentType.LEAGUE,
                    tournamentTitle = "${slot.currentCountry} • Див. ${slot.currentDivision}",
                    stageName = "Тур ${idx + 1}",
                    homeClubId = if (isHome) slot.currentClubId else opp.id,
                    homeClubName = if (isHome) slot.currentClubName else opp.name,
                    awayClubId = if (isHome) opp.id else slot.currentClubId,
                    awayClubName = if (isHome) opp.name else slot.currentClubName,
                    isUserMatch = true
                )
            )
        }

        val cupPool = FootballData.allClubs.filter {
            it.country == slot.currentCountry && it.id != slot.currentClubId
        }.shuffled()
        val cupStages = listOf("1/8 финала", "1/4 финала", "1/2 финала", "Финал")
        cupStages.forEachIndexed { idx, stage ->
            val opp = cupPool.getOrElse(idx) { opponents[idx % opponents.size] }
            schedule.add(
                MatchFixture(
                    id = "cup_$idx",
                    tournament = TournamentType.CUP,
                    tournamentTitle = "Кубок ${slot.currentCountry}",
                    stageName = stage,
                    homeClubId = slot.currentClubId,
                    homeClubName = slot.currentClubName,
                    awayClubId = opp.id,
                    awayClubName = opp.name,
                    isUserMatch = true,
                    isKnockout = true
                )
            )
        }

        val euroTable = mutableListOf<LeagueRow>()
        if (slot.currentDivision == 1) {
            val euroClubs = FootballData.allClubs.filter {
                it.division == 1 && it.id != slot.currentClubId
            }.shuffled().take(11)

            euroTable.add(LeagueRow(slot.currentClubId, slot.currentClubName, 80))
            euroClubs.forEach { euroTable.add(LeagueRow(it.id, it.name, it.rating)) }

            euroClubs.take(3).forEachIndexed { idx, opp ->
                schedule.add(
                    MatchFixture(
                        id = "ucl_grp_$idx",
                        tournament = TournamentType.CHAMPIONS_LEAGUE,
                        tournamentTitle = "Лига чемпионов",
                        stageName = "Общий этап • Тур ${idx + 1}",
                        homeClubId = if (idx % 2 == 0) slot.currentClubId else opp.id,
                        homeClubName = if (idx % 2 == 0) slot.currentClubName else opp.name,
                        awayClubId = if (idx % 2 == 0) opp.id else slot.currentClubId,
                        awayClubName = if (idx % 2 == 0) opp.name else slot.currentClubName,
                        isUserMatch = true
                    )
                )
            }
        }

        val natTable = mutableListOf<LeagueRow>()
        if (slot.isCalledUpToNational) {
            val userNat = FootballData.nationalTeams.find { it.id == slot.nationalTeamId }
                ?: FootballData.nationalTeams.first()
            val rivals = FootballData.nationalTeams.filter { it.id != userNat.id }.shuffled().take(5)
            natTable.add(LeagueRow(userNat.id, userNat.name, userNat.rating))
            rivals.forEach { natTable.add(LeagueRow(it.id, it.name, it.rating)) }

            rivals.forEachIndexed { idx, opp ->
                schedule.add(
                    MatchFixture(
                        id = "nat_q_$idx",
                        tournament = TournamentType.NATIONAL_QUALIFIERS,
                        tournamentTitle = "Отбор ЧМ / Евро",
                        stageName = "Квалификация • Тур ${idx + 1}",
                        homeClubId = if (idx % 2 == 0) userNat.id else opp.id,
                        homeClubName = if (idx % 2 == 0) userNat.name else opp.name,
                        awayClubId = if (idx % 2 == 0) opp.id else userNat.id,
                        awayClubName = if (idx % 2 == 0) opp.name else userNat.name,
                        isUserMatch = true
                    )
                )
            }
        }

        val mixedSchedule = schedule.sortedWith(
            compareBy(
                { it.stageName.filter { c -> c.isDigit() }.toIntOrNull() ?: 9 },
                { it.tournament.ordinal }
            )
        )

        return slot.copy(
            leagueTable = leagueTable,
            euroTable = euroTable,
            nationalTable = natTable,
            schedule = mixedSchedule,
            currentMatchIndex = 0,
            isSeasonFinished = false,
            suspendedTournament = null
        )
    }
     fun simulateMatchScore(homeRating: Int, awayRating: Int, isKnockout: Boolean): Triple<Int, Int, String> {
        val diff = (homeRating - awayRating) / 10.0
        val homeExp = (1.4 + diff).coerceIn(0.3, 3.8)
        val awayExp = (1.2 - diff).coerceIn(0.3, 3.5)

        val hGoals = (Random.nextDouble() * homeExp * 1.6).toInt().coerceAtMost(6)
        val aGoals = (Random.nextDouble() * awayExp * 1.6).toInt().coerceAtMost(6)

        if (isKnockout && hGoals == aGoals) {
            val hPen = Random.nextInt(3, 6)
            var aPen = Random.nextInt(3, 6)
            if (hPen == aPen) aPen = if (hPen == 5) 4 else hPen + 1
            return Triple(hGoals, aGoals, "пен. $hPen:$aPen")
        }
        return Triple(hGoals, aGoals, "")
    }

    fun recordMatchResult(
        slot: CareerSaveSlot,
        homeGoals: Int,
        awayGoals: Int,
        penaltySummary: String,
        f1Goals: Int,
        f1Assists: Int,
        f2Goals: Int,
        f2Assists: Int,
        f1Yellow: Boolean,
        f1Red: Boolean,
        f2Yellow: Boolean,
        f2Red: Boolean
    ): Pair<CareerSaveSlot, String> {
        val fixture = slot.schedule.getOrNull(slot.currentMatchIndex) ?: return Pair(slot, "")
        val isUserHome = fixture.homeClubId == slot.currentClubId || fixture.homeClubId == slot.nationalTeamId
        val userGoals = if (isUserHome) homeGoals else awayGoals
        val oppGoals = if (isUserHome) awayGoals else homeGoals

        val userWon = userGoals > oppGoals || (userGoals == oppGoals && penaltySummary.isNotEmpty() && (
            (isUserHome && penaltySummary.substringAfter(" ").substringBefore(":").toIntOrNull() ?: 0 >
             penaltySummary.substringAfter(":").toIntOrNull() ?: 0) ||
            (!isUserHome && penaltySummary.substringAfter(":").toIntOrNull() ?: 0 >
             penaltySummary.substringAfter(" ").substringBefore(":").toIntOrNull() ?: 0)
        ))

        val updatedFixture = fixture.copy(
            isPlayed = true,
            homeGoals = homeGoals,
            awayGoals = awayGoals,
            penaltySummary = penaltySummary,
            friend1Goals = f1Goals,
            friend1Assists = f1Assists,
            friend2Goals = f2Goals,
            friend2Assists = f2Assists
        )

        val newSchedule = slot.schedule.toMutableList()
        newSchedule[slot.currentMatchIndex] = updatedFixture

        // Если вылетели из кубка — убираем оставшиеся стадии кубка
        if (fixture.tournament == TournamentType.CUP && !userWon) {
            newSchedule.removeAll { !it.isPlayed && it.tournament == TournamentType.CUP }
        }

        // Обновление турнирных таблиц (и симуляция остальных матчей тура)
        val newLeagueTable = if (fixture.tournament == TournamentType.LEAGUE) {
            updateTableWithTour(slot.leagueTable, fixture.homeClubId, fixture.awayClubId, homeGoals, awayGoals)
        } else slot.leagueTable

        val newEuroTable = if (fixture.tournament == TournamentType.CHAMPIONS_LEAGUE) {
            updateTableWithTour(slot.euroTable, fixture.homeClubId, fixture.awayClubId, homeGoals, awayGoals)
        } else slot.euroTable

        val newNatTable = if (fixture.tournament == TournamentType.NATIONAL_QUALIFIERS) {
            updateTableWithTour(slot.nationalTable, fixture.homeClubId, fixture.awayClubId, homeGoals, awayGoals)
        } else slot.nationalTable

        // Обновление статистики и рыночной цены друзей
        var newSuspended: TournamentType? = null
        val divMultiplier = when (slot.currentDivision) {
            1 -> 1.8
            2 -> 1.0
            3 -> 0.6
            else -> 0.35
        }
        val diffMultiplier = 0.7 + (slot.difficultyStars * 0.15)

        fun updateFriend(p: FriendPlayer, g: Int, a: Int, y: Boolean, r: Boolean): FriendPlayer {
            val deltaPrice = ((g * 0.45 + a * 0.30 + (if (userWon) 0.15 else -0.05)) * divMultiplier * diffMultiplier)
            val newPrice = (p.marketValueMillions + deltaPrice).coerceIn(0.25, 220.0)

            var lY = p.leagueYellows
            var eY = p.euroYellows
            var nY = p.nationalYellows

            if (y) {
                when (fixture.tournament) {
                    TournamentType.LEAGUE -> {
                        lY += 1
                        if (lY % 5 == 0) newSuspended = TournamentType.LEAGUE
                    }
                    TournamentType.CHAMPIONS_LEAGUE, TournamentType.EUROPA_LEAGUE, TournamentType.CONFERENCE_LEAGUE -> {
                        eY += 1
                        if (eY % 3 == 0) newSuspended = fixture.tournament
                    }
                    TournamentType.NATIONAL_QUALIFIERS, TournamentType.WORLD_CUP, TournamentType.CONTINENTAL_CUP -> {
                        nY += 1
                        if (nY % 2 == 0) newSuspended = fixture.tournament
                    }
                    else -> {}
                }
            }
            if (r) {
                newSuspended = fixture.tournament
            }

            return p.copy(
                marketValueMillions = (newPrice * 100).roundToInt() / 100.0,
                seasonMatches = p.seasonMatches + 1,
                seasonGoals = p.seasonGoals + g,
                seasonAssists = p.seasonAssists + a,
                leagueYellows = lY,
                euroYellows = eY,
                nationalYellows = nY,
                seasonReds = p.seasonReds + (if (r) 1 else 0)
            )
        }

        val updatedF1 = updateFriend(slot.friend1, f1Goals, f1Assists, f1Yellow, f1Red)
        val updatedF2 = updateFriend(slot.friend2, f2Goals, f2Assists, f2Yellow, f2Red)

        // Трофей за победу в финале Кубка
        var finalF1 = updatedF1
        var finalF2 = updatedF2
        if (fixture.tournament == TournamentType.CUP && fixture.stageName == "Финал" && userWon) {
            val trophy = TrophyRecord(slot.seasonYear, "Кубок ${slot.currentCountry}", false)
            finalF1 = finalF1.copy(trophies = finalF1.trophies + trophy)
            finalF2 = finalF2.copy(trophies = finalF2.trophies + trophy)
        }

        val nextIdx = slot.currentMatchIndex + 1
        val seasonDone = nextIdx >= newSchedule.size

        var updatedSlot = slot.copy(
            friend1 = finalF1,
            friend2 = finalF2,
            leagueTable = newLeagueTable,
            euroTable = newEuroTable,
            nationalTable = newNatTable,
            schedule = newSchedule,
            currentMatchIndex = nextIdx,
            suspendedTournament = newSuspended,
            isSeasonFinished = seasonDone
        )

        if (seasonDone) {
            updatedSlot = finalizeSeason(updatedSlot)
        }

        val alertMsg = if (newSuspended != null) {
            "Внимание! Получена дисквалификация в турнире: ${fixture.tournamentTitle}"
        } else ""

        return Pair(updatedSlot, alertMsg)
    }

    private fun updateTableWithTour(
        table: List<LeagueRow>,
        homeId: String,
        awayId: String,
        homeGoals: Int,
        awayGoals: Int
    ): List<LeagueRow> {
        val mutable = table.map { row ->
            when (row.clubId) {
                homeId -> applyMatchToRow(row, homeGoals, awayGoals)
                awayId -> applyMatchToRow(row, awayGoals, homeGoals)
                else -> row
            }
        }.toMutableList()

        val remainingIds = mutable.filter { it.clubId != homeId && it.clubId != awayId }.map { it.clubId }.shuffled()
        for (i in 0 until remainingIds.size - 1 step 2) {
            val r1 = mutable.find { it.clubId == remainingIds[i] } ?: continue
            val r2 = mutable.find { it.clubId == remainingIds[i + 1] } ?: continue
            val (g1, g2, _) = simulateMatchScore(r1.rating, r2.rating, false)
            val idx1 = mutable.indexOfFirst { it.clubId == r1.clubId }
            val idx2 = mutable.indexOfFirst { it.clubId == r2.clubId }
            mutable[idx1] = applyMatchToRow(r1, g1, g2)
            mutable[idx2] = applyMatchToRow(r2, g2, g1)
        }

        return mutable.sortedWith(
            compareByDescending<LeagueRow> { it.points }
                .thenByDescending { it.goalsFor - it.goalsAgainst }
                .thenByDescending { it.goalsFor }
        )
    }

    private fun applyMatchToRow(row: LeagueRow, gf: Int, ga: Int): LeagueRow {
        val w = if (gf > ga) 1 else 0
        val d = if (gf == ga) 1 else 0
        val l = if (gf < ga) 1 else 0
        val pts = w * 3 + d
        val resChar = when {
            gf > ga -> "W"
            gf == ga -> "D"
            else -> "L"
        }
        return row.copy(
            played = row.played + 1,
            won = row.won + w,
            drawn = row.drawn + d,
            lost = row.lost + l,
            goalsFor = row.goalsFor + gf,
            goalsAgainst = row.goalsAgainst + ga,
            points = row.points + pts,
            lastFive = (row.lastFive + resChar).takeLast(5)
        )
    }

    fun finalizeSeason(slot: CareerSaveSlot): CareerSaveSlot {
        val rank = slot.leagueTable.indexOfFirst { it.clubId == slot.currentClubId } + 1
        var f1 = slot.friend1
        var f2 = slot.friend2

        if (rank == 1 && slot.currentDivision == 1) {
            val champTrophy = TrophyRecord(slot.seasonYear, "Чемпион (${slot.currentCountry})", false)
            f1 = f1.copy(trophies = f1.trophies + champTrophy)
            f2 = f2.copy(trophies = f2.trophies + champTrophy)
        }

        // Генерация наград (Золотой мяч, Golden Boy, Золотая бутса)
        val f1Score = (f1.seasonGoals * 4 + f1.seasonAssists * 3) * (if (slot.currentDivision == 1) 2.2 else 0.7)
        val f2Score = (f2.seasonGoals * 4 + f2.seasonAssists * 3) * (if (slot.currentDivision == 1) 2.2 else 0.7)

        val candidates = mutableListOf<Pair<String, Int>>()
FootballData.worldStars.shuffled().take(10).forEach { star ->
            candidates.add("${star.name} (${star.clubName})" to Random.nextInt(55, 115))
        }
        if (slot.currentDivision == 1 && f1Score >= 45) {
            candidates.add("${f1.name} (${slot.currentClubName})" to f1Score.toInt())
        }
        if (slot.currentDivision == 1 && f2Score >= 45) {
            candidates.add("${f2.name} (${slot.currentClubName})" to f2Score.toInt())
        }

        val sortedBallon = candidates.sortedByDescending { it.second }.take(10)
        val userInBallon = sortedBallon.any { it.first.startsWith(f1.name) || it.first.startsWith(f2.name) }
        val ballonWinner = sortedBallon.first().first

        val ballonAward = AwardResult(
            awardName = "Золотой мяч",
            isUserNominated = userInBallon,
            winnerName = ballonWinner.substringBefore(" ("),
            winnerClub = ballonWinner.substringAfter("(").substringBefore(")"),
            top10 = sortedBallon
        )

        if (ballonAward.winnerName == f1.name) {
            f1 = f1.copy(trophies = f1.trophies + TrophyRecord(slot.seasonYear, "Золотой мяч", true))
        } else if (ballonAward.winnerName == f2.name) {
            f2 = f2.copy(trophies = f2.trophies + TrophyRecord(slot.seasonYear, "Золотой мяч", true))
        }

        val offers = generateTransferOffers(slot, rank)

        return slot.copy(
            friend1 = f1,
            friend2 = f2,
            seasonAwards = listOf(ballonAward),
            transferOffers = offers
        )
    }

    private fun generateTransferOffers(slot: CareerSaveSlot, leagueRank: Int): List<TransferOffer> {
        val offers = mutableListOf<TransferOffer>()
        val avgPrice = (slot.friend1.marketValueMillions + slot.friend2.marketValueMillions) / 2.0
        val currentClub = FootballData.allClubs.find { it.id == slot.currentClubId }
            ?: Club(slot.currentClubId, slot.currentClubName, slot.currentCountry, slot.currentDivision, 70)

        offers.add(
            TransferOffer(
                id = "renew",
                club = currentClub,
                isLoan = false,
                hasBuyOption = false,
                isRenewal = true,
                buyoutFeeMillions = 0.0,
                initialWageK = slot.wageWeeklyK + 3,
                initialYears = 3
            )
        )

        val targetRatingMin = when {
            avgPrice >= 40.0 -> 82
            avgPrice >= 15.0 -> 76
            avgPrice >= 4.0 -> 70
            else -> 63
        }

        val matchingClubs = FootballData.allClubs
            .filter { it.id != slot.currentClubId && it.rating >= targetRatingMin }
            .shuffled()
            .take(3)

        matchingClubs.forEachIndexed { idx, club ->
            val isLoan = slot.friend1.age <= 20 && idx == 0 && club.rating >= 78
            offers.add(
                TransferOffer(
                    id = "off_$idx",
                    club = club,
                    isLoan = isLoan,
                    hasBuyOption = isLoan,
                    isRenewal = false,
                    buyoutFeeMillions = (avgPrice * 2.1).coerceAtLeast(1.0),
                    initialWageK = (club.rating / 4).coerceAtLeast(6),
                    initialYears = if (isLoan) 1 else 3
                )
            )
        }
        return offers
    }

    fun startNextSeason(
        slot: CareerSaveSlot,
        chosenClub: Club,
        newYears: Int,
        newWageK: Int,
        isLoan: Boolean,
        hasBuyOption: Boolean
    ): CareerSaveSlot {
        val f1Hist = SeasonPlayerStats(
            seasonYear = slot.seasonYear,
            clubName = slot.currentClubName,
            division = slot.currentDivision,
            matches = slot.friend1.seasonMatches,
            goals = slot.friend1.seasonGoals,
            assists = slot.friend1.seasonAssists,
            yellowCards = slot.friend1.leagueYellows + slot.friend1.euroYellows,
            redCards = slot.friend1.seasonReds,
            marketValueMillions = slot.friend1.marketValueMillions
        )
        val f2Hist = SeasonPlayerStats(
            seasonYear = slot.seasonYear,
            clubName = slot.currentClubName,
            division = slot.currentDivision,
            matches = slot.friend2.seasonMatches,
            goals = slot.friend2.seasonGoals,
            assists = slot.friend2.seasonAssists,
            yellowCards = slot.friend2.leagueYellows + slot.friend2.euroYellows,
            redCards = slot.friend2.seasonReds,
            marketValueMillions = slot.friend2.marketValueMillions
        )

        val nextF1 = slot.friend1.copy(
            age = slot.friend1.age + 1,
            seasonMatches = 0,
            seasonGoals = 0,
            seasonAssists = 0,
            leagueYellows = 0,
            euroYellows = 0,
            nationalYellows = 0,
            seasonReds = 0,
            careerHistory = slot.friend1.careerHistory + f1Hist
        )
        val nextF2 = slot.friend2.copy(
            age = slot.friend2.age + 1,
            seasonMatches = 0,
            seasonGoals = 0,
            seasonAssists = 0,
            leagueYellows = 0,
            euroYellows = 0,
            nationalYellows = 0,
            seasonReds = 0,
            careerHistory = slot.friend2.careerHistory + f2Hist
        )

        var nextDivision = chosenClub.division
        if (chosenClub.id == slot.currentClubId) {
            val rank = slot.leagueTable.indexOfFirst { it.clubId == slot.currentClubId } + 1
            val countryCfg = FootballData.countries.find { it.name == chosenClub.country }
            val maxDiv = countryCfg?.divisionsCount ?: 1
            if (rank in 1..2 && slot.currentDivision > 1) {
                nextDivision = slot.currentDivision - 1
            } else if (rank >= slot.leagueTable.size - 1 && slot.currentDivision < maxDiv) {
                nextDivision = slot.currentDivision + 1
            } else {
                nextDivision = slot.currentDivision
            }
        }

        val startYear = slot.seasonYear.substringBefore("/").toIntOrNull()?.plus(1) ?: 2027
        val nextSeasonStr = "$startYear/${(startYear + 1) % 100}"

        val natTeam = FootballData.nationalTeams.find { it.id == slot.nationalTeamId }
        val avgVal = (nextF1.marketValueMillions + nextF2.marketValueMillions) / 2.0
        val calledUp = when {
            (natTeam?.rating ?: 80) >= 88 -> avgVal >= 35.0
            (natTeam?.rating ?: 80) >= 80 -> avgVal >= 12.0
            else -> avgVal >= 1.5
        }

        val nextSlot = slot.copy(
            seasonYear = nextSeasonStr,
            friend1 = nextF1,
            friend2 = nextF2,
            currentClubId = chosenClub.id,
            currentClubName = chosenClub.name,
            currentCountry = chosenClub.country,
            currentDivision = nextDivision,
            isOnLoan = isLoan,
            loanHasBuyOption = hasBuyOption,
            contractYearsLeft = newYears,
            wageWeeklyK = newWageK,
            isCalledUpToNational = calledUp,
            transferOffers = emptyList(),
            seasonAwards = emptyList()
        )

        return generateSeasonScheduleAndTables(nextSlot)
    }
}
