@file:OptIn(ExperimentalMaterial3Api::class)

package com.example.skidtider

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

enum class Kind { BIATHLON, CROSS_COUNTRY }

// ---- Svenska datum (egna listor, så att det ser likadant ut på alla telefoner) ----

private val MONTHS = listOf("jan", "feb", "mars", "apr", "maj", "juni", "juli", "aug", "sep", "okt", "nov", "dec")
private val WEEKDAYS = listOf("Mån", "Tis", "Ons", "Tor", "Fre", "Lör", "Sön")

private fun LocalDate.weekday() = WEEKDAYS[dayOfWeek.value - 1]
private fun LocalDate.dayMonth() = "$dayOfMonth ${MONTHS[monthValue - 1]}"
private fun dateRange(a: LocalDate?, b: LocalDate?): String = when {
    a == null || b == null -> ""
    a == b -> "${a.dayMonth()} ${a.year}"
    a.month == b.month -> "${a.dayOfMonth}–${b.dayMonth()} ${b.year}"
    else -> "${a.dayMonth()} – ${b.dayMonth()} ${b.year}"
}

private val TIME_LABEL = mapOf("W" to "Dam", "M" to "Herr", "Q" to "Kval.", "F" to "Final")
private val GROUP_NAME = mapOf("W" to "Damer", "M" to "Herrar", "X" to "Mix")
private val TECH_NAME = mapOf("C" to "Klassisk", "F" to "Fristil", "X" to "Skiathlon / mix")
private val TECH_SHORT = mapOf("C" to "Klassisk", "F" to "Fristil", "X" to "K + F")

private data class FilterOption(val key: String, val label: String)

private fun filtersFor(kind: Kind) = when (kind) {
    Kind.BIATHLON -> listOf(
        FilterOption("all", "Alla"), FilterOption("W", "Damer"), FilterOption("M", "Herrar"),
        FilterOption("X", "Mix"), FilterOption("upcoming", "Kommande"),
    )
    Kind.CROSS_COUNTRY -> listOf(
        FilterOption("all", "Alla"), FilterOption("C", "Klassisk"), FilterOption("F", "Fristil"),
        FilterOption("upcoming", "Kommande"),
    )
}

// ---- Appens ram: rubrik, två flikar och sidorna under dem ----

@Composable
fun SkidtiderApp(vm: ScheduleViewModel) {
    val p = LocalPalette.current
    val state by vm.state.collectAsState()
    // Uppdatera "pågår nu", "idag" och "klart" medan appen är öppen.
    val now by produceState(ZonedDateTime.now()) {
        while (true) { delay(30_000); value = ZonedDateTime.now() }
    }
    val pager = rememberPagerState { 2 }
    val scope = rememberCoroutineScope()
    val accent = if (pager.currentPage == 0) p.biathlon else p.crossCountry
    val tabs = listOf("Skidskytte", "Längdskidor")

    Column(Modifier.fillMaxSize().background(p.bg)) {
        Column(Modifier.background(p.surface).statusBarsPadding()) {
            val titleSize = 24.sp
            Row(
                Modifier.padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Skidikonen är lika hög som rubrikens text.
                Image(
                    painterResource(R.drawable.ic_skis), contentDescription = null,
                    modifier = Modifier.size(with(LocalDensity.current) { titleSize.toDp() }),
                )
                Spacer(Modifier.width(8.dp))
                Text("Skidtider", color = p.fg, fontSize = titleSize, fontWeight = FontWeight.Bold)
            }
            PrimaryTabRow(
                selectedTabIndex = pager.currentPage,
                containerColor = p.surface,
                contentColor = accent,
                indicator = {
                    TabRowDefaults.PrimaryIndicator(
                        Modifier.tabIndicatorOffset(pager.currentPage, matchContentSize = true),
                        width = Dp.Unspecified, color = accent,
                    )
                },
            ) {
                tabs.forEachIndexed { i, title ->
                    Tab(
                        selected = pager.currentPage == i,
                        onClick = { scope.launch { pager.animateScrollToPage(i) } },
                        selectedContentColor = accent,
                        unselectedContentColor = p.muted,
                        text = { Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) },
                    )
                }
            }
        }
        val schedule = state.schedule
        if (schedule == null) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("Laddar tider …", color = p.muted)
            }
        } else {
            HorizontalPager(pager, Modifier.fillMaxSize(), beyondViewportPageCount = 1) { page ->
                val kind = if (page == 0) Kind.BIATHLON else Kind.CROSS_COUNTRY
                SportPage(
                    kind = kind,
                    sport = if (page == 0) schedule.biathlon else schedule.crossCountry,
                    zone = schedule.zone,
                    updated = schedule.updated?.toLocalDate(),
                    now = now,
                    state = state,
                    onRefresh = vm::refresh,
                )
            }
        }
    }
}

// ---- En sport ----

private sealed interface Entry { val key: String }
private data class PhaseHeader(val title: String) : Entry { override val key = "phase-$title" }
private data class StopEntry(val stop: Stop, val races: List<Race>) : Entry {
    override val key = "stop-${stop.place}-${stop.firstDate}"
}

@Composable
private fun SportPage(
    kind: Kind, sport: Sport, zone: ZoneId, updated: LocalDate?, now: ZonedDateTime,
    state: UiState, onRefresh: () -> Unit,
) {
    val p = LocalPalette.current
    val accent = if (kind == Kind.BIATHLON) p.biathlon else p.crossCountry
    var filter by rememberSaveable(kind) { mutableStateOf("all") }
    var scrolledToNow by rememberSaveable(kind) { mutableStateOf(false) }
    val today = now.withZoneSameInstant(zone).toLocalDate()
    val next = sport.nextOrLive(now, zone)
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val entries = remember(sport, filter, now.toEpochSecond() / 60) {
        buildList<Entry> {
            for (phase in sport.phases) {
                val stops = phase.stops.mapNotNull { stop ->
                    if (stop.races.isEmpty()) {
                        // VM utan världscuplopp (Falun): visas utom när man filtrerar på stil.
                        val hide = filter in setOf("C", "F") ||
                            (filter == "upcoming" && stop.lastDate?.isBefore(today) == true)
                        if (hide) null else StopEntry(stop, emptyList())
                    } else {
                        val races = stop.races.filter { r ->
                            when (filter) {
                                "W", "M", "X" -> if (kind == Kind.BIATHLON) r.group == filter else r.tech == filter
                                "C", "F" -> r.tech == filter
                                "upcoming" -> r.status(now, zone, sport.liveMinutes) != Status.DONE
                                else -> true
                            }
                        }
                        if (races.isEmpty()) null else StopEntry(stop, races)
                    }
                }
                if (stops.isNotEmpty()) { add(PhaseHeader(phase.title)); addAll(stops) }
            }
        }
    }
    val indexOfNext = entries.indexOfFirst { it is StopEntry && it.stop == next?.first?.stop }
    // Står orten först i sin period, visa periodens rubrik också.
    val scrollTarget = if (indexOfNext > 0 && entries[indexOfNext - 1] is PhaseHeader) indexOfNext - 1 else indexOfNext

    // Första gången sidan visas: hoppa fram till tävlingsorten som är aktuell nu.
    LaunchedEffect(kind, indexOfNext) {
        if (!scrolledToNow && scrollTarget > 0) {
            listState.scrollToItem(scrollTarget)
            scrolledToNow = true
        }
    }

    Column(Modifier.fillMaxSize()) {
        NextBanner(next, zone, today, accent) {
            if (scrollTarget >= 0) scope.launch { listState.animateScrollToItem(scrollTarget) }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            for (f in filtersFor(kind)) {
                FilterChip(
                    selected = filter == f.key,
                    onClick = { filter = f.key },
                    label = { Text(f.label) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = accent, selectedLabelColor = Color.White,
                        containerColor = p.surface, labelColor = p.fg,
                    ),
                )
            }
        }
        PullToRefreshBox(
            isRefreshing = state.refreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize(),
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                for (e in entries) when (e) {
                    is PhaseHeader -> item(key = e.key) {
                        Text(
                            e.title.uppercase(), color = accent, fontSize = 13.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 1.sp,
                            modifier = Modifier.fillMaxWidth().padding(start = 4.dp, top = 10.dp),
                        )
                    }
                    is StopEntry -> item(key = e.key) {
                        StopCard(kind, e.stop, e.races, sport, zone, now, next, accent)
                    }
                }
                item(key = "footer") { Footer(sport, updated, state) }
            }
        }
    }
}

@Composable
private fun NextBanner(next: Pair<RaceAt, Status>?, zone: ZoneId, today: LocalDate, accent: Color, onClick: () -> Unit) {
    val p = LocalPalette.current
    val live = next?.second == Status.LIVE
    val color = if (live) p.live else accent
    Surface(
        color = color.copy(alpha = 0.12f),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth().padding(12.dp).clickable(enabled = next != null, onClick = onClick),
    ) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                if (next == null) {
                    Text("Säsongen är slut", color = p.fg, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    return@Column
                }
                val (at, status) = next
                val r = at.race
                val days = ChronoUnit.DAYS.between(today, r.date)
                val first = r.times.first().time.toString()
                val whenText = when {
                    status == Status.LIVE -> "Pågår nu"
                    days == 0L -> "Idag $first"
                    days == 1L -> "Imorgon $first"
                    else -> "Om $days dagar"
                }
                Text("$whenText · ${at.stop.place}", color = color, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                val who = r.group?.let { GROUP_NAME[it] } ?: r.tech?.let { TECH_NAME[it] }
                Text(
                    listOfNotNull("${r.date.weekday()} ${r.date.dayMonth()}", timesPlain(r), r.name, who).joinToString(" · "),
                    color = p.fg, fontSize = 14.sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
                )
                changeText(r)?.let { Text("Ändrad tid · $it", color = p.mixed, fontSize = 13.sp, fontWeight = FontWeight.SemiBold) }
                at.stop.tv?.let { Text("TV: $it", color = p.muted, fontSize = 13.sp) }
            }
            if (next != null) Text("Visa ›", color = color, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }
    }
}

private fun timesPlain(r: Race) =
    r.times.joinToString(", ") { t -> listOfNotNull(t.label?.let { TIME_LABEL[it] }, t.time.toString()).joinToString(" ") }

/** T.ex. "Tidigare Dam 10:15" eller "Tidigare sön 3 jan 11:35". Null om inget har ändrats. */
private fun changeText(r: Race): String? {
    val prev = r.previous ?: return null
    val moved = prev.date != r.date
    val times = if (moved) prev.times else prev.times.filter { it !in r.times }
    if (!moved && times.isEmpty()) return null
    val day = if (moved) "${prev.date.weekday().lowercase()} ${prev.date.dayMonth()} " else ""
    return "Tidigare $day" + times.joinToString(", ") { t ->
        listOfNotNull(t.label?.let { TIME_LABEL[it] }, t.time.toString()).joinToString(" ")
    }
}

@Composable
private fun StopCard(
    kind: Kind, stop: Stop, races: List<Race>, sport: Sport, zone: ZoneId, now: ZonedDateTime,
    next: Pair<RaceAt, Status>?, accent: Color,
) {
    val p = LocalPalette.current
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = p.surface),
        border = BorderStroke(if (stop.champs) 2.dp else 1.dp, if (stop.champs) accent else p.line),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stop.place, color = p.fg, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.width(6.dp))
                Text(stop.nation, color = p.muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                stop.tag?.let {
                    Spacer(Modifier.width(8.dp))
                    Text(
                        it.uppercase(), color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        modifier = Modifier.background(accent, RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            val sub = listOfNotNull(dateRange(stop.firstDate, stop.lastDate), stop.tv?.let { "TV: $it" })
            Text(sub.joinToString(" · "), color = p.muted, fontSize = 13.sp)
            stop.info?.let { Text(it, color = p.fg, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp)) }
        }
        races.forEachIndexed { i, r ->
            if (i == 0) HorizontalDivider(color = p.line) else HorizontalDivider(color = p.line, modifier = Modifier.padding(start = 70.dp))
            val st = r.status(now, zone, sport.liveMinutes)
            val isNext = next != null && next.second != Status.LIVE && next.first.race == r && next.first.stop == stop
            RaceRow(kind, r, st, isNext, accent)
        }
    }
}

@Composable
private fun RaceRow(kind: Kind, r: Race, status: Status, isNext: Boolean, accent: Color) {
    val p = LocalPalette.current
    val bg = when {
        status == Status.LIVE -> p.live.copy(alpha = 0.10f)
        isNext -> accent.copy(alpha = 0.08f)
        else -> Color.Transparent
    }
    Row(
        Modifier.fillMaxWidth().background(bg).padding(horizontal = 14.dp, vertical = 10.dp)
            .alpha(if (status == Status.DONE) 0.5f else 1f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.width(56.dp)) {
            Text(r.date.weekday(), color = p.fg, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            Text(r.date.dayMonth(), color = p.muted, fontSize = 13.sp)
        }
        Column(Modifier.weight(1f)) {
            Text(
                buildAnnotatedString {
                    r.times.forEachIndexed { i, t ->
                        if (i > 0) append("   ")
                        t.label?.let { withStyle(SpanStyle(color = p.muted, fontSize = 13.sp, fontWeight = FontWeight.Medium)) { append(TIME_LABEL[it] ?: it); append(" ") } }
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(t.time.toString()) }
                    }
                },
                color = p.fg, fontSize = 17.sp,
            )
            Text(r.name, color = p.fg, fontSize = 15.sp)
            r.note?.let { Text(it, color = p.muted, fontSize = 13.sp, fontStyle = FontStyle.Italic) }
            if (status != Status.DONE) changeText(r)?.let { text ->
                Text(
                    buildAnnotatedString {
                        withStyle(SpanStyle(fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)) { append("ÄNDRAD TID") }
                        append("  $text")
                    },
                    color = p.mixed, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp),
                )
            }
            val badge = when {
                status == Status.LIVE -> "PÅGÅR NU" to p.live
                status == Status.TODAY -> "IDAG" to accent
                isNext -> "NÄSTA" to accent
                else -> null
            }
            badge?.let { (text, c) ->
                Text(text, color = c, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp,
                    modifier = Modifier.padding(top = 2.dp))
            }
        }
        Pill(kind, r)
    }
}

@Composable
private fun Pill(kind: Kind, r: Race) {
    val p = LocalPalette.current
    val (text, color) = if (kind == Kind.BIATHLON) {
        (GROUP_NAME[r.group] ?: "") to when (r.group) { "W" -> p.women; "M" -> p.men; else -> p.mixed }
    } else {
        (TECH_SHORT[r.tech] ?: "") to when (r.tech) { "C" -> p.classic; "F" -> p.free; else -> p.muted }
    }
    if (text.isEmpty()) return
    Text(
        text, color = color, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.background(color.copy(alpha = 0.12f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp),
    )
}

@Composable
private fun Footer(sport: Sport, updated: LocalDate?, state: UiState) {
    val p = LocalPalette.current
    val zone = ZoneId.systemDefault()
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 12.dp).navigationBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(sport.info, color = p.muted, fontSize = 13.sp)
        if (sport.sources.isNotEmpty()) Text("Källor: ${sport.sources.joinToString(", ")}", color = p.muted, fontSize = 13.sp)
        updated?.let { Text("Tiderna uppdaterades ${it.dayMonth()} ${it.year}.", color = p.muted, fontSize = 13.sp) }
        val checked = state.lastChecked?.let { at: Instant ->
            val t = at.atZone(zone).toLocalTime().withNano(0).withSecond(0)
            if (state.fetchFailed) "Kunde inte hämta nya tider $t. Visar senast sparade tider."
            else "Kontrollerat mot nätet $t."
        }
        Text(listOfNotNull(checked, "Dra nedåt för att hämta nya tider.").joinToString(" "), color = p.muted, fontSize = 13.sp)
        Spacer(Modifier.height(8.dp))
    }
}
