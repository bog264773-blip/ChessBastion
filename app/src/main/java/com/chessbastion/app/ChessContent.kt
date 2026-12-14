package com.chessbastion.app

import androidx.compose.ui.graphics.Color

enum class ArrowStyle(val color: Color) {
    PLAN(Color(0xFF629924)),
    THREAT(Color(0xFFEF4444)),
    PIN(Color(0xFFFACC15))
}

data class BoardArrow(
    val from: Square,
    val to: Square,
    val style: ArrowStyle = ArrowStyle.PLAN
)

data class SystemStep(
    val moveNumber: Int,
    val san: String,
    val title: String,
    val explanation: String,
    val arrows: List<BoardArrow>
)

data class OpeningEntry(
    val id: String,
    val name: String,
    val category: String,
    val playerColor: PieceColor,
    val movesSan: List<String>,
    val mainIdea: String,
    val weakness: String,
    val refutation: String
)

data class TacticalPuzzle(
    val id: String,
    val title: String,
    val category: String,
    val fen: String,
    val targetSquare: Square,
    val bestMoveUci: String,
    val explanation: String,
    val hintArrow: BoardArrow
)

object ChessAcademyData {

    val systemWhiteBenko: List<SystemStep> = listOf(
        SystemStep(1, "Nf3", "1. Nf3 — Контроль центра без обязательств",
            "Конь сразу берёт под контроль поля e5 и d4. Мы не двигаем центральные пешки, поэтому соперник не может зацепиться за них темпами.",
            listOf(BoardArrow(Square.fromAlgebraic("f3"), Square.fromAlgebraic("e5")), BoardArrow(Square.fromAlgebraic("f3"), Square.fromAlgebraic("d4")))),
        SystemStep(2, "g3", "2. g3 — Фланговое фианкетто",
            "Открываем большую диагональ для слона и защищаем пункт h4 от ранних вылазок ферзя (полный иммунитет к детскому мату).",
            listOf(BoardArrow(Square.fromAlgebraic("g3"), Square.fromAlgebraic("h4")), BoardArrow(Square.fromAlgebraic("g3"), Square.fromAlgebraic("f4")))),
        SystemStep(3, "Bg2", "3. Bg2 — Мощный дальнобойный слон",
            "Слон на g2 рентгеном простреливает центр (e4, d5) и ферзевый фланг до самого b7.",
            listOf(BoardArrow(Square.fromAlgebraic("g2"), Square.fromAlgebraic("d5")), BoardArrow(Square.fromAlgebraic("g2"), Square.fromAlgebraic("b7")))),
        SystemStep(4, "O-O", "4. O-O — Железный бункер короля",
            "Король уходит в крепость уже на 4-м ходу. Никаких вскрытых шахов по центру и случайных вилок.",
            listOf(BoardArrow(Square.fromAlgebraic("g1"), Square.fromAlgebraic("g2")))),
        SystemStep(5, "d3", "5. d3 — Непробиваемый барьер",
            "Пешка d3 надёжно закрывает поле e4 от вторжения коней и слонов соперника, открывая дорогу чернопольному слону.",
            listOf(BoardArrow(Square.fromAlgebraic("d3"), Square.fromAlgebraic("e4")), BoardArrow(Square.fromAlgebraic("d3"), Square.fromAlgebraic("c4")))),
        SystemStep(6, "Nbd2", "6. Nbd2 — Гибкая связка коней",
            "Конь идёт именно на d2 (не закрывая слона g2!), поддерживает e4 и c4 и страхует коня f3.",
            listOf(BoardArrow(Square.fromAlgebraic("d2"), Square.fromAlgebraic("e4")), BoardArrow(Square.fromAlgebraic("d2"), Square.fromAlgebraic("c4")))),
        SystemStep(7, "a3", "7. a3 — Профилактика и трамплин",
            "Лишаем слона и коня соперника поля b4 (защита от связок) и готовим фланговый таран b4.",
            listOf(BoardArrow(Square.fromAlgebraic("a3"), Square.fromAlgebraic("b4")))),
        SystemStep(8, "c4", "8. c4 — Зажим центра",
            "Берём под прицел поле d5. Теперь позиция готова к одному из двух решающих прорывов.",
            listOf(BoardArrow(Square.fromAlgebraic("c4"), Square.fromAlgebraic("d5")))),
        SystemStep(9, "b4", "9. b4! — Волжский прорыв на ферзевом фланге",
            "Жертвуем или толкаем пешку b4! После cxb4 и axb4 вскрываются вертикали a и b для ладьи и слона g2.",
            listOf(BoardArrow(Square.fromAlgebraic("b4"), Square.fromAlgebraic("c5"), ArrowStyle.THREAT), BoardArrow(Square.fromAlgebraic("a1"), Square.fromAlgebraic("a7"), ArrowStyle.PLAN)))
    )

    val systemWhiteKingside: List<SystemStep> = systemWhiteBenko.take(8) + listOf(
        SystemStep(9, "e4", "9. e4 — Перехват центра",
            "Если соперник перегрузил ферзевый фланг, мы наносим удар в центре при поддержке коня d2 и ладьи e1.",
            listOf(BoardArrow(Square.fromAlgebraic("e4"), Square.fromAlgebraic("d5")), BoardArrow(Square.fromAlgebraic("e4"), Square.fromAlgebraic("f5")))),
        SystemStep(10, "f4", "10. f4! — Королевский штурм",
            "Запускаем пешечную лавину на короля соперника при закрытом центре.",
            listOf(BoardArrow(Square.fromAlgebraic("f4"), Square.fromAlgebraic("e5"), ArrowStyle.THREAT), BoardArrow(Square.fromAlgebraic("f4"), Square.fromAlgebraic("f5"), ArrowStyle.PLAN)))
    )

    val systemBlackSteps: List<SystemStep> = listOf(
        SystemStep(1, "Nf6", "1... Nf6 — Универсальный ответ чёрных",
            "Сразу контролируем e4 и d5, не раскрывая своих планов в пуле.",
            listOf(BoardArrow(Square.fromAlgebraic("f6"), Square.fromAlgebraic("e4")))),
        SystemStep(2, "g6", "2... g6 — Зеркальный фианкетто-щит",
            "Готовим бастион для короля. Никакой детский мат или атака на f7 нам не страшны.",
            listOf(BoardArrow(Square.fromAlgebraic("g6"), Square.fromAlgebraic("h5")))),
        SystemStep(3, "Bg7", "3... Bg7 — Слон-снайпер на g7",
            "Контролируем центральную диагональ h8-a1 и ферзевый фланг белых.",
            listOf(BoardArrow(Square.fromAlgebraic("g7"), Square.fromAlgebraic("d4")), BoardArrow(Square.fromAlgebraic("g7"), Square.fromAlgebraic("b2")))),
        SystemStep(4, "O-O", "4... O-O — Рокировка в 4 хода",
            "Король в полной безопасности, можно играть быстрыми премувами.",
            listOf(BoardArrow(Square.fromAlgebraic("g8"), Square.fromAlgebraic("g7")))),
        SystemStep(5, "d6", "5... d6 — Бетонная стена",
            "Закрываем поле e5 от прыжков белых коней.",
            listOf(BoardArrow(Square.fromAlgebraic("d6"), Square.fromAlgebraic("e5")))),
        SystemStep(6, "Nbd7", "6... Nbd7 — Гармоничное развитие",
            "Не мешаем слону g7, готовим подрыв c5 или e5.",
            listOf(BoardArrow(Square.fromAlgebraic("d7"), Square.fromAlgebraic("e5")), BoardArrow(Square.fromAlgebraic("d7"), Square.fromAlgebraic("c5")))),
        SystemStep(7, "a6", "7... a6 — Подготовка волжского наката",
            "Берём под контроль b5, исключаем выпады Bb5.",
            listOf(BoardArrow(Square.fromAlgebraic("a6"), Square.fromAlgebraic("b5")))),
        SystemStep(8, "c5", "8... c5 — Контрудар по центру",
            "Атакуем поле d4 и готовим решающий выпад b5! или e5 -> f5!.",
            listOf(BoardArrow(Square.fromAlgebraic("c5"), Square.fromAlgebraic("d4")))),
        SystemStep(9, "b5", "9... b5! — Зеркальный Волжский гамбит",
            "Вскрываем линии a и b на ферзевом фланге белых!",
            listOf(BoardArrow(Square.fromAlgebraic("b5"), Square.fromAlgebraic("c4"), ArrowStyle.THREAT)))
    )
        val openingsDatabase: List<OpeningEntry> = listOf(
        OpeningEntry("alien", "Alien Gambit (против Каро-Канн)", "Острые гамбиты", PieceColor.WHITE,
            listOf("e4", "c6", "d4", "d5", "Nc3", "dxe4", "Nxe4", "Nf6", "Ng5", "h6", "Nxf7"),
            "Жертва коня на f7 ради вскрытия чёрного короля и быстрой атаки ферзём и слоном.",
            "Без точного темпа белые остаются без фигуры в эндшпиле.",
            "За чёрных: не жадничать, вернуть фигуру ходом e6/Qd6 и разменять ферзей."),
        OpeningEntry("stafford", "Гамбит Стаффорда", "Острые гамбиты", PieceColor.BLACK,
            listOf("e4", "e5", "Nf3", "Nf6", "Nxe5", "Nc6", "Nxc6", "dxc6"),
            "Чёрные отдают пешку ради мгновенного вскрытия линий для обоих слонов и ферзя с матовыми ловушками.",
            "Объективно некорректен при грамотной защите пешки e4 ходом d3.",
            "За белых: сыграть 5. d3! и 6. Be2/c3, полностью гася инициативу чёрных."),
        OpeningEntry("vienna", "Венский гамбит", "Острые гамбиты", PieceColor.WHITE,
            listOf("e4", "e5", "Nc3", "Nf6", "f4", "d5", "fxe5", "Nxe4"),
            "Улучшенный королевский гамбит: конь на c3 защищает e4 и готовит мощный центр.",
            "Ослабление диагонали e1-h4 при преждевременном движении пешки f.",
            "За чёрных: бить по центру 3... d5! вместо принятия гамбита exf4."),
        OpeningEntry("rousseau", "Гамбит Руссо", "Острые гамбиты", PieceColor.BLACK,
            listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "f5"),
            "Зеркальный королевский гамбит чёрными против итальянской партии.",
            "Сильно ослабляется королевский фланг чёрных после 4. d4!.",
            "За белых: не брать пешку f5, а ударить в центре 4. d4! fxe4 5. Nxe5."),
        OpeningEntry("evans", "Гамбит Эванса", "Острые гамбиты", PieceColor.WHITE,
            listOf("e4", "e5", "Nf3", "Nc6", "Bc4", "Bc5", "b4", "Bxb4", "c3", "Ba5", "d4"),
            "Жертва пешки b4 для захвата центра ходами c3+d4 и атаки на f7.",
            "Если чёрные вернут пешку в нужный момент, их структура лучше.",
            "За чёрных: отойти слоном на b6 (или e7) и подорвать центр ходом d5."),
        OpeningEntry("benko", "Волжский гамбит", "Острые гамбиты", PieceColor.BLACK,
            listOf("d4", "Nf6", "c4", "c5", "d5", "b5", "cxb5", "a6", "bxa6", "Bxa6"),
            "Долгосрочная позиционная жертва пешки ради вечного давления по линиям a и b.",
            "Требует точной позиционной техники без прямых матовых атак.",
            "За белых: сыграть Nc3, e4 и прорваться в центре раньше, чем чёрные разовьют давление."),
        OpeningEntry("tennison", "Гамбит Теннисона (МБР)", "Острые гамбиты", PieceColor.WHITE,
            listOf("Nf3", "d5", "e4", "dxe4", "Ng5", "Nf6", "d3", "exd3", "Bxd3"),
            "Ловушка на ферзя: после h6?? следует Nxf7 Kxf7 Bg6+ с выигрышем ферзя d8!",
            "Если чёрные знают ловушку и играют 5... Bf5, у белых просто не хватает пешки.",
            "За чёрных: спокойно развить слона 5... Bf5! и укрепить пешку e4."),
        OpeningEntry("halloween", "Гамбит Хэллоуин", "Острые гамбиты", PieceColor.WHITE,
            listOf("e4", "e5", "Nf3", "Nc6", "Nc3", "Nf6", "Nxe5", "Nxe5", "d4"),
            "Жертва целого коня за пешечный каток в центре, отбрасывающий коней чёрных.",
            "При точной защите чёрные возвращают фигуру и остаются с выигранным эндшпилем.",
            "За чёрных: 5... Ng6 6. e5 Ng8 и подрыв центра ходом d6!."),
        OpeningEntry("englund", "Гамбит Энглунда", "Острые гамбиты", PieceColor.BLACK,
            listOf("d4", "e5", "dxe5", "Nc6", "Nf3", "Qe7", "Bf4", "Qb4+"),
            "Коварная ловушка на вилку ферзём на b4 (атакуя короля, слона f4 и пешку b2).",
            "После 5. Bd2! Qxb2 6. Bc3! чёрный ферзь попадает в капкан.",
            "За белых: сыграть 5. Bd2! и на Qxb2 ответить 6. Bc3 Bb4 7. Qd2!."),
        OpeningEntry("cow", "Система «Корова» (The Cow)", "Универсальные системы", PieceColor.WHITE,
            listOf("e3", "d5", "d3", "Nf6", "Ne2", "Nc6", "Nd2", "e5", "Ng3", "Bd6", "Be2"),
            "Нестандартная закрытая расстановка коней на d2 и g3 против автоматических премувов.",
            "Слишком пассивна, отдаёт всё пространство сопернику.",
            "За чёрных: занять центр пешками e5+d5 и вскрыть игру до рокировки белых."),
        OpeningEntry("hippo", "Защита Гиппопотама", "Универсальные системы", PieceColor.BLACK,
            listOf("e4", "g6", "d4", "Bg7", "Nc3", "d6", "Nf3", "b6", "Be2", "Bb7", "O-O", "e6", "Be3", "Ne7", "Qd2", "Nd7"),
            "Двойное фианкетто и пешечная цепь на 6-й горизонтали: непробиваемая крепость для блица.",
            "Острая нехватка пространства для тяжёлых фигур.",
            "За белых: закрыть центр ходом d5 и штурмовать королевский фланг ходами h4-h5."),
        OpeningEntry("london", "Лондонская система", "Универсальные системы", PieceColor.WHITE,
            listOf("d4", "d5", "Bf4", "Nf6", "e3", "c5", "c3", "Nc6", "Nd2", "e6", "Ngf3"),
            "Сверхнадёжная пирамида c3-d4-e3 со слоном на f4.",
            "Уязвима к раннему выходу ферзя Qb6 с давлением на b2 и d4.",
            "За чёрных: раннее c5 + Qb6 или фианкетто с прорывом e5!."),
        OpeningEntry("larsen", "Дебют Ларсена + Ловушка Лефонга", "Универсальные системы", PieceColor.WHITE,
            listOf("b3", "e5", "Bb2", "Nc6", "e3", "Nf6", "Bb5", "Bd6", "Na3", "O-O", "Nc4"),
            "Контроль диагонали a1-h8 и ловушка Лефонга (Ba6/Bh6 для поимки ладьи на премуве).",
            "Слабость белых полей на королевском фланге и отсутствие пешечного центра.",
            "За чёрных: никогда не делать автоматический премув пешкой, не проверив диагонали a6-f1 и h6-c1.")
    )

    val antiTrapsAndPuzzles: List<TacticalPuzzle> = listOf(
        TacticalPuzzle(
            id = "trap_scholar",
            title = "Наказание за Детский мат",
            category = "Анти-ловушка",
            fen = "r1bqkbnr/pppp1ppp/2n5/4p2Q/2B1P3/8/PPPP1PPP/RNB1K1NR b KQkq - 3 3",
            targetSquare = Square.fromAlgebraic("g6"),
            bestMoveUci = "g7g6",
            explanation = "Ход 3... g6! одновременно перекрывает линию мата на f7 и атакует ферзя h5 (в нашей Системе 2.0 пешка уже стоит на g6!).",
            hintArrow = BoardArrow(Square.fromAlgebraic("g7"), Square.fromAlgebraic("g6"), ArrowStyle.PLAN)
        ),
        TacticalPuzzle(
            id = "trap_lefong",
            title = "Ловушка Лефонга (Защита от Ba6)",
            category = "Анти-ловушка",
            fen = "rnbqk2r/pppp1pbp/4pnp1/8/8/1P4P1/PBPPPPBP/RN1QK1NR b KQkq - 0 4",
            targetSquare = Square.fromAlgebraic("c6"),
            bestMoveUci = "b8c6",
            explanation = "Никаких премувов d6! Слон b2 целится в h8, а на ферзевом фланге готовится Ba6. Развиваем коня 4... Nc6!.",
            hintArrow = BoardArrow(Square.fromAlgebraic("b2"), Square.fromAlgebraic("h8"), ArrowStyle.THREAT)
        ),
        TacticalPuzzle(
            id = "scan_hanging_knight",
            title = "Висячий конь в центре",
            category = "Тактический сканер",
            fen = "r1bqkb1r/pppp1ppp/2n5/4n3/2B1P3/5N2/PPPP1PPP/RNBQ1RK1 w kq - 0 5",
            targetSquare = Square.fromAlgebraic("e5"),
            bestMoveUci = "f3e5",
            explanation = "Чёрный конь на e5 остался без защиты после перегрузки! Забираем 5. Nxe5.",
            hintArrow = BoardArrow(Square.fromAlgebraic("f3"), Square.fromAlgebraic("e5"), ArrowStyle.THREAT)
        ),
        TacticalPuzzle(
            id = "scan_fork",
            title = "Двойной удар (Вилка на c7)",
            category = "Тактический сканер",
            fen = "r1bqk2r/pppp1ppp/2n2n2/2b1p1N1/2B1P3/8/PPPP1PPP/RNBQK2R w KQkq - 4 5",
            targetSquare = Square.fromAlgebraic("f7"),
            bestMoveUci = "g5f7",
            explanation = "Пункт f7 атакован дважды (конём и слоном) и защищён только королём. Вилка 5. Nxf7! выигрывает качество.",
            hintArrow = BoardArrow(Square.fromAlgebraic("g5"), Square.fromAlgebraic("f7"), ArrowStyle.THREAT)
        ),
        TacticalPuzzle(
            id = "scan_skewer",
            title = "Рентген-связка слоном",
            category = "Тактический сканер",
            fen = "r2qk2r/ppp2ppp/2np1n2/2b1p1B1/2B1P1b1/2NP1N2/PPP2PPP/R2Q1RK1 w kq - 2 7",
            targetSquare = Square.fromAlgebraic("d5"),
            bestMoveUci = "c3d5",
            explanation = "Конь f6 связан слоном g5! Давим на связанную фигуру ходом 7. Nd5!.",
            hintArrow = BoardArrow(Square.fromAlgebraic("g5"), Square.fromAlgebraic("d8"), ArrowStyle.PIN)
        )
    )

    val endgameMatePositions: List<TacticalPuzzle> = listOf(
        TacticalPuzzle(
            id = "eg_queen_mate",
            title = "Мат ферзём за 2 хода",
            category = "Эндшпильный добиватель",
            fen = "7k/5Q2/6K1/8/8/8/8/8 w - - 0 1",
            targetSquare = Square.fromAlgebraic("g7"),
            bestMoveUci = "f7g7",
            explanation = "Ферзь под защитой короля ставит линейный мат на g7!",
            hintArrow = BoardArrow(Square.fromAlgebraic("f7"), Square.fromAlgebraic("g7"), ArrowStyle.PLAN)
        ),
        TacticalPuzzle(
            id = "eg_rook_mate",
            title = "Мат ладьёй по 8-й горизонтали",
            category = "Эндшпильный добиватель",
            fen = "6k1/8/6K1/8/8/8/8/R7 w - - 0 1",
            targetSquare = Square.fromAlgebraic("a8"),
            bestMoveUci = "a1a8",
            explanation = "Короли стоят в оппозиции, ладья наносит решающий удар по 8-й горизонтали 1. Ra8#!",
            hintArrow = BoardArrow(Square.fromAlgebraic("a1"), Square.fromAlgebraic("a8"), ArrowStyle.PLAN)
        ),
        TacticalPuzzle(
            id = "eg_ladder_mate",
            title = "Линейный мат двумя ладьями",
            category = "Эндшпильный добиватель",
            fen = "8/k7/1R6/R7/8/8/8/6K1 w - - 0 1",
          targetSquare = Square.fromAlgebraic("a7"),
bestMoveUci = "a5a7",
explanation = "Классическая лесенка: ладья b6 отрезает линию b, а ладья a5 ставит мат на a7!",
hintArrow = BoardArrow(Square.fromAlgebraic("a5"), Square.fromAlgebraic("a7"), ArrowStyle.PLAN)
)
)
}
