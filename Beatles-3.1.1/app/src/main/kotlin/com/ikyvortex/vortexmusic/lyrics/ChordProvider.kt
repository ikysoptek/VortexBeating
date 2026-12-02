package com.ikyvortex.vortexmusic.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.concurrent.ConcurrentHashMap


import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object LyricsChordState {
    var showChords by mutableStateOf(false)
    var transpose by mutableIntStateOf(0)
    var loading by mutableStateOf(false)
    var hasChords by mutableStateOf(false)
}

object ChordProvider {
    private val cache = ConcurrentHashMap<String, Map<Int, String>>()

    private val NOTES = listOf("C", "C#", "D", "D#", "E", "F", "F#", "G", "G#", "A", "A#", "B")
    private val FLAT_TO_SHARP = mapOf(
        "Db" to "C#", "Eb" to "D#", "Gb" to "F#", "Ab" to "G#", "Bb" to "A#"
    )
    private val CHORD_REGEX = Regex("""^([A-G][#b]?)(m|maj|min|dim|aug|sus|add)?([0-9]{0,2})(/([A-G][#b]?))?$""")

    suspend fun getChordsForLyrics(
        mediaId: String,
        title: String,
        artist: String,
        lines: List<Pair<Int, String>>,
    ): Map<Int, String> {
        cache[mediaId]?.let { return it }
        if (lines.isEmpty()) return emptyMap()

        return withContext(Dispatchers.IO) {
            val sampleLines = lines.filter { it.second.isNotBlank() }.take(60)
            val numbered = sampleLines.joinToString("\n") { "${it.first}: ${it.second.take(70)}" }
            val prompt = buildString {
                append("Give accurate guitar chords for the song \"$title\" by \"$artist\". ")
                append("For each numbered lyric line below, output ONLY the line number, a colon, and 1 to 4 guitar chords separated by spaces (example: 3: C  G  Am  F). ")
                append("Do NOT include lyrics, explanations, or markdown. If a line has no chord change, skip it.\n\n")
                append(numbered)
            }

            val result = runCatching {
                val url = URL("https://text.pollinations.ai/")
                val escapedPrompt = prompt
                    .replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                val body = "{\"messages\":[{\"role\":\"user\",\"content\":\"$escapedPrompt\"}],\"model\":\"openai\"}"
                val conn = (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                    setRequestProperty("User-Agent", "VortexMusic/4.2")
                }
                conn.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode in 200..299) {
                    conn.inputStream.bufferedReader().use { it.readText() }
                } else ""
            }.getOrDefault("")

            val parsed = parseChordMap(result)
            if (parsed.isNotEmpty()) {
                cache[mediaId] = parsed
            }
            parsed
        }
    }

    private fun parseChordMap(raw: String): Map<Int, String> {
        if (raw.isBlank()) return emptyMap()
        val map = LinkedHashMap<Int, String>()
        val lineRegex = Regex("""^\s*(\d+)\s*[:\-|]\s*(.+)$""")
        for (line in raw.lines()) {
            val m = lineRegex.find(line) ?: continue
            val idx = m.groupValues[1].toIntOrNull() ?: continue
            val tokens = m.groupValues[2]
                .replace("|", " ")
                .replace(",", " ")
                .split(Regex("""\s+"""))
                .filter { CHORD_REGEX.matches(it) }
                .take(5)
            if (tokens.isNotEmpty()) {
                map[idx] = tokens.joinToString("   ")
            }
        }
        return map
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
