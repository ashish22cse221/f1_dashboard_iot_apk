package com.apexdash.app.data

data class RaceInfo(
    val round: String = "",
    val name: String = "Next race unavailable",
    val circuit: String = "—",
    val locality: String = "—",
    val country: String = "—",
    val date: String = "",
    val timeUtc: String = "",
)

data class DriverStanding(
    val position: String,
    val code: String,
    val name: String,
    val nationality: String,
    val team: String,
    val points: String,
    val wins: String,
)

data class ConstructorStanding(
    val position: String,
    val name: String,
    val nationality: String,
    val points: String,
    val wins: String,
)

data class WinnerInfo(
    val raceName: String = "Latest result unavailable",
    val driver: String = "—",
    val code: String = "—",
    val team: String = "—",
    val date: String = "",
    val number: String = "—",
)

data class QualifyingResult(
    val position: String,
    val code: String,
    val driver: String,
    val team: String,
    val time: String,
)

data class DashboardState(
    val nextRace: RaceInfo = RaceInfo(),
    val calendar: List<RaceInfo> = emptyList(),
    val drivers: List<DriverStanding> = emptyList(),
    val constructors: List<ConstructorStanding> = emptyList(),
    val winner: WinnerInfo = WinnerInfo(),
    val qualifying: List<QualifyingResult> = emptyList(),
    val isLoading: Boolean = true,
    val isCached: Boolean = false,
    val error: String? = null,
    val lastUpdatedMillis: Long = 0,
)

