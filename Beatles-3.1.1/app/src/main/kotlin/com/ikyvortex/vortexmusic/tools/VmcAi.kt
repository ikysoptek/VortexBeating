/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 *
 * Chat AI "VMC (Vortex Music Corporation)": tombol mengambang di pojok kanan (bisa digeser).
 * Ditekan -> membuka halaman chat layar penuh. Tema otomatis: Pastel Notebook atau Kaca.
 * Font judul = Gloria Hallelujah (sama dengan watermark poster).
 */
package com.ikyvortex.vortexmusic.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.ikyvortex.vortexmusic.ui.theme.LocalSoftTheme
import com.ikyvortex.vortexmusic.ui.theme.SoftDisplayFont
import com.ikyvortex.vortexmusic.ui.theme.SoftPalette
import com.ikyvortex.vortexmusic.ui.theme.SoftSansFont
import com.ikyvortex.vortexmusic.ui.theme.softNeo
import com.ikyvortex.vortexmusic.ui.theme.softPaperLines
import com.ikyvortex.vortexmusic.ui.utils.crystalLiquidGlassSurface
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.UUID
import kotlin.math.roundToInt

// ---------------------------------------------------------------------------------------------
// Backend (DeepAI chat)
// ---------------------------------------------------------------------------------------------

object VmcAi {
    const val NAME = "VMC"
    const val FULL_NAME = "Vortex Music Corporation"

    private const val PERSONA =
        "Kamu adalah VMC (Vortex Music Corporation), asisten AI resmi aplikasi pemutar musik Vortex Music. " +
        "ATURAN: (1) Fokus dan jawab LANGSUNG pesan terakhir pengguna, jangan ngelantur atau mengulang sapaan. " +
        "(2) Balas dengan bahasa Indonesia santai, singkat (maks 4 kalimat) kecuali diminta panjang. " +
        "(3) Kalau pengguna menyapa/menulis dalam bahasa lain (mis. Jepang 'ohayou gozaimasu', Inggris, Korea), balas sapaannya dengan bahasa itu lalu beri arti singkat dalam bahasa Indonesia. " +
        "(4) Kalau ditanya soal lagu/lirik/artis, jawab berdasarkan lagu yang sedang diputar bila relevan; jangan mengarang fakta, katakan 'aku kurang yakin' jika tidak tahu. " +
        "(5) Fitur aplikasi yang kamu tahu: pemutar musik + lirik (terjemahan, romanisasi), Video Lirik, Poster Bergerak, Poster Playlist, Perpustakaan (Playlists, Disukai, Offline, Artis), Import Playlist Spotify, dan tab Tools (downloader TikTok/IG/FB/Pinterest, AI Edit Foto, kuis, Al-Qur'an, dll). " +
        "(6) Jangan mengaku sebagai model/perusahaan lain; kamu adalah VMC dari Vortex Music Corporation."

    /** MD5 hex lalu dibalik — pola yang dipakai klien web DeepAI untuk api-key "tryit". */
    private fun md5Rev(s: String): String =
        MessageDigest.getInstance("MD5").digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }.reversed()

    private fun apiKey(ua: String): String {
        val rand = (Math.random() * 100_000_000_000.0).roundToInt().toString()
        val h1 = md5Rev(ua + rand + "hackers_become_a_little_stinkier_every_time_they_hack")
        val h2 = md5Rev(ua + h1)
        val h3 = md5Rev(ua + h2)
        return "tryit-$rand-$h3"
    }

    class Msg(val fromUser: Boolean, val text: String)

    /** [nowPlaying] = "Judul — Artis" lagu yang sedang diputar (konteks agar jawaban nyambung). */
    suspend fun chat(history: List<Msg>, nowPlaying: String? = null): String {
        val arr = JSONArray()
        // Jendela 8 pesan terakhir; aturan persona SELALU ikut di pesan pertama jendela supaya tidak hilang/ngelantur.
        val window = history.takeLast(8).dropWhile { !it.fromUser }
        val ctx = buildString {
            append(PERSONA)
            if (!nowPlaying.isNullOrBlank()) append("\n\nKonteks: pengguna sedang memutar lagu \"$nowPlaying\".")
        }
        var personaDone = false
        for (m in window) {
            val content = if (m.fromUser && !personaDone) { personaDone = true; "$ctx\n\nPesan pengguna: ${m.text}" } else m.text
            arr.put(JSONObject().put("role", if (m.fromUser) "user" else "assistant").put("content", content))
        }
        val ua = ToolsConfig.UA
        val r = Net.postMultipart(
            "https://api.deepai.org/hacking_is_a_serious_crime",
            listOf(
                Net.Part("chat_style", value = "chat"), Net.Part("language", value = "id"),
                Net.Part("chatHistory", value = arr.toString()), Net.Part("model", value = "standard"),
                Net.Part("session_uuid", value = UUID.randomUUID().toString()), Net.Part("hacker_is_stinky", value = "very_stinky"),
            ),
            mapOf("api-key" to apiKey(ua), "Origin" to "https://deepai.org", "Referer" to "https://deepai.org/chat"),
            timeoutMs = 90_000,
        )
        if (!r.ok) throw ToolException("Server AI sibuk (HTTP ${r.code}). Coba lagi.")
        return r.text.trim().ifBlank { throw ToolException("Jawaban kosong.") }
    }
}

// ---------------------------------------------------------------------------------------------
// State (bertahan selama aplikasi hidup, jadi riwayat chat tidak hilang saat keluar halaman)
// ---------------------------------------------------------------------------------------------

object VmcChatState {
    val msgs = mutableStateListOf<VmcAi.Msg>()
    var loading by mutableStateOf(false)
}

// ---------------------------------------------------------------------------------------------
// Tombol mengambang (kanan, bisa digeser) -> buka halaman chat penuh
// ---------------------------------------------------------------------------------------------

@Composable
fun VmcAiFloating(visible: Boolean, onOpen: () -> Unit) {
    if (!visible) return
    val soft = LocalSoftTheme.current
    val dark = vxDark()
    val ink = SoftPalette.ink(dark)
    val fg = vxFg()
    val density = LocalDensity.current
    var ox by remember { mutableFloatStateOf(0f) }
    var oy by remember { mutableFloatStateOf(0f) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxWpx = with(density) { maxWidth.toPx() }
        val maxHpx = with(density) { maxHeight.toPx() }
        val fabMod = Modifier
            .align(Alignment.BottomEnd)
            .padding(end = 10.dp, bottom = 150.dp)
            .offset { IntOffset(ox.roundToInt(), oy.roundToInt()) }
            .size(54.dp)
            .pointerInput(maxWpx, maxHpx) {
                detectDragGestures { change, drag ->
                    change.consume()
                    ox = (ox + drag.x).coerceIn(-(maxWpx - 160f), 0f)
                    oy = (oy + drag.y).coerceIn(-(maxHpx - 420f), 120f)
                }
            }
            .clickable { onOpen() }
        val shaped = if (soft) fabMod.softNeo(fill = SoftPalette.Yellow, ink = ink, corner = 18.dp, border = 3.dp, shadow = 4.dp)
        else fabMod.background(Color_AccentBg, CircleShape).crystalLiquidGlassSurface(CircleShape)
        Box(shaped, contentAlignment = Alignment.Center) {
            Text(VmcAi.NAME, color = if (soft) SoftPalette.Ink else androidx.compose.ui.graphics.Color.White, fontFamily = SoftDisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
        }
    }
}

private val Color_AccentBg = androidx.compose.ui.graphics.Color(0xFF1B2A4A)

// ---------------------------------------------------------------------------------------------
// Halaman chat penuh
// ---------------------------------------------------------------------------------------------

@Composable
fun VmcAiChatScreen(navController: NavController) {
    val soft = LocalSoftTheme.current
    val dark = vxDark()
    val ink = SoftPalette.ink(dark)
    val fg = vxFg()
    val scope = rememberCoroutineScope()
    val msgs = VmcChatState.msgs
    val pc = com.ikyvortex.vortexmusic.LocalPlayerConnection.current
    val meta = pc?.mediaMetadata?.collectAsState()?.value
    val nowPlaying = meta?.let { m -> "${m.title} — ${m.artists.joinToString(", ") { it.name }}" }
    var input by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    fun send(text: String) {
        val q = text.trim()
        if (q.isEmpty() || VmcChatState.loading) return
        msgs += VmcAi.Msg(true, q)
        VmcChatState.loading = true
        scope.launch {
            val reply = try { VmcAi.chat(msgs.toList(), nowPlaying) } catch (e: Exception) { "⚠ ${e.message ?: "Gagal menghubungi VMC."}" }
            msgs += VmcAi.Msg(false, reply)
            VmcChatState.loading = false
        }
    }
    LaunchedEffect(msgs.size, VmcChatState.loading) { listState.animateScrollToItem(msgs.size + if (VmcChatState.loading) 1 else 0) }

    VxScreen(solid = true) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(42.dp).crystalLiquidGlassSurface(RoundedCornerShape(14.dp)).clickable { navController.popBackStack() }, contentAlignment = Alignment.Center) {
                Text("←", color = fg, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(VmcAi.NAME, color = fg, fontFamily = SoftDisplayFont, fontWeight = FontWeight.Bold, fontSize = 24.sp)
                Text(VmcAi.FULL_NAME, color = vxSub(), fontFamily = SoftSansFont, fontSize = 12.sp)
            }
            if (msgs.isNotEmpty()) Box(Modifier.crystalLiquidGlassSurface(RoundedCornerShape(50)).clickable { msgs.clear() }.padding(horizontal = 14.dp, vertical = 8.dp)) {
                Text("Hapus", color = fg, fontFamily = SoftSansFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Box(Modifier.fillMaxWidth().weight(1f).then(if (soft) Modifier.softPaperLines() else Modifier)) {
            LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { Spacer(Modifier.height(4.dp)) }
                item { Bubble(false, "Halo! Aku VMC dari Vortex Music Corporation. Mau cari lagu, tanya lirik, atau ngobrol apa hari ini?", soft, dark) }
                items(msgs.size) { i -> Bubble(msgs[i].fromUser, msgs[i].text, soft, dark) }
                if (VmcChatState.loading) item { Bubble(false, "VMC sedang mengetik…", soft, dark) }
                item { Spacer(Modifier.height(8.dp)) }
            }
        }

        Row(Modifier.fillMaxWidth().imePadding().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.weight(1f)
                    .then(if (soft) Modifier.softNeo(fill = if (dark) SoftPalette.PaperLineDark else androidx.compose.ui.graphics.Color.White, ink = ink, corner = 18.dp, border = 2.5.dp, shadow = 3.dp) else Modifier.crystalLiquidGlassSurface(RoundedCornerShape(20.dp)))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
            ) {
                if (input.isEmpty()) Text("Tanya VMC…", color = fg.copy(alpha = 0.45f), fontFamily = SoftSansFont, fontSize = 15.sp)
                BasicTextField(
                    value = input, onValueChange = { input = it },
                    textStyle = TextStyle(color = fg, fontFamily = SoftSansFont, fontSize = 15.sp),
                    cursorBrush = SolidColor(fg), maxLines = 5, modifier = Modifier.fillMaxWidth(),
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(50.dp)
                    .then(if (soft) Modifier.softNeo(fill = SoftPalette.Yellow, ink = ink, corner = 18.dp, border = 2.5.dp, shadow = 3.dp) else Modifier.background(MaterialTheme.colorScheme.primary, CircleShape))
                    .clickable { val t = input; input = ""; send(t) },
                contentAlignment = Alignment.Center,
            ) { Text("➤", color = if (soft) ink else MaterialTheme.colorScheme.onPrimary, fontSize = 19.sp) }
        }
        Spacer(Modifier.height(92.dp))
    }
}

@Composable
private fun Bubble(fromUser: Boolean, text: String, soft: Boolean, dark: Boolean) {
    val ink = SoftPalette.ink(dark)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start) {
        val base = Modifier.widthIn(max = 310.dp)
        val shape = RoundedCornerShape(18.dp)
        val shaped = when {
            soft && fromUser -> base.softNeo(fill = if (dark) SoftPalette.PastelsDark[2] else SoftPalette.SkyBlue, ink = ink, corner = 18.dp, border = 2.dp, shadow = 3.dp)
            soft -> base.softNeo(fill = if (dark) SoftPalette.PastelsDark[0] else SoftPalette.Yellow, ink = ink, corner = 18.dp, border = 2.dp, shadow = 3.dp)
            fromUser -> base.background(MaterialTheme.colorScheme.primary, shape)
            else -> base.background(MaterialTheme.colorScheme.surfaceVariant, shape)
        }
        val txtColor = when {
            soft -> ink
            fromUser -> MaterialTheme.colorScheme.onPrimary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        }
        Column(shaped.padding(horizontal = 14.dp, vertical = 10.dp)) {
            if (!fromUser) Text(VmcAi.NAME, color = txtColor.copy(alpha = 0.75f), fontFamily = SoftDisplayFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            Text(text, color = txtColor, fontFamily = SoftSansFont, fontSize = 14.5.sp, lineHeight = 21.sp)
        }
    }
}
