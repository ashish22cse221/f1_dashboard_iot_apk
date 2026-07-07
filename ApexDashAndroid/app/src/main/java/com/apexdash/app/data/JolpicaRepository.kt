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
    private val _state = MutableStateFlow(loadCache())
    val state: StateFlow<DashboardState> = _state.asStateFlow()

    private val base = "https://api.jolpi.ca/ergast/f1"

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
            var qualifying = _state.value.qualifying

            fetch("$base/current/next.json", "next")?.let {
                next = parseRaces(it).firstOrNull() ?: next
                successfulRequests++
            }
            fetch("$base/current.json", "calendar")?.let {
                calendar = parseRaces(it)
                successfulRequests++
            }
            fetch("$base/current/driverstandings.json?limit=10", "drivers")?.let {
                drivers = parseDrivers(it)
                successfulRequests++
            }
            fetch("$base/current/constructorstandings.json?limit=10", "constructors")?.let {
                constructors = parseConstructors(it)
                successfulRequests++
            }
            fetch("$base/current/last/results/1.json", "winner")?.let {
                winner = parseWinner(it)
                successfulRequests++
            }
            fetch("$base/current/last/qualifying.json?limit=5", "qualifying")?.let {
                qualifying = parseQualifying(it)
                successfulRequests++
            }

            val hasData = drivers.isNotEmpty() || calendar.isNotEmpty()
            _state.value = DashboardState(
                nextRace = next,
                calendar = calendar,
                drivers = drivers,
                constructors = constructors,
                winner = winner,
                qualifying = qualifying,
                isLoading = false,
                isCached = successfulRequests < 6 && hasData,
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

    private fun fetch(url: String, cacheKey: String): JSONObject? = runCatching {
        val connection = URL(url).openConnection() as HttpURLConnection
        connection.connectTimeout = 10_000
        connection.readTimeout = 12_000
        connection.requestMethod = "GET"
        connection.setRequestProperty("Accept", "application/json")
        connection.setRequestProperty("User-Agent", "ApexDash-Android/1.0")
        try {
            if (connection.responseCode !in 200..299) return@runCatching null
            val raw = connection.inputStream.bufferedReader().use { it.readText() }
            preferences.edit().putString(cacheKey, raw).apply()
            JSONObject(raw)
        } finally {
            connection.disconnect()
        }
    }.getOrNull()

    private fun loadCache(): DashboardState {
        fun cached(key: String) =
            preferences.getString(key, null)?.let { runCatching { JSONObject(it) }.getOrNull() }

        val calendar = cached("calendar")?.let(::parseRaces).orEmpty()
        val drivers = cached("drivers")?.let(::parseDrivers).orEmpty()
        val constructors = cached("constructors")?.let(::parseConstructors).orEmpty()
        val qualifying = cached("qualifying")?.let(::parseQualifying).orEmpty()
        val winner = cached("winner")?.let(::parseWinner) ?: WinnerInfo()
        val next = cached("next")?.let(::parseRaces)?.firstOrNull() ?: RaceInfo()
        val hasCache = calendar.isNotEmpty() || drivers.isNotEmpty()
        return DashboardState(
            nextRace = next,
            calendar = calendar,
            drivers = drivers,
            constructors = constructors,
            winner = winner,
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

    private fun parseWinner(root: JSONObject): WinnerInfo {
        val race = root.races().optJSONObject(0) ?: return WinnerInfo()
        val result = race.optJSONArray("Results")?.optJSONObject(0) ?: return WinnerInfo()
        val driver = result.optJSONObject("Driver") ?: JSONObject()
        val team = result.optJSONObject("Constructor") ?: JSONObject()
        return WinnerInfo(
            raceName = race.optString("raceName"),
            driver = "${driver.optString("givenName")} ${driver.optString("familyName")}".trim(),
            code = driver.optString("code"),
            team = team.optString("name"),
            date = race.optString("date"),
            number = result.optString("number"),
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

