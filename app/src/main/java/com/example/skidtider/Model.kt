package com.example.skidtider

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZonedDateTime

// Datamodellen speglar data/skidtider.json. Samma format för båda sporterna:
// skidskytte använder "group" (W/M/X), längdskidor "tech" (C/F/X).

data class Schedule(
    val updated: OffsetDateTime?,
    val zone: ZoneId,
    val biathlon: Sport,
    val crossCountry: Sport,
)

data class Sport(
    val title: String,
    val subtitle: String,
    val info: String,
    val sources: List<String>,
    val liveMinutes: Long,
    val phases: List<Phase>,
)

data class Phase(val title: String, val stops: List<Stop>)

data class Stop(
    val place: String,
    val nation: String,
    val tag: String?,
    val champs: Boolean,
    val tv: String?,
    val info: String?,
    val from: LocalDate?,
    val to: LocalDate?,
    val races: List<Race>,
) {
    val firstDate: LocalDate? get() = from ?: races.firstOrNull()?.date
    val lastDate: LocalDate? get() = to ?: races.lastOrNull()?.date
}

data class StartTime(val label: String?, val time: LocalTime)

/** Dag och tider före den senaste ändringen ("previous" i filen). */
data class Previous(val date: LocalDate, val times: List<StartTime>)

data class Race(
    val date: LocalDate,
    val name: String,
    val group: String?,
    val tech: String?,
    val times: List<StartTime>,
    val note: String?,
    val previous: Previous? = null,
) {
    fun firstStart(zone: ZoneId): ZonedDateTime = ZonedDateTime.of(date, times.first().time, zone)
    fun lastStart(zone: ZoneId): ZonedDateTime = ZonedDateTime.of(date, times.last().time, zone)
}

enum class Status { DONE, LIVE, TODAY, UPCOMING }

/** Ett lopp räknas som pågående från första start till [Sport.liveMinutes] efter sista start. */
fun Race.status(now: ZonedDateTime, zone: ZoneId, liveMinutes: Long): Status {
    val end = lastStart(zone).plusMinutes(liveMinutes)
    return when {
        !now.isBefore(end) -> Status.DONE
        !now.isBefore(firstStart(zone)) -> Status.LIVE
        now.withZoneSameInstant(zone).toLocalDate() == date -> Status.TODAY
        else -> Status.UPCOMING
    }
}

data class RaceAt(val stop: Stop, val race: Race)

/** Loppet som pågår just nu, annars nästa lopp som inte har startat. */
fun Sport.nextOrLive(now: ZonedDateTime, zone: ZoneId): Pair<RaceAt, Status>? {
    val all = phases.flatMap { p -> p.stops.flatMap { s -> s.races.map { RaceAt(s, it) } } }
    all.firstOrNull { it.race.status(now, zone, liveMinutes) == Status.LIVE }?.let { return it to Status.LIVE }
    return all.firstOrNull { it.race.status(now, zone, liveMinutes) != Status.DONE }
        ?.let { it to it.race.status(now, zone, liveMinutes) }
}

// ---- Tolkning av JSON ----

object ScheduleParser {
    fun parse(text: String): Schedule {
        val root = JSONObject(text)
        val sports = root.getJSONObject("sports")
        return Schedule(
            updated = root.optString("updated").takeIf { it.isNotBlank() }
                ?.let { runCatching { OffsetDateTime.parse(it) }.getOrNull() },
            zone = ZoneId.of(root.optString("timezone", "Europe/Stockholm")),
            biathlon = sport(sports.getJSONObject("biathlon")),
            crossCountry = sport(sports.getJSONObject("crosscountry")),
        )
    }

    private fun sport(o: JSONObject) = Sport(
        title = o.getString("title"),
        subtitle = o.optString("subtitle"),
        info = o.optString("info"),
        sources = o.optJSONArray("sources").strings(),
        liveMinutes = o.optLong("liveMinutes", 120),
        phases = o.getJSONArray("phases").objects().map { p ->
            Phase(p.getString("title"), p.getJSONArray("stops").objects().map(::stop))
        },
    )

    private fun stop(o: JSONObject) = Stop(
        place = o.getString("place"),
        nation = o.optString("nation"),
        tag = o.optStringOrNull("tag"),
        champs = o.optBoolean("champs", false),
        tv = o.optStringOrNull("tv"),
        info = o.optStringOrNull("info"),
        from = o.optStringOrNull("from")?.let(LocalDate::parse),
        to = o.optStringOrNull("to")?.let(LocalDate::parse),
        races = o.optJSONArray("races").objects().map(::race).sortedWith(
            compareBy<Race> { it.date }.thenBy { it.times.first().time }
        ),
    )

    private fun race(o: JSONObject) = Race(
        date = LocalDate.parse(o.getString("date")),
        name = o.getString("name"),
        group = o.optStringOrNull("group"),
        tech = o.optStringOrNull("tech"),
        times = times(o).also { require(it.isNotEmpty()) { "Lopp utan starttid" } },
        note = o.optStringOrNull("note"),
        // Bara en märkning: ett fel här får inte stoppa resten av tiderna.
        previous = runCatching {
            o.optJSONObject("previous")?.let { Previous(LocalDate.parse(it.getString("date")), times(it)) }
        }.getOrNull(),
    )

    private fun times(o: JSONObject) = o.getJSONArray("times").objects()
        .map { StartTime(it.optStringOrNull("label"), LocalTime.parse(it.getString("time"))) }

    private fun JSONObject.optStringOrNull(key: String): String? =
        if (has(key) && !isNull(key)) getString(key).takeIf { it.isNotBlank() } else null

    private fun JSONArray?.objects(): List<JSONObject> =
        if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }

    private fun JSONArray?.strings(): List<String> =
        if (this == null) emptyList() else (0 until length()).map { getString(it) }
}
