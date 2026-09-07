const API_BASE = "https://api.jolpi.ca/ergast/f1";
const CACHE_KEY = "apexdash.web.cache.v1";

// Resolve assets from this script so music also works on nested website pages.
const musicRoot = new URL("../IMAGES/", document.currentScript.src);
const musicTracks = ["BGM 1.mp3", "BGM2.mp3"];
const music = new Audio();
music.preload = "none";
music.volume = 0.3;
let musicIndex = 0;
let musicEnabled = true;
let musicPending = false;
try { musicEnabled = localStorage.getItem("apexdash.bgm") !== "off"; } catch {}
music.src = new URL(musicTracks[musicIndex], musicRoot).href;
const musicToggle = document.createElement("button");
musicToggle.type = "button";
musicToggle.className = "bgm-toggle";
document.body.append(musicToggle);
function updateMusicToggle() {
  const playing = !music.paused && !music.ended;
  musicToggle.setAttribute("aria-pressed", String(playing));
  const label = playing ? "Turn background music off" : "Turn background music on";
  musicToggle.setAttribute("aria-label", label);
  musicToggle.title = label;
  musicToggle.innerHTML = `<span class="material-symbols-outlined" aria-hidden="true">${playing ? "volume_up" : "volume_off"}</span><span>${playing ? "BGM ON" : "BGM OFF"}</span>`;
}
async function startMusic() {
  if (!musicEnabled || musicPending) return;
  musicPending = true;
  try {
    await music.play();
    if (!musicEnabled) music.pause();
  } catch {
    // Audible autoplay may require a user gesture. The toggle remains available.
  } finally {
    musicPending = false;
    updateMusicToggle();
  }
}
music.addEventListener("ended", () => {
  musicIndex = (musicIndex + 1) % musicTracks.length;
  music.src = new URL(musicTracks[musicIndex], musicRoot).href;
  startMusic();
});
for (const event of ["play", "pause", "error"]) music.addEventListener(event, updateMusicToggle);
musicToggle.addEventListener("click", () => {
  musicEnabled = music.paused;
  try { localStorage.setItem("apexdash.bgm", musicEnabled ? "on" : "off"); } catch {}
  if (musicEnabled) startMusic();
  else music.pause();
  updateMusicToggle();
});
function unlockMusic(event) {
  if (!musicToggle.contains(event.target) && music.paused) startMusic();
}
document.addEventListener("click", unlockMusic);
document.addEventListener("keydown", unlockMusic);
updateMusicToggle();
startMusic();

const fallback = {
  nextRace: {
    round: "12",
    name: "British Grand Prix",
    circuit: "Silverstone Circuit",
    locality: "Silverstone",
    country: "United Kingdom",
    date: "2026-07-12",
    timeUtc: "14:00:00"
  },
  calendar: [
    { round: "12", name: "British Grand Prix", circuit: "Silverstone Circuit", locality: "Silverstone", country: "United Kingdom", date: "2026-07-12", timeUtc: "14:00:00" },
    { round: "13", name: "Belgian Grand Prix", circuit: "Circuit de Spa-Francorchamps", locality: "Spa", country: "Belgium", date: "2026-07-26", timeUtc: "13:00:00" },
    { round: "14", name: "Hungarian Grand Prix", circuit: "Hungaroring", locality: "Budapest", country: "Hungary", date: "2026-08-02", timeUtc: "13:00:00" }
  ],
  drivers: [
    { position: "1", code: "NOR", name: "Lando Norris", nationality: "British", team: "McLaren", points: "176", wins: "4" },
    { position: "2", code: "PIA", name: "Oscar Piastri", nationality: "Australian", team: "McLaren", points: "166", wins: "3" },
    { position: "3", code: "VER", name: "Max Verstappen", nationality: "Dutch", team: "Red Bull", points: "155", wins: "2" },
    { position: "4", code: "LEC", name: "Charles Leclerc", nationality: "Monegasque", team: "Ferrari", points: "123", wins: "1" },
    { position: "5", code: "HAM", name: "Lewis Hamilton", nationality: "British", team: "Ferrari", points: "111", wins: "0" }
  ],
  constructors: [
    { position: "1", name: "McLaren", nationality: "British", points: "342", wins: "7" },
    { position: "2", name: "Ferrari", nationality: "Italian", points: "234", wins: "1" },
    { position: "3", name: "Red Bull", nationality: "Austrian", points: "210", wins: "2" },
    { position: "4", name: "Mercedes", nationality: "German", points: "188", wins: "1" }
  ],
  winner: {
    raceName: "Austrian Grand Prix",
    driver: "Lando Norris",
    code: "NOR",
    team: "McLaren",
    date: "2026-07-05",
    number: "4"
  },
  qualifying: [
    { position: "1", code: "NOR", driver: "Lando Norris", team: "McLaren", time: "1:03.971" },
    { position: "2", code: "VER", driver: "Max Verstappen", team: "Red Bull", time: "1:04.103" },
    { position: "3", code: "PIA", driver: "Oscar Piastri", team: "McLaren", time: "1:04.211" }
  ]
};

document.addEventListener("DOMContentLoaded", async () => {
  const cached = readCache();
  render(cached || fallback, cached ? "Cached" : "Demo");
  const data = await loadDashboardData();
  render(data, data.isFallback ? "Demo" : data.isCached ? "Cached" : "Online");
});

async function loadDashboardData() {
  const tasks = {
    nextRace: fetchJson(`${API_BASE}/current/next.json`).then(parseRaces).then((r) => r[0]),
    calendar: fetchJson(`${API_BASE}/current.json?limit=100`).then(parseRaces),
    drivers: fetchJson(`${API_BASE}/current/driverstandings.json?limit=20`).then(parseDrivers),
    constructors: fetchJson(`${API_BASE}/current/constructorstandings.json?limit=20`).then(parseConstructors),
    winner: fetchJson(`${API_BASE}/current/last/results/1.json`).then(parseWinner),
    qualifying: fetchJson(`${API_BASE}/current/last/qualifying.json?limit=10`).then(parseQualifying)
  };

  const result = { ...(readCache() || fallback) };
  let success = 0;
  for (const [key, promise] of Object.entries(tasks)) {
    try {
      const value = await promise;
      if (value && (!Array.isArray(value) || value.length)) {
        result[key] = value;
        success += 1;
      }
    } catch {
      // The dashboard can still run from cache or demo data.
    }
  }

  result.lastUpdated = new Date().toISOString();
  result.isCached = success < Object.keys(tasks).length;
  result.isFallback = success === 0 && !readCache();
  if (success > 0) writeCache(result);
  return result;
}

async function fetchJson(url) {
  const response = await fetch(url, {
    headers: { Accept: "application/json" }
  });
  if (!response.ok) throw new Error(`Jolpica request failed: ${response.status}`);
  return response.json();
}

function parseRaces(root) {
  const races = root?.MRData?.RaceTable?.Races || [];
  return races.map((race) => ({
    round: race.round || "",
    name: race.raceName || "Grand Prix",
    circuit: race.Circuit?.circuitName || "TBC",
    locality: race.Circuit?.Location?.locality || "TBC",
    country: race.Circuit?.Location?.country || "TBC",
    date: race.date || "",
    timeUtc: (race.time || "").replace("Z", "")
  }));
}

function parseDrivers(root) {
  const rows = root?.MRData?.StandingsTable?.StandingsLists?.[0]?.DriverStandings || [];
  return rows.map((item) => {
    const driver = item.Driver || {};
    const team = item.Constructors?.[0] || {};
    const family = driver.familyName || "";
    return {
      position: item.position || "",
      code: driver.code || family.slice(0, 3).toUpperCase(),
      name: `${driver.givenName || ""} ${family}`.trim(),
      nationality: driver.nationality || "",
      team: team.name || "TBC",
      points: item.points || "0",
      wins: item.wins || "0"
    };
  });
}

function parseConstructors(root) {
  const rows = root?.MRData?.StandingsTable?.StandingsLists?.[0]?.ConstructorStandings || [];
  return rows.map((item) => ({
    position: item.position || "",
    name: item.Constructor?.name || "TBC",
    nationality: item.Constructor?.nationality || "",
    points: item.points || "0",
    wins: item.wins || "0"
  }));
}

function parseWinner(root) {
  const race = root?.MRData?.RaceTable?.Races?.[0];
  const result = race?.Results?.[0];
  const driver = result?.Driver || {};
  return {
    raceName: race?.raceName || "Latest result unavailable",
    driver: `${driver.givenName || ""} ${driver.familyName || ""}`.trim() || "TBC",
    code: driver.code || "TBC",
    team: result?.Constructor?.name || "TBC",
    date: race?.date || "",
    number: result?.number || "--"
  };
}

function parseQualifying(root) {
  const race = root?.MRData?.RaceTable?.Races?.[0];
  const rows = race?.QualifyingResults || [];
  return rows.map((item) => {
    const driver = item.Driver || {};
    return {
      position: item.position || "",
      code: driver.code || "",
      driver: `${driver.givenName || ""} ${driver.familyName || ""}`.trim(),
      team: item.Constructor?.name || "TBC",
      time: item.Q3 || item.Q2 || item.Q1 || "No time"
    };
  });
}

function render(data, statusLabel) {
  setText("[data-next-name]", data.nextRace?.name || "Next race unavailable");
  setText("[data-next-place]", `${data.nextRace?.circuit || "TBC"} | ${data.nextRace?.locality || "TBC"}, ${data.nextRace?.country || "TBC"}`);
  setCountdown(data.nextRace);
  setStatus(statusLabel);

  setText("[data-winner-number]", data.winner?.number ? `#${data.winner.number}` : "--");
  setText("[data-winner-driver]", data.winner?.driver || "Latest winner unavailable");
  setText("[data-winner-detail]", `${data.winner?.raceName || "Race"} | ${data.winner?.team || "Team"} | ${formatDate(data.winner?.date)}`);

  renderDriverStrip(data.drivers || []);
  renderStandings(data);
  renderCalendar(data);
  renderDriversPage(data);
}

function renderDriverStrip(drivers) {
  const root = document.querySelector("[data-driver-strip]");
  if (!root) return;
  root.innerHTML = drivers.slice(0, 5).map((driver) => `
    <article class="driver-card">
      <span class="pos">P${escapeHtml(driver.position)}</span>
      <h3>${escapeHtml(driver.code || driver.name)}</h3>
      <p>${escapeHtml(driver.name)}</p>
      <strong class="points">${escapeHtml(driver.points)} PTS</strong>
    </article>
  `).join("");
}

function renderStandings(data) {
  const driverRoot = document.querySelector("[data-driver-table]");
  if (driverRoot) driverRoot.innerHTML = tableHeader("Driver", "Team") + data.drivers.map(driverRow).join("");

  const constructorRoot = document.querySelector("[data-constructor-table]");
  if (constructorRoot) constructorRoot.innerHTML = tableHeader("Constructor", "Nation") + data.constructors.map(teamRow).join("");
}

function tableHeader(first, second) {
  return `<div class="table-row header"><span>Pos</span><span>${first}</span><span>${second}</span><span>Points</span><span>Wins</span></div>`;
}

function driverRow(driver) {
  return `<div class="table-row">
    <span class="pos">P${escapeHtml(driver.position)}</span>
    <strong>${escapeHtml(driver.name)} <span class="muted">(${escapeHtml(driver.code)})</span></strong>
    <span>${escapeHtml(driver.team)}</span>
    <span class="points">${escapeHtml(driver.points)}</span>
    <span>${escapeHtml(driver.wins)}</span>
  </div>`;
}

function teamRow(team) {
  return `<div class="table-row">
    <span class="pos">P${escapeHtml(team.position)}</span>
    <strong>${escapeHtml(team.name)}</strong>
    <span>${escapeHtml(team.nationality)}</span>
    <span class="points">${escapeHtml(team.points)}</span>
    <span>${escapeHtml(team.wins)}</span>
  </div>`;
}

function renderCalendar(data) {
  const list = document.querySelector("[data-calendar-list]");
  if (list) {
    list.innerHTML = data.calendar.map((race) => `
      <article class="race-row">
        <span class="round">ROUND ${escapeHtml(race.round)}</span>
        <div>
          <h3>${escapeHtml(race.name)}</h3>
          <p class="muted">${escapeHtml(race.circuit)} | ${escapeHtml(race.locality)}, ${escapeHtml(race.country)}</p>
        </div>
        <div class="points">${formatDate(race.date)} | ${escapeHtml((race.timeUtc || "TBC").slice(0, 5))} UTC</div>
      </article>
    `).join("");
  }

  const q = document.querySelector("[data-qualifying-list]");
  if (q) {
    q.innerHTML = data.qualifying.map((item) => `
      <article class="race-row">
        <span class="round">P${escapeHtml(item.position)}</span>
        <div>
          <h3>${escapeHtml(item.code)} | ${escapeHtml(item.driver)}</h3>
          <p class="muted">${escapeHtml(item.team)}</p>
        </div>
        <div class="points">${escapeHtml(item.time)}</div>
      </article>
    `).join("");
  }
}

function renderDriversPage(data) {
  const select = document.querySelector("[data-driver-select]");
  const focus = document.querySelector("[data-driver-focus]");
  if (!select || !focus) return;

  select.innerHTML = data.drivers.map((driver, index) => `<option value="${index}">${escapeHtml(driver.position)} - ${escapeHtml(driver.name)}</option>`).join("");
  const draw = () => {
    const driver = data.drivers[Number(select.value)] || data.drivers[0] || fallback.drivers[0];
    focus.innerHTML = `
      <div class="monogram"><span>${escapeHtml((driver.code || "F1").slice(0, 3))}</span></div>
      <article class="panel full">
        <p class="eyebrow">Driver focus</p>
        <h2>${escapeHtml(driver.name)}</h2>
        <p class="muted">${escapeHtml(driver.nationality)} | ${escapeHtml(driver.team)}</p>
        <div class="metrics-grid">
          <div class="metric"><strong>P${escapeHtml(driver.position)}</strong><span>Standing</span></div>
          <div class="metric"><strong>${escapeHtml(driver.points)}</strong><span>Points</span></div>
          <div class="metric"><strong>${escapeHtml(driver.wins)}</strong><span>Wins</span></div>
        </div>
      </article>`;
  };
  select.onchange = draw;
  draw();
}

function setCountdown(race) {
  const root = document.querySelector("[data-countdown]");
  if (!root || !race?.date) return;
  const target = new Date(`${race.date}T${(race.timeUtc || "00:00:00").slice(0, 8)}Z`).getTime();
  const diff = Math.max(0, target - Date.now());
  const days = Math.floor(diff / 86400000);
  const hours = Math.floor((diff % 86400000) / 3600000);
  const minutes = Math.floor((diff % 3600000) / 60000);
  root.innerHTML = [
    [days, "Days"],
    [hours, "Hrs"],
    [minutes, "Min"]
  ].map(([value, label]) => `<div><strong>${String(value).padStart(2, "0")}</strong><span>${label}</span></div>`).join("");
}

function setText(selector, value) {
  document.querySelectorAll(selector).forEach((node) => { node.textContent = value; });
}

function setStatus(label) {
  const chip = document.getElementById("apiStatus");
  if (chip) chip.innerHTML = `<span></span>${label}`;
}

function formatDate(raw) {
  if (!raw) return "TBC";
  const date = new Date(`${raw}T00:00:00Z`);
  if (Number.isNaN(date.getTime())) return raw;
  return new Intl.DateTimeFormat("en", { day: "2-digit", month: "short", year: "numeric" }).format(date);
}

function readCache() {
  try {
    return JSON.parse(localStorage.getItem(CACHE_KEY));
  } catch {
    return null;
  }
}

function writeCache(data) {
  localStorage.setItem(CACHE_KEY, JSON.stringify(data));
}

function escapeHtml(value) {
  return String(value ?? "").replace(/[&<>"']/g, (char) => ({
    "&": "&amp;",
    "<": "&lt;",
    ">": "&gt;",
    '"': "&quot;",
    "'": "&#039;"
  }[char]));
}
