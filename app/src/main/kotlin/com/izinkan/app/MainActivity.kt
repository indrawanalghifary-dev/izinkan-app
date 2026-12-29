package com.izinkan.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val Bg = Color(0xFF0B1220)
private val Surface = Color(0xFF121E2F)
private val Emerald = Color(0xFF10B981)
private val Gold = Color(0xFFF6C453)
private val TextMain = Color(0xFFE6EDF3)
private val TextDim = Color(0xFF94A3B8)
private val Danger = Color(0xFFF87171)

private val Scheme = darkColorScheme(
    primary = Emerald,
    secondary = Gold,
    background = Bg,
    surface = Surface,
    onBackground = TextMain,
    onSurface = TextMain,
    onPrimary = Color(0xFF052E23),
)

enum class Filter { ALL, SYSTEM, USER }

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = Scheme) {
                IzinkanScreen()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IzinkanScreen() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var tab by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf(Filter.ALL) }
    var query by remember { mutableStateOf("") }
    var apps by remember { mutableStateOf(emptyList<AppEntry>()) }
    var kernelCount by remember { mutableStateOf<Int?>(null) }
    var gateMessage by remember { mutableStateOf<String?>(null) }
    var notice by remember { mutableStateOf<String?>(null) }
    val granted = remember { mutableStateListOf<Int>() }

    fun refreshKernel() {
        scope.launch {
            val uids = withContext(Dispatchers.IO) { SrootBridge.list(context) }
            if (uids != null) {
                kernelCount = uids.size
                gateMessage = null
                granted.clear()
                granted.addAll(uids)
            } else {
                val c = withContext(Dispatchers.IO) { SrootBridge.count(context) }
                kernelCount = c
                if (c == null) {
                    val res = withContext(Dispatchers.IO) { SrootBridge.run(context, "--admin", "count") }
                    gateMessage = res.output
                } else {
                    gateMessage = null
                    if (c == 0) granted.clear()
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) { loadApps(context) }
        refreshKernel()
    }

    fun toggle(entry: AppEntry) {
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                if (granted.contains(entry.uid)) SrootBridge.del(context, entry.uid)
                else SrootBridge.add(context, entry.uid)
            }
            if (res.ok) {
                if (granted.contains(entry.uid)) granted.remove(entry.uid)
                else granted.add(entry.uid)
                notice = null
                refreshKernel()
            } else {
                notice = res.output
            }
        }
    }

    fun clearAll() {
        scope.launch {
            val res = withContext(Dispatchers.IO) { SrootBridge.clear(context) }
            if (res.ok) {
                granted.clear()
                notice = null
                refreshKernel()
            } else {
                notice = res.output
            }
        }
    }

    Scaffold(
        containerColor = Bg,
        topBar = {
            Column {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Bg,
                        titleContentColor = TextMain,
                    ),
                    title = {
                        Column {
                            Text("Izinkan", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "sroot manager · Indrawan Alghifary",
                                fontSize = 11.sp,
                                color = TextDim,
                            )
                        }
                    },
                )
                TabRow(
                    selectedTabIndex = tab,
                    containerColor = Bg,
                    contentColor = Emerald,
                ) {
                    listOf("Aplikasi", "Diizinkan (${granted.size})", "Tentang").forEachIndexed { i, title ->
                        Tab(selected = tab == i, onClick = { tab = i }, text = { Text(title) })
                    }
                }
            }
        },
    ) { pad ->
        Column(
            modifier = Modifier.fillMaxSize().padding(pad),
            verticalArrangement = Arrangement.Top,
        ) {
            if (gateMessage != null) {
                NoticeCard(
                    title = "Gate belum mengizinkan com.izinkan.app",
                    body = "$gateMessage\nDaftar aplikasi tetap bisa dilihat; izin root aktif setelah kernel G dipasang.",
                    color = Gold,
                )
            }
            if (notice != null) {
                NoticeCard(title = "Gagal mengubah izin", body = notice!!, color = Danger)
            }
            when (tab) {
                0 -> AppsTab(
                    apps = apps,
                    filter = filter,
                    onFilter = { filter = it },
                    query = query,
                    onQuery = { query = it },
                    granted = granted,
                    onToggle = ::toggle,
                )
                1 -> GrantedTab(
                    apps = apps,
                    granted = granted,
                    kernelCount = kernelCount,
                    onToggle = ::toggle,
                    onClear = ::clearAll,
                )
                2 -> AboutTab()
            }
        }
    }
}

@Composable
private fun NoticeCard(title: String, body: String, color: Color) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = Surface),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(title, color = color, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            Text(body, color = TextDim, fontSize = 12.sp)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AppsTab(
    apps: List<AppEntry>,
    filter: Filter,
    onFilter: (Filter) -> Unit,
    query: String,
    onQuery: (String) -> Unit,
    granted: List<Int>,
    onToggle: (AppEntry) -> Unit,
) {
    val q = query.trim().lowercase()
    val visible = apps.filter { entry ->
        val matchFilter = when (filter) {
            Filter.ALL -> true
            Filter.SYSTEM -> entry.isSystem
            Filter.USER -> !entry.isSystem
        }
        val matchQuery = q.isEmpty() ||
            entry.label.lowercase().contains(q) ||
            entry.uid.toString().contains(q) ||
            entry.packages.any { it.lowercase().contains(q) }
        matchFilter && matchQuery
    }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = onQuery,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            label = { Text("Cari nama, package, atau UID") },
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Filter.entries.forEach { f ->
                val name = when (f) {
                    Filter.ALL -> "Semua"
                    Filter.SYSTEM -> "System app"
                    Filter.USER -> "User app"
                }
                FilterChip(
                    selected = filter == f,
                    onClick = { onFilter(f) },
                    label = { Text(name) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Emerald,
                        selectedLabelColor = Color(0xFF052E23),
                    ),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "${visible.size} UID ditampilkan dari ${apps.size} total",
            color = TextDim,
            fontSize = 11.sp,
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(visible, key = { it.uid }) { entry ->
            AppRow(
                entry = entry,
                allowed = granted.contains(entry.uid),
                onToggle = { onToggle(entry) },
            )
        }
    }
}

@Composable
private fun AppRow(entry: AppEntry, allowed: Boolean, onToggle: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = Surface),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Image(
                bitmap = remember(entry.icon) { entry.icon.toImageBitmap() },
                contentDescription = entry.label,
                modifier = Modifier.size(42.dp).clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop,
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(entry.label, color = TextMain, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Text(
                    entry.packages.joinToString(", "),
                    color = TextDim,
                    fontSize = 11.sp,
                    maxLines = 2,
                )
                Text(
                    "UID ${entry.uid}" + if (entry.isSystem) " · system" else " · user",
                    color = Gold,
                    fontSize = 11.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (allowed) {
                OutlinedButton(
                    onClick = onToggle,
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger),
                ) { Text("Cabut", fontSize = 12.sp) }
            } else {
                Button(
                    onClick = onToggle,
                    colors = ButtonDefaults.buttonColors(containerColor = Emerald, contentColor = Color(0xFF052E23)),
                ) { Text("Izinkan", fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun GrantedTab(
    apps: List<AppEntry>,
    granted: List<Int>,
    kernelCount: Int?,
    onToggle: (AppEntry) -> Unit,
    onClear: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = Surface),
        ) {
            Column(Modifier.padding(14.dp)) {
                Text("Izin sementara", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Daftar UID di kernel (maks. 16) otomatis kosong saat reboot. " +
                        "Kernel melaporkan ${kernelCount?.toString() ?: "?"} UID aktif.",
                    color = TextDim,
                    fontSize = 12.sp,
                )
                if (granted.isNotEmpty()) {
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onClear,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger),
                    ) { Text("Cabut semua") }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        val entries = apps.filter { granted.contains(it.uid) }
        if (entries.isEmpty()) {
            Text(
                "Belum ada package yang diberi izin root sementara.",
                color = TextDim,
                fontSize = 13.sp,
                modifier = Modifier.padding(vertical = 12.dp),
            )
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(entries, key = { it.uid }) { entry ->
                    AppRow(entry = entry, allowed = true, onToggle = { onToggle(entry) })
                }
            }
        }
    }
}

@Composable
private fun AboutTab() {
    val context = LocalContext.current
    val icon = remember {
        runCatching { context.getDrawable(R.drawable.ic_launcher_foreground)?.toImageBitmap() }
            .getOrNull()
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (icon != null) {
                        Image(
                            bitmap = icon,
                            contentDescription = "Izinkan",
                            modifier = Modifier.size(88.dp).clip(RoundedCornerShape(20.dp)),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Text("Izinkan", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextMain)
                    Text("sroot manager · v1.0.0", fontSize = 12.sp, color = Emerald)
                    Spacer(Modifier.height(10.dp))
                    Text("Dibuat oleh", fontSize = 12.sp, color = TextDim)
                    Text("Indrawan Alghifary", fontSize = 17.sp, fontWeight = FontWeight.SemiBold, color = Gold)
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Cara kerja", color = Emerald, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "APK ini menanam helper sroot (libsroot.so). Helper menaikkan dirinya lewat " +
                            "prctl gate kernel StealthRoot lalu mengelola daftar UID sementara " +
                            "(prctl 0x3F91A7C3) yang otomatis dihapus saat reboot. " +
                            "Izin diikat ke UID: semua package dengan UID yang sama ikut diizinkan.\n\n" +
                            "Tanpa su binary, tanpa manager daemon, tanpa /data/adb.",
                        color = TextDim,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }
            }
        }
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = Surface),
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("Persyaratan kernel", color = Gold, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Build G mengenali path native-lib com.izinkan.app dan menyediakan operasi LIST, " +
                            "sehingga tab Diizinkan membaca allowlist UID dari kernel secara langsung " +
                            "(maks. 16 UID, kosong otomatis saat reboot). Pada kernel F2, aplikasi ini " +
                            "hanya membaca daftar app dan menampilkan status gate.",
                        color = TextDim,
                        fontSize = 12.sp,
                        lineHeight = 18.sp,
                    )
                }
            }
        }
    }
}
