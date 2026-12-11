package com.treinos.app.data.importers

import com.treinos.app.data.local.MANUAL_CARDIO_SOURCE
import com.treinos.app.data.local.WorkoutSessionEntity
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.security.MessageDigest
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.sin
import kotlin.math.sqrt

enum class GpxTcxFormat { GPX, TCX }

data class GpxTcxImportDraft(
    val importRef: String,
    val session: WorkoutSessionEntity,
    val sourceLabel: String,
)

data class GpxTcxImportPlan(
    val format: GpxTcxFormat,
    val drafts: List<GpxTcxImportDraft>,
    val warnings: List<String>,
)

data class GpxTcxImportResult(
    val imported: Int,
    val duplicates: Int,
    val ignored: Int,
    val warnings: List<String>,
)

data class GpxTcxImportPreview(
    val activities: Int,
    val duplicates: Int,
    val warnings: List<String>,
)

sealed interface GpxTcxImportState {
    data object Idle : GpxTcxImportState
    data class Ready(val plan: GpxTcxImportPlan, val preview: GpxTcxImportPreview) : GpxTcxImportState
    data object Importing : GpxTcxImportState
    data class Done(val result: GpxTcxImportResult) : GpxTcxImportState
    data class Error(val message: String) : GpxTcxImportState
}

private data class TrackPoint(
    val lat: Double?,
    val lon: Double?,
    val ele: Double?,
    val time: Instant?,
    val distanceMeters: Double? = null,
)

private data class ActivityRaw(
    val name: String,
    val sport: String,
    val points: List<TrackPoint>,
    val explicitDistanceMeters: Double? = null,
    val explicitDurationSeconds: Long? = null,
    val start: Instant? = null,
)

object GpxTcxImport {

    fun parse(text: String, fileName: String): GpxTcxImportPlan {
        val lower = text.take(4000).lowercase()
        val format = when {
            "<gpx" in lower -> GpxTcxFormat.GPX
            "<trainingcenterdatabase" in lower || "<tcx" in lower -> GpxTcxFormat.TCX
            else -> throw IllegalArgumentException("Formato não suportado: selecione um arquivo .gpx ou .tcx.")
        }
        val warnings = mutableListOf<String>()
        val raws = when (format) {
            GpxTcxFormat.GPX -> parseGpx(text)
            GpxTcxFormat.TCX -> parseTcx(text)
        }
        val drafts = raws.mapIndexedNotNull { index, raw ->
            toDraft(raw, format, fileName, index, warnings)
        }
        if (raws.isEmpty()) {
            warnings += "Nenhuma atividade encontrada no arquivo."
        }
        return GpxTcxImportPlan(format = format, drafts = drafts, warnings = warnings)
    }

    private fun toDraft(
        raw: ActivityRaw,
        format: GpxTcxFormat,
        fileName: String,
        index: Int,
        warnings: MutableList<String>,
    ): GpxTcxImportDraft? {
        val points = raw.points
        val start = raw.start ?: points.mapNotNull { it.time }.firstOrNull()
        if (start == null) {
            warnings += "Atividade ${index + 1} ignorada: sem timestamp."
            return null
        }
        val end = points.mapNotNull { it.time }.lastOrNull()
        val durationSeconds = raw.explicitDurationSeconds
            ?: end?.let { Duration.between(start, it).seconds }?.takeIf { it > 0 }
        val distanceKm = when {
            raw.explicitDistanceMeters != null && raw.explicitDistanceMeters > 0 ->
                raw.explicitDistanceMeters / 1000.0
            else -> haversineKm(points).takeIf { it > 0.001 }
        }
        val elevationGain = elevationGainMeters(points).takeIf { it > 0 }
        val pace = if (distanceKm != null && distanceKm > 0 && durationSeconds != null && durationSeconds > 0) {
            paceMinPerKm(durationSeconds, distanceKm)
        } else null

        val modality = normalizeModality(raw.sport, raw.name, fileName)
        val title = raw.name.ifBlank { defaultTitle(modality) }
        val date = start.atZone(ZoneId.systemDefault()).toLocalDate()
        val startedAt = start.toEpochMilli()
        val endedAt = durationSeconds?.let { startedAt + it * 1000L }
            ?: end?.toEpochMilli()?.takeIf { it >= startedAt }
            ?: startedAt

        val fingerprint = fingerprint(modality, startedAt, durationSeconds, distanceKm)
        val ref = "gpx:${format.name.lowercase()}:$fingerprint"

        val notes = buildString {
            if (distanceKm != null) append("Distância: %.2f km".format(distanceKm))
            if (pace != null) {
                if (isNotEmpty()) append(" | ")
                append("Pace: %.2f min/km".format(pace))
            }
            if (elevationGain != null && elevationGain > 0.0) {
                if (isNotEmpty()) append(" | ")
                append("Ganho: %.0f m".format(elevationGain))
            }
        }
        val session = WorkoutSessionEntity(
            planId = 0,
            dayId = 0,
            planName = title,
            dayName = "",
            status = "completed",
            startedAt = startedAt,
            endedAt = endedAt,
            totalDurationSeconds = durationSeconds ?: 0L,
            notes = notes,
            modality = modality,
            source = MANUAL_CARDIO_SOURCE,
            title = title,
            totalDistanceMeters = distanceKm?.let { it * 1000.0 },
            importRef = ref,
        )
        val label = "$date · $title"
        return GpxTcxImportDraft(importRef = ref, session = session, sourceLabel = label)
    }

    private fun normalizeModality(sport: String, name: String, fileName: String): String {
        val hay = "$sport $name $fileName".lowercase()
        return when {
            listOf("swim", "natação", "natacao", "pool", "open water").any { it in hay } -> "natacao"
            else -> "corrida"
        }
    }

    private fun defaultTitle(modality: String): String =
        if (modality == "natacao") "Natação (importada)" else "Corrida (importada)"

    private fun paceMinPerKm(durationSeconds: Long, distanceKm: Double): String {
        val totalSeconds = (durationSeconds / distanceKm).roundToInt().coerceAtLeast(0)
        val min = totalSeconds / 60
        val sec = totalSeconds % 60
        return "$min:${sec.toString().padStart(2, '0')}"
    }

    private fun fingerprint(modality: String, startMs: Long, durationSeconds: Long?, distanceKm: Double?): String {
        val dist = distanceKm?.let { "%.3f".format(java.util.Locale.US, it) } ?: ""
        val dur = durationSeconds?.toString() ?: ""
        val raw = "$modality|$startMs|$dur|$dist"
        val digest = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray())
        return digest.take(12).joinToString("") { "%02x".format(it) }
    }

    // ---------------- GPX ----------------

    private fun parseGpx(text: String): List<ActivityRaw> {
        val parser = newParser(text)
        val activities = mutableListOf<ActivityRaw>()
        var event = parser.eventType
        var inTrk = false
        var inTrkpt = false
        var curTag = ""
        var trackName = ""
        var trackType = ""
        var points = mutableListOf<TrackPoint>()
        var lat: Double? = null
        var lon: Double? = null
        var ele: Double? = null
        var time: Instant? = null

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name.lowercase().substringAfterLast(':')
                    curTag = name
                    when (name) {
                        "trk" -> {
                            inTrk = true
                            trackName = ""
                            trackType = ""
                            points = mutableListOf()
                        }
                        "trkpt" -> {
                            inTrkpt = true
                            lat = parser.getAttributeValue(null, "lat")?.toDoubleOrNull()
                            lon = parser.getAttributeValue(null, "lon")?.toDoubleOrNull()
                            ele = null
                            time = null
                        }
                        "rtept", "wpt" -> {
                            // ignore route/waypoints as activities
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    val txt = parser.text?.trim().orEmpty()
                    if (txt.isNotEmpty()) {
                        when {
                            inTrkpt && curTag == "ele" -> ele = txt.toDoubleOrNull()
                            inTrkpt && curTag == "time" -> time = parseInstant(txt)
                            inTrk && !inTrkpt && curTag == "name" -> trackName = txt
                            inTrk && !inTrkpt && curTag == "type" -> trackType = txt
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val name = parser.name.lowercase().substringAfterLast(':')
                    when (name) {
                        "trkpt" -> {
                            if (inTrk) points += TrackPoint(lat, lon, ele, time)
                            inTrkpt = false
                        }
                        "trk" -> {
                            if (points.isNotEmpty() || trackName.isNotBlank()) {
                                activities += ActivityRaw(
                                    name = trackName,
                                    sport = trackType,
                                    points = points.toList(),
                                )
                            }
                            inTrk = false
                        }
                    }
                    curTag = ""
                }
            }
            event = parser.next()
        }
        return activities
    }

    // ---------------- TCX ----------------

    private fun parseTcx(text: String): List<ActivityRaw> {
        val parser = newParser(text)
        val activities = mutableListOf<ActivityRaw>()
        var event = parser.eventType
        var curTag = ""
        var inActivity = false
        var inLap = false
        var inTrackpoint = false
        var sport = ""
        var activityStart: Instant? = null
        var lapStart: Instant? = null
        var lapDistance = 0.0
        var lapSeconds = 0.0
        var totalDistance = 0.0
        var totalSeconds = 0.0
        var points = mutableListOf<TrackPoint>()
        var lat: Double? = null
        var lon: Double? = null
        var ele: Double? = null
        var time: Instant? = null
        var dist: Double? = null
        var notes = ""

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    val name = parser.name.lowercase().substringAfterLast(':')
                    curTag = name
                    when (name) {
                        "activity" -> {
                            inActivity = true
                            sport = parser.getAttributeValue(null, "Sport").orEmpty()
                            activityStart = null
                            totalDistance = 0.0
                            totalSeconds = 0.0
                            points = mutableListOf()
                            notes = ""
                        }
                        "lap" -> {
                            inLap = true
                            lapStart = parser.getAttributeValue(null, "StartTime")?.let { parseInstant(it) }
                            if (activityStart == null) activityStart = lapStart
                            lapDistance = 0.0
                            lapSeconds = 0.0
                        }
                        "trackpoint" -> {
                            inTrackpoint = true
                            lat = null; lon = null; ele = null; time = null; dist = null
                        }
                    }
                }
                XmlPullParser.TEXT -> {
                    val txt = parser.text?.trim().orEmpty()
                    if (txt.isNotEmpty()) {
                        when {
                            inTrackpoint && curTag == "latitudedegrees" -> lat = txt.toDoubleOrNull()
                            inTrackpoint && curTag == "longitudedegrees" -> lon = txt.toDoubleOrNull()
                            inTrackpoint && curTag == "altitudemeters" -> ele = txt.toDoubleOrNull()
                            inTrackpoint && curTag == "time" -> time = parseInstant(txt)
                            inTrackpoint && curTag == "distancemeters" -> dist = txt.toDoubleOrNull()
                            inLap && !inTrackpoint && curTag == "totaltimeseconds" -> lapSeconds = txt.toDoubleOrNull() ?: lapSeconds
                            inLap && !inTrackpoint && curTag == "distancemeters" -> lapDistance = txt.toDoubleOrNull() ?: lapDistance
                            inActivity && !inLap && curTag == "notes" -> notes = txt
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val name = parser.name.lowercase().substringAfterLast(':')
                    when (name) {
                        "trackpoint" -> {
                            if (inActivity) points += TrackPoint(lat, lon, ele, time, dist)
                            inTrackpoint = false
                        }
                        "lap" -> {
                            totalDistance += lapDistance
                            totalSeconds += lapSeconds
                            inLap = false
                        }
                        "activity" -> {
                            if (inActivity) {
                                activities += ActivityRaw(
                                    name = notes,
                                    sport = sport,
                                    points = points.toList(),
                                    explicitDistanceMeters = totalDistance.takeIf { it > 0 },
                                    explicitDurationSeconds = totalSeconds.toLong().takeIf { it > 0 },
                                    start = activityStart,
                                )
                            }
                            inActivity = false
                        }
                    }
                    curTag = ""
                }
            }
            event = parser.next()
        }
        return activities
    }

    private fun newParser(text: String): XmlPullParser {
        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }
        return factory.newPullParser().apply { setInput(StringReader(text)) }
    }

    private fun parseInstant(value: String): Instant? {
        val t = value.trim()
        if (t.isEmpty()) return null
        return try {
            Instant.parse(t)
        } catch (_: DateTimeParseException) {
            try {
                LocalDateTime.parse(t, DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                    .atZone(ZoneId.systemDefault()).toInstant()
            } catch (_: DateTimeParseException) {
                try {
                    // Some TCX files omit zone
                    val fmt = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss")
                    LocalDateTime.parse(t.take(19), fmt).atZone(ZoneId.systemDefault()).toInstant()
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    private fun haversineKm(points: List<TrackPoint>): Double {
        var total = 0.0
        var prev: TrackPoint? = null
        for (p in points) {
            val a = prev
            if (a?.lat != null && a.lon != null && p.lat != null && p.lon != null) {
                total += haversineMeters(a.lat, a.lon, p.lat, p.lon)
            }
            if (p.lat != null && p.lon != null) prev = p
        }
        return total / 1000.0
    }

    private fun haversineMeters(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val s1 = sin(dLat / 2)
        val s2 = sin(dLon / 2)
        val a = s1 * s1 + cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * s2 * s2
        return 2 * r * asin(sqrt(a.coerceIn(0.0, 1.0)))
    }

    private fun elevationGainMeters(points: List<TrackPoint>): Int {
        var gain = 0.0
        var prev: Double? = null
        for (p in points) {
            val e = p.ele ?: continue
            val a = prev
            if (a != null) {
                val delta = e - a
                if (delta > 0) gain += delta
            }
            prev = e
        }
        return gain.roundToInt()
    }
}
