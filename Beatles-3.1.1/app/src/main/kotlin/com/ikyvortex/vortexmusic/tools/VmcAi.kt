/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 *
 * Chat AI "VMC (Vortex Music Corporation)": tombol mengambang di pojok kanan (bisa digeser) +
 * panel tanya-jawab. Tema otomatis: Pastel Notebook (kertas) atau Kaca. Font judul = Gloria Hallelujah
 * (sama dengan watermark poster).
 */
package com.ikyvortex.vortexmusic.tools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
        "Kamu adalah VMC (Vortex Music Corporation), asisten AI resmi aplikasi Vortex Music. " +
        "Jawab dalam bahasa Indonesia yang santai, ramah, ringkas dan jelas. " +
        "Kamu membantu soal musik, lirik, rekomendasi lagu, fitur aplikasi, dan pertanyaan umum. " +
        "Jangan mengaku sebagai model/perusahaan lain; jika ditanya, kamu adalah VMC dari Vortex Music Corporation."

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

    suspend fun chat(history: List<Msg>): String {
        val arr = JSONArray()
        var personaDone = false
        for (m in history) {
            val content = if (m.fromUser && !personaDone) { personaDone = true; "$PERSONA\n\nPertanyaan pengguna: ${m.text}" } else m.text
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
// UI
// ---------------------------------------------------------------------------------------------

/** Pasang di dalam Box root (di atas konten). Tombol di kanan, tidak menutupi UI utama; bisa digeser. */
@Composable
fun VmcAiFloating(visible: Boolean) {
    if (!visible) return
    val soft = LocalSoftTheme.current
    val dark = vxDark()
    val ink = SoftPalette.ink(dark)
    val fg = vxFg()
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()

    var open by remember { mutableStateOf(false) }
    var ox by remember { mutableFloatStateOf(0f) }
    var oy by remember { mutableFloatStateOf(0f) }
    val msgs = remember { mutableStateListOf<VmcAi.Msg>() }
    var input by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    fun send() {
        val q = input.trim()
        if (q.isEmpty() || loading) return
        input = ""
        msgs += VmcAi.Msg(true, q)
        loading = true
        scope.launch {
            val reply = try { VmcAi.chat(msgs.toList()) } catch (e: Exception) { "⚠ ${e.message ?: "Gagal menghubungi VMC."}" }
            msgs += VmcAi.Msg(false, reply)
            loading = false
        }
    }
    LaunchedEffect(msgs.size, loading) { if (msgs.isNotEmpty()) listState.animateScrollToItem(msgs.size) }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val maxWpx = with(density) { maxWidth.toPx() }
        val maxHpx = with(density) { maxHeight.toPx() }

        if (open) {
            val panelW = minOf(maxWidth - 20.dp, 360.dp)
            val panelH = minOf(maxHeight * 0.62f, 500.dp)
            val panelMod = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 10.dp, bottom = 96.dp)
                .imePadding()
                .size(panelW, panelH)
            val shaped = if (soft) panelMod.softNeo(fill = if (dark) SoftPalette.PaperDark else SoftPalette.Paper, ink = ink, corner = 24.dp, border = 3.dp, shadow = 5.dp, tape = true)
            else panelMod.crystalLiquidGlassSurface(RoundedCornerShape(26.dp))
            Column(shaped) {
                Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 10.dp, top = 12.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(VmcAi.NAME, color = fg, fontFamily = SoftDisplayFont, fontWeight = FontWeight.Bold, fontSize = 22.sp)
                        Text(VmcAi.FULL_NAME, color = vxSub(), fontFamily = SoftSansFont, fontSize = 11.sp)
                    }
                    Box(Modifier.size(34.dp).clickable { open = false }, contentAlignment = Alignment.Center) {
                        Text("✕", color = fg, fontSize = 16.sp, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth().then(if (soft) Modifier.softPaperLines() else Modifier)) {
                    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        item {
                            Bubble(false, "Halo! Aku VMC dari Vortex Music Corporation. Mau cari lagu, tanya lirik, atau ngobrol apa hari ini?", soft, dark)
                        }
                        items(msgs.size) { i -> Bubble(msgs[i].fromUser, msgs[i].text, soft, dark) }
                        if (loading) item { Bubble(false, "VMC sedang mengetik…", soft, dark) }
                    }
                }
                Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.weight(1f)
                            .then(if (soft) Modifier.softNeo(fill = if (dark) SoftPalette.PaperLineDark else Color_White, ink = ink, corner = 16.dp, border = 2.5.dp, shadow = 3.dp) else Modifier.crystalLiquidGlassSurface(RoundedCornerShape(18.dp)))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        if (input.isEmpty()) Text("Tanya VMC…", color = fg.copy(alpha = 0.4f), fontFamily = SoftSansFont, fontSize = 14.sp)
                        BasicTextField(
                            value = input, onValueChange = { input = it },
                            textStyle = TextStyle(color = fg, fontFamily = SoftSansFont, fontSize = 14.sp),
                            cursorBrush = SolidColor(fg), maxLines = 4, modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(46.dp)
                            .then(if (soft) Modifier.softNeo(fill = SoftPalette.Yellow, ink = ink, corner = 16.dp, border = 2.5.dp, shadow = 3.dp) else Modifier.crystalLiquidGlassSurface(CircleShape))
                            .clickable { send() },
                        contentAlignment = Alignment.Center,
                    ) { Text("➤", color = if (soft) ink else fg, fontSize = 18.sp) }
                }
            }
        } else {
            // Tombol mengambang (kanan), bisa digeser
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
                .clickable { open = true }
            val shaped = if (soft) fabMod.softNeo(fill = SoftPalette.Yellow, ink = ink, corner = 18.dp, border = 3.dp, shadow = 4.dp)
            else fabMod.crystalLiquidGlassSurface(CircleShape)
            Box(shaped, contentAlignment = Alignment.Center) {
                Text(VmcAi.NAME, color = if (soft) SoftPalette.Ink else fg, fontFamily = SoftDisplayFont, fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
            }
        }
    }
}

private val Color_White = androidx.compose.ui.graphics.Color.White

@Composable
private fun Bubble(fromUser: Boolean, text: String, soft: Boolean, dark: Boolean) {
    val ink = SoftPalette.ink(dark)
    val fg = vxFg()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (fromUser) Arrangement.End else Arrangement.Start) {
        val base = Modifier.widthIn(max = 270.dp)
        val shaped = when {
            soft && fromUser -> base.softNeo(fill = if (dark) SoftPalette.PastelsDark[2] else SoftPalette.SkyBlue, ink = ink, corner = 16.dp, border = 2.dp, shadow = 3.dp)
            soft -> base.softNeo(fill = if (dark) SoftPalette.PastelsDark[0] else SoftPalette.Yellow, ink = ink, corner = 16.dp, border = 2.dp, shadow = 3.dp)
            else -> base.crystalLiquidGlassSurface(RoundedCornerShape(18.dp))
        }
        Column(shaped.padding(horizontal = 12.dp, vertical = 8.dp)) {
            if (!fromUser) Text(VmcAi.NAME, color = fg.copy(alpha = 0.7f), fontFamily = SoftDisplayFont, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(text, color = fg, fontFamily = SoftSansFont, fontSize = 13.5.sp, lineHeight = 19.sp)
        }
    }
}
