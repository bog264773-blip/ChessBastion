package com.chessbastion.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

val BgDark = Color(0xFF161512)
val CardDark = Color(0xFF262421)
val EmeraldBtn = Color(0xFF629924)
val AmberBtn = Color(0xFFE6912C)
val TextPrimary = Color(0xFFF3F3F1)
val TextMuted = Color(0xFFA09E97)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = BgDark,
                    surface = CardDark,
                    primary = EmeraldBtn,
                    secondary = AmberBtn,
                    onBackground = TextPrimary,
                    onSurface = TextPrimary
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = BgDark) {
                    ChessBastionApp()
                }
            }
        }
    }
}

@Composable
fun ChessBastionApp() {
    val context = LocalContext.current
    val repo = remember { ProgressRepository(context) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var lastPlayedPgn by remember {
        mutableStateOf("[Event \"Железный Бастион 2.0\"]\n[Site \"ChessBastion Offline\"]\n[White \"Игрок\"]\n[Black \"Бастион\"]\n[Result \"*\"]\n\n1. Nf3 Nf6 2. g3 g6 3. Bg2 Bg7 4. O-O O-O 5. d3 d6 6. Nbd2 Nbd7 7. a3 a6 8. c4 c5 9. b4 *")
    }
    var customPracticeLine by remember { mutableStateOf<Pair<String, List<String>>?>(null) }

    val tabs = listOf(
        "Система 2.0" to Icons.Default.Shield,
        "Тренировки" to Icons.Default.Bolt,
        "База Гамбитов" to Icons.Default.MenuBook,
        "Генератор" to Icons.Default.AutoFixHigh,
        "Прогресс" to Icons.Default.BarChart
    )

    Scaffold(
        containerColor = BgDark,
        bottomBar = {
            NavigationBar(containerColor = CardDark, contentColor = TextPrimary) {
                tabs.forEachIndexed { index, (label, icon) ->
                    NavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = { Icon(icon, contentDescription = label) },
                        label = { Text(label, fontSize = 10.sp, maxLines = 1) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = EmeraldBtn,
                            selectedTextColor = EmeraldBtn,
                            indicatorColor = Color(0xFF33312D),
                            unselectedIconColor = TextMuted,
                            unselectedTextColor = TextMuted
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
            when (selectedTab) {
                0 -> SystemBastionScreen()
                1 -> TrainingHubScreen(
                    repo = repo,
                    customLine = customPracticeLine,
                    onClearCustomLine = { customPracticeLine = null },
                    onPgnUpdated = { lastPlayedPgn = it }
                )
                2 -> OpeningsDatabaseScreen(
                    onPracticeOpening = { entry ->
                        customPracticeLine = entry.name to entry.movesSan
                        selectedTab = 1
                    }
                )
                3 -> GeneratorScreen(
                    repo = repo,
                    onPracticeGenerated = { sys ->
                        customPracticeLine = sys.name to sys.movesSan
                        selectedTab = 1
                    }
                )
                4 -> ProgressAndPgnScreen(repo = repo, pgnText = lastPlayedPgn)
            }
        }
    }
}
@Composable
fun SystemBastionScreen() {
    var branch by remember { mutableIntStateOf(0) } // 0=Белые (Волжский), 1=Белые (Король), 2=Чёрные
    var stepIdx by remember { mutableIntStateOf(0) }

    val steps = when (branch) {
        0 -> ChessAcademyData.systemWhiteBenko
        1 -> ChessAcademyData.systemWhiteKingside
        else -> ChessAcademyData.systemBlackSteps
    }
    val safeIdx = stepIdx.coerceIn(0, steps.lastIndex)
    val currentStep = steps[safeIdx]

    val boardState = remember(branch, safeIdx) {
        var st = ChessEngine.initialBoard()
        for (i in 0..safeIdx) {
            val targetSan = steps[i].san
            if (branch == 2 && st.turn == PieceColor.WHITE) {
                val filler = ChessEngine.findMoveBySan(st, if (i == 0) "e4" else "Nf3")
                    ?: ChessEngine.generateLegalMoves(st).first()
                st = ChessEngine.applyMove(st, filler)
            }
            val move = ChessEngine.findMoveBySan(st, targetSan)
            if (move != null) st = ChessEngine.applyMove(st, move)
            if (branch != 2 && i < safeIdx && st.turn == PieceColor.BLACK) {
                val reply = ChessEngine.findMoveBySan(st, if (i == 0) "e5" else "Nc6")
                    ?: ChessEngine.generateLegalMoves(st).first()
                st = ChessEngine.applyMove(st, reply)
            }
        }
        st
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Система 2.0: Железный Бастион", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("Белые (b4!)", "Белые (e4+f4!)", "Чёрные (Зеркало)").forEachIndexed { idx, title ->
                FilterChip(
                    selected = branch == idx,
                    onClick = { branch = idx; stepIdx = 0 },
                    label = { Text(title, fontSize = 12.sp) }
                )
            }
        }

        ChessBoardCanvas(
            boardState = boardState,
            flipped = (branch == 2),
            arrows = currentStep.arrows,
            onSquareClick = {}
        )

        Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(currentStep.title, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AmberBtn)
                Text(currentStep.explanation, fontSize = 14.sp, color = TextPrimary)
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Button(
                onClick = { if (safeIdx > 0) stepIdx = safeIdx - 1 },
                enabled = safeIdx > 0,
                colors = ButtonDefaults.buttonColors(containerColor = CardDark)
            ) { Text("Назад") }

            Text("Шаг ${safeIdx + 1} / ${steps.size}", modifier = Modifier.align(Alignment.CenterVertically), color = TextMuted)

            Button(
                onClick = { if (safeIdx < steps.lastIndex) stepIdx = safeIdx + 1 },
                enabled = safeIdx < steps.lastIndex,
                colors = ButtonDefaults.buttonColors(containerColor = EmeraldBtn)
            ) { Text("Далее") }
        }
    }
}

@Composable
fun TrainingHubScreen(
    repo: ProgressRepository,
    customLine: Pair<String, List<String>>?,
    onClearCustomLine: () -> Unit,
    onPgnUpdated: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val modes = listOf(
        "1. Слепые премувы (Bullet 1+0)",
        "2. Анти-ловушки и Детский мат",
        "3. Спарринг с ботами (750–2000)",
        "4. Тактический сканер (5 сек)",
        "5. Эндшпильный добиватель",
        "6. Работа над ошибками"
    )
    var modeIndex by remember { mutableIntStateOf(if (customLine != null) 0 else 2) }
    var botElo by remember { mutableIntStateOf(1150) }
    var boardState by remember { mutableStateOf(ChessEngine.initialBoard()) }
    var selectedSq by remember { mutableStateOf<Square?>(null) }
    var premoveFrom by remember { mutableStateOf<Square?>(null) }
    var premoveTo by remember { mutableStateOf<Square?>(null) }
    var statusBanner by remember { mutableStateOf("Ваш ход! Выберите фигуру на доске.") }
    var activeArrows by remember { mutableStateOf<List<BoardArrow>>(emptyList()) }
    var puzzleIndex by remember { mutableIntStateOf(0) }
    var timeLeft by remember { mutableFloatStateOf(60.0f) }
    var timerRunning by remember { mutableStateOf(false) }
    var botThinking by remember { mutableStateOf(false) }

    fun resetForMode(mIdx: Int) {
        selectedSq = null
        premoveFrom = null
        premoveTo = null
        activeArrows = emptyList()
        botThinking = false
        when (mIdx) {
            0 -> {
                boardState = ChessEngine.initialBoard()
                timeLeft = 60.0f
                timerRunning = true
                statusBanner = customLine?.let { "Отработка ветки: ${it.first}" }
                    ?: "Выставьте 8 ходов Системы 2.0 (Nf3, g3, Bg2, O-O, d3, Nbd2, a3, c4) на премувах!"
            }
            1 -> {
                val p = ChessAcademyData.antiTrapsAndPuzzles.filter { it.category == "Анти-ловушка" }
                    .let { it[puzzleIndex % it.size] }
                boardState = ChessEngine.fromFen(p.fen)
                timerRunning = false
                statusBanner = "${p.title}: найдите опровержение!"
            }
            2 -> {
                boardState = ChessEngine.initialBoard()
                timerRunning = false
                statusBanner = "Спарринг против бота $botElo ELO. Премувы активны!"
            }
            3 -> {
                val p = ChessAcademyData.antiTrapsAndPuzzles[puzzleIndex % ChessAcademyData.antiTrapsAndPuzzles.size]
                boardState = ChessEngine.fromFen(p.fen)
                timeLeft = 5.0f
                timerRunning = true
                statusBanner = "Сканер (5 сек): ${p.title}"
            }
            4 -> {
                val p = ChessAcademyData.endgameMatePositions[puzzleIndex % ChessAcademyData.endgameMatePositions.size]
                boardState = ChessEngine.fromFen(p.fen)
                timeLeft = 7.0f
                timerRunning = true
                statusBanner = "Мат на флажке: ${p.title}"
            }
            5 -> {
                val mistakes = repo.getMistakes()
                if (mistakes.isEmpty()) {
                    boardState = ChessEngine.initialBoard()
                    statusBanner = "Ошибок пока нет! Отличная точность."
                } else {
                    val (fen, _) = mistakes[puzzleIndex % mistakes.size]
                    boardState = ChessEngine.fromFen(fen)
                    statusBanner = "Повтор ошибки (${mistakes.size} в очереди). Найдите лучший ход!"
                }
                timerRunning = false
            }
        }
    }

    LaunchedEffect(modeIndex, customLine) { resetForMode(modeIndex) }

    LaunchedEffect(timerRunning, timeLeft) {
        if (timerRunning && timeLeft > 0f) {
            delay(100L)
            timeLeft = (timeLeft - 0.1f).coerceAtLeast(0f)
            if (timeLeft == 0f) {
                timerRunning = false
                statusBanner = "Время вышло! Нажмите «Заново»."
                repo.recordAttempt(modeIndex, false)
            }
        }
    }

    val legalMoves = remember(boardState) { ChessEngine.generateLegalMoves(boardState) }
    val legalTargets = remember(selectedSq, legalMoves) {
        selectedSq?.let { sq -> legalMoves.filter { it.from == sq }.map { it.to } } ?: emptyList()
    }

    fun triggerBotReply(afterPlayerState: BoardState) {
        val status = ChessEngine.getGameStatus(afterPlayerState)
        onPgnUpdated(ChessEngine.toPgn(afterPlayerState))
        if (status != GameStatus.ACTIVE && status != GameStatus.CHECK) {
            statusBanner = when (status) {
                GameStatus.CHECKMATE_WHITE_WINS -> "Мат! Победа белых!"
                GameStatus.CHECKMATE_BLACK_WINS -> "Мат! Победа чёрных!"
                else -> "Ничья ($status)"
            }
            return
        }
        botThinking = true
        scope.launch {
            val reply = withContext(Dispatchers.Default) {
                delay(if (modeIndex == 0) 180L else 320L)
                ChessAI.chooseBestMove(afterPlayerState, if (modeIndex == 0) 750 else botElo)
            }
            botThinking = false
            if (reply != null) {
                var next = ChessEngine.applyMove(afterPlayerState, reply)
                val pf = premoveFrom
                val pt = premoveTo
                premoveFrom = null
                premoveTo = null
                if (pf != null && pt != null) {
                    val pm = ChessEngine.generateLegalMoves(next).firstOrNull {
                        it.from == pf && it.to == pt && (it.promotion == null || it.promotion == PieceType.QUEEN)
                    }
                    if (pm != null) {
                        next = ChessEngine.applyMove(next, pm)
                        boardState = next
                        onPgnUpdated(ChessEngine.toPgn(next))
                        triggerBotReply(next)
                        return@launch
                    }
                }
                boardState = next
                onPgnUpdated(ChessEngine.toPgn(next))
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
                      modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            modes.forEachIndexed { idx, title ->
                FilterChip(
                    selected = modeIndex == idx,
                    onClick = { onClearCustomLine(); modeIndex = idx },
                    label = { Text(title, fontSize = 12.sp) }
                )
            }
        }

        if (modeIndex == 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(750 to "Новичок 750", 1150 to "Средний 1150", 1450 to "Тактик 1450", 2000 to "Профи 2000").forEach { (elo, name) ->
                    FilterChip(
                        selected = botElo == elo,
                        onClick = { botElo = elo; resetForMode(2) },
                        label = { Text(name, fontSize = 11.sp) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth().background(CardDark, RoundedCornerShape(8.dp)).padding(10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(statusBanner, modifier = Modifier.weight(1f), fontSize = 13.sp, color = TextPrimary)
            if (timerRunning || modeIndex in listOf(0, 3, 4)) {
                Text(
                    String.format("%.1f с", timeLeft),
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = if (timeLeft < 3f) Color(0xFFEF4444) else AmberBtn
                )
            }
        }

        ChessBoardCanvas(
            boardState = boardState,
            selectedSquare = selectedSq,
            legalTargets = legalTargets,
            premoveFrom = premoveFrom,
            premoveTo = premoveTo,
            arrows = activeArrows,
            onSquareClick = { clicked ->
                if (botThinking) {
                    val p = boardState.pieceAt(clicked)
                    if (premoveFrom == null) {
                        if (p != null && p.color == PieceColor.WHITE) premoveFrom = clicked
                    } else {
                        premoveTo = clicked
                        statusBanner = "Премув задан: ${premoveFrom?.toAlgebraic()} -> ${clicked.toAlgebraic()}"
                    }
                    return@ChessBoardCanvas
                }

                val currentSel = selectedSq
                if (currentSel == null) {
                    val p = boardState.pieceAt(clicked)
                    if (p != null && p.color == boardState.turn) selectedSq = clicked
                } else {
                    val chosenMove = legalMoves.firstOrNull {
                        it.from == currentSel && it.to == clicked && (it.promotion == null || it.promotion == PieceType.QUEEN)
                    }
                    selectedSq = null
                    if (chosenMove != null) {
                        val next = ChessEngine.applyMove(boardState, chosenMove)
                        boardState = next
                        onPgnUpdated(ChessEngine.toPgn(next))

                        if (modeIndex in listOf(1, 3, 4)) {
                            val list = if (modeIndex == 4) ChessAcademyData.endgameMatePositions else ChessAcademyData.antiTrapsAndPuzzles
                            val puzzle = list[puzzleIndex % list.size]
                            val ok = chosenMove.uci().startsWith(puzzle.bestMoveUci)
                            repo.recordAttempt(modeIndex, ok, puzzle.fen, puzzle.bestMoveUci)
                            activeArrows = listOf(puzzle.hintArrow)
                            statusBanner = if (ok) "Верно! ${puzzle.explanation}" else "Неточно. ${puzzle.explanation}"
                            timerRunning = false
                        } else if (modeIndex == 5) {
                            val mistakes = repo.getMistakes()
                            if (mistakes.isNotEmpty()) {
                                val (fen, sol) = mistakes[puzzleIndex % mistakes.size]
                                val ok = chosenMove.uci().startsWith(sol)
                                if (ok) repo.removeMistake(fen)
                                statusBanner = if (ok) "Ошибка исправлена!" else "Попробуйте ещё раз!"
                            }
                        } else {
                            if (modeIndex == 0) repo.recordAttempt(0, true)
                            triggerBotReply(next)
                        }
                    } else {
                        val p = boardState.pieceAt(clicked)
                        if (p != null && p.color == boardState.turn) selectedSq = clicked
                    }
                }
            }
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { resetForMode(modeIndex) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = CardDark)
            ) { Text("Заново") }

            if (modeIndex in listOf(1, 3, 4, 5)) {
                Button(
                    onClick = { puzzleIndex++; resetForMode(modeIndex) },
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldBtn)
                ) { Text("Следующая задача") }
            }
        }
    }
}
@Composable
fun OpeningsDatabaseScreen(onPracticeOpening: (OpeningEntry) -> Unit) {
    var selectedEntry by remember { mutableStateOf(ChessAcademyData.openingsDatabase.first()) }
    var plyIdx by remember { mutableIntStateOf(0) }

    val previewBoard = remember(selectedEntry, plyIdx) {
        var st = ChessEngine.initialBoard()
        val limit = plyIdx.coerceIn(0, selectedEntry.movesSan.size)
        for (i in 0 until limit) {
            val m = ChessEngine.findMoveBySan(st, selectedEntry.movesSan[i])
            if (m != null) st = ChessEngine.applyMove(st, m)
        }
        st
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Text("База Гамбитов и Уязвимостей", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(selectedEntry.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = AmberBtn)
                    ChessBoardCanvas(
                        boardState = previewBoard,
                        flipped = selectedEntry.playerColor == PieceColor.BLACK,
                        onSquareClick = {}
                    )
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Button(
                            onClick = { if (plyIdx > 0) plyIdx-- },
                            colors = ButtonDefaults.buttonColors(containerColor = BgDark)
                        ) { Text("< Ход") }
                        Text("Ход $plyIdx / ${selectedEntry.movesSan.size}", modifier = Modifier.align(Alignment.CenterVertically), color = TextMuted)
                        Button(
                            onClick = { if (plyIdx < selectedEntry.movesSan.size) plyIdx++ },
                            colors = ButtonDefaults.buttonColors(containerColor = BgDark)
                        ) { Text("Ход >") }
                    }
                    Text("Главная идея: ${selectedEntry.mainIdea}", fontSize = 13.sp, color = TextPrimary)
                    Text("Уязвимость: ${selectedEntry.weakness}", fontSize = 13.sp, color = Color(0xFFEF4444))
                    Text("Опровержение: ${selectedEntry.refutation}", fontSize = 13.sp, color = EmeraldBtn)
                    Button(
                        onClick = { onPracticeOpening(selectedEntry) },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldBtn)
                    ) { Text("Отработать против этой схемы") }
                }
            }
        }
        items(ChessAcademyData.openingsDatabase) { entry ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { selectedEntry = entry; plyIdx = entry.movesSan.size },
                colors = CardDefaults.cardColors(containerColor = if (entry.id == selectedEntry.id) Color(0xFF33312D) else CardDark)
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(entry.name, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                        Text(entry.category, fontSize = 12.sp, color = TextMuted)
                    }
                    Text(if (entry.playerColor == PieceColor.WHITE) "Белые" else "Чёрные", color = AmberBtn, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun GeneratorScreen(repo: ProgressRepository, onPracticeGenerated: (GeneratedSystem) -> Unit) {
    var genColor by remember { mutableStateOf(GenColor.BOTH) }
    var genStyle by remember { mutableStateOf(GenStyle.SAFE_LATE) }
    var genFlank by remember { mutableStateOf(GenFlank.QUEENSIDE) }
    var generated by remember { mutableStateOf<GeneratedSystem?>(null) }
    var savedSystems by remember { mutableStateOf(repo.getCustomSystems()) }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("Генератор Авторских Гамбитов", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

        Text("1. Цвет фигур:", color = TextMuted, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GenColor.entries.forEach { c ->
                FilterChip(selected = genColor == c, onClick = { genColor = c }, label = { Text(c.label, fontSize = 12.sp) })
            }
        }

        Text("2. Стиль схемы:", color = TextMuted, fontSize = 13.sp)
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            GenStyle.entries.forEach { s ->
                FilterChip(selected = genStyle == s, onClick = { genStyle = s }, label = { Text(s.label, fontSize = 12.sp) })
            }
        }

        Text("3. Целевой фланг:", color = TextMuted, fontSize = 13.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GenFlank.entries.forEach { f ->
                FilterChip(selected = genFlank == f, onClick = { genFlank = f }, label = { Text(f.label, fontSize = 12.sp) })
            }
        }

        Button(
            onClick = { generated = GambitGenerator.generate(genColor, genStyle, genFlank) },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = AmberBtn)
        ) { Text("Сгенерировать и проверить движком", fontWeight = FontWeight.Bold) }

        generated?.let { sys ->
            Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(sys.name, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = EmeraldBtn)
                    Text("Оценка движка: ${if (sys.evalScore >= 0) "+" else ""}${sys.evalScore / 100.0}", fontSize = 13.sp, color = TextMuted)
                    Text(sys.movesSan.joinToString(" "), fontSize = 14.sp, color = TextPrimary)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                repo.saveCustomSystem(sys)
                                savedSystems = repo.getCustomSystems()
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = CardDark)
                        ) { Text("В «Мои системы»") }

                        Button(
                            onClick = { onPracticeGenerated(sys) },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldBtn)
                        ) { Text("Тренировать") }
                    }
                }
            }
        }

        if (savedSystems.isNotEmpty()) {
            Text("Мои сохранённые системы (${savedSystems.size}):", fontWeight = FontWeight.Bold, color = TextPrimary)
            savedSystems.forEach { s ->
                Card(colors = CardDefaults.cardColors(containerColor = CardDark)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(10.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(s.name, fontWeight = FontWeight.SemiBold, color = TextPrimary)
                            Text(s.movesSan.take(8).joinToString(" "), fontSize = 12.sp, color = TextMuted)
                        }
                        Button(onClick = { onPracticeGenerated(s) }, colors = ButtonDefaults.buttonColors(containerColor = EmeraldBtn)) {
                            Text("Играть", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ProgressAndPgnScreen(repo: ProgressRepository, pgnText: String) {
    val context = LocalContext.current
    val modeNames = listOf("Премувы 1+0", "Анти-ловушки", "Спарринг", "Сканер 5с", "Эндшпиль", "Ошибки")
    val accuracies = remember { List(6) { idx -> repo.getModeAccuracy(idx) } }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Прогресс и Экспорт PGN", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextPrimary)

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Card(modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = CardDark)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Освоено позиций", fontSize = 12.sp, color = TextMuted)
                    Text("${repo.getSolvedCount()}", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = EmeraldBtn)
                }
            }
            Card(modifier = Modifier.weight(1f), colors = CardDefaults.cardColors(containerColor = CardDark)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    Text("Серия дней", fontSize = 12.sp, color = TextMuted)
                    Text("${repo.getStreakDays()} дн.", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = AmberBtn)
                }
            }
        }
                        )
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    modeNames.forEachIndexed { i, name ->
                        Text("${name.take(6)}\n${accuracies[i]}%", fontSize = 10.sp, color = TextMuted)
                    }
                }
            }
        }

        Card(colors = CardDefaults.cardColors(containerColor = CardDark), shape = RoundedCornerShape(12.dp)) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Последняя тренировочная партия (PGN):", fontWeight = FontWeight.SemiBold, color = TextPrimary)
                Text(pgnText, fontSize = 12.sp, color = TextMuted)
                Button(
                    onClick = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Партия — Железный Бастион 2.0")
                            putExtra(Intent.EXTRA_TEXT, pgnText)
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Поделиться PGN в Chessis / Lichess"))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldBtn)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Поделиться PGN")
                }
            }
        }
    }
}

        
