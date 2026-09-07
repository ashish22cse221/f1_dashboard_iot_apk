@file:OptIn(
    androidx.compose.animation.ExperimentalAnimationApi::class,
    androidx.compose.material3.ExperimentalMaterial3Api::class
)

package com.apexdash.app.ui

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Leaderboard
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.apexdash.app.ApexViewModel
import com.apexdash.app.ble.ApexBleState
import com.apexdash.app.ble.BlePhase
import com.apexdash.app.data.ConstructorStanding
import com.apexdash.app.data.DashboardState
import com.apexdash.app.data.DriverStanding
import com.apexdash.app.data.QualifyingResult
import com.apexdash.app.data.RaceInfo
import com.apexdash.app.data.RacePodium
import com.apexdash.app.export.StoryExporter
import com.apexdash.app.media.AppAudioController
import com.apexdash.app.media.IntroVideoOverlay
import com.apexdash.app.ui.theme.ApexBlack
import com.apexdash.app.ui.theme.ApexCyan
import com.apexdash.app.ui.theme.ApexFontFamily
import com.apexdash.app.ui.theme.ApexMuted
import com.apexdash.app.ui.theme.ApexPanel
import com.apexdash.app.ui.theme.ApexPanelHigh
import com.apexdash.app.ui.theme.ApexRed
import com.apexdash.app.ui.theme.ApexRedBright
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

private enum class MainSection(val label: String, val icon: ImageVector) {
    HOME("Dash", Icons.Rounded.Home),
    DATA("Standings", Icons.Rounded.Leaderboard),
    GARAGE("Garage", Icons.Rounded.Memory),
    SETTINGS("Settings", Icons.Rounded.Settings),
}

private enum class DataPage(
    val title: String,
    val subtitle: String,
    val command: String,
    val icon: ImageVector
) {
    NEXT("Next Grand Prix", "Schedule & countdown", "next_race", Icons.Rounded.CalendarMonth),
    DRIVERS("Driver standings", "Championship order", "driver_standings", Icons.Rounded.Person),
    TEAMS("Constructor standings", "Team championship", "constructor_standings", Icons.Rounded.Leaderboard),
    WINNER("Latest winner", "Previous race result", "latest_winner", Icons.Rounded.EmojiEvents),
    PODIUMS("Podium history", "Every race top three", "previous_podium", Icons.Rounded.EmojiEvents),
    CALENDAR("Race calendar", "Full season", "race_calendar", Icons.Rounded.Flag),
    QUALIFYING("Qualifying", "Latest grid result", "qualifying_result", Icons.Rounded.Timer),
}

@Composable
fun ApexDashApp(
    viewModel: ApexViewModel,
    requestBluetooth: () -> Unit
) {
    val data by viewModel.data.collectAsStateWithLifecycle()
    val ble by viewModel.bleState.collectAsStateWithLifecycle()
    val refreshMinutes by viewModel.refreshMinutes.collectAsStateWithLifecycle()
    val soundEnabled by viewModel.soundEnabled.collectAsStateWithLifecycle()
    val introPending by viewModel.introPending.collectAsStateWithLifecycle()
    var section by rememberSaveable { mutableStateOf(MainSection.HOME) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val audioController = remember {
        AppAudioController(context.applicationContext)
    }

    DisposableEffect(lifecycleOwner, audioController) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> audioController.setForeground(true)
                Lifecycle.Event.ON_STOP -> audioController.setForeground(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        audioController.setForeground(
            lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
        )
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            audioController.release()
        }
    }

    LaunchedEffect(soundEnabled, introPending) {
        audioController.setSoundEnabled(soundEnabled)
        audioController.setIntroPlaying(introPending)
    }

    LaunchedEffect(refreshMinutes) {
        while (true) {
            delay(refreshMinutes * 60_000L)
            viewModel.refresh()
        }
    }

    LaunchedEffect(ble.phase) {
        if (ble.phase == BlePhase.READY) {
            delay(700)
            viewModel.sendPageToDash("next_race")
        }
    }

    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(ApexBlack)
            .carbonGrid()
    ) {
        val wide = maxWidth >= 600.dp
        val twoPane = maxWidth >= 760.dp
        Scaffold(
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.onBackground,
            topBar = {
                ApexHeader(
                    data = data,
                    ble = ble,
                    onRefresh = viewModel::refresh
                )
            },
            bottomBar = {
                if (!wide) {
                    NavigationBar(
                        containerColor = Color(0xF20C0C0E),
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        MainSection.entries.forEach { item ->
                            NavigationBarItem(
                                selected = section == item,
                                onClick = { section = item },
                                icon = { Icon(item.icon, item.label) },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
            }
        ) { padding ->
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                if (wide) {
                    NavigationRail(
                        containerColor = Color(0xDD0C0C0E),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        Spacer(Modifier.height(20.dp))
                        MainSection.entries.forEach { item ->
                            NavigationRailItem(
                                selected = section == item,
                                onClick = { section = item },
                                icon = { Icon(item.icon, item.label) },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }

                AnimatedContent(
                    targetState = section,
                    transitionSpec = {
                        (fadeIn(tween(260)) + slideInHorizontally { it / 12 })
                            .togetherWith(fadeOut(tween(180)) + slideOutHorizontally { -it / 12 })
                    },
                    label = "section",
                    modifier = Modifier.fillMaxSize()
                ) { target ->
                    when (target) {
                        MainSection.HOME -> HomeScreen(
                            data = data,
                            ble = ble,
                            wide = twoPane,
                            onExplore = { section = MainSection.DATA },
                            onGarage = { section = MainSection.GARAGE }
                        )
                        MainSection.DATA -> DataScreen(
                            data = data,
                            ble = ble,
                            sendToDash = { command ->
                                if (!viewModel.sendPageToDash(command)) {
                                    Toast.makeText(
                                        context,
                                        "Connect apexdash in Garage first",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                    section = MainSection.GARAGE
                                } else {
                                    Toast.makeText(context, "Sent to OLED", Toast.LENGTH_SHORT).show()
                                }
                            }
                        )
                        MainSection.GARAGE -> GarageScreen(
                            ble = ble,
                            canExportStory = data.podium.size >= 3,
                            exportStory = {
                                StoryExporter.export(context, data).onFailure { error ->
                                    Toast.makeText(
                                        context,
                                        error.message ?: "Could not export story",
                                        Toast.LENGTH_LONG
                                    ).show()
                                }
                            },
                            requestBluetooth = requestBluetooth,
                            disconnect = viewModel.ble::disconnect,
                            sendToDash = viewModel::sendPageToDash
                        )
                        MainSection.SETTINGS -> SettingsScreen(
                            refreshMinutes = refreshMinutes,
                            setRefreshMinutes = viewModel::setRefreshMinutes,
                            soundEnabled = soundEnabled,
                            setSoundEnabled = viewModel::setSoundEnabled,
                            isCached = data.isCached
                        )
                    }
                }
            }
        }
        if (introPending) {
            IntroVideoOverlay(
                soundEnabled = soundEnabled,
                onFinished = viewModel::finishIntro
            )
        }
    }
}

@Composable
private fun ApexHeader(
    data: DashboardState,
    ble: ApexBleState,
    onRefresh: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color(0xE908080A))
            .statusBarsPadding()
            .padding(horizontal = 18.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(com.apexdash.app.R.drawable.app_logo),
            contentDescription = "Apex Dash",
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(9.dp))
        )
        Spacer(Modifier.width(10.dp))
        Column {
            Text(
                "APEX DASH",
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                letterSpacing = 1.1.sp
            )
            Text(
                when {
                    data.error != null -> "JOLPICA · OFFLINE"
                    data.isCached -> "JOLPICA · CACHED"
                    else -> "JOLPICA · ONLINE"
                },
                style = MaterialTheme.typography.labelLarge,
                color = if (data.isCached) ApexMuted else ApexCyan,
                fontSize = 9.sp
            )
        }
        Spacer(Modifier.weight(1f))
        StatusPill(
            label = if (ble.phase == BlePhase.READY) "OLED LINK" else "OLED OFF",
            active = ble.phase == BlePhase.READY
        )
        IconButton(onClick = onRefresh, enabled = !data.isLoading) {
            if (data.isLoading) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            } else {
                Icon(Icons.Rounded.Refresh, "Refresh")
            }
        }
    }
}

@Composable
private fun HomeScreen(
    data: DashboardState,
    ble: ApexBleState,
    wide: Boolean,
    onExplore: () -> Unit,
    onGarage: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            if (wide) {
                Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    RacingHero(data.nextRace, Modifier.weight(1.35f), onExplore)
                    Column(
                        Modifier.weight(.65f),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        DeviceQuickCard(ble, onGarage)
                        LatestWinnerCard(data)
                    }
                }
            } else {
                RacingHero(data.nextRace, Modifier.fillMaxWidth(), onExplore)
                Spacer(Modifier.height(16.dp))
                DeviceQuickCard(ble, onGarage)
            }
        }
        if (!wide) item { LatestWinnerCard(data) }
        item { SectionTitle("CHAMPIONSHIP SIGNAL", "TOP DRIVERS") }
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(data.drivers.take(5)) { driver ->
                    DriverSignalCard(driver)
                }
            }
        }
        item { LeaderSpotlight(data.drivers.firstOrNull()) }
        data.error?.let { message ->
            item {
                Text(
                    message,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.apexPanel().padding(14.dp)
                )
            }
        }
    }
}

@Composable
private fun RacingHero(race: RaceInfo, modifier: Modifier, onExplore: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "track")
    val motion by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            tween(3200, easing = FastOutSlowInEasing),
            RepeatMode.Restart
        ),
        label = "motion"
    )
    var clockTick by remember(race.date, race.timeUtc) { mutableLongStateOf(0L) }
    LaunchedEffect(race.date, race.timeUtc) {
        while (true) {
            clockTick = System.currentTimeMillis()
            delay(60_000L)
        }
    }
    val countdown = remember(race.date, race.timeUtc, clockTick) { countdown(race) }

    Box(
        modifier
            .height(330.dp)
            .shadow(18.dp, RoundedCornerShape(22.dp))
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF350503), ApexRed, Color(0xFF080808))
                )
            )
            .clickable(onClick = onExplore)
    ) {
        Image(
            painter = painterResource(com.apexdash.app.R.drawable.bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer(alpha = .64f)
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(.72f), ApexRed.copy(.22f), Color.Black.copy(.3f))
                    )
                )
        )
        Canvas(Modifier.fillMaxSize()) {
            val track = Path().apply {
                moveTo(-40f, size.height * .77f)
                cubicTo(
                    size.width * .2f,
                    size.height * (.45f + motion * .08f),
                    size.width * .72f,
                    size.height * .96f,
                    size.width + 80f,
                    size.height * .35f
                )
            }
            drawPath(track, Color.White.copy(alpha = .12f), style = Stroke(48f))
            drawPath(track, ApexCyan.copy(alpha = .78f), style = Stroke(3f))
            for (i in 0..8) {
                val x = ((i / 8f + motion) % 1f) * size.width
                drawLine(
                    Color.White.copy(alpha = .16f),
                    Offset(x, size.height),
                    Offset(x + 130f, 0f),
                    strokeWidth = 2f
                )
            }
        }
        Column(
            Modifier
                .fillMaxSize()
                .padding(22.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                StatusPill("NEXT EVENT", true)
                Spacer(Modifier.weight(1f))
                Text("R${race.round}", style = MaterialTheme.typography.labelLarge)
            }
            Column {
                Text(
                    race.name.uppercase(),
                    style = MaterialTheme.typography.headlineLarge,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "${race.locality.uppercase()} · ${race.country.uppercase()}",
                    style = MaterialTheme.typography.labelLarge,
                    color = ApexCyan
                )
                Spacer(Modifier.height(20.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CountdownBlock(countdown.first, "DAYS")
                    CountdownBlock(countdown.second, "HRS")
                    CountdownBlock(countdown.third, "MIN")
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Flag, null, tint = ApexCyan, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    race.circuit.uppercase(),
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.weight(1f))
                Icon(Icons.Rounded.ChevronRight, null)
            }
        }
    }
}

@Composable
private fun CountdownBlock(value: String, label: String) {
    Column(
        Modifier
            .background(Color.Black.copy(alpha = .52f), RoundedCornerShape(8.dp))
            .border(1.dp, Color.White.copy(alpha = .12f), RoundedCornerShape(8.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(value, fontFamily = ApexFontFamily, fontWeight = FontWeight.Black, fontSize = 23.sp)
        Text(label, style = MaterialTheme.typography.labelLarge, fontSize = 8.sp, color = ApexMuted)
    }
}

@Composable
private fun DeviceQuickCard(ble: ApexBleState, onGarage: () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .apexPanel()
            .clickable(onClick = onGarage)
            .padding(17.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(42.dp)
                    .background(
                        if (ble.phase == BlePhase.READY) ApexCyan.copy(.14f)
                        else Color.White.copy(.05f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Bluetooth,
                    null,
                    tint = if (ble.phase == BlePhase.READY) ApexCyan else ApexMuted
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("APEXDASH OLED", style = MaterialTheme.typography.titleLarge)
                Text(ble.status, color = ApexMuted, maxLines = 2)
            }
            Icon(Icons.Rounded.ChevronRight, null)
        }
        Spacer(Modifier.height(14.dp))
        LedBar(ble.phase == BlePhase.READY)
    }
}

@Composable
private fun LatestWinnerCard(data: DashboardState) {
    Column(Modifier.fillMaxWidth().apexPanel().padding(17.dp)) {
        SectionTitle("LAST CHECKERED FLAG", data.winner.raceName.uppercase())
        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                data.winner.code.ifBlank { data.winner.driver.take(3).uppercase() },
                color = ApexRedBright,
                fontWeight = FontWeight.Black,
                fontSize = 32.sp
            )
            Spacer(Modifier.width(14.dp))
            Column {
                Text(data.winner.driver, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(data.winner.team, color = ApexMuted)
            }
        }
    }
}

@Composable
private fun DriverSignalCard(driver: DriverStanding) {
    Column(
        Modifier
            .width(170.dp)
            .apexPanel()
            .padding(14.dp)
    ) {
        Row {
            Text("P${driver.position}", color = ApexRedBright, style = MaterialTheme.typography.labelLarge)
            Spacer(Modifier.weight(1f))
            Text("${driver.points} PTS", style = MaterialTheme.typography.labelLarge, color = ApexCyan)
        }
        Spacer(Modifier.height(22.dp))
        Text(driver.code, fontSize = 28.sp, fontWeight = FontWeight.Black)
        Text(driver.name, color = ApexMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
        Spacer(Modifier.height(10.dp))
        LedBar(driver.position == "1")
    }
}

@Composable
private fun LeaderSpotlight(driver: DriverStanding?) {
    if (driver == null) return
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    listOf(ApexPanel, Color(0xFF250705), ApexPanel)
                ),
                RoundedCornerShape(18.dp)
            )
            .border(1.dp, ApexRed.copy(.35f), RoundedCornerShape(18.dp))
            .padding(20.dp)
    ) {
        Text("CHAMPIONSHIP LEADER", style = MaterialTheme.typography.labelLarge, color = ApexRedBright)
        Spacer(Modifier.height(8.dp))
        Text(driver.name.uppercase(), style = MaterialTheme.typography.headlineLarge)
        Text("${driver.nationality.uppercase()} / ${driver.team.uppercase()}", color = ApexMuted)
        Spacer(Modifier.height(18.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric("${driver.points}", "POINTS", Modifier.weight(1f))
            Metric("${driver.wins}", "WINS", Modifier.weight(1f))
            Metric("#${driver.position}", "RANK", Modifier.weight(1f))
        }
    }
}

@Composable
private fun DataScreen(
    data: DashboardState,
    ble: ApexBleState,
    sendToDash: (String) -> Unit
) {
    var selected by rememberSaveable { mutableStateOf(DataPage.NEXT) }
    Box(Modifier.fillMaxSize()) {
        Image(
            painter = painterResource(com.apexdash.app.R.drawable.fg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer(alpha = .13f)
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(.6f)))
        Column(Modifier.fillMaxSize()) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(DataPage.entries) { page ->
                PageChip(page, selected == page) { selected = page }
            }
        }
        AnimatedContent(
            targetState = selected,
            transitionSpec = {
                (fadeIn(tween(240)) + slideInHorizontally { it / 10 })
                    .togetherWith(fadeOut(tween(160)))
            },
            modifier = Modifier.fillMaxSize(),
            label = "dataPage"
        ) { page ->
            LazyColumn(
                Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 18.dp, end = 18.dp, bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Column {
                        Column {
                            Text(page.title.uppercase(), style = MaterialTheme.typography.headlineLarge)
                            Text(page.subtitle, color = ApexMuted)
                        }
                        Spacer(Modifier.height(12.dp))
                        Row {
                            Button(
                                onClick = { sendToDash(page.command) },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (ble.phase == BlePhase.READY) ApexRed else ApexPanelHigh
                                )
                            ) {
                                Icon(Icons.Rounded.Memory, null, Modifier.size(17.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("SHOW ON OLED")
                            }
                        }
                    }
                }
                when (page) {
                    DataPage.NEXT -> item { NextRaceDetail(data.nextRace) }
                    DataPage.DRIVERS -> items(data.drivers) { DriverRow(it) }
                    DataPage.TEAMS -> items(data.constructors) { ConstructorRow(it) }
                    DataPage.WINNER -> item { WinnerDetail(data) }
                    DataPage.PODIUMS -> items(data.podiumHistory) {
                        PodiumHistoryCard(it)
                    }
                    DataPage.CALENDAR -> items(data.calendar) { CalendarRow(it) }
                    DataPage.QUALIFYING -> items(data.qualifying) { QualifyingRow(it) }
                }
                if (data.isLoading) {
                    item {
                        Box(Modifier.fillMaxWidth().height(120.dp), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun PageChip(page: DataPage, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) ApexRed else ApexPanel)
            .border(1.dp, if (selected) ApexRedBright else Color.White.copy(.08f), RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(page.icon, null, Modifier.size(17.dp))
        Spacer(Modifier.width(7.dp))
        Text(page.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
    }
}

@Composable
private fun NextRaceDetail(race: RaceInfo) {
    Column(Modifier.fillMaxWidth().apexPanel().padding(20.dp)) {
        Text("NEXT EVENT", style = MaterialTheme.typography.labelLarge, color = ApexCyan)
        Text(race.name.uppercase(), style = MaterialTheme.typography.headlineLarge)
        Spacer(Modifier.height(6.dp))
        Text("${race.circuit} · ${race.locality}", color = ApexMuted)
        Spacer(Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Metric(formatDate(race.date), "RACE DATE", Modifier.weight(1f))
            Metric(race.timeUtc.take(5).ifBlank { "TBC" }, "UTC START", Modifier.weight(1f))
        }
    }
}

@Composable
private fun DriverRow(driver: DriverStanding) {
    Row(
        Modifier.fillMaxWidth().apexPanel().padding(14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        PositionHex(driver.position, driver.position == "1")
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(driver.name.uppercase(), fontWeight = FontWeight.Bold)
            Text("${driver.code} · ${driver.team}", color = ApexMuted, fontSize = 12.sp)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(driver.points, fontFamily = ApexFontFamily, fontWeight = FontWeight.Black, fontSize = 19.sp)
            Text("POINTS", style = MaterialTheme.typography.labelLarge, color = ApexCyan, fontSize = 8.sp)
        }
    }
}

@Composable
private fun ConstructorRow(team: ConstructorStanding) {
    Row(Modifier.fillMaxWidth().apexPanel().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("P${team.position}", color = ApexRedBright, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(team.name.uppercase(), fontWeight = FontWeight.Bold)
            Text(team.nationality, color = ApexMuted)
        }
        Text("${team.points} PTS", color = ApexCyan, style = MaterialTheme.typography.labelLarge)
    }
}

@Composable
private fun CalendarRow(race: RaceInfo) {
    Row(Modifier.fillMaxWidth().apexPanel().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("R${race.round}", color = ApexRedBright, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.width(15.dp))
        Column(Modifier.weight(1f)) {
            Text(race.name.uppercase(), fontWeight = FontWeight.Bold)
            Text("${race.locality}, ${race.country}", color = ApexMuted)
        }
        Text(formatDate(race.date), fontFamily = ApexFontFamily, fontSize = 12.sp)
    }
}

@Composable
private fun QualifyingRow(result: QualifyingResult) {
    Row(Modifier.fillMaxWidth().apexPanel().padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        PositionHex(result.position, result.position == "1")
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text("${result.code} · ${result.driver}", fontWeight = FontWeight.Bold)
            Text(result.team, color = ApexMuted)
        }
        Text(result.time, fontFamily = ApexFontFamily, color = ApexCyan)
    }
}

@Composable
private fun WinnerDetail(data: DashboardState) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(
                Brush.linearGradient(listOf(Color(0xFF2C0504), ApexPanel, ApexPanel)),
                RoundedCornerShape(18.dp)
            )
            .border(1.dp, ApexRed.copy(.5f), RoundedCornerShape(18.dp))
            .padding(22.dp)
    ) {
        Text(data.winner.raceName.uppercase(), color = ApexMuted, style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(18.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("#${data.winner.number}", color = ApexRedBright, fontSize = 38.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.width(18.dp))
            Column {
                Text(data.winner.driver.uppercase(), style = MaterialTheme.typography.headlineMedium)
                Text(data.winner.team, color = ApexCyan)
            }
        }
        Spacer(Modifier.height(18.dp))
        Text("WINNER · ${formatDate(data.winner.date)}", style = MaterialTheme.typography.labelLarge)
        if (data.podium.isNotEmpty()) {
            Spacer(Modifier.height(20.dp))
            HorizontalDivider(color = Color.White.copy(.1f))
            Spacer(Modifier.height(12.dp))
            data.podium.take(3).forEach { finish ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PositionHex(finish.position, finish.position == "1")
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${finish.code} · ${finish.driver}", fontWeight = FontWeight.Bold)
                        Text(finish.team, color = ApexMuted, fontSize = 12.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(finish.time, color = ApexCyan, fontFamily = ApexFontFamily)
                        Text("${finish.points} PTS", color = ApexMuted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun PodiumHistoryCard(race: RacePodium) {
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, Color.White.copy(.1f), RoundedCornerShape(18.dp))
    ) {
        Image(
            painter = painterResource(com.apexdash.app.R.drawable.bg),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize().graphicsLayer(alpha = .27f)
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(.92f), Color.Black.copy(.68f), ApexRed.copy(.18f))
                    )
                )
        )
        Column(Modifier.fillMaxWidth().padding(18.dp)) {
            Column {
                Text("ROUND ${race.round} · ${formatDate(race.date)}", color = ApexRedBright, style = MaterialTheme.typography.labelLarge)
                Text(race.raceName.uppercase(), style = MaterialTheme.typography.headlineMedium)
            }
            Spacer(Modifier.height(12.dp))
            race.finishers.forEach { finish ->
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PositionHex(finish.position, finish.position == "1")
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("${finish.code} · ${finish.driver}", fontWeight = FontWeight.Bold)
                        Text(finish.team, color = ApexMuted, fontSize = 12.sp)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(finish.time, color = ApexCyan, fontFamily = ApexFontFamily)
                        Text("${finish.points} PTS", color = ApexMuted, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun GarageScreen(
    ble: ApexBleState,
    canExportStory: Boolean,
    exportStory: () -> Unit,
    requestBluetooth: () -> Unit,
    disconnect: () -> Unit,
    sendToDash: (String) -> Boolean
) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("HARDWARE CONTROL", style = MaterialTheme.typography.labelLarge, color = ApexRedBright)
            Text("ESP32 OLED SETTINGS", style = MaterialTheme.typography.headlineLarge)
        }
        item {
            Column(Modifier.fillMaxWidth().apexPanel().padding(18.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(54.dp)
                            .background(ApexCyan.copy(.12f), RoundedCornerShape(14.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Memory, null, tint = ApexCyan, modifier = Modifier.size(30.dp))
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text("apexdash", style = MaterialTheme.typography.headlineMedium)
                        Text(ble.status, color = ApexMuted)
                    }
                    StatusPill(
                        if (ble.phase == BlePhase.READY) "LIVE" else ble.phase.name,
                        ble.phase == BlePhase.READY
                    )
                }
                Spacer(Modifier.height(18.dp))
                LedBar(ble.phase == BlePhase.READY)
                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = if (ble.phase == BlePhase.READY) disconnect else requestBluetooth,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (ble.phase == BlePhase.READY) ApexPanelHigh else ApexRed
                    )
                ) {
                    Icon(Icons.Rounded.Bluetooth, null)
                    Spacer(Modifier.width(8.dp))
                    Text(if (ble.phase == BlePhase.READY) "DISCONNECT" else "FIND & CONNECT APEXDASH")
                }
            }
        }
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF360604), ApexPanelHigh, ApexPanel)
                        ),
                        RoundedCornerShape(18.dp)
                    )
                    .border(1.dp, ApexRed.copy(.45f), RoundedCornerShape(18.dp))
                    .padding(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Share, null, tint = ApexRedBright)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("STORY STUDIO", color = ApexRedBright, style = MaterialTheme.typography.labelLarge)
                        Text("LATEST PODIUM", style = MaterialTheme.typography.headlineMedium)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    "Create a 1080 × 1920 race result image ready for Instagram.",
                    color = ApexMuted
                )
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = exportStory,
                    enabled = canExportStory,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = ApexRed)
                ) {
                    Icon(Icons.Rounded.Share, null, Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("EXPORT PODIUM STORY")
                }
            }
        }
        item { SectionTitle("APEX ECOSYSTEM", "EXPLORE MORE") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GarageLinkCard(
                    icon = Icons.Rounded.Language,
                    title = "OFFICIAL WEBSITE",
                    subtitle = "apexdashf1.netlify.app",
                    onClick = { uriHandler.openUri("https://apexdashf1.netlify.app/") }
                )
                GarageLinkCard(
                    icon = Icons.AutoMirrored.Rounded.OpenInNew,
                    title = "NEED AN F1 COMPANION?",
                    subtitle = "View the F1 Dashboard IoT project",
                    onClick = {
                        uriHandler.openUri(
                            "https://github.com/ashish22cse221/f1_dashboard_iot_apk"
                        )
                    }
                )
            }
        }
        item { SectionTitle("SCREEN SELECTOR", "PUSH A PAGE TO THE OLED") }
        item {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                DataPage.entries.chunked(2).forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        row.forEach { page ->
                            Row(
                                Modifier
                                    .weight(1f)
                                    .apexPanel()
                                    .clickable {
                                        if (!sendToDash(page.command)) {
                                            Toast.makeText(context, "Connect apexdash first", Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(page.icon, null, tint = ApexCyan)
                                Spacer(Modifier.width(9.dp))
                                Text(page.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                        if (row.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().apexPanel().padding(18.dp)) {
                SectionTitle("SIGNAL INTEGRITY", "BLE CONTROL / WI-FI DATA")
                Spacer(Modifier.height(14.dp))
                SignalRow(Icons.Rounded.Bluetooth, "BLUETOOTH", ble.phase.name, ble.phase == BlePhase.READY)
                HorizontalDivider(Modifier.padding(vertical = 12.dp), color = Color.White.copy(.08f))
                SignalRow(Icons.Rounded.Wifi, "DEVICE FALLBACK", "AUTO", true)
            }
        }
    }
}

@Composable
private fun GarageLinkCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .apexPanel()
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(44.dp)
                .background(ApexRed.copy(.16f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, tint = ApexRedBright)
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Bold)
            Text(subtitle, color = ApexMuted, fontSize = 12.sp)
        }
        Icon(Icons.AutoMirrored.Rounded.OpenInNew, "Open link", tint = ApexCyan)
    }
}

@Composable
private fun SettingsScreen(
    refreshMinutes: Int,
    setRefreshMinutes: (Int) -> Unit,
    soundEnabled: Boolean,
    setSoundEnabled: (Boolean) -> Unit,
    isCached: Boolean
) {
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text("SYSTEM CONFIGURATION", style = MaterialTheme.typography.labelLarge, color = ApexRedBright)
            Text("APEX SETTINGS", style = MaterialTheme.typography.headlineLarge)
        }
        item {
            Row(
                Modifier.fillMaxWidth().apexPanel().padding(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                    null,
                    tint = if (soundEnabled) ApexCyan else ApexMuted
                )
                Spacer(Modifier.width(13.dp))
                Column(Modifier.weight(1f)) {
                    Text("APP SOUND", fontWeight = FontWeight.Bold)
                    Text(
                        if (soundEnabled) "Music and intro audio · 30%" else "Music and intro audio muted",
                        color = ApexMuted,
                        fontSize = 12.sp
                    )
                }
                Switch(checked = soundEnabled, onCheckedChange = setSoundEnabled)
            }
        }
        item {
            Column(Modifier.fillMaxWidth().apexPanel().padding(18.dp)) {
                SectionTitle("JOLPICA REFRESH", "FOREGROUND CALL LIMIT")
                Spacer(Modifier.height(14.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(5, 15, 30, 60)) { minutes ->
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (refreshMinutes == minutes) ApexRed else ApexPanelHigh)
                                .clickable { setRefreshMinutes(minutes) }
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Text(
                                "$minutes MIN",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    "Automatic refresh runs while the app is open. Manual refresh is always available.",
                    color = ApexMuted
                )
            }
        }
        item {
            Column(Modifier.fillMaxWidth().apexPanel().padding(18.dp)) {
                SettingRow(Icons.Rounded.Wifi, "Data source", "Jolpica F1 API")
                HorizontalDivider(Modifier.padding(vertical = 13.dp), color = Color.White.copy(.08f))
                SettingRow(Icons.Rounded.Memory, "Offline cache", if (isCached) "In use" else "Ready")
                HorizontalDivider(Modifier.padding(vertical = 13.dp), color = Color.White.copy(.08f))
                SettingRow(Icons.Rounded.Bluetooth, "Dashboard protocol", "BLE UART")
            }
        }
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(ApexRed.copy(.12f), RoundedCornerShape(18.dp))
                    .border(1.dp, ApexRed.copy(.32f), RoundedCornerShape(18.dp))
                    .padding(18.dp)
            ) {
                Text("APEX DASH 1.0", style = MaterialTheme.typography.labelLarge, color = ApexRedBright)
                Spacer(Modifier.height(8.dp))
                Text(
                    "A native F1 companion built for the apexdash ESP32 OLED ecosystem.",
                    color = ApexMuted
                )
            }
        }
    }
}

@Composable
private fun Metric(value: String, label: String, modifier: Modifier = Modifier) {
    Column(
        modifier
            .background(Color.Black.copy(.36f), RoundedCornerShape(10.dp))
            .padding(12.dp)
    ) {
        Text(value, fontFamily = ApexFontFamily, fontWeight = FontWeight.Black, fontSize = 19.sp)
        Text(label, style = MaterialTheme.typography.labelLarge, color = ApexMuted, fontSize = 8.sp)
    }
}

@Composable
private fun PositionHex(value: String, first: Boolean) {
    Box(
        Modifier
            .size(42.dp)
            .graphicsLayer {
                rotationZ = -5f
            }
            .background(if (first) ApexRed else ApexPanelHigh, RoundedCornerShape(9.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(value, fontWeight = FontWeight.Black, fontFamily = ApexFontFamily)
    }
}

@Composable
private fun SectionTitle(kicker: String, title: String) {
    Column {
        Text(kicker, style = MaterialTheme.typography.labelLarge, color = ApexRedBright, fontSize = 9.sp)
        Text(title, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp)
    }
}

@Composable
private fun StatusPill(label: String, active: Boolean) {
    Row(
        Modifier
            .background(
                if (active) ApexCyan.copy(.12f) else Color.White.copy(.06f),
                RoundedCornerShape(50)
            )
            .border(
                1.dp,
                if (active) ApexCyan.copy(.45f) else Color.White.copy(.1f),
                RoundedCornerShape(50)
            )
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(6.dp).background(if (active) ApexCyan else ApexMuted, CircleShape))
        Spacer(Modifier.width(6.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, fontSize = 8.sp)
    }
}

@Composable
private fun LedBar(active: Boolean) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        repeat(18) { index ->
            Box(
                Modifier
                    .weight(1f)
                    .height(4.dp)
                    .background(
                        if (active && index < 14) {
                            if (index > 10) ApexRedBright else ApexCyan
                        } else Color.White.copy(.08f),
                        RoundedCornerShape(2.dp)
                    )
            )
        }
    }
}

@Composable
private fun SignalRow(icon: ImageVector, label: String, value: String, active: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = if (active) ApexCyan else ApexMuted)
        Spacer(Modifier.width(12.dp))
        Text(label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        Text(value, color = if (active) ApexCyan else ApexMuted, fontFamily = ApexFontFamily)
    }
}

@Composable
private fun SettingRow(icon: ImageVector, title: String, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = ApexCyan)
        Spacer(Modifier.width(13.dp))
        Text(title, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
        Text(value, color = ApexMuted)
    }
}

private fun Modifier.apexPanel(): Modifier = this
    .clip(RoundedCornerShape(16.dp))
    .background(
        Brush.linearGradient(
            listOf(ApexPanelHigh.copy(.94f), ApexPanel.copy(.98f))
        )
    )
    .border(1.dp, Color.White.copy(.075f), RoundedCornerShape(16.dp))

private fun Modifier.carbonGrid(): Modifier = drawBehind {
    drawRect(ApexBlack)
    val step = 8.dp.toPx()
    var x = 0f
    while (x < size.width) {
        drawLine(Color.White.copy(.012f), Offset(x, 0f), Offset(x, size.height), 1f)
        x += step
    }
    var y = 0f
    while (y < size.height) {
        drawLine(Color.White.copy(.012f), Offset(0f, y), Offset(size.width, y), 1f)
        y += step
    }
}

private fun formatDate(raw: String): String = runCatching {
    LocalDate.parse(raw).format(DateTimeFormatter.ofPattern("dd MMM"))
}.getOrDefault(raw.ifBlank { "TBC" })

private fun countdown(race: RaceInfo): Triple<String, String, String> {
    val instant = runCatching {
        val time = race.timeUtc.ifBlank { "00:00:00" }.take(8)
        Instant.parse("${race.date}T${time}Z")
    }.getOrElse {
        return Triple("--", "--", "--")
    }
    val duration = Duration.between(Instant.now(), instant)
    if (duration.isNegative) return Triple("00", "00", "00")
    val days = duration.toDays()
    val hours = duration.minusDays(days).toHours()
    val minutes = duration.minusDays(days).minusHours(hours).toMinutes()
    return Triple(
        days.coerceAtMost(99).toString().padStart(2, '0'),
        hours.toString().padStart(2, '0'),
        minutes.toString().padStart(2, '0')
    )
}
