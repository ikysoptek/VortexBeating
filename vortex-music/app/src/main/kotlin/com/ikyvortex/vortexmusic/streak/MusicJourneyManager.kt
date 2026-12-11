/**
 * NanzBeatles Project (C) 2026
 */

package com.ikyvortex.vortexmusic.streak

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import com.ikyvortex.vortexmusic.R
import com.ikyvortex.vortexmusic.constants.AccountEmailKey
import com.ikyvortex.vortexmusic.constants.DeveloperDetector
import com.ikyvortex.vortexmusic.constants.ProfileJourneyJsonV2Key
import com.ikyvortex.vortexmusic.constants.ProfileLocalBioV2Key
import com.ikyvortex.vortexmusic.constants.ProfileLocalHandleV2Key
import com.ikyvortex.vortexmusic.constants.ProfileLocalNameV2Key
import com.ikyvortex.vortexmusic.extensions.tryOrNull
import com.ikyvortex.vortexmusic.extensions.zipInputStream
import com.ikyvortex.vortexmusic.utils.dataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber
import java.io.File
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean


enum class DailyMissionType {
    PLAY_SONGS,
    LISTEN_MINUTES,
    OPEN_LYRICS,
    LIKE_SONG,
    VISIT_EXPLORE,
    OPEN_STUDIO,
}

data class DailyMissionItem(
    val id: String,
    val type: DailyMissionType,
    val title: String,
    val description: String,
    val target: Int,
    val progress: Int,
    val xpReward: Int,
    val claimed: Boolean,
)

data class DailyMissionsState(
    val epochDay: Long = 0L,
    val missions: List<DailyMissionItem> = emptyList(),
    val bonusClaimed: Boolean = false,
    val todayXpEarned: Int = 0,
    val todayListeningSeconds: Long = 0L,
    val bonusXp: Int = 60,
)

data class ListenerLevelSpec(
    val level: Int,
    val title: String,
    val xpThreshold: Int,
    val nextXpTarget: Int,
    val subtitle: String,
) {
    val drawableResId: Int
        get() = when (level) {
            1 -> R.drawable.level_1
            2 -> R.drawable.level_2
            3 -> R.drawable.level_3
            4 -> R.drawable.level_4
            5 -> R.drawable.level_5
            6 -> R.drawable.level_6
            7 -> R.drawable.level_7
            8 -> R.drawable.level_8
            9 -> R.drawable.level_9
            10 -> R.drawable.level_10
            else -> R.drawable.level_1
        }
}

enum class SummaryPeriodFilter(val label: String) {
    ALL("Semua"),
    DAY("Hari"),
    WEEK("Minggu"),
    MONTH("Bulan"),
    YEAR("Tahun"),
}

data class TopSongStatItem(
    val songId: String,
    val title: String,
    val artist: String,
    val playCount: Int,
    val listeningSeconds: Long,
    val thumbnailUrl: String? = null,
)

data class MonthlyRecordEntry(
    val yearMonthKey: String, // e.g. "2026-11"
    val displayTitle: String, // e.g. "November 2026"
    val listeningSeconds: Long,
) {
    val hoursInt: Int
        get() = (listeningSeconds / 3600L).toInt()
}

data class DailyRecordEntry(
    val epochDay: Long,
    val displayDate: String,
    val listeningSeconds: Long,
)

data class MusicJourneyState(
    val totalListeningSeconds: Long = 0L,
    val totalSongsPlayed: Int = 0,
    val currentStreak: Int = 0,
    val longestStreak: Int = 0,
    val dailyRecordSeconds: Long = 0L,
    val monthlyRecordSeconds: Long = 0L,
    val xp: Int = 0,
    val level: Int = 1,
    val topSongs: List<TopSongStatItem> = emptyList(),
    val monthlyHistory: List<MonthlyRecordEntry> = emptyList(),
    val dailyHistory: List<DailyRecordEntry> = emptyList(),
    // Sen (0) .. Min (6) listening seconds
    val weekdaySeconds: List<Long> = listOf(0L, 0L, 0L, 0L, 0L, 0L, 0L),
) {
    val levelSpec: ListenerLevelSpec
        get() {
            val byXp = MusicJourneyManager.resolveLevelSpec(xp, null)
            return if (level in 1..10 && level > byXp.level) {
                MusicJourneyManager.allLevels[level - 1]
            } else {
                byXp
            }
        }

    val xpTargetForCurrentBanner: Int
        get() = levelSpec.nextXpTarget

    val xpProgressFraction: Float
        get() {
            if (xp <= 0) return 0f
            val target = xpTargetForCurrentBanner.coerceAtLeast(1)
            return (xp.toFloat() / target.toFloat()).coerceIn(0.03f, 1f)
        }

    val totalHours: Int
        get() = (totalListeningSeconds / 3600L).toInt()

    val totalMinutes: Int
        get() = ((totalListeningSeconds % 3600L) / 60L).toInt()

    val dailyRecordCompactText: String
        get() {
            if (dailyRecordSeconds <= 0L) return "0 Jam"
            if (dailyRecordSeconds < 3600L) {
                val mins = (dailyRecordSeconds / 60L).coerceAtLeast(1L)
                return "$mins Menit"
            }
            val hours = dailyRecordSeconds / 3600.0
            val wholeHours = dailyRecordSeconds / 3600L
            val remMinutes = (dailyRecordSeconds % 3600L) / 60L
            return if (remMinutes == 0L) {
                "$wholeHours Jam"
            } else {
                String.format(Locale.US, "%.1f Jam", hours)
            }
        }

    val dailyRecordFullText: String
        get() {
            if (dailyRecordSeconds <= 0L) return "0 Menit"
            val hours = dailyRecordSeconds / 3600L
            val minutes = ((dailyRecordSeconds % 3600L) / 60L).let {
                if (hours == 0L && it == 0L) 1L else it
            }
            return when {
                hours > 0L && minutes > 0L -> "$hours Jam $minutes Menit"
                hours > 0L -> "$hours Jam"
                else -> "$minutes Menit"
            }
        }

    val monthlyRecordHoursText: String
        get() {
            if (monthlyRecordSeconds <= 0L) return "0 Jam"
            if (monthlyRecordSeconds < 3600L) {
                val mins = (monthlyRecordSeconds / 60L).coerceAtLeast(1L)
                return "$mins Menit"
            }
            return "${monthlyRecordSeconds / 3600L} Jam"
        }

    fun summaryForPeriod(period: SummaryPeriodFilter): Pair<Long, Int> {
        return when (period) {
            SummaryPeriodFilter.ALL -> totalListeningSeconds to totalSongsPlayed
            SummaryPeriodFilter.DAY -> {
                val todayEpoch = LocalDate.now().toEpochDay()
                val todaySec = dailyHistory.firstOrNull { it.epochDay == todayEpoch }?.listeningSeconds ?: 0L
                val songs = if (todaySec > 0L) (todaySec / 180L).toInt().coerceAtLeast(1) else 0
                todaySec to songs
            }
            SummaryPeriodFilter.WEEK -> {
                val weekSec = weekdaySeconds.sum()
                val songs = if (weekSec > 0L) (weekSec / 180L).toInt().coerceAtLeast(1) else 0
                weekSec to songs
            }
            SummaryPeriodFilter.MONTH -> {
                val ym = YearMonth.now()
                val ymKey = String.format(Locale.US, "%04d-%02d", ym.year, ym.monthValue)
                val monthSec = monthlyHistory.firstOrNull { it.yearMonthKey == ymKey }?.listeningSeconds ?: 0L
                val songs = if (monthSec > 0L) (monthSec / 180L).toInt().coerceAtLeast(1) else 0
                monthSec to songs
            }
            SummaryPeriodFilter.YEAR -> {
                totalListeningSeconds to totalSongsPlayed
            }
        }
    }
}

object MusicJourneyManager {
    const val JOURNEY_FILENAME = "profile_journey_data_v2.json"
    private const val DEV_MAX_LEVEL = 10
    private const val DEV_MAX_XP = 99_999
    private const val DEV_MAX_STREAK = 1000
    private const val DEV_MAX_DAILY_RECORD_SECONDS = 1000L * 3600L
    private const val DEV_MAX_MONTHLY_RECORD_SECONDS = 1000L * 3600L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val initialized = AtomicBoolean(false)

    private const val DAILY_MISSIONS_FILENAME = "daily_missions_v1.json"
    private val _state = MutableStateFlow(MusicJourneyState())
    private val _dailyMissions = MutableStateFlow(DailyMissionsState())
    val dailyMissions: StateFlow<DailyMissionsState> = _dailyMissions.asStateFlow()
    val state: StateFlow<MusicJourneyState> = _state.asStateFlow()

    private val _levelUpEvent = MutableSharedFlow<Pair<Int, Int>>(extraBufferCapacity = 10)
    val levelUpEvent: SharedFlow<Pair<Int, Int>> = _levelUpEvent.asSharedFlow()

    fun triggerLevelUpCelebration(fromLevel: Int, toLevel: Int) {
        _levelUpEvent.tryEmit(fromLevel to toLevel)
    }

    val allLevels: List<ListenerLevelSpec> = listOf(
        ListenerLevelSpec(1, "Pendengar Pemula", 0, 500, "Perjalanan musikmu baru dimulai!"),
        ListenerLevelSpec(2, "Penikmat Musik", 500, 1_000, "Mulai menemukan ritme harianmu!"),
        ListenerLevelSpec(3, "Pendengar Aktif", 1_000, 1_750, "Musik selalu menemani aktivitasmu!"),
        ListenerLevelSpec(4, "Pecinta Musik", 1_750, 2_500, "Playlist favoritmu tak pernah berhenti!"),
        ListenerLevelSpec(5, "Pendengar Setia", 2_500, 3_500, "Setia bersama alunan nada setiap hari!"),
        ListenerLevelSpec(6, "Musik Enthusiast", 3_500, 5_000, "Telingamu peka akan karya terbaik!"),
        ListenerLevelSpec(7, "Pendengar Hebat", 5_000, 7_500, "Musik adalah hidupmu!"),
        ListenerLevelSpec(8, "Master Musik", 7_500, 10_000, "Penguasa segala genre dan suasana!"),
        ListenerLevelSpec(9, "Legenda Musik", 10_000, 15_000, "Dedikasi mendengarkan yang legendaris!"),
        ListenerLevelSpec(10, "Ikon Musik", 15_000, 15_000, "Puncak tertinggi pencinta musik sejati!"),
    )

    fun resolveLevelSpec(xp: Int, explicitLevel: Int? = null): ListenerLevelSpec {
        if (explicitLevel != null && explicitLevel in 1..10) {
            return allLevels[explicitLevel - 1]
        }
        return when {
            xp < 500 -> allLevels[0]
            xp < 1_000 -> allLevels[1]
            xp < 1_750 -> allLevels[2]
            xp < 2_500 -> allLevels[3]
            xp < 3_500 -> allLevels[4]
            xp < 5_000 -> allLevels[5]
            xp < 7_500 -> allLevels[6]
            xp < 10_000 -> allLevels[7]
            xp < 15_000 -> allLevels[8]
            else -> allLevels[9].copy(nextXpTarget = maxOf(15_000, ((xp / 5000) + 1) * 5000))
        }
    }

    fun ensureInitialized(context: Context) {
        val appContext = context.applicationContext
        LevelGifManager.init(appContext)
        if (initialized.compareAndSet(false, true)) {
            scope.launch {
                loadState(appContext)
            }
        }
    }

    suspend fun loadState(context: Context): MusicJourneyState = withContext(Dispatchers.IO) {
        val appContext = context.applicationContext
        val prefs = appContext.dataStore.data.first()
        val isDev = DeveloperDetector.isDeveloper(prefs[AccountEmailKey])
        val rawJson = prefs[ProfileJourneyJsonV2Key]
        val file = File(appContext.filesDir, JOURNEY_FILENAME)

        val parsed = when {
            !rawJson.isNullOrBlank() -> parseJson(rawJson)
            file.exists() -> runCatching { parseJson(file.readText()) }.getOrNull()
            else -> null
        }

        val streakState = StreakManager.state.value
        val base = parsed ?: MusicJourneyState()
        val synced = base.copy(
            currentStreak = if (isDev) maxOf(streakState.currentStreak, DEV_MAX_STREAK) else streakState.currentStreak,
            longestStreak = if (isDev) maxOf(streakState.longestStreak, base.longestStreak, DEV_MAX_STREAK) else maxOf(streakState.longestStreak, base.longestStreak),
            dailyRecordSeconds = if (isDev) maxOf(base.dailyRecordSeconds, DEV_MAX_DAILY_RECORD_SECONDS) else base.dailyRecordSeconds,
            monthlyRecordSeconds = if (isDev) maxOf(base.monthlyRecordSeconds, DEV_MAX_MONTHLY_RECORD_SECONDS) else base.monthlyRecordSeconds,
            xp = if (isDev) maxOf(base.xp, DEV_MAX_XP) else base.xp,
            level = if (isDev) DEV_MAX_LEVEL else base.level,
        )
        _state.value = synced
        DailyMissionManager.ensureInitialized(appContext, synced.levelSpec.level)
        loadOrCreateDailyMissions(appContext)
        persistState(appContext, synced)
        synced
    }

    fun onSongPlayed(
        context: Context,
        songId: String,
        title: String,
        artist: String,
        thumbnailUrl: String?,
        listenedMs: Long,
    ) {
        val appContext = context.applicationContext
        scope.launch {
            if (!initialized.get()) {
                initialized.set(true)
                loadState(appContext)
            }
            val prefs = appContext.dataStore.data.first()
            val isDev = DeveloperDetector.isDeveloper(prefs[AccountEmailKey])
            val current = _state.value
            val addSeconds = (listenedMs / 1000L).coerceAtLeast(30L)
            val newTotalSeconds = current.totalListeningSeconds + addSeconds
            val newTotalSongs = current.totalSongsPlayed + 1
            DailyMissionManager.onSongCompleted(appContext, songId, artist)
            DailyMissionManager.onListeningSecondsTick(appContext, addSeconds, artist)

            val todayEpoch = LocalDate.now().toEpochDay()
            val updatedDailyList = current.dailyHistory.toMutableList()
            val todayIdx = updatedDailyList.indexOfFirst { it.epochDay == todayEpoch }
            val newTodaySeconds = if (todayIdx >= 0) {
                val updatedEntry = updatedDailyList[todayIdx].copy(
                    listeningSeconds = updatedDailyList[todayIdx].listeningSeconds + addSeconds
                )
                updatedDailyList[todayIdx] = updatedEntry
                updatedEntry.listeningSeconds
            } else {
                val entry = DailyRecordEntry(todayEpoch, "Hari Ini", addSeconds)
                updatedDailyList.add(0, entry)
                addSeconds
            }
            val baseDailyRecord = maxOf(current.dailyRecordSeconds, newTodaySeconds)
            val newDailyRecord = if (isDev) maxOf(baseDailyRecord, DEV_MAX_DAILY_RECORD_SECONDS) else baseDailyRecord

            val ym = YearMonth.now()
            val ymKey = String.format(Locale.US, "%04d-%02d", ym.year, ym.monthValue)
            val monthNamesId = arrayOf(
                "Januari", "Februari", "Maret", "April", "Mei", "Juni",
                "Juli", "Agustus", "September", "Oktober", "November", "Desember"
            )
            val ymTitle = "${monthNamesId[(ym.monthValue - 1).coerceIn(0, 11)]} ${ym.year}"
            val updatedMonthlyList = current.monthlyHistory.toMutableList()
            val monthIdx = updatedMonthlyList.indexOfFirst { it.yearMonthKey == ymKey }
            val newMonthSeconds = if (monthIdx >= 0) {
                val updatedMonth = updatedMonthlyList[monthIdx].copy(
                    listeningSeconds = updatedMonthlyList[monthIdx].listeningSeconds + addSeconds
                )
                updatedMonthlyList[monthIdx] = updatedMonth
                updatedMonth.listeningSeconds
            } else {
                val newEntry = MonthlyRecordEntry(ymKey, ymTitle, addSeconds)
                updatedMonthlyList.add(0, newEntry)
                addSeconds
            }
            val baseMonthlyRecord = maxOf(current.monthlyRecordSeconds, newMonthSeconds)
            val newMonthlyRecord = if (isDev) maxOf(baseMonthlyRecord, DEV_MAX_MONTHLY_RECORD_SECONDS) else baseMonthlyRecord

            val dowIndex = (LocalDate.now().dayOfWeek.value - DayOfWeek.MONDAY.value).coerceIn(0, 6)
            val updatedWeekdays = current.weekdaySeconds.toMutableList()
            if (dowIndex in updatedWeekdays.indices) {
                updatedWeekdays[dowIndex] = updatedWeekdays[dowIndex] + addSeconds
            }

            val updatedSongs = current.topSongs.toMutableList()
            val existingSongIdx = updatedSongs.indexOfFirst {
                it.songId == songId || (it.title.equals(title, ignoreCase = true) && it.artist.equals(artist, ignoreCase = true))
            }
            if (existingSongIdx >= 0) {
                val prev = updatedSongs[existingSongIdx]
                updatedSongs[existingSongIdx] = prev.copy(
                    playCount = prev.playCount + 1,
                    listeningSeconds = prev.listeningSeconds + addSeconds,
                    thumbnailUrl = thumbnailUrl ?: prev.thumbnailUrl
                )
            } else if (title.isNotBlank()) {
                updatedSongs.add(
                    TopSongStatItem(
                        songId = songId,
                        title = title,
                        artist = artist.ifBlank { "Artis" },
                        playCount = 1,
                        listeningSeconds = addSeconds,
                        thumbnailUrl = thumbnailUrl
                    )
                )
            }
            updatedSongs.sortByDescending { it.playCount }

            val xpGain = 10 + (addSeconds / 60L).toInt().coerceAtLeast(1)
            val newXp = if (isDev) maxOf(current.xp + xpGain, DEV_MAX_XP) else (current.xp + xpGain)
            val newSpec = if (isDev) allLevels[DEV_MAX_LEVEL - 1] else resolveLevelSpec(newXp, null)
            val streakState = StreakManager.state.value

            val updated = current.copy(
                totalListeningSeconds = newTotalSeconds,
                totalSongsPlayed = newTotalSongs,
                currentStreak = if (isDev) maxOf(streakState.currentStreak, DEV_MAX_STREAK) else streakState.currentStreak,
                longestStreak = if (isDev) maxOf(streakState.longestStreak, current.longestStreak, DEV_MAX_STREAK) else maxOf(streakState.longestStreak, current.longestStreak),
                dailyRecordSeconds = newDailyRecord,
                monthlyRecordSeconds = newMonthlyRecord,
                xp = newXp,
                level = newSpec.level,
                topSongs = updatedSongs.take(15),
                monthlyHistory = updatedMonthlyList,
                dailyHistory = updatedDailyList.take(14),
                weekdaySeconds = updatedWeekdays,
            )
            if (newSpec.level > current.level) {
                _levelUpEvent.tryEmit(current.level to newSpec.level)
            }
            _state.value = updated
            persistState(appContext, updated)
            applyDailySongProgressInternal(appContext, addSeconds)
        }
    }

    fun setCustomLevel(context: Context, targetLevel: Int, triggerCelebration: Boolean = true) {
        val appContext = context.applicationContext
        scope.launch {
            if (!initialized.get()) {
                initialized.set(true)
                loadState(appContext)
            }
            val current = _state.value
            val previousLevel = current.levelSpec.level
            val clampedLevel = targetLevel.coerceIn(1, 10)
            val spec = allLevels[clampedLevel - 1]

            val updated = current.copy(
                level = clampedLevel,
                xp = spec.xpThreshold,
            )
            _state.value = updated
            persistState(appContext, updated)

            if (triggerCelebration) {
                val from = if (clampedLevel > previousLevel) previousLevel else (clampedLevel - 1).coerceAtLeast(1)
                val to = clampedLevel.coerceAtLeast(2)
                _levelUpEvent.tryEmit(from to to)
            }
        }
    }

    fun levelUpOne(context: Context) {
        val current = _state.value.levelSpec.level
        if (current < 10) {
            setCustomLevel(context, current + 1, triggerCelebration = true)
        } else {
            _levelUpEvent.tryEmit(9 to 10)
        }
    }

    fun levelDownOne(context: Context) {
        val current = _state.value.levelSpec.level
        if (current > 1) {
            setCustomLevel(context, current - 1, triggerCelebration = false)
        }
    }

    fun updateCustomStats(
        context: Context,
        totalHours: Int,
        totalSongs: Int,
        dailyRecordMinutes: Int,
        monthlyRecordHours: Int,
        xp: Int,
    ) {
        val appContext = context.applicationContext
        scope.launch {
            val current = _state.value
            val coercedXp = xp.coerceAtLeast(0)
            val newSpec = resolveLevelSpec(coercedXp, null)
            val updated = current.copy(
                totalListeningSeconds = totalHours.coerceAtLeast(0) * 3600L,
                totalSongsPlayed = totalSongs.coerceAtLeast(0),
                dailyRecordSeconds = dailyRecordMinutes.coerceAtLeast(0) * 60L,
                monthlyRecordSeconds = monthlyRecordHours.coerceAtLeast(0) * 3600L,
                xp = coercedXp,
                level = newSpec.level,
            )
            _state.value = updated
            persistState(appContext, updated)
        }
    }

    fun resetAllToZero(context: Context) {
        DailyMissionManager.resetAll(context.applicationContext, activeLevel = 1)
        val appContext = context.applicationContext
        scope.launch {
            val zeroState = MusicJourneyState()
            _state.value = zeroState
            StreakManager.setCustomStreakCount(appContext, days = 0, longestDays = 0)
            persistState(appContext, zeroState)
        }
    }

    private suspend fun persistState(context: Context, state: MusicJourneyState) {
        val json = toJsonString(state)
        runCatching {
            context.dataStore.edit { prefs ->
                prefs[ProfileJourneyJsonV2Key] = json
            }
        }
        runCatching {
            File(context.filesDir, JOURNEY_FILENAME).writeText(json)
        }
        runCatching {
            com.ikyvortex.vortexmusic.widget.StreakWidgetReceiver.refreshAll(context)
        }
    }

    fun writeBackupFileSync(context: Context): File {
        val file = File(context.filesDir, JOURNEY_FILENAME)
        runCatching {
            file.writeText(toJsonString(_state.value))
        }
        return file
    }

    fun restoreFromBackupJsonSync(context: Context, rawJson: String): Boolean {
        val parsed = parseJson(rawJson) ?: return false
        _state.value = parsed
        runCatching {
            File(context.filesDir, JOURNEY_FILENAME).writeText(toJsonString(parsed))
        }
        scope.launch {
            persistState(context.applicationContext, parsed)
        }
        return true
    }

    suspend fun exportAllStatsToUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val appContext = context.applicationContext
            val prefs = appContext.dataStore.data.first()
            val streakState = StreakManager.evaluateMidnightReset(appContext)
            val journeyState = _state.value.copy(
                currentStreak = streakState.currentStreak,
                longestStreak = maxOf(streakState.longestStreak, _state.value.longestStreak),
            )
            val journeyJsonObj = JSONObject(toJsonString(journeyState))
            val streakJsonObj = JSONObject().apply {
                put("version", 2)
                put("currentStreak", streakState.currentStreak)
                put("lastListenEpochDay", streakState.lastListenEpochDay)
                put("longestStreak", streakState.longestStreak)
                put("historyEpochDays", JSONArray(streakState.historyEpochDays.sorted()))
                put("freezeReset", streakState.freezeReset)
            }
            val profileJsonObj = JSONObject().apply {
                put("name", prefs[ProfileLocalNameV2Key] ?: "User")
                put("handle", prefs[ProfileLocalHandleV2Key] ?: "@user")
                put("bio", prefs[ProfileLocalBioV2Key] ?: "Belum ada bio")
            }

            val rootBundle = JSONObject().apply {
                put("backupType", "nanas_music_statistics_v2")
                put("exportedAt", System.currentTimeMillis())
                put("journey", journeyJsonObj)
                put("streak", streakJsonObj)
                put("profile", profileJsonObj)
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(rootBundle.toString(2).toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: return@withContext false
            true
        }.getOrElse {
            Timber.tag("MusicJourneyManager").e(it, "Failed to export all statistics")
            false
        }
    }

    suspend fun importAllStatsFromUri(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        runCatching {
            val appContext = context.applicationContext
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext false

            val rawText = rawBytes.toString(Charsets.UTF_8).trim()
            if (rawText.startsWith("{")) {
                val obj = JSONObject(rawText)
                var restoredAny = false

                val journeyObj = obj.optJSONObject("journey")
                if (journeyObj != null) {
                    restoredAny = restoreFromBackupJsonSync(appContext, journeyObj.toString()) || restoredAny
                }
                val streakObj = obj.optJSONObject("streak")
                if (streakObj != null) {
                    restoredAny = StreakManager.restoreFromBackupJsonSync(
                        appContext,
                        streakObj.toString(),
                        ignoreElapsedReset = true
                    ) || restoredAny
                }
                val profileObj = obj.optJSONObject("profile")
                if (profileObj != null) {
                    appContext.dataStore.edit { prefs ->
                        profileObj.optString("name").takeIf { it.isNotBlank() }?.let {
                            prefs[ProfileLocalNameV2Key] = it
                        }
                        profileObj.optString("handle").takeIf { it.isNotBlank() }?.let {
                            prefs[ProfileLocalHandleV2Key] = it
                        }
                        profileObj.optString("bio").takeIf { it.isNotBlank() }?.let {
                            prefs[ProfileLocalBioV2Key] = it
                        }
                    }
                    restoredAny = true
                }

                if (!restoredAny && obj.has("totalListeningSeconds")) {
                    restoredAny = restoreFromBackupJsonSync(appContext, rawText)
                    if (obj.has("currentStreak")) {
                        StreakManager.setCustomStreakCount(
                            appContext,
                            days = obj.optInt("currentStreak", 0),
                            longestDays = obj.optInt("longestStreak", 0)
                        )
                    }
                }

                if (!restoredAny && obj.has("currentStreak")) {
                    restoredAny = StreakManager.restoreFromBackupJsonSync(
                        appContext,
                        rawText,
                        ignoreElapsedReset = true
                    )
                }

                return@withContext restoredAny
            }

            var restoredFromZip = false
            rawBytes.inputStream().zipInputStream().use { zipIn ->
                var entry = tryOrNull { zipIn.nextEntry }
                while (entry != null) {
                    when (entry.name) {
                        JOURNEY_FILENAME, "profile_journey_data.json" -> {
                            val entryJson = zipIn.readBytes().toString(Charsets.UTF_8)
                            restoredFromZip = restoreFromBackupJsonSync(appContext, entryJson) || restoredFromZip
                        }
                        StreakManager.STREAK_FILENAME -> {
                            val entryJson = zipIn.readBytes().toString(Charsets.UTF_8)
                            restoredFromZip = StreakManager.restoreFromBackupJsonSync(
                                appContext,
                                entryJson,
                                ignoreElapsedReset = true
                            ) || restoredFromZip
                        }
                    }
                    entry = tryOrNull { zipIn.nextEntry }
                }
            }
            restoredFromZip
        }.getOrElse {
            Timber.tag("MusicJourneyManager").e(it, "Failed to import statistics file")
            false
        }
    }

    fun toJsonString(state: MusicJourneyState): String {
        val songsObj = JSONObject()
        state.topSongs.forEach { item ->
            songsObj.put(
                item.songId,
                JSONObject().apply {
                    put("title", item.title)
                    put("artist", item.artist)
                    put("playCount", item.playCount)
                    put("listeningSeconds", item.listeningSeconds)
                    put("thumbnailUrl", item.thumbnailUrl ?: "")
                }
            )
        }
        val monthlyArr = JSONArray()
        state.monthlyHistory.forEach { m ->
            monthlyArr.put(
                JSONObject().apply {
                    put("yearMonthKey", m.yearMonthKey)
                    put("displayTitle", m.displayTitle)
                    put("listeningSeconds", m.listeningSeconds)
                }
            )
        }
        val dailyArr = JSONArray()
        state.dailyHistory.forEach { d ->
            dailyArr.put(
                JSONObject().apply {
                    put("epochDay", d.epochDay)
                    put("displayDate", d.displayDate)
                    put("listeningSeconds", d.listeningSeconds)
                }
            )
        }
        val weekdayArr = JSONArray(state.weekdaySeconds)

        val root = JSONObject().apply {
            put("version", 2)
            put("totalListeningSeconds", state.totalListeningSeconds)
            put("totalSongsPlayed", state.totalSongsPlayed)
            put("currentStreak", state.currentStreak)
            put("longestStreak", state.longestStreak)
            put("dailyRecordSeconds", state.dailyRecordSeconds)
            put("monthlyRecordSeconds", state.monthlyRecordSeconds)
            put("xp", state.xp)
            put("level", state.level)
            put("songs", songsObj)
            put("monthlyHistory", monthlyArr)
            put("dailyHistory", dailyArr)
            put("weekdaySeconds", weekdayArr)
        }
        return root.toString(2)
    }

    private fun parseJson(raw: String): MusicJourneyState? = runCatching {
        val obj = JSONObject(raw)
        val totalSec = obj.optLong("totalListeningSeconds", 0L).coerceAtLeast(0L)
        val totalSongs = obj.optInt("totalSongsPlayed", 0).coerceAtLeast(0)
        val curStreak = obj.optInt("currentStreak", 0).coerceAtLeast(0)
        val longStreak = obj.optInt("longestStreak", curStreak).coerceAtLeast(curStreak)
        val dailyRec = obj.optLong("dailyRecordSeconds", 0L).coerceAtLeast(0L)
        val monthlyRec = obj.optLong("monthlyRecordSeconds", 0L).coerceAtLeast(0L)
        val xp = obj.optInt("xp", 0).coerceAtLeast(0)
        val level = resolveLevelSpec(xp, null).level

        val parsedSongs = mutableListOf<TopSongStatItem>()
        val songsObj = obj.optJSONObject("songs")
        if (songsObj != null) {
            val keys = songsObj.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                val s = songsObj.optJSONObject(key) ?: continue
                parsedSongs.add(
                    TopSongStatItem(
                        songId = key,
                        title = s.optString("title", "Unknown"),
                        artist = s.optString("artist", "Unknown"),
                        playCount = s.optInt("playCount", 1),
                        listeningSeconds = s.optLong("listeningSeconds", 180L),
                        thumbnailUrl = s.optString("thumbnailUrl", "").ifBlank { null },
                    )
                )
            }
            parsedSongs.sortByDescending { it.playCount }
        }

        val parsedMonthly = mutableListOf<MonthlyRecordEntry>()
        val monthlyArr = obj.optJSONArray("monthlyHistory")
        if (monthlyArr != null) {
            for (i in 0 until monthlyArr.length()) {
                val m = monthlyArr.optJSONObject(i) ?: continue
                parsedMonthly.add(
                    MonthlyRecordEntry(
                        yearMonthKey = m.optString("yearMonthKey", ""),
                        displayTitle = m.optString("displayTitle", ""),
                        listeningSeconds = m.optLong("listeningSeconds", 0L),
                    )
                )
            }
        }

        val parsedDaily = mutableListOf<DailyRecordEntry>()
        val dailyArr = obj.optJSONArray("dailyHistory")
        if (dailyArr != null) {
            for (i in 0 until dailyArr.length()) {
                val d = dailyArr.optJSONObject(i) ?: continue
                parsedDaily.add(
                    DailyRecordEntry(
                        epochDay = d.optLong("epochDay", LocalDate.now().toEpochDay()),
                        displayDate = d.optString("displayDate", "Hari Ini"),
                        listeningSeconds = d.optLong("listeningSeconds", 0L),
                    )
                )
            }
        }

        val parsedWeekdays = mutableListOf<Long>()
        val weekdayArr = obj.optJSONArray("weekdaySeconds")
        if (weekdayArr != null && weekdayArr.length() == 7) {
            for (i in 0 until 7) {
                parsedWeekdays.add(weekdayArr.optLong(i, 0L).coerceAtLeast(0L))
            }
        }

        MusicJourneyState(
            totalListeningSeconds = totalSec,
            totalSongsPlayed = totalSongs,
            currentStreak = curStreak,
            longestStreak = longStreak,
            dailyRecordSeconds = dailyRec,
            monthlyRecordSeconds = monthlyRec,
            xp = xp,
            level = level,
            topSongs = parsedSongs,
            monthlyHistory = parsedMonthly,
            dailyHistory = parsedDaily,
            weekdaySeconds = if (parsedWeekdays.size == 7) parsedWeekdays else List(7) { 0L },
        )
    }.getOrNull()

    private data class MissionTemplate(
        val id: String,
        val type: DailyMissionType,
        val title: String,
        val description: String,
        val target: Int,
        val xpReward: Int,
    )

    private val missionPool = listOf(
        MissionTemplate("play_2", DailyMissionType.PLAY_SONGS, "Putar 2 Lagu", "Putar 2 lagu hari ini (min. 30 dtk)", 2, 55),
        MissionTemplate("play_3", DailyMissionType.PLAY_SONGS, "Putar 3 Lagu", "Putar 3 lagu hari ini (min. 30 dtk)", 3, 75),
        MissionTemplate("play_5", DailyMissionType.PLAY_SONGS, "Putar 5 Lagu", "Putar 5 lagu hari ini (min. 30 dtk)", 5, 90),
        MissionTemplate("listen_3", DailyMissionType.LISTEN_MINUTES, "Dengar 3 Menit", "Dengarkan musik selama 3 menit hari ini", 3, 55),
        MissionTemplate("listen_5", DailyMissionType.LISTEN_MINUTES, "Dengar 5 Menit", "Dengarkan musik selama 5 menit hari ini", 5, 75),
        MissionTemplate("listen_10", DailyMissionType.LISTEN_MINUTES, "Dengar 10 Menit", "Dengarkan musik selama 10 menit hari ini", 10, 90),
        MissionTemplate("listen_15", DailyMissionType.LISTEN_MINUTES, "Dengar 15 Menit", "Nikmati musik 15 menit tanpa henti", 15, 95),
        MissionTemplate("lyrics_1", DailyMissionType.OPEN_LYRICS, "Baca 1 Lirik Lagu", "Buka tampilan lirik saat memutar lagu", 1, 80),
        MissionTemplate("like_1", DailyMissionType.LIKE_SONG, "Favoritkan 1 Lagu", "Sukai 1 lagu kesukaanmu hari ini", 1, 90),
        MissionTemplate("explore_1", DailyMissionType.VISIT_EXPLORE, "Jelajah Explore", "Buka tab Explore untuk temukan musik", 1, 50),
        MissionTemplate("studio_1", DailyMissionType.OPEN_STUDIO, "Karya di Studio", "Buka Code Studio atau Motion Studio", 1, 85),
    )

    private fun generateRandomDailyMissions(epochDay: Long): DailyMissionsState {
        val rng = java.util.Random(epochDay * 7919L + 104729L)
        val byType = missionPool.groupBy { it.type }
        val chosen = mutableListOf<DailyMissionItem>()

        val coreTypes = listOf(DailyMissionType.PLAY_SONGS, DailyMissionType.LISTEN_MINUTES).shuffled(rng)
        val otherTypes = (DailyMissionType.values().toList() - coreTypes.toSet()).shuffled(rng)
        val orderedTypes = listOf(coreTypes.first()) + (listOf(coreTypes.last()) + otherTypes).shuffled(rng)

        for (t in orderedTypes) {
            if (chosen.size >= 4) break
            val candidates = byType[t].orEmpty()
            if (candidates.isNotEmpty()) {
                val pick = candidates[rng.nextInt(candidates.size)]
                chosen.add(
                    DailyMissionItem(
                        id = "${pick.id}_$epochDay",
                        type = pick.type,
                        title = pick.title,
                        description = pick.description,
                        target = pick.target,
                        progress = 0,
                        xpReward = pick.xpReward,
                        claimed = false,
                    )
                )
            }
        }
        return DailyMissionsState(epochDay = epochDay, missions = chosen)
    }

    private fun loadOrCreateDailyMissions(context: Context): DailyMissionsState {
        val today = LocalDate.now().toEpochDay()
        val file = File(context.filesDir, DAILY_MISSIONS_FILENAME)
        val loaded = if (file.exists()) {
            runCatching { parseDailyMissionsJson(file.readText()) }.getOrNull()
        } else null
        val active = if (loaded != null && loaded.epochDay == today && loaded.missions.isNotEmpty()) {
            loaded
        } else {
            generateRandomDailyMissions(today)
        }
        _dailyMissions.value = active
        persistDailyMissions(context, active)
        return active
    }

    private fun persistDailyMissions(context: Context, state: DailyMissionsState) {
        runCatching {
            val arr = JSONArray()
            state.missions.forEach { item ->
                arr.put(JSONObject().apply {
                    put("id", item.id)
                    put("type", item.type.name)
                    put("title", item.title)
                    put("description", item.description)
                    put("target", item.target)
                    put("progress", item.progress)
                    put("xpReward", item.xpReward)
                    put("claimed", item.claimed)
                })
            }
            val root = JSONObject().apply {
                put("epochDay", state.epochDay)
                put("bonusClaimed", state.bonusClaimed)
                put("todayXpEarned", state.todayXpEarned)
                put("todayListeningSeconds", state.todayListeningSeconds)
                put("bonusXp", state.bonusXp)
                put("missions", arr)
            }
            File(context.filesDir, DAILY_MISSIONS_FILENAME).writeText(root.toString())
        }
    }

    private fun parseDailyMissionsJson(raw: String): DailyMissionsState? = runCatching {
        val obj = JSONObject(raw)
        val epochDay = obj.optLong("epochDay", 0L)
        val arr = obj.optJSONArray("missions") ?: return@runCatching null
        val list = mutableListOf<DailyMissionItem>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val type = runCatching { DailyMissionType.valueOf(o.optString("type")) }.getOrNull() ?: continue
            list.add(
                DailyMissionItem(
                    id = o.optString("id"),
                    type = type,
                    title = o.optString("title"),
                    description = o.optString("description"),
                    target = o.optInt("target", 1).coerceAtLeast(1),
                    progress = o.optInt("progress", 0).coerceAtLeast(0),
                    xpReward = o.optInt("xpReward", 60).coerceAtLeast(10),
                    claimed = o.optBoolean("claimed", false),
                )
            )
        }
        DailyMissionsState(
            epochDay = epochDay,
            missions = list,
            bonusClaimed = obj.optBoolean("bonusClaimed", false),
            todayXpEarned = obj.optInt("todayXpEarned", 0),
            todayListeningSeconds = obj.optLong("todayListeningSeconds", 0L),
            bonusXp = obj.optInt("bonusXp", 60),
        )
    }.getOrNull()

    private suspend fun applyDailySongProgressInternal(appContext: Context, addSeconds: Long) {
        val cur = loadOrCreateDailyMissions(appContext)
        val newListenSec = cur.todayListeningSeconds + addSeconds
        val newListenMin = (newListenSec / 60L).toInt()
        var xpToAdd = 0
        val updatedMissions = cur.missions.map { m ->
            when (m.type) {
                DailyMissionType.PLAY_SONGS -> {
                    val np = (m.progress + 1).coerceAtMost(m.target)
                    val done = np >= m.target
                    if (done && !m.claimed) xpToAdd += m.xpReward
                    m.copy(progress = np, claimed = m.claimed || done)
                }
                DailyMissionType.LISTEN_MINUTES -> {
                    val np = maxOf(m.progress, newListenMin).coerceAtMost(m.target)
                    val done = np >= m.target
                    if (done && !m.claimed) xpToAdd += m.xpReward
                    m.copy(progress = np, claimed = m.claimed || done)
                }
                else -> m
            }
        }
        val allDone = updatedMissions.isNotEmpty() && updatedMissions.all { it.claimed }
        var bonusGranted = cur.bonusClaimed
        if (allDone && !bonusGranted) {
            xpToAdd += cur.bonusXp
            bonusGranted = true
        }
        val nextMissionsState = cur.copy(
            missions = updatedMissions,
            bonusClaimed = bonusGranted,
            todayXpEarned = cur.todayXpEarned + xpToAdd,
            todayListeningSeconds = newListenSec,
        )
        _dailyMissions.value = nextMissionsState
        persistDailyMissions(appContext, nextMissionsState)
        if (xpToAdd > 0) grantMissionXp(appContext, xpToAdd)
    }

    fun recordDailyMissionProgress(context: Context, type: DailyMissionType, delta: Int = 1) {
        when (type) {
            DailyMissionType.LIKE_SONG -> DailyMissionManager.onSongLiked(context, "liked_${System.currentTimeMillis()}")
            DailyMissionType.OPEN_LYRICS -> DailyMissionManager.onLyricsOpened(context, "lyrics_${System.currentTimeMillis()}")
            DailyMissionType.VISIT_EXPLORE -> DailyMissionManager.onSearchPerformed(context, "explore_${System.currentTimeMillis()}")
            else -> Unit
        }
        val appContext = context.applicationContext
        scope.launch {
            if (!initialized.get()) {
                initialized.set(true)
                loadState(appContext)
            }
            val cur = loadOrCreateDailyMissions(appContext)
            var xpToAdd = 0
            var changed = false
            val updatedMissions = cur.missions.map { m ->
                if (m.type == type && !m.claimed) {
                    val np = (m.progress + delta).coerceAtMost(m.target)
                    if (np != m.progress) changed = true
                    val done = np >= m.target
                    if (done) xpToAdd += m.xpReward
                    m.copy(progress = np, claimed = done)
                } else m
            }
            if (!changed && xpToAdd == 0) return@launch
            val allDone = updatedMissions.isNotEmpty() && updatedMissions.all { it.claimed }
            var bonusGranted = cur.bonusClaimed
            if (allDone && !bonusGranted) {
                xpToAdd += cur.bonusXp
                bonusGranted = true
            }
            val nextState = cur.copy(
                missions = updatedMissions,
                bonusClaimed = bonusGranted,
                todayXpEarned = cur.todayXpEarned + xpToAdd,
            )
            _dailyMissions.value = nextState
            persistDailyMissions(appContext, nextState)
            if (xpToAdd > 0) grantMissionXp(appContext, xpToAdd)
        }
    }

    suspend fun grantMissionXp(appContext: Context, xpToAdd: Int) {
        val current = _state.value
        val newXp = current.xp + xpToAdd
        val newSpec = resolveLevelSpec(newXp, null)
        val updated = current.copy(xp = newXp, level = maxOf(current.level, newSpec.level))
        if (updated.level > current.level) {
            _levelUpEvent.tryEmit(current.level to updated.level)
        }
        _state.value = updated
        persistState(appContext, updated)
        DailyMissionManager.syncActiveLevel(appContext, updated.levelSpec.level)
    }

}
