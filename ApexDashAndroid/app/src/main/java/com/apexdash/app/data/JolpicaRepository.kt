package com.apexdash.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

class JolpicaRepository(context: Context) {
    private val preferences =
        context.getSharedPreferences("jolpica_cache", Context.MODE_PRIVATE)
    private val executor = Executors.newSingleThreadExecutor()
    private val _state = MutableStateFlow(DashboardState())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    private val base = "https://api.jolpi.ca/ergast/f1"

    init {
        executor.execute {
            _state.value = loadCache()
        }
    }

    fun refresh(onComplete: (() -> Unit)? = null) {
        if (_state.value.isLoading && _state.value.lastUpdatedMillis > 0) return
        _state.value = _state.value.copy(isLoading = true, error = null)
        executor.execute {
            var successfulRequests = 0
            var next = _state.value.nextRace
            var calendar = _state.value.calendar
            var drivers = _state.value.drivers
            var constructors = _state.value.constructors
            var winner = _state.value.winner
            var podium = _state.value.podium
            var podiumHistory = _state.value.podiumHistory
            var qualifying = _state.value.qualifying

            fetch("$base/current/next.json", "next", ::parseRaces)?.let {
                next = it.firstOrNull() ?: next
                successfulRequests++
            }
            fetch("$base/current.json", "calendar", ::parseRaces)?.let {
                calendar = it
                successfulRequests++
            }
            fetch("$base/current/driverstandings.json?limit=10", "drivers", ::parseDrivers)?.let {
                drivers = it
                successfulRequests++
            }
            fetch(
                "$base/current/constructorstandings.json?limit=10",
                "constructors",
                ::parseConstructors
            )?.let {
                constructors = it
                successfulRequests++
            }
            fetch("$base/current/last/results.json?limit=3", "winner", ::parseRaceResult)?.let {
                winner = it.first
                podium = it.second
                successfulRequests++
            }
            fetch(
                "$base/current/results.json?limit=2000",
                "podium_history",
                ::parsePodiumHistory
            )?.let {
                podiumHistory = it
                successfulRequests++
            }
            fetch(
                "$base/current/last/qualifying.json?limit=5",
                "qualifying",
                ::parseQualifying
            )?.let {
                qualifying = it
                successfulRequests++
            }

            val hasData = drivers.isNotEmpty() || calendar.isNotEmpty()
            _state.value = DashboardState(
                nextRace = next,
                calendar = calendar,
                drivers = drivers,
                constructors = constructors,
                winner = winner,
                podium = podium,
                podiumHistory = podiumHistory,
                qualifying = qualifying,
                isLoading = false,
                isCached = successfulRequests < 7 && hasData,
                error = if (successfulRequests == 0) {
                    "Could not reach Jolpica. Showing the last saved data."
                } else null,
                lastUpdatedMillis = if (successfulRequests > 0) {
                    System.currentTimeMillis()
                } else _state.value.lastUpdatedMillis,
            )
            onComplete?.invoke()
        }
    }

    private fun <T> fetch(
        url: String,
        cacheKey: String,
        parser: (JSONObject) -> T
    ): T? = runCatching {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 12_000
        connection.requestMethod = "GET"
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "ApexDash-Android/1.0")
        try {
            if (connection.responseCode !in 200..299) return@runCatching null
            val raw = connection.inputStream.bufferedReader().use { it.readText() }
            val parsed = parser(JSONObject(raw))
            preferences.edit().putString(cacheKey, raw).apply()
            parsed
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun loadCache(): DashboardState {
        fun cached(key: String) =
            preferences.getString(key, null)?.let { runCatching { JSONObject(it) }.getOrNull() }

        fun <T> parseCached(key: String, parser: (JSONObject) -> T): T? =
            cached(key)?.let { runCatching { parser(it) }.getOrNull() }

        val calendar = parseCached("calendar", ::parseRaces).orEmpty()
        val drivers = parseCached("drivers", ::parseDrivers).orEmpty()
        val constructors = parseCached("constructors", ::parseConstructors).orEmpty()
        val qualifying = parseCached("qualifying", ::parseQualifying).orEmpty()
        val raceResult = parseCached("winner", ::parseRaceResult)
        val winner = raceResult?.first ?: WinnerInfo()
        val podium = raceResult?.second.orEmpty()
        val podiumHistory = parseCached("podium_history", ::parsePodiumHistory).orEmpty()
        val next = parseCached("next", ::parseRaces)?.firstOrNull() ?: RaceInfo()
        val hasCache = calendar.isNotEmpty() || drivers.isNotEmpty()
        return DashboardState(
            nextRace = next,
            calendar = calendar,
            drivers = drivers,
            constructors = constructors,
            winner = winner,
            podium = podium,
            podiumHistory = podiumHistory,
            qualifying = qualifying,
            isLoading = !hasCache,
            isCached = hasCache,
        )
    }

    private fun JSONObject.races(): JSONArray =
        getJSONObject("MRData")
            .getJSONObject("RaceTable")
            .optJSONArray("Races") ?: JSONArray()

    private fun parseRaces(root: JSONObject): List<RaceInfo> {
        val races = root.races()
        return buildList {
            for (index in 0 until races.length()) {
                val race = races.getJSONObject(index)
                val circuit = race.optJSONObject("Circuit") ?: JSONObject()
                val location = circuit.optJSONObject("Location") ?: JSONObject()
                add(
                    RaceInfo(
                        round = race.optString("round"),
                        name = race.optString("raceName", "Grand Prix"),
                        circuit = circuit.optString("circuitName", "—"),
                        locality = location.optString("locality", "—"),
                        country = location.optString("country", "—"),
                        date = race.optString("date"),
                        timeUtc = race.optString("time").removeSuffix("Z"),
                    )
                )
            }
        }
    }

    private fun parseDrivers(root: JSONObject): List<DriverStanding> {
        val lists = root.getJSONObject("MRData")
            .getJSONObject("StandingsTable")
            .optJSONArray("StandingsLists") ?: return emptyList()
        if (lists.length() == 0) return emptyList()
        val standings = lists.getJSONObject(0).optJSONArray("DriverStandings") ?: JSONArray()
        return buildList {
            for (index in 0 until standings.length()) {
                val item = standings.getJSONObject(index)
                val driver = item.getJSONObject("Driver")
                val teams = item.optJSONArray("Constructors")
                add(
                    DriverStanding(
                        position = item.optString("position"),
                        code = driver.optString("code", driver.optString("familyName").take(3).uppercase()),
                        name = "${driver.optString("givenName")} ${driver.optString("familyName")}".trim(),
                        nationality = driver.optString("nationality"),
                        team = teams?.optJSONObject(0)?.optString("name") ?: "—",
                        points = item.optString("points"),
                        wins = item.optString("wins"),
                    )
                )
            }
        }
    }

    private fun parseConstructors(root: JSONObject): List<ConstructorStanding> {
        val lists = root.getJSONObject("MRData")
            .getJSONObject("StandingsTable")
            .optJSONArray("StandingsLists") ?: return emptyList()
        if (lists.length() == 0) return emptyList()
        val standings =
            lists.getJSONObject(0).optJSONArray("ConstructorStandings") ?: JSONArray()
        return buildList {
            for (index in 0 until standings.length()) {
                val item = standings.getJSONObject(index)
                val team = item.getJSONObject("Constructor")
                add(
                    ConstructorStanding(
                        position = item.optString("position"),
                        name = team.optString("name"),
                        nationality = team.optString("nationality"),
                        points = item.optString("points"),
                        wins = item.optString("wins"),
                    )
                )
            }
        }
    }

    private fun parseRaceResult(root: JSONObject): Pair<WinnerInfo, List<PodiumFinish>> {
        val race = root.races().optJSONObject(0) ?: return WinnerInfo() to emptyList()
        val results = race.optJSONArray("Results") ?: return WinnerInfo() to emptyList()
        val result = results.optJSONObject(0) ?: return WinnerInfo() to emptyList()
        val driver = result.optJSONObject("Driver") ?: JSONObject()
        val team = result.optJSONObject("Constructor") ?: JSONObject()
        val winner = WinnerInfo(
            raceName = race.optString("raceName"),
            driver = "${driver.optString("givenName")} ${driver.optString("familyName")}".trim(),
            code = driver.optString("code"),
            team = team.optString("name"),
            date = race.optString("date"),
            number = result.optString("number"),
        )
        val podium = buildList {
            for (index in 0 until minOf(3, results.length())) {
                val item = results.optJSONObject(index) ?: continue
                add(parsePodiumFinish(item, index))
            }
        }
        return winner to podium
    }

    private fun parsePodiumHistory(root: JSONObject): List<RacePodium> {
        val races = root.races()
        return buildList {
            for (raceIndex in races.length() - 1 downTo 0) {
                val race = races.optJSONObject(raceIndex) ?: continue
                val results = race.optJSONArray("Results") ?: continue
                val finishers = buildList {
                    for (resultIndex in 0 until results.length()) {
                        val item = results.optJSONObject(resultIndex) ?: continue
                        val position = item.optString("position").toIntOrNull() ?: continue
                        if (position in 1..3) add(parsePodiumFinish(item, position - 1))
                    }
                }.sortedBy { it.position.toIntOrNull() ?: Int.MAX_VALUE }
                if (finishers.size == 3) {
                    add(
                        RacePodium(
                            round = race.optString("round"),
                            raceName = race.optString("raceName", "Grand Prix"),
                            date = race.optString("date"),
                            finishers = finishers,
                        )
                    )
                }
            }
        }
    }

    private fun parsePodiumFinish(item: JSONObject, index: Int): PodiumFinish {
        val driver = item.optJSONObject("Driver") ?: JSONObject()
        val team = item.optJSONObject("Constructor") ?: JSONObject()
        val officialTime = item.optJSONObject("Time")?.optString("time").orEmpty()
        return PodiumFinish(
            position = item.optString("position", (index + 1).toString()),
            driver = "${driver.optString("givenName")} ${driver.optString("familyName")}".trim(),
            code = driver.optString("code").ifBlank {
                driver.optString("familyName").take(3).uppercase()
            },
            team = team.optString("name", "—"),
            time = officialTime.ifBlank { item.optString("status", "Classified") },
            points = item.optString("points", "0"),
        )
    }

    private fun parseQualifying(root: JSONObject): List<QualifyingResult> {
        val race = root.races().optJSONObject(0) ?: return emptyList()
        val results = race.optJSONArray("QualifyingResults") ?: return emptyList()
        return buildList {
            for (index in 0 until results.length()) {
                val item = results.getJSONObject(index)
                val driver = item.optJSONObject("Driver") ?: JSONObject()
                val team = item.optJSONObject("Constructor") ?: JSONObject()
                add(
                    QualifyingResult(
                        position = item.optString("position"),
                        code = driver.optString("code"),
                        driver = "${driver.optString("givenName")} ${driver.optString("familyName")}".trim(),
                        team = team.optString("name"),
                        time = item.optString("Q3").ifBlank {
                            item.optString("Q2").ifBlank { item.optString("Q1") }
                        },
                    )
                )
            }
        }
    }
}
