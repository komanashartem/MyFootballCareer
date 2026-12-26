package com.football.mycareer

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val darkColors = darkColorScheme(
                primary = Color(0xFF22C55E),
                secondary = Color(0xFFF59E0B),
                background = Color(0xFF0B1120),
                surface = Color(0xFF1E293B),
                onPrimary = Color.Black,
                onBackground = Color.White,
                onSurface = Color.White
            )
            MaterialTheme(colorScheme = darkColors) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    FootballCareerApp()
                }
            }
        }
    }
}

@Composable
fun FootballCareerApp() {
    val context = LocalContext.current
    var slots by remember { mutableStateOf(CareerEngine.loadSlots(context)) }
    var activeSlotIndex by remember { mutableStateOf<Int?>(null) }
    var creatingSlotIndex by remember { mutableStateOf<Int?>(null) }

    fun updateActiveSlot(newSlot: CareerSaveSlot) {
        val updatedList = slots.toMutableList()
        updatedList[newSlot.slotIndex] = newSlot
        slots = updatedList
        CareerEngine.saveSlots(context, updatedList)
    }

    when {
        creatingSlotIndex != null -> {
            NewCareerWizard(
                slotIndex = creatingSlotIndex!!,
                onCancel = { creatingSlotIndex = null },
                onCreated = { created ->
                    updateActiveSlot(created)
                    activeSlotIndex = created.slotIndex
                    creatingSlotIndex = null
                }
            )
        }
        activeSlotIndex != null -> {
            val currentSlot = slots[activeSlotIndex!!]
            ActiveCareerScreen(
                slot = currentSlot,
                onSlotUpdated = { updateActiveSlot(it) },
                onExitToMenu = {
                    CareerEngine.saveSingleSlot(context, currentSlot)
                    activeSlotIndex = null
                }
            )
        }
        else -> {
            SaveSlotsScreen(
                slots = slots,
                onSelectSlot = { idx ->
                    if (slots[idx].isEmpty) {
                        creatingSlotIndex = idx
                    } else {
                        activeSlotIndex = idx
                    }
                },
                onDeleteSlot = { idx ->
                    val updated = slots.toMutableList()
                    updated[idx] = CareerSaveSlot(slotIndex = idx, isEmpty = true)
                    slots = updated
                    CareerEngine.saveSlots(context, updated)
                }
            )
        }
    }
}

@Composable
fun SaveSlotsScreen(
    slots: List<CareerSaveSlot>,
    onSelectSlot: (Int) -> Unit,
    onDeleteSlot: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "⚽ MY FOOTBALL CAREER",
            fontSize = 24.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF22C55E)
        )
        Text(
            text = "Кооперативная карьера на двоих • Выберите слот",
            fontSize = 13.sp,
            color = Color(0xFF94A3B8)
        )
        Spacer(modifier = Modifier.height(20.dp))

        slots.forEach { slot ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 6.dp)
                    .clickable { onSelectSlot(slot.slotIndex) },
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                shape = RoundedCornerShape(16.dp)
            ) {
                if (slot.isEmpty) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Default.AddCircleOutline, contentDescription = null, tint = Color(0xFF22C55E))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Слот ${slot.slotIndex + 1} • Новая карьера",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Слот ${slot.slotIndex + 1} • Сезон ${slot.seasonYear}",
                                fontSize = 12.sp,
                                color = Color(0xFF22C55E),
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${slot.friend1.name} и ${slot.friend2.name} (${slot.friend1.age} лет)",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "${slot.currentClubName} • Див. ${slot.currentDivision} • ${"⭐".repeat(slot.difficultyStars)}",
                                fontSize = 13.sp,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                        IconButton(onClick = { onDeleteSlot(slot.slotIndex) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Удалить", tint = Color(0xFFEF4444))
                        }
                    }
                }
            }
        }
    }
}
@Composable
fun NewCareerWizard(
    slotIndex: Int,
    onCancel: () -> Unit,
    onCreated: (CareerSaveSlot) -> Unit
) {
    var name1 by remember { mutableStateOf("") }
    var name2 by remember { mutableStateOf("") }
    var difficulty by remember { mutableIntStateOf(3) }
    var selectedCountry by remember { mutableStateOf("Англия") }
    var selectedNat by remember { mutableStateOf(FootballData.nationalTeams.first()) }
    var selectedClub by remember {
        mutableStateOf(
            FootballData.allClubs.first { it.country == "Англия" && it.division == 4 }
        )
    }

    val countryConfig = FootballData.countries.find { it.name == selectedCountry }
    val lowestDiv = countryConfig?.divisionsCount ?: 1
    val availableClubs = FootballData.allClubs.filter {
        it.country == selectedCountry && it.division == lowestDiv
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState())
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
            }
            Text("Создание карьеры • Слот ${slotIndex + 1}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = name1,
            onValueChange = { name1 = it },
            label = { Text("Имя Друга 1") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(8.dp))
        OutlinedTextField(
            value = name2,
            onValueChange = { name2 = it },
            label = { Text("Имя Друга 2") },
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))
        Text("Сложность (1–5 звёзд):", fontWeight = FontWeight.Bold)
        Row(modifier = Modifier.padding(vertical = 6.dp)) {
            (1..5).forEach { star ->
                FilterChip(
                    selected = difficulty == star,
                    onClick = { difficulty = star },
                    label = { Text("$star⭐") },
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Сборная обоих друзей:", fontWeight = FontWeight.Bold)
        var natExpanded by remember { mutableStateOf(false) }
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            OutlinedButton(onClick = { natExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text("${selectedNat.flagEmoji} ${selectedNat.name} (Рейтинг ${selectedNat.rating})")
            }
            DropdownMenu(expanded = natExpanded, onDismissRequest = { natExpanded = false }) {
                FootballData.nationalTeams.forEach { nat ->
                    DropdownMenuItem(
                        text = { Text("${nat.flagEmoji} ${nat.name} (${nat.rating})") },
                        onClick = {
                            selectedNat = nat
                            natExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Страна старта (низший дивизион):", fontWeight = FontWeight.Bold)
        var countryExpanded by remember { mutableStateOf(false) }
        Box(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
            OutlinedButton(onClick = { countryExpanded = true }, modifier = Modifier.fillMaxWidth()) {
                Text("$selectedCountry (Дивизион $lowestDiv)")
            }
            DropdownMenu(expanded = countryExpanded, onDismissRequest = { countryExpanded = false }) {
                FootballData.countries.forEach { cfg ->
                    DropdownMenuItem(
                        text = { Text("${cfg.flag} ${cfg.name} (Див. ${cfg.divisionsCount})") },
                        onClick = {
                            selectedCountry = cfg.name
                            val low = cfg.divisionsCount
                            selectedClub = FootballData.allClubs.first { it.country == cfg.name && it.division == low }
                            countryExpanded = false
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text("Стартовый клуб:", fontWeight = FontWeight.Bold)
        availableClubs.forEach { club ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
                    .clickable { selectedClub = club },
                colors = CardDefaults.cardColors(
                    containerColor = if (selectedClub.id == club.id) Color(0xFF14532D) else Color(0xFF1E293B)
                )
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(club.name, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Text("Сила: ${club.rating}", color = Color(0xFF94A3B8), fontSize = 13.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = {
                val created = CareerEngine.createNewCareer(
                    slotIndex = slotIndex,
                    friend1Name = name1,
                    friend2Name = name2,
                    difficultyStars = difficulty,
                    startingClub = selectedClub,
                    nationalTeam = selectedNat
                )
                onCreated(created)
            },
            modifier = Modifier.fillMaxWidth().height(52.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E))
        ) {
            Text("НАЧАТЬ КАРЬЕРУ (СЕЗОН 2026/27)", fontWeight = FontWeight.ExtraBold, color = Color.Black)
        }
    }
}

@Composable
fun ActiveCareerScreen(
    slot: CareerSaveSlot,
    onSlotUpdated: (CareerSaveSlot) -> Unit,
    onExitToMenu: () -> Unit
) {
    var currentTab by remember { mutableIntStateOf(0) } // 0=Матч, 1=Турниры, 2=Игроки
    var matchPhase by remember { mutableIntStateOf(0) } // 0=Главный экран, 1=Идёт матч (атаки), 2=Ввод счёта, 3=Сводка после матча
    var lastAlert by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExitToMenu) {
                    Icon(Icons.Default.Home, contentDescription = "Меню слотов", tint = Color(0xFF22C55E))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${slot.currentClubName} • Сезон ${slot.seasonYear}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "${slot.currentCountry} • Див. ${slot.currentDivision} • Контракт: ${slot.contractYearsLeft} г.",
                        fontSize = 12.sp,
                        color = Color(0xFF94A3B8)
                    )
                }
                Text("⭐".repeat(slot.difficultyStars), fontSize = 12.sp)
            }
        },
        bottomBar = {
            if (!slot.isSeasonFinished && matchPhase == 0) {
                NavigationBar(containerColor = Color(0xFF0F172A)) {
                    NavigationBarItem(
                        selected = currentTab == 0,
                        onClick = { currentTab = 0 },
                        icon = { Icon(Icons.Default.SportsSoccer, contentDescription = null) },
                        label = { Text("Матч") }
                    )
                    NavigationBarItem(
                        selected = currentTab == 1,
                        onClick = { currentTab = 1 },
                        icon = { Icon(Icons.Default.EmojiEvents, contentDescription = null) },
                        label = { Text("Турниры") }
                    )
                    NavigationBarItem(
                        selected = currentTab == 2,
                        onClick = { currentTab = 2 },
                        icon = { Icon(Icons.Default.Person, contentDescription = null) },
                        label = { Text("Игроки") }
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            if (slot.isSeasonFinished) {
                SeasonEndAndTransfersScreen(
                    slot = slot,
                    onStartNextSeason = { newSlot ->
                        matchPhase = 0
                        currentTab = 0
                        onSlotUpdated(newSlot)
                    }
                )
            } else {
                when (currentTab) {
                    0 -> MatchHubTab(
                        slot = slot,
                        matchPhase = matchPhase,
                        lastAlert = lastAlert,
                        onChangePhase = { matchPhase = it },
                        onMatchSaved = { updated, alert ->
                            lastAlert = alert
                            onSlotUpdated(updated)
                            matchPhase = if (updated.isSeasonFinished) 0 else 3
                        }
                    )
                    1 -> TournamentsTab(slot = slot)
                    2 -> PlayersProfileTab(slot = slot)
                }
            }
        }
    }
}

@Composable
fun MatchHubTab(
    slot: CareerSaveSlot,
    matchPhase: Int,
    lastAlert: String,
    onChangePhase: (Int) -> Unit,
    onMatchSaved: (CareerSaveSlot, String) -> Unit
) {
    val fixture = slot.schedule.getOrNull(slot.currentMatchIndex) ?: return
    val userClub = FootballData.allClubs.find { it.id == slot.currentClubId }
    val oppClub = FootballData.allClubs.find {
        it.id == (if (fixture.homeClubId == slot.currentClubId) fixture.awayClubId else fixture.homeClubId)
    }
    val userNat = FootballData.nationalTeams.find { it.id == slot.nationalTeamId }
    val oppNat = FootballData.nationalTeams.find {
        it.id == (if (fixture.homeClubId == slot.nationalTeamId) fixture.awayClubId else fixture.homeClubId)
    }

    val myRating = if (fixture.tournament == TournamentType.NATIONAL_QUALIFIERS) (userNat?.rating ?: 75) else (userClub?.rating ?: 68)
    val oppRating = if (fixture.tournament == TournamentType.NATIONAL_QUALIFIERS) (oppNat?.rating ?: 75) else (oppClub?.rating ?: 68)
    val (myAttacks, oppAttacks) = remember(fixture.id) {
        CareerEngine.calculateAttacks(myRating, oppRating, slot.difficultyStars)
    }

    val isSuspendedNow = slot.suspendedTournament == fixture.tournament
    val myRank = slot.leagueTable.indexOfFirst { it.clubId == slot.currentClubId } + 1

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        when (matchPhase) {
            0 -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(fixture.tournamentTitle, color = Color(0xFF22C55E), fontWeight = FontWeight.Bold)
                        Text(fixture.stageName, fontSize = 13.sp, color = Color(0xFF94A3B8))
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Text(fixture.homeClubName, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                            Text("VS", fontWeight = FontWeight.ExtraBold, color = Color(0xFFF59E0B), fontSize = 18.sp)
                            Text(fixture.awayClubName, fontWeight = FontWeight.Bold, fontSize = 16.sp, modifier = Modifier.weight(1f), textAlign = TextAlign.Center)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        if (myRank > 0) {
                            Text("Текущее место в лиге: $myRank-е", fontSize = 13.sp, color = Color(0xFFCBD5E1))
                        }
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                if (isSuspendedNow) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF7F1D1D)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "🟥 Дисквалификация! Оба друга пропускают этот матч.",
                            modifier = Modifier.padding(14.dp),
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            val (hG, aG, pen) = CareerEngine.simulateMatchScore(
                                if (fixture.homeClubId == slot.currentClubId || fixture.homeClubId == slot.nationalTeamId) myRating else oppRating,
                                if (fixture.homeClubId == slot.currentClubId || fixture.homeClubId == slot.nationalTeamId) oppRating else myRating,
                                fixture.isKnockout
                            )
                            val (updated, alert) = CareerEngine.recordMatchResult(
                                slot.copy(suspendedTournament = null),
                                hG, aG, pen, 0, 0, 0, 0, false, false, false, false
                            )
                            onMatchSaved(updated, alert)
                        },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B))
                    ) {
                        Text("СИМУЛИРОВАТЬ МАТЧ", fontWeight = FontWeight.ExtraBold, color = Color.Black)
                    }
                } else {
                    Button(
                        onClick = { onChangePhase(1) },
                        modifier = Modifier.fillMaxWidth().height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E))
                    ) {
                        Text("ИГРАТЬ СЛЕДУЮЩИЙ МАТЧ", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.Black)
                    }
                }
            }

            1 -> {
                Text("МАТЧ ИДЁТ НА ПОЛЕ", fontWeight = FontWeight.ExtraBold, color = Color(0xFF22C55E), fontSize = 18.sp)
                Text("${fixture.homeClubName} — ${fixture.awayClubName}", color = Color(0xFF94A3B8))
                Spacer(modifier = Modifier.height(20.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("КОЛИЧЕСТВО АТАК В МАТЧЕ", fontSize = 13.sp, color = Color(0xFF94A3B8))
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("ВАША КОМАНДА", fontSize = 12.sp, color = Color(0xFF22C55E), fontWeight = FontWeight.Bold)
                                Text("$myAttacks", fontSize = 48.sp, fontWeight = FontWeight.Black, color = Color.White)
                                Text("атак", fontSize = 13.sp, color = Color(0xFF94A3B8))
                            }
                            Text(":", fontSize = 36.sp, fontWeight = FontWeight.Bold)
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("СОПЕРНИК", fontSize = 12.sp, color = Color(0xFFEF4444), fontWeight = FontWeight.Bold)
                                Text("$oppAttacks", fontSize = 48.sp, fontWeight = FontWeight.Black, color = Color.White)
                                Text("атак", fontSize = 13.sp, color = Color(0xFF94A3B8))
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(28.dp))
                Button(
                    onClick = { onChangePhase(2) },
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF3B82F6))
                ) {
                    Text("МАТЧ ОКОНЧЕН", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
                }
            }

            2 -> {
                var homeG by remember { mutableIntStateOf(0) }
                var awayG by remember { mutableIntStateOf(0) }
                var f1G by remember { mutableIntStateOf(0) }
                var f1A by remember { mutableIntStateOf(0) }
                var f2G by remember { mutableIntStateOf(0) }
                var f2A by remember { mutableIntStateOf(0) }
                var f1Y by remember { mutableStateOf(false) }
                var f1R by remember { mutableStateOf(false) }
                var f2Y by remember { mutableStateOf(false) }
                var f2R by remember { mutableStateOf(false) }
                var penText by remember { mutableStateOf("") }
                var confirmStep by remember { mutableStateOf(false) }

                Text("ВВОД РЕЗУЛЬТАТА МАТЧА", fontWeight = FontWeight.ExtraBold, fontSize = 18.sp)
                Spacer(modifier = Modifier.height(12.dp))

                CounterRow(fixture.homeClubName, homeG) { homeG = it }
                CounterRow(fixture.awayClubName, awayG) { awayG = it }

                if (fixture.isKnockout && homeG == awayG) {
                    OutlinedTextField(
                        value = penText,
                        onValueChange = { penText = it },
                        label = { Text("Серия пенальти (например: пен. 5:4)") },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)
                    )
                }

                Divider(modifier = Modifier.padding(vertical = 10.dp))
                Text("${slot.friend1.name}:", fontWeight = FontWeight.Bold, color = Color(0xFF22C55E))
                CounterRow("Голы (${slot.friend1.name})", f1G) { f1G = it }
                CounterRow("Ассисты (${slot.friend1.name})", f1A) { f1A = it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = f1Y, onCheckedChange = { f1Y = it })
                    Text("🟨 Жёлтая")
                    Spacer(modifier = Modifier.width(16.dp))
                    Checkbox(checked = f1R, onCheckedChange = { f1R = it })
                    Text("🟥 Красная")
                }

                Divider(modifier = Modifier.padding(vertical = 10.dp))
                Text("${slot.friend2.name}:", fontWeight = FontWeight.Bold, color = Color(0xFF38BDF8))
                CounterRow("Голы (${slot.friend2.name})", f2G) { f2G = it }
                CounterRow("Ассисты (${slot.friend2.name})", f2A) { f2A = it }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = f2Y, onCheckedChange = { f2Y = it })
                    Text("🟨 Жёлтая")
                    Spacer(modifier = Modifier.width(16.dp))
                    Checkbox(checked = f2R, onCheckedChange = { f2R = it })
                    Text("🟥 Красная")
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (!confirmStep) {
                    Button(
                        onClick = { confirmStep = true },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E))
                    ) {
                        Text("СОХРАНИТЬ", fontWeight = FontWeight.ExtraBold, color = Color.Black)
                    }
                } else {
                    Button(
                        onClick = { },
                        modifier = Modifier.fillMaxWidth().height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                    ) {
                        Text("ПРОВЕРЬТЕ РЕЗУЛЬТАТ МАТЧА!", fontWeight = FontWeight.ExtraBold, color = Color.White)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            val (updated, alert) = CareerEngine.recordMatchResult(
                                slot, homeG, awayG, penText, f1G, f1A, f2G, f2A, f1Y, f1R, f2Y, f2R
                            )
                            onMatchSaved(updated, alert)
                        },
                        modifier = Modifier.fillMaxWidth().height(54.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E))
                    ) {
                        Text("Я УВЕРЕН", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.Black)
                    }
                }
            }

            3 -> {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                ) {
                    Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("МАТЧ ЗАФИКСИРОВАН ✅", fontWeight = FontWeight.ExtraBold, color = Color(0xFF22C55E), fontSize = 18.sp)
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Обновлённое место в лиге: $myRank-е", fontSize = 15.sp)
                        Text("${slot.friend1.name}: €${slot.friend1.marketValueMillions} млн", fontSize = 14.sp, color = Color(0xFFCBD5E1))
                        Text("${slot.friend2.name}: €${slot.friend2.marketValueMillions} млн", fontSize = 14.sp, color = Color(0xFFCBD5E1))
                        if (lastAlert.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(lastAlert, color = Color(0xFFEF4444), fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = { onChangePhase(0) },
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E))
                ) {
                    Text("В ГЛАВНОЕ МЕНЮ", fontWeight = FontWeight.ExtraBold, color = Color.Black)
                }
            }
        }
    }
}

@Composable
fun CounterRow(label: String, value: Int, onChange: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, modifier = Modifier.weight(1f), fontSize = 14.sp)
        IconButton(onClick = { if (value > 0) onChange(value - 1) }) {
            Icon(Icons.Default.RemoveCircleOutline, contentDescription = "-")
        }
        Text("$value", fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(horizontal = 8.dp))
        IconButton(onClick = { onChange(value + 1) }) {
            Icon(Icons.Default.AddCircleOutline, contentDescription = "+", tint = Color(0xFF22C55E))
        }
    }
}
@Composable
fun TournamentsTab(slot: CareerSaveSlot) {
    var selectedTournament by remember { mutableIntStateOf(0) } // 0=Чемпионат, 1=Кубок, 2=Еврокубки, 3=Сборная
    var subTab by remember { mutableIntStateOf(0) } // 0=Таблица, 1=Календарь и результаты

    val countryCfg = FootballData.countries.find { it.name == slot.currentCountry }
    val uclSpots = countryCfg?.uclSpots ?: 4
    val uelSpots = countryCfg?.uelSpots ?: 2
    val ueclSpots = countryCfg?.ueclSpots ?: 1

    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
        // Верхний переключатель турниров
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected = selectedTournament == 0, onClick = { selectedTournament = 0; subTab = 0 }, label = { Text("Лига") })
            FilterChip(selected = selectedTournament == 1, onClick = { selectedTournament = 1; subTab = 1 }, label = { Text("Кубок") })
            if (slot.euroTable.isNotEmpty()) {
                FilterChip(selected = selectedTournament == 2, onClick = { selectedTournament = 2; subTab = 0 }, label = { Text("Европа") })
            }
            if (slot.nationalTable.isNotEmpty()) {
                FilterChip(selected = selectedTournament == 3, onClick = { selectedTournament = 3; subTab = 0 }, label = { Text("Сборная") })
            }
        }

        if (selectedTournament != 1) {
            Row(modifier = Modifier.padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = subTab == 0, onClick = { subTab = 0 }, label = { Text("Таблица") })
                FilterChip(selected = subTab == 1, onClick = { subTab = 1 }, label = { Text("Матчи") })
            }
        }

        val activeTable = when (selectedTournament) {
            0 -> slot.leagueTable
            2 -> slot.euroTable
            3 -> slot.nationalTable
            else -> emptyList()
        }

        if (subTab == 0 && activeTable.isNotEmpty()) {
            // Заголовок таблицы как на скриншотах
            Row(
                modifier = Modifier.fillMaxWidth().background(Color(0xFF0F172A)).padding(vertical = 8.dp, horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("#", modifier = Modifier.width(28.dp), fontSize = 11.sp, color = Color(0xFF94A3B8))
                Text("Клуб", modifier = Modifier.weight(1f), fontSize = 11.sp, color = Color(0xFF94A3B8))
                Text("И", modifier = Modifier.width(22.dp), fontSize = 11.sp, color = Color(0xFF94A3B8), textAlign = TextAlign.Center)
                Text("В", modifier = Modifier.width(22.dp), fontSize = 11.sp, color = Color(0xFF94A3B8), textAlign = TextAlign.Center)
                Text("Н", modifier = Modifier.width(22.dp), fontSize = 11.sp, color = Color(0xFF94A3B8), textAlign = TextAlign.Center)
                Text("П", modifier = Modifier.width(22.dp), fontSize = 11.sp, color = Color(0xFF94A3B8), textAlign = TextAlign.Center)
                Text("О", modifier = Modifier.width(26.dp), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, textAlign = TextAlign.Center)
                Text("Форма", modifier = Modifier.width(64.dp), fontSize = 11.sp, color = Color(0xFF94A3B8), textAlign = TextAlign.Center)
            }

            LazyColumn(modifier = Modifier.weight(1f)) {
                itemsIndexed(activeTable) { index, row ->
                    val pos = index + 1
                    val isUser = row.clubId == slot.currentClubId || row.clubId == slot.nationalTeamId
                    val barColor = when {
                        selectedTournament == 0 && slot.currentDivision == 1 && pos <= uclSpots -> Color(0xFF3B82F6)
                        selectedTournament == 0 && slot.currentDivision == 1 && pos <= uclSpots + uelSpots -> Color(0xFFF97316)
                        selectedTournament == 0 && slot.currentDivision == 1 && pos <= uclSpots + uelSpots + ueclSpots -> Color(0xFF22C55E)
                        selectedTournament == 0 && slot.currentDivision > 1 && pos <= 2 -> Color(0xFF22C55E)
                        selectedTournament == 0 && pos >= activeTable.size - 1 -> Color(0xFFEF4444)
                        selectedTournament == 2 && pos <= 4 -> Color(0xFF3B82F6)
                        selectedTournament == 3 && pos <= 2 -> Color(0xFF22C55E)
                        else -> Color.Transparent
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (isUser) Color(0xFF1E3A8A).copy(alpha = 0.45f) else Color.Transparent)
                            .padding(vertical = 8.dp, horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(modifier = Modifier.width(4.dp).height(22.dp).background(barColor, RoundedCornerShape(2.dp)))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("$pos", modifier = Modifier.width(20.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(
                            row.clubName,
                            modifier = Modifier.weight(1f),
                            fontSize = 12.sp,
                            fontWeight = if (isUser) FontWeight.ExtraBold else FontWeight.Normal,
                            maxLines = 1
                        )
                        Text("${row.played}", modifier = Modifier.width(22.dp), fontSize = 12.sp, textAlign = TextAlign.Center)
                        Text("${row.won}", modifier = Modifier.width(22.dp), fontSize = 12.sp, textAlign = TextAlign.Center)
                        Text("${row.drawn}", modifier = Modifier.width(22.dp), fontSize = 12.sp, textAlign = TextAlign.Center)
                        Text("${row.lost}", modifier = Modifier.width(22.dp), fontSize = 12.sp, textAlign = TextAlign.Center)
                        Text("${row.points}", modifier = Modifier.width(26.dp), fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)

                        Row(modifier = Modifier.width(64.dp), horizontalArrangement = Arrangement.End) {
                            row.lastFive.forEach { res ->
                                val dotColor = when (res) {
                                    "W" -> Color(0xFF22C55E)
                                    "D" -> Color(0xFF64748B)
                                    else -> Color(0xFFEF4444)
                                }
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 1.dp)
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                        }
                    }
                    Divider(color = Color(0xFF1E293B), thickness = 0.5.dp)
                }

                // Легенда зон снизу таблицы (как на скриншоте)
                item {
                    Column(modifier = Modifier.padding(top = 12.dp, bottom = 20.dp)) {
                        Text("Квалификация / выбывание", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF94A3B8))
                        Spacer(modifier = Modifier.height(6.dp))
                        if (selectedTournament == 0 && slot.currentDivision == 1) {
                            LegendRow(Color(0xFF3B82F6), "Групповой этап Лиги чемпионов")
                            LegendRow(Color(0xFFF97316), "Групповой этап Лиги Европы")
                            LegendRow(Color(0xFF22C55E), "Квалификация Лиги конференций")
                            LegendRow(Color(0xFFEF4444), "Понижение в классе (вылет)")
                        } else if (selectedTournament == 0) {
                            LegendRow(Color(0xFF22C55E), "Прямое повышение в дивизион выше")
                            LegendRow(Color(0xFFEF4444), "Понижение в классе")
                        } else {
                            LegendRow(Color(0xFF22C55E), "Выход в следующий раунд / финальную стадию")
                        }
                    }
                }
            }
        } else {
            // Календарь и результаты матчей
            val filteredFixtures = slot.schedule.filter {
                when (selectedTournament) {
                    0 -> it.tournament == TournamentType.LEAGUE
                    1 -> it.tournament == TournamentType.CUP
                    2 -> it.tournament == TournamentType.CHAMPIONS_LEAGUE
                    else -> it.tournament == TournamentType.NATIONAL_QUALIFIERS
                }
            }
            LazyColumn(modifier = Modifier.fillMaxSize()) {
                items(filteredFixtures) { m ->
                    Card(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(m.stageName, fontSize = 11.sp, color = Color(0xFF22C55E))
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(m.homeClubName, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                val scoreStr = if (m.isPlayed) "${m.homeGoals} : ${m.awayGoals} ${m.penaltySummary}" else "vs"
                                Text(scoreStr, fontWeight = FontWeight.ExtraBold, color = Color(0xFFF59E0B), modifier = Modifier.padding(horizontal = 8.dp))
Text(m.awayClubName, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = 13.sp, textAlign = TextAlign.End)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LegendRow(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
        Box(modifier = Modifier.size(10.dp).background(color, RoundedCornerShape(2.dp)))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, fontSize = 11.sp, color = Color(0xFFCBD5E1))
    }
}

@Composable
fun PlayersProfileTab(slot: CareerSaveSlot) {
    var selectedFriend by remember { mutableIntStateOf(0) } // 0 = Выбор игрока, 1 = Друг 1, 2 = Друг 2

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState())
    ) {
        if (selectedFriend == 0) {
            Text("ПРОФИЛИ ИГРОКОВ", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF22C55E))
            Text("Выберите футболиста для просмотра карьеры", fontSize = 13.sp, color = Color(0xFF94A3B8))
            Spacer(modifier = Modifier.height(16.dp))

            listOf(slot.friend1, slot.friend2).forEach { player ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable { selectedFriend = player.id },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(modifier = Modifier.padding(18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(player.name, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Возраст: ${player.age} лет • €${player.marketValueMillions} млн", fontSize = 13.sp, color = Color(0xFF22C55E))
                            Text("Сезон: ${player.seasonMatches} игр, ${player.seasonGoals} голов, ${player.seasonAssists} пасов", fontSize = 12.sp, color = Color(0xFFCBD5E1))
                        }
                        Icon(Icons.Default.ChevronRight, contentDescription = null)
                    }
                }
            }
        } else {
            val p = if (selectedFriend == 1) slot.friend1 else slot.friend2
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { selectedFriend = 0 }) {
                    Icon(Icons.Default.ArrowBack, contentDescription = "Назад")
                }
                Text(p.name, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }

            Card(
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Клуб: ${slot.currentClubName} (Контракт: ${slot.contractYearsLeft} г.)", fontWeight = FontWeight.Bold)
                    Text("Рыночная стоимость: €${p.marketValueMillions} млн", color = Color(0xFF22C55E), fontWeight = FontWeight.Bold)
                    Text("Сборная ${slot.nationalTeamName}: ${if (slot.isCalledUpToNational) "Вызван ✅" else "Не вызван"}", fontSize = 13.sp)
                    Text("Карточки в лиге: 🟨 ${p.leagueYellows}/5 • 🟥 ${p.seasonReds}", fontSize = 13.sp, color = Color(0xFFF59E0B))
                }
            }

            val totalMatches = p.careerHistory.sumOf { it.matches } + p.seasonMatches
            val totalGoals = p.careerHistory.sumOf { it.goals } + p.seasonGoals
            val totalAssists = p.careerHistory.sumOf { it.assists } + p.seasonAssists

            Text("СТАТИСТИКА ЗА ВСЮ КАРЬЕРУ", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 12.dp))
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.SpaceAround) {
                StatBadge("Матчи", "$totalMatches")
                StatBadge("Голы", "$totalGoals")
                StatBadge("Ассисты", "$totalAssists")
                StatBadge("Трофеи", "${p.trophies.size}")
            }

            Text("ПО СЕЗОНАМ (TRANSFERMARKT)", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 10.dp))
            SeasonRowCard(slot.seasonYear, slot.currentClubName, p.seasonMatches, p.seasonGoals, p.seasonAssists)
            p.careerHistory.reversed().forEach { h ->
                SeasonRowCard(h.seasonYear, h.clubName, h.matches, h.goals, h.assists)
            }

            Text("ПОЛКА ТРОФЕЕВ И НАГРАД", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 14.dp))
            if (p.trophies.isEmpty()) {
                Text("Пока нет трофеев — всё впереди!", fontSize = 13.sp, color = Color(0xFF94A3B8))
            } else {
                p.trophies.forEach { t ->
                    Text("🏆 ${t.seasonYear} — ${t.title}", fontSize = 14.sp, color = Color(0xFFF59E0B), modifier = Modifier.padding(vertical = 2.dp))
                }
            }
        }
    }
}

@Composable
fun StatBadge(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.Black, color = Color(0xFF22C55E))
        Text(label, fontSize = 12.sp, color = Color(0xFF94A3B8))
    }
}

@Composable
fun SeasonRowCard(year: String, club: String, m: Int, g: Int, a: Int) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A))
    ) {
        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("$year • $club", modifier = Modifier.weight(1f), fontSize = 12.sp)
            Text("И: $m  Г: $g  П: $a", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF22C55E))
        }
    }
}

@Composable
fun SeasonEndAndTransfersScreen(
    slot: CareerSaveSlot,
    onStartNextSeason: (CareerSaveSlot) -> Unit
) {
    var envelopeOpened by remember { mutableStateOf(false) }
    var selectedOffer by remember { mutableStateOf<TransferOffer?>(null) }
    var negoYears by remember { mutableIntStateOf(3) }
    var negoWage by remember { mutableIntStateOf(10) }
    var negoStatus by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp).verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("ИТОГИ СЕЗОНА ${slot.seasonYear}", fontSize = 22.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFFF59E0B))
        Spacer(modifier = Modifier.height(14.dp))

        val award = slot.seasonAwards.firstOrNull()
        if (award != null) {
            Card(
                modifier = Modifier.fillMaxWidth().clickable { envelopeOpened = true },
                colors = CardDefaults.cardColors(containerColor = Color(0xFF78350F)),
                shape = RoundedCornerShape(18.dp)
            ) {
                Column(modifier = Modifier.padding(18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("✉️ ЗОЛОТОЙ КОНВЕРТ: ${award.awardName.uppercase()}", fontWeight = FontWeight.ExtraBold, color = Color(0xFFFDE68A))
                    if (!envelopeOpened) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Нажмите на конверт, чтобы вскрыть и узнать победителя!", fontSize = 13.sp, color = Color.White)
                    } else {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text("🏆 ПОБЕДИТЕЛЬ: ${award.winnerName} (${award.winnerClub})", fontSize = 17.sp, fontWeight = FontWeight.Black, color = Color(0xFFFBBF24))
                        Spacer(modifier = Modifier.height(8.dp))
                        award.top10.forEachIndexed { idx, pair ->
                            Text("${idx + 1}. ${pair.first} — ${pair.second} очк.", fontSize = 12.sp, color = Color.White)
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))
        Text("ТРАНСФЕРНОЕ ОКНО И КОНТРАКТЫ", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color(0xFF22C55E))
        Spacer(modifier = Modifier.height(8.dp))

        if (selectedOffer == null) {
            slot.transferOffers.forEach { offer ->
                Card(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp).clickable {
                        selectedOffer = offer
                        negoYears = offer.initialYears
                        negoWage = offer.initialWageK
                        negoStatus = ""
                    },
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        val tag = when {
                            offer.isRenewal -> "Продление контракта"
                            offer.isLoan -> "Аренда (с правом выкупа)"
                            else -> "Полноценный трансфер"
                        }
                        Text(tag, fontSize = 11.sp, color = Color(0xFF22C55E), fontWeight = FontWeight.Bold)
                        Text("${offer.club.name} (${offer.club.country}, Див. ${offer.club.division})", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Зарплата: €${offer.initialWageK} тыс./нед • Срок: ${offer.initialYears} г.", fontSize = 12.sp, color = Color(0xFFCBD5E1))
                    }
                }
            }
        } else {
            val offer = selectedOffer!!
                        Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Переговоры: ${offer.club.name}", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(10.dp))
                    CounterRow("Срок контракта (лет)", negoYears) { if (it in 1..5) negoYears = it }
                    CounterRow("Зарплата (€ тыс./нед)", negoWage) { negoWage = it }
                    if (negoStatus.isNotEmpty()) {
                        Text(negoStatus, color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold, modifier = Modifier.padding(vertical = 6.dp))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            if (negoWage > offer.initialWageK * 1.45) {
                                negoStatus = "Клуб отклонил завышенные требования! Снизьте зарплату."
                            } else {
                                val nextSlot = CareerEngine.startNextSeason(
                                    slot = slot,
                                    chosenClub = offer.club,
                                    newYears = negoYears,
                                    newWageK = negoWage,
                                    isLoan = offer.isLoan,
                                    hasBuyOption = offer.hasBuyOption
                                )
                                onStartNextSeason(nextSlot)
                            }
                        },
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF22C55E))
                    ) {
                        Text("ПОДПИСАТЬ КОНТРАКТ И НАЧАТЬ НОВЫЙ СЕЗОН", fontWeight = FontWeight.ExtraBold, color = Color.Black, fontSize = 12.sp)
                    }
                    TextButton(onClick = { selectedOffer = null }) {
                        Text("Вернуться к списку предложений")
                    }
                }
            }
        }
    }
}






