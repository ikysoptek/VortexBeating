package com.ikyvortex.vortexmusic.lyrics

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap

object LyricsChordState {
    var showChords: Boolean
        get() = false
        set(_) {}
    var transpose by mutableIntStateOf(0)
    var loading by mutableStateOf(false)
    var hasChords by mutableStateOf(false)

    /** true jika chord berasal dari perkiraan lokal (AI online tidak tersedia). */
    var estimated by mutableStateOf(false)
}

object ChordProvider {
    private val cache = ConcurrentHashMap<String, Map<Int, String>>()
    private val estimatedIds = ConcurrentHashMap.newKeySet<String>()

    private val NOTES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val FLAT_TO_SHARP = mapOf(
        "Db" to "C#", "Eb" to "D#", "Gb" to "F#", "Ab" to "G#", "Bb" to "A#"
    )
    private val CHORD_REGEX = Regex("""^([A-G][#b]?)(m|maj|min|dim|aug|sus|add)?([0-9]{0,2})(/([A-G][#b]?))?$""")

    fun isEstimated(mediaId: String): Boolean = estimatedIds.contains(mediaId)

    suspend fun getChordsForLyrics(
        mediaId: String,
        title: String,
        artist: String,
        lines: List<Pair<Int, String>>,
    ): Map<Int, String> {
        cache[mediaId]?.let {
            LyricsChordState.estimated = estimatedIds.contains(mediaId)
            return it
        }
        if (lines.isEmpty()) return emptyMap()

        return withContext(Dispatchers.IO) {
            val sampleLines = lines.filter { it.second.isNotBlank() }.take(80)
            val numbered = sampleLines.joinToString("\n") { "${it.first}: ${it.second.take(70)}" }
            val prompt = buildString {
                append("Give accurate guitar chords for the song \"$title\" by \"$artist\". ")
                append("For each numbered lyric line below, output ONLY the line number, a colon, and 1 to 4 guitar chords separated by spaces (example: 3: C G Am F). ")
                append("Do NOT include lyrics, explanations, or markdown. If a line has no chord change, skip it.\n\n")
                append(numbered)
            }

            var parsed: Map<Int, String> = emptyMap()
            val enough = maxOf(2, sampleLines.size / 6)
            kotlinx.coroutines.withTimeoutOrNull(7_000L) { for (attempt in 0 until 1) {
                val raw = runCatching {
                    when (attempt) {
                        0 -> postJson(
                            "https://text.pollinations.ai/",
                            jsonBody(prompt)
                        )
                        1 -> postJson(
                            "https://text.pollinations.ai/openai",
                            jsonBody(prompt)
                        )
                        else -> getText(
                            "https://text.pollinations.ai/" + URLEncoder.encode(prompt.take(1800), "UTF-8") + "?model=openai"
                        )
                    }
                }.getOrDefault("")
                val candidate = parseChordMap(extractText(raw))
                if (candidate.size > parsed.size) parsed = candidate
                if (parsed.size >= enough) break
            } }

            var isEstimate = false
            if (parsed.isEmpty()) {
                parsed = estimateChords(title, artist, sampleLines)
                isEstimate = parsed.isNotEmpty()
            }
            if (parsed.isNotEmpty()) {
                cache[mediaId] = parsed
                if (isEstimate) estimatedIds.add(mediaId) else estimatedIds.remove(mediaId)
            }
            LyricsChordState.estimated = isEstimate
            parsed
        }
    }

    private fun jsonBody(prompt: String): String {
        val msg = JSONObject().put("role", "user").put("content", prompt)
        return JSONObject()
            .put("messages", org.json.JSONArray().put(msg))
            .put("model", "openai")
            .toString()
    }

    private fun postJson(url: String, body: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            doOutput = true
            connectTimeout = 4_000
            readTimeout = 6_000
            setRequestProperty("Content-Type", "application/json; charset=UTF-8")
            setRequestProperty("User-Agent", "VortexMusic/4.2")
        }
        conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
        return if (conn.responseCode in 200..299) {
            conn.inputStream.bufferedReader().use { it.readText() }
        } else ""
    }

    private fun getText(url: String): String {
        val conn = (URL(url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15_000
            readTimeout = 35_000
            setRequestProperty("User-Agent", "VortexMusic/4.2")
        }
        return if (conn.responseCode in 200..299) {
            conn.inputStream.bufferedReader().use { it.readText() }
        } else ""
    }

    /** Respons bisa teks polos atau JSON gaya OpenAI. */
    private fun extractText(raw: String): String {
        val t = raw.trim()
        if (!t.startsWith("{")) return t
        return runCatching {
            val j = JSONObject(t)
            val choices = j.optJSONArray("choices")
            val fromChoice = choices?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
            fromChoice.ifBlank { j.optString("text").ifBlank { j.optString("content") } }
        }.getOrDefault(t)
    }

    private fun parseChordMap(raw: String): Map<Int, String> {
        if (raw.isBlank()) return emptyMap()
        val map = LinkedHashMap<Int, String>()
        val lineRegex = Regex("""^\W*(?:line\s*)?(\d+)\W{0,2}\s*[:\-|)]\s*(.+)$""", RegexOption.IGNORE_CASE)
        for (line in raw.lines()) {
            val cleaned = line.replace("*", "").replace("`", "").trim()
            val m = lineRegex.find(cleaned) ?: continue
            val idx = m.groupValues[1].toIntOrNull() ?: continue
            val tokens = m.groupValues[2]
                .replace("|", " ")
                .replace(",", " ")
                .replace("[", " ")
                .replace("]", " ")
                .split(Regex("""\s+"""))
                .map { it.trim() }
                .filter { it.isNotEmpty() && CHORD_REGEX.matches(it) }
                .take(5)
            if (tokens.isNotEmpty()) {
                map[idx] = tokens.joinToString("   ")
            }
        }
        return map
    }

    /**
     * Cadangan saat AI online tidak tersedia: progresi pop umum (I-V-vi-IV) pada nada perkiraan.
     * Ditandai estimated agar tampil miring.
     */
    private fun estimateChords(title: String, artist: String, lines: List<Pair<Int, String>>): Map<Int, String> {
        if (lines.isEmpty()) return emptyMap()
        val keys = listOf(0, 7, 2, 9, 4, 5)
        val rootIdx = keys[kotlin.math.abs((title + artist).hashCode()) % keys.size]
        val major = intArrayOf(0, 2, 4, 5, 7, 9, 11)
        fun chord(degree: Int, minor: Boolean): String {
            val note = NOTES[(rootIdx + major[degree]) % 12]
            return if (minor) note + "m" else note
        }
        val cycle = listOf(
            listOf(chord(0, false), chord(4, false)),
            listOf(chord(5, true), chord(3, false)),
            listOf(chord(0, false), chord(4, false)),
            listOf(chord(5, true), chord(3, false)),
            listOf(chord(3, false), chord(0, false)),
            listOf(chord(4, false), chord(5, true)),
            listOf(chord(3, false), chord(4, false)),
            listOf(chord(0, false)),
        )
        val out = LinkedHashMap<Int, String>()
        lines.forEachIndexed { i, (idx, _) ->
            out[idx] = cycle[i % cycle.size].joinToString("   ")
        }
        return out
    }

    fun transposeLine(chordLine: String, semitones: Int): String {
        if (semitones == 0 || chordLine.isBlank()) return chordLine
        return chordLine.split(Regex("""\s+""")).joinToString("   ") { token ->
            transposeSingleChord(token, semitones)
        }
    }

    private fun transposeSingleChord(chord: String, semitones: Int): String {
        val m = CHORD_REGEX.matchEntire(chord) ?: return chord
        val root = shiftNote(m.groupValues[1], semitones)
        val quality = m.groupValues[2]
        val ext = m.groupValues[3]
        val bass = m.groupValues[5]
        return if (bass.isNotBlank()) {
            "$root$quality$ext/${shiftNote(bass, semitones)}"
        } else {
            "$root$quality$ext"
        }
    }

    private fun shiftNote(note: String, semitones: Int): String {
        val norm = FLAT_TO_SHARP[note] ?: note
        val idx = NOTES.indexOf(norm)
        if (idx == -1) return note
        val next = ((idx + semitones) % 12 + 12) % 12
        return NOTES[next]
    }
}
