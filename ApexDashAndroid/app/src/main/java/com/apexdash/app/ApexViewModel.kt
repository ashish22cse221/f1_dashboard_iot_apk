package com.apexdash.app

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import com.apexdash.app.ble.ApexBleManager
import com.apexdash.app.data.JolpicaRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class ApexViewModel(application: Application) : AndroidViewModel(application) {
    val repository = JolpicaRepository(application)
    val data = repository.state
    val ble = ApexBleManager(application)
    val bleState = ble.state

    private val settings =
        application.getSharedPreferences("apex_settings", Application.MODE_PRIVATE)
    private val _refreshMinutes =
        MutableStateFlow(settings.getInt("refresh_minutes", 15))
    val refreshMinutes: StateFlow<Int> = _refreshMinutes.asStateFlow()
    private val _soundEnabled =
        MutableStateFlow(settings.getBoolean("sound_enabled", true))
    val soundEnabled: StateFlow<Boolean> = _soundEnabled.asStateFlow()
    private val _introPending = MutableStateFlow(true)
    val introPending: StateFlow<Boolean> = _introPending.asStateFlow()

    init {
        repository.refresh()
    }

    fun refresh() = repository.refresh()

    fun setRefreshMinutes(minutes: Int) {
        _refreshMinutes.value = minutes
        settings.edit().putInt("refresh_minutes", minutes).apply()
    }

    fun setSoundEnabled(enabled: Boolean) {
        _soundEnabled.value = enabled
        settings.edit().putBoolean("sound_enabled", enabled).apply()
    }

    fun finishIntro() {
        _introPending.value = false
    }

    fun prepareIntroForNextLaunch() {
        _introPending.value = true
    }

    fun sendPageToDash(page: String): Boolean {
        val compact = when (page) {
            "latest_winner" -> "winner"
            "previous_podium" -> "podium"
            "next_race" -> "next"
            "driver_standings" -> "drivers"
            "constructor_standings" -> "teams"
            "race_calendar" -> "calendar"
            "qualifying_result" -> "qualifying"
            "historical_winners" -> "history"
            else -> page
        }
        val snapshot = data.value
        val title: String
        val subtitle: String
        val rows = mutableListOf<Pair<String, String>>()

        when (page) {
            "next_race" -> {
                title = "NEXT RACE"
                subtitle = snapshot.nextRace.name
                rows += "DATE" to snapshot.nextRace.date
                rows += "START UTC" to snapshot.nextRace.timeUtc.take(5)
                rows += snapshot.nextRace.locality to snapshot.nextRace.country
            }
            "driver_standings" -> {
                title = "DRIVERS"
                subtitle = "CURRENT SEASON"
                snapshot.drivers.take(4).forEach {
                    rows += "P${it.position} ${it.code}" to it.points
                }
            }
            "constructor_standings" -> {
                title = "TEAMS"
                subtitle = "CURRENT SEASON"
                snapshot.constructors.take(4).forEach {
                    rows += "P${it.position} ${it.name}" to it.points
                }
            }
            "latest_winner", "previous_podium", "historical_winners" -> {
                title = "LATEST WINNER"
                subtitle = snapshot.winner.raceName
                rows += snapshot.winner.driver to "#${snapshot.winner.number}"
                rows += snapshot.winner.team to snapshot.winner.date
            }
            "race_calendar" -> {
                title = "CALENDAR"
                subtitle = "CURRENT SEASON"
                snapshot.calendar.take(4).forEach {
                    rows += "R${it.round} ${it.name}" to it.date
                }
            }
            "qualifying_result" -> {
                title = "QUALIFYING"
                subtitle = "LATEST RESULT"
                snapshot.qualifying.take(4).forEach {
                    rows += "P${it.position} ${it.code}" to it.time
                }
            }
            else -> {
                title = "APEX DASH"
                subtitle = "ANDROID APP"
                rows += page.replace('_', ' ').uppercase() to ""
            }
        }

        val payloadRows = rows.map {
            it.first.take(18) to it.second.take(11)
        }.toMutableList()
        var payload: String
        do {
            val jsonRows = JSONArray()
            payloadRows.forEach { (left, right) ->
                jsonRows.put(JSONArray().put(left).put(right))
            }
            payload = JSONObject()
                .put("p", compact)
                .put("t", title.take(18))
                .put("s", subtitle.take(20))
                .put("r", jsonRows)
                .toString()
            if (payload.toByteArray().size > 175 && payloadRows.isNotEmpty()) {
                payloadRows.removeAt(payloadRows.lastIndex)
            } else break
        } while (true)

        return ble.sendPayload(payload, compact)
    }

    override fun onCleared() {
        ble.disconnect()
        super.onCleared()
    }
}
