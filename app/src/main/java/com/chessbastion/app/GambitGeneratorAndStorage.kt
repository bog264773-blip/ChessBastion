class ProgressRepository(context: Context) {
    private val prefs = context.getSharedPreferences("chess_bastion_prefs", Context.MODE_PRIVATE)

    fun getModeAccuracy(modeIndex: Int): Int {
        val total = prefs.getInt("mode_${modeIndex}_total", 0)
        val correct = prefs.getInt("mode_${modeIndex}_correct", 0)
        return if (total == 0) 0 else (correct * 100) / total
    }

    fun recordAttempt(modeIndex: Int, success: Boolean, fenIfFailed: String? = null, solutionUci: String? = null) {
        val total = prefs.getInt("mode_${modeIndex}_total", 0) + 1
        val correct = prefs.getInt("mode_${modeIndex}_correct", 0) + (if (success) 1 else 0)
        prefs.edit()
            .putInt("mode_${modeIndex}_total", total)
            .putInt("mode_${modeIndex}_correct", correct)
            .putInt("solved_count", prefs.getInt("solved_count", 0) + (if (success) 1 else 0))
            .putInt("streak_days", maxOf(1, prefs.getInt("streak_days", 1)))
            .apply()

        if (!success && fenIfFailed != null && solutionUci != null) {
            saveMistake(fenIfFailed, solutionUci)
        }
    }

    fun getSolvedCount(): Int = prefs.getInt("solved_count", 0)
    fun getStreakDays(): Int = prefs.getInt("streak_days", 1)

    fun saveMistake(fen: String, bestMoveUci: String) {
        val arr = JSONArray(prefs.getString("mistakes_json", "[]"))
        val obj = JSONObject().apply {
            put("fen", fen)
            put("uci", bestMoveUci)
        }
        arr.put(obj)
        prefs.edit().putString("mistakes_json", arr.toString()).apply()
    }

    fun getMistakes(): List<Pair<String, String>> {
        val arr = JSONArray(prefs.getString("mistakes_json", "[]"))
        val list = mutableListOf<Pair<String, String>>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            list.add(o.getString("fen") to o.getString("uci"))
        }
        return list
    }

    fun removeMistake(fen: String) {
        val current = getMistakes().filterNot { it.first == fen }
        val arr = JSONArray()
        current.forEach { (f, u) ->
            arr.put(JSONObject().apply { put("fen", f); put("uci", u) })
        }
        prefs.edit().putString("mistakes_json", arr.toString()).apply()
    }

    fun saveCustomSystem(system: GeneratedSystem) {
        val arr = JSONArray(prefs.getString("custom_systems_json", "[]"))
        val obj = JSONObject().apply {
            put("id", system.id)
            put("name", system.name)
            put("color", system.color.name)
            put("style", system.styleLabel)
            put("flank", system.flankLabel)
            put("moves", JSONArray(system.movesSan))
            put("eval", system.evalScore)
        }
        arr.put(obj)
        prefs.edit().putString("custom_systems_json", arr.toString()).apply()
    }

    fun getCustomSystems(): List<GeneratedSystem> {
        val arr = JSONArray(prefs.getString("custom_systems_json", "[]"))
        val res = mutableListOf<GeneratedSystem>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            val mArr = o.getJSONArray("moves")
            val moves = List(mArr.length()) { idx -> mArr.getString(idx) }
            res.add(
                GeneratedSystem(
                    id = o.getString("id"),
                    name = o.getString("name"),
                    color = PieceColor.valueOf(o.getString("color")),
                    styleLabel = o.getString("style"),
                    flankLabel = o.getString("flank"),
                    movesSan = moves,
                    evalScore = o.getInt("eval")
                )
            )
        }
        return res
    }
}
