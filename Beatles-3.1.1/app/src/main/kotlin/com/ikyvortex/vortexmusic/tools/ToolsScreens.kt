/**
 * Vortex Music Corporation (VMC) Project (C) 2026
 *
 * UI Tools. Otomatis mengikuti tema aktif: Pastel Notebook (LocalSoftTheme) atau Kaca (Liquid Glass).
 * Font: Gloria Hallelujah (judul), Plus Jakarta Sans (isi), JetBrains Mono (kode/angka) dari res/font.
 */
package com.ikyvortex.vortexmusic.tools

import android.widget.Toast
import java.net.URL
import java.io.File
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.provider.MediaStore
import android.os.Build
import android.content.Context
import android.content.ContentValues
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.ikyvortex.vortexmusic.constants.AccountEmailKey
import com.ikyvortex.vortexmusic.ui.theme.LocalSoftTheme
import com.ikyvortex.vortexmusic.ui.theme.SoftDisplayFont
import com.ikyvortex.vortexmusic.ui.theme.SoftMonoFont
import com.ikyvortex.vortexmusic.ui.theme.SoftNotebookBackground
import com.ikyvortex.vortexmusic.ui.theme.SoftPalette
import com.ikyvortex.vortexmusic.ui.theme.SoftSansFont
import com.ikyvortex.vortexmusic.ui.utils.crystalLiquidGlassPill
import com.ikyvortex.vortexmusic.ui.utils.crystalLiquidGlassSurface
import com.ikyvortex.vortexmusic.utils.rememberPreference
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

// ---------------------------------------------------------------------------------------------
// Primitif tema
// ---------------------------------------------------------------------------------------------

@Composable
internal fun vxDark(): Boolean = MaterialTheme.colorScheme.surface.luminance() < 0.5f

@Composable
internal fun vxFg(): Color = if (LocalSoftTheme.current) SoftPalette.ink(vxDark()) else MaterialTheme.colorScheme.onSurface

@Composable
internal fun vxSub(): Color = vxFg().copy(alpha = 0.68f)

@Composable
internal fun VxCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val base = modifier.crystalLiquidGlassSurface(RoundedCornerShape(22.dp))
    Box(if (onClick != null) base.clickable(onClick = onClick) else base) { content() }
}

@Composable
internal fun VxChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .crystalLiquidGlassPill(isSelected = selected, shape = RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(text, color = vxFg(), fontFamily = SoftSansFont, fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold, fontSize = 13.sp)
    }
}

@Composable
internal fun VxScreen(solid: Boolean = false, asTab: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    val soft = LocalSoftTheme.current
    Box(Modifier.fillMaxSize().then(if (solid && !soft) Modifier.background(MaterialTheme.colorScheme.background) else Modifier)) {
        if (soft) SoftNotebookBackground(isDark = vxDark(), modifier = Modifier.fillMaxSize())
        Column(Modifier.fillMaxSize().statusBarsPadding().then(if (asTab) Modifier.padding(top = 64.dp) else Modifier)) { content() }
    }
}

@Composable
internal fun VxHeader(title: String, subtitle: String?, onBack: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(42.dp).crystalLiquidGlassSurface(RoundedCornerShape(14.dp)).clickable(onClick = onBack), contentAlignment = Alignment.Center) {
            Text("←", color = vxFg(), fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, color = vxFg(), fontFamily = SoftDisplayFont, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            if (subtitle != null) Text(subtitle, color = vxSub(), fontFamily = SoftSansFont, fontSize = 12.sp)
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Hub
// ---------------------------------------------------------------------------------------------

@Composable
fun ToolsHubScreen(navController: NavController, asTab: Boolean = false) {
    var group by remember { mutableStateOf(ToolGroup.DOWNLOADER) }
    VxScreen(asTab = asTab) {
        if (!asTab) VxHeader("Vortex Tools", "${ToolsConfig.BRAND} • scraper & API", onBack = { navController.popBackStack() })
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ToolsRegistry.groups.forEach { g -> VxChip(g.label, g == group) { group = g } }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (group == ToolGroup.AI) {
                item {
                    VxCard(Modifier.fillMaxWidth(), onClick = { navController.navigate("motion_poster") }) {
                        Column(Modifier.padding(16.dp)) {
                            Text("Poster Bergerak", color = vxFg(), fontFamily = SoftDisplayFont, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            Text("Video 8–15 detik: kartu lagu melayang + potongan audio, dibuat langsung di HP.", color = vxSub(), fontFamily = SoftSansFont, fontSize = 12.5.sp)
                        }
                    }
                }
            }
            items(ToolsRegistry.inGroup(group), key = { it.id }) { t ->
                VxCard(Modifier.fillMaxWidth(), onClick = { navController.navigate("tools/${t.id}") }) {
                    Column(Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(t.title, color = vxFg(), fontFamily = SoftDisplayFont, fontWeight = FontWeight.Bold, fontSize = 17.sp, modifier = Modifier.weight(1f))
                            Text(t.source.label, color = vxSub(), fontFamily = SoftMonoFont, fontSize = 11.sp)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(t.desc, color = vxSub(), fontFamily = SoftSansFont, fontSize = 12.5.sp)
                    }
                }
            }
            item { Spacer(Modifier.height(140.dp)) }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Detail
// ---------------------------------------------------------------------------------------------

@Composable
fun ToolDetailScreen(navController: NavController, toolId: String) {
    val tool = ToolsRegistry.byId[toolId]
    if (tool == null) { LaunchedEffect(Unit) { navController.popBackStack() }; return }

    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val (email, _) = rememberPreference(AccountEmailKey, "")
    val isDev = RateLimiter.isDeveloper(email)

    val values = remember { mutableStateMapOf<String, String>().apply { tool.fields.forEach { if (it.default.isNotEmpty()) put(it.key, it.default) } } }
    val files = remember { mutableStateMapOf<String, PickedFile>() }
    var picking by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var blocks by remember { mutableStateOf<List<Block>>(emptyList()) }
    var cooldown by remember { mutableLongStateOf(0L) }

    LaunchedEffect(email, loading) {
        while (true) {
            cooldown = RateLimiter.remainingMs(ctx, tool.source, email)
            if (cooldown <= 0L && !loading) break
            delay(500)
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        val key = picking
        if (uri != null && key != null) scope.launch {
            runCatching { Uploader.read(ctx, uri) }
                .onSuccess { files[key] = it }
                .onFailure { Toast.makeText(ctx, it.message ?: "Gagal membaca file", Toast.LENGTH_SHORT).show() }
        }
    }

    fun run() {
        error = null
        for (f in tool.fields) {
            if (!f.required) continue
            val ok = if (f.type == FieldType.IMAGE) files.containsKey(f.key) else !values[f.key].isNullOrBlank() || f.type == FieldType.BOOL || f.type == FieldType.CHOICE
            if (!ok) { error = "Lengkapi dulu: ${f.label}"; return }
        }
        if (RateLimiter.remainingMs(ctx, tool.source, email) > 0) return
        RateLimiter.mark(ctx, tool.source, email)
        loading = true; blocks = emptyList()
        scope.launch {
            try {
                blocks = tool.run(ToolEnv(ctx), ToolInput(values.toMap(), files.toMap())).blocks
            } catch (e: ToolException) {
                error = e.message
            } catch (e: Exception) {
                error = e.message ?: e.javaClass.simpleName
            } finally { loading = false }
        }
    }

    VxScreen {
        VxHeader(tool.title, tool.desc, onBack = { navController.popBackStack() })
        LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(tool.fields, key = { it.key }) { f ->
                Column {
                    Text(f.label + if (!f.required) " (opsional)" else "", color = vxFg(), fontFamily = SoftSansFont, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    when (f.type) {
                        FieldType.IMAGE -> {
                            val picked = files[f.key]
                            VxCard(Modifier.fillMaxWidth(), onClick = { picking = f.key; picker.launch("image/*") }) {
                                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(if (picked == null) "Pilih dari galeri" else "✓ ${picked.name}", color = vxFg(), fontFamily = SoftSansFont, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, modifier = Modifier.weight(1f))
                                    Text(if (picked == null) "＋" else "ganti", color = vxSub(), fontFamily = SoftMonoFont, fontSize = 12.sp)
                                }
                            }
                        }
                        FieldType.CHOICE -> Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            f.options.forEach { o -> VxChip(o, values[f.key] == o) { values[f.key] = o } }
                        }
                        FieldType.BOOL -> Row { VxChip(if (values[f.key] == "true") "Aktif" else "Nonaktif", values[f.key] == "true") { values[f.key] = (values[f.key] != "true").toString() } }
                        else -> VxField(values[f.key].orEmpty(), f.hint, f.type == FieldType.MULTILINE, f.type == FieldType.NUMBER) { values[f.key] = it }
                    }
                }
            }
            item {
                val wait = (cooldown + 999) / 1000
                val enabled = !loading && cooldown <= 0L
                Box(
                    Modifier.fillMaxWidth()
                        .crystalLiquidGlassPill(isSelected = enabled, shape = RoundedCornerShape(50))
                        .clickable(enabled = enabled) { run() }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        when { loading -> "Memproses…"; cooldown > 0 -> "Tunggu $wait dtk"; else -> "Jalankan" },
                        color = vxFg(), fontFamily = SoftDisplayFont, fontWeight = FontWeight.Bold, fontSize = 16.sp,
                    )
                }
                if (isDev && tool.source == ToolSource.SCRAPER) Text("Akun developer: scraper bebas cooldown", color = vxSub(), fontFamily = SoftMonoFont, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
                else Text("Jeda ${tool.source.cooldownMs / 1000} dtk per ${tool.source.label.lowercase()}", color = vxSub(), fontFamily = SoftMonoFont, fontSize = 11.sp, modifier = Modifier.padding(top = 6.dp))
            }
            error?.let { e ->
                item { VxCard(Modifier.fillMaxWidth()) { Text(e, color = vxFg(), fontFamily = SoftSansFont, fontSize = 13.sp, modifier = Modifier.padding(14.dp)) } }
            }
            items(blocks.size) { i -> BlockView(blocks[i]) }
            item { Spacer(Modifier.height(140.dp)) }
        }
    }
}

@Composable
private fun VxField(value: String, hint: String, multiline: Boolean, number: Boolean, onChange: (String) -> Unit) {
    val fg = vxFg()
    Box(Modifier.fillMaxWidth().crystalLiquidGlassSurface(RoundedCornerShape(16.dp)).padding(horizontal = 14.dp, vertical = 12.dp)) {
        if (value.isEmpty()) Text(hint, color = fg.copy(alpha = 0.4f), fontFamily = SoftSansFont, fontSize = 14.sp)
        BasicTextField(
            value = value, onValueChange = onChange,
            textStyle = TextStyle(color = fg, fontFamily = SoftSansFont, fontSize = 14.sp, fontWeight = FontWeight.Medium),
            cursorBrush = SolidColor(fg),
            singleLine = !multiline,
            keyboardOptions = KeyboardOptions(keyboardType = if (number) KeyboardType.Number else KeyboardType.Text),
            modifier = Modifier.fillMaxWidth().then(if (multiline) Modifier.heightIn(min = 72.dp) else Modifier),
        )
    }
}

@Composable
internal fun BlockView(b: Block) {
    val fg = vxFg()
    val sub = vxSub()
    val uri = LocalUriHandler.current
    val clip = LocalClipboardManager.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    when (b) {
        is Block.Heading -> Text(b.text, color = fg, fontFamily = SoftDisplayFont, fontWeight = FontWeight.Bold, fontSize = 18.sp, modifier = Modifier.padding(top = 6.dp))
        is Block.Para -> Text(b.text, color = fg, fontFamily = SoftSansFont, fontSize = 13.5.sp, lineHeight = 20.sp)
        is Block.Mono -> VxCard(Modifier.fillMaxWidth()) { Text(b.text, color = fg, fontFamily = SoftMonoFont, fontSize = 11.5.sp, modifier = Modifier.padding(12.dp)) }
        is Block.Img -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            AsyncImage(model = b.url, contentDescription = b.caption, contentScale = ContentScale.FillWidth,
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(fg.copy(alpha = 0.06f)))
            b.caption?.let { Text(it, color = sub, fontFamily = SoftMonoFont, fontSize = 11.sp) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VxChip("Simpan ke Galeri", true) {
                    scope.launch { saveImageToGallery(ctx, b.url) }
                }
            }
        }
        is Block.Link -> VxCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(b.label, color = fg, fontFamily = SoftSansFont, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, modifier = Modifier.weight(1f).clickable { runCatching { uri.openUri(b.url) } })
                Text("Salin", color = sub, fontFamily = SoftMonoFont, fontSize = 12.sp, modifier = Modifier.padding(start = 10.dp).clickable {
                    clip.setText(AnnotatedString(b.url)); Toast.makeText(ctx, "Link disalin", Toast.LENGTH_SHORT).show()
                })
            }
        }
        is Block.Card -> VxCard(Modifier.fillMaxWidth(), onClick = b.link?.let { l -> { runCatching { uri.openUri(l) }; Unit } }) {
            Row(Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (b.image != null) AsyncImage(model = b.image, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.size(78.dp).clip(RoundedCornerShape(14.dp)).background(fg.copy(alpha = 0.06f)))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(b.title, color = fg, fontFamily = SoftSansFont, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, maxLines = 3)
                    b.lines.forEach { Text(it, color = sub, fontFamily = SoftSansFont, fontSize = 11.5.sp, maxLines = 3) }
                    if (b.image != null) {
                        Spacer(Modifier.height(4.dp))
                        VxChip("Simpan ke Galeri", false) {
                            scope.launch { saveImageToGallery(ctx, b.image) }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun saveImageToGallery(ctx: Context, url: String) {
    withContext(Dispatchers.Main) {
        Toast.makeText(ctx, "Menyimpan gambar...", Toast.LENGTH_SHORT).show()
    }
    val ok = withContext(Dispatchers.IO) {
        runCatching {
            val bytes = if (url.startsWith("file://")) {
                File(url.removePrefix("file://")).readBytes()
            } else {
                val conn = URL(url).openConnection()
                conn.setRequestProperty("User-Agent", "Mozilla/5.0")
                conn.connectTimeout = 15000
                conn.readTimeout = 20000
                conn.getInputStream().use { it.readBytes() }
            }
            val name = "VortexMusic_${System.currentTimeMillis()}.jpg"
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, name)
                put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/VortexMusic")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }
            val resolver = ctx.contentResolver
            val itemUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
            resolver.openOutputStream(itemUri)?.use { it.write(bytes) } ?: return@runCatching false
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(itemUri, values, null, null)
            }
            true
        }.getOrDefault(false)
    }
    withContext(Dispatchers.Main) {
        Toast.makeText(
            ctx,
            if (ok) "Tersimpan di Galeri (Pictures/VortexMusic)" else "Gagal menyimpan gambar",
            Toast.LENGTH_SHORT
        ).show()
    }
}
