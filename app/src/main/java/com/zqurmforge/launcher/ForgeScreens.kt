package com.zqurmforge.launcher

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.platform.LocalContext
import com.zqurmforge.core.DevicePerformanceAdvisor
import com.zqurmforge.core.ModPreflightAnalyzer
import com.zqurmforge.core.ModPreflightReport
import com.zqurmforge.core.ModIssueSeverity
import com.zqurmforge.core.InstalledVersionStore
import com.zqurmforge.core.MinecraftInstaller
import com.zqurmforge.core.MinecraftVersion
import com.zqurmforge.core.MinecraftVersionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun ForgeBottomBar(selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .background(ForgePalette.background.copy(alpha = .98f))
            .padding(start = 14.dp, end = 14.dp, top = 7.dp, bottom = 9.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = ForgePalette.surface,
            shape = RoundedCornerShape(23.dp),
            tonalElevation = 0.dp
        ) {
            Row(
                Modifier.padding(horizontal = 5.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                ForgeNavigationItem("Home", Icons.Default.Home, selected, onSelect, Modifier.weight(1f))
                ForgeNavigationItem("Versions", Icons.Default.ViewList, selected, onSelect, Modifier.weight(1f))
                ForgeNavigationItem("Mods", Icons.Default.Extension, selected, onSelect, Modifier.weight(1f))
                ForgeNavigationItem("Settings", Icons.Default.Tune, selected, onSelect, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ForgeNavigationItem(
    name: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val active = selected == name
    Column(
        modifier.clip(RoundedCornerShape(17.dp))
            .background(if (active) ForgePalette.lime.copy(alpha = .13f) else Color.Transparent)
            .clickable { onSelect(name) }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            icon,
            contentDescription = name,
            tint = if (active) ForgePalette.lime else ForgePalette.faint,
            modifier = Modifier.size(19.dp)
        )
        Text(
            name.uppercase(),
            color = if (active) ForgePalette.lime else ForgePalette.faint,
            fontSize = 8.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = .65.sp
        )
    }
}

@Composable
internal fun ForgeHomeScreen(
    modifier: Modifier = Modifier,
    accountMode: String,
    onModeChange: (String) -> Unit,
    localName: String,
    microsoftAccount: MinecraftAccount?,
    authBusy: Boolean,
    authError: String?,
    onEditLocal: () -> Unit,
    onSignIn: () -> Unit,
    onPlay: () -> Unit,
    onOpenVersions: () -> Unit,
    onOpenMods: () -> Unit,
    onOpenSettings: () -> Unit
) {
    LazyColumn(
        modifier.fillMaxSize().background(ForgePalette.background),
        contentPadding = PaddingValues(start = 17.dp, end = 17.dp, top = 18.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(17.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ForgeMark(Modifier.size(43.dp))
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text("ZQURM", color = ForgePalette.text, fontSize = 23.sp, fontWeight = FontWeight.Black, letterSpacing = 3.5.sp)
                    Text("F O R G E   /   JAVA LAUNCHER", color = ForgePalette.lime, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = .95.sp)
                }
                Surface(
                    color = ForgePalette.surfaceRaised,
                    shape = CircleShape
                ) {
                    Row(Modifier.padding(horizontal = 10.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(6.dp).background(ForgePalette.jade, CircleShape))
                        Spacer(Modifier.width(7.dp))
                        Text("ALPHA", color = ForgePalette.jade, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.Bottom) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ForgeEyebrow("THE FORGE IS WARM")
                    Text(
                        if (localName.isBlank()) "Welcome, player." else "Welcome back,",
                        color = ForgePalette.muted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        localName.ifBlank { "wanderer" },
                        color = ForgePalette.text,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = -.6.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                TextButton(onClick = onEditLocal) {
                    Icon(Icons.Default.Edit, null, tint = ForgePalette.lime, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("PROFILE", color = ForgePalette.lime, fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
            }
        }

        item {
            Box(
                Modifier.fillMaxWidth()
                    .height(332.dp)
                    .clip(RoundedCornerShape(29.dp))
            ) {
                ForgeLandscape(Modifier.fillMaxSize())
                Box(
                    Modifier.fillMaxSize().background(
                        Brush.verticalGradient(
                            0f to Color(0x22070B08),
                            .35f to Color(0x11070B08),
                            1f to Color(0xF0070B08)
                        )
                    )
                )
                Row(
                    Modifier.align(Alignment.TopStart).fillMaxWidth().padding(17.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ForgePill("WORLD SELECT / 001")
                    Spacer(Modifier.weight(1f))
                    Surface(color = Color.Black.copy(alpha = .24f), shape = CircleShape) {
                        Icon(Icons.Default.AutoAwesome, null, tint = ForgePalette.lime, modifier = Modifier.padding(9.dp).size(16.dp))
                    }
                }
                Column(
                    Modifier.align(Alignment.BottomStart).padding(start = 21.dp, end = 18.dp, bottom = 19.dp),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    ForgeEyebrow("A DIFFERENT KIND OF LAUNCHER")
                    Text(
                        "THE WORLD\nIS YOURS.",
                        color = ForgePalette.text,
                        fontSize = 34.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = -1.3.sp
                    )
                    Text(
                        "Your versions. Your mods. Your way to play.",
                        color = ForgePalette.text.copy(alpha = .76f),
                        fontSize = 11.sp
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        Button(
                            onClick = onPlay,
                            shape = RoundedCornerShape(13.dp),
                            contentPadding = PaddingValues(horizontal = 17.dp, vertical = 12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ForgePalette.lime,
                                contentColor = Color(0xFF18200F)
                            )
                        ) {
                            Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(17.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("PLAY", fontWeight = FontWeight.Black, fontSize = 11.sp, letterSpacing = 1.sp)
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("ZQURMFORGE RUNTIME", color = ForgePalette.jade, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = .9.sp)
                            Text("Choose a version and launch.", color = ForgePalette.text.copy(alpha = .68f), fontSize = 9.sp)
                        }
                    }
                }
                Text(
                    "ZF / 01",
                    modifier = Modifier.align(Alignment.BottomEnd).padding(18.dp),
                    color = ForgePalette.lime.copy(alpha = .72f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.7.sp
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ForgeQuickCard(
                    title = "VERSION VAULT",
                    value = "Explore builds",
                    caption = "Release • Alpha • Beta",
                    icon = Icons.Default.Layers,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenVersions
                )
                ForgeQuickCard(
                    title = "MOD WORKSHOP",
                    value = "Make it yours",
                    caption = "Loaders • Modpacks",
                    icon = Icons.Default.Extension,
                    modifier = Modifier.weight(1f),
                    onClick = onOpenMods
                )
            }
        }

        item {
            ForgeCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 15.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        ForgeEyebrow("PLAYER IDENTITY")
                        Text("Choose how you enter.", color = ForgePalette.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    }
                    ForgePill(if (accountMode == "Local") "OFFLINE" else "CONNECTED", if (accountMode == "Local") ForgePalette.jade else ForgePalette.lime)
                }
                ForgeDivider()
                Row(
                    Modifier.fillMaxWidth().padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf("Local", "Microsoft").forEach { mode ->
                        val active = accountMode == mode
                        Surface(
                            modifier = Modifier.weight(1f).clickable { onModeChange(mode) },
                            color = if (active) ForgePalette.surfaceSoft else Color.Transparent,
                            shape = RoundedCornerShape(13.dp)
                        ) {
                            Row(Modifier.padding(vertical = 11.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (mode == "Local") Icons.Default.Person else Icons.Default.Cloud,
                                    null,
                                    tint = if (active) ForgePalette.lime else ForgePalette.faint,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(7.dp))
                                Text(mode.uppercase(), color = if (active) ForgePalette.text else ForgePalette.muted, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                            }
                        }
                    }
                }
                if (accountMode == "Local") {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 15.dp, top = 8.dp, bottom = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = ForgePalette.lime.copy(alpha = .13f), shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Default.Person, null, tint = ForgePalette.lime, modifier = Modifier.padding(12.dp).size(20.dp))
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(localName.ifBlank { "No player name yet" }, color = ForgePalette.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text("DEVICE PROFILE  /  NO EMAIL REQUIRED", color = ForgePalette.jade, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = .5.sp)
                        }
                        TextButton(onClick = onEditLocal) {
                            Text("EDIT", color = ForgePalette.lime, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        }
                    }
                } else {
                    Row(
                        Modifier.fillMaxWidth().padding(start = 16.dp, end = 15.dp, top = 8.dp, bottom = 15.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(color = ForgePalette.surfaceSoft, shape = RoundedCornerShape(14.dp)) {
                            Icon(Icons.Default.Cloud, null, tint = ForgePalette.jade, modifier = Modifier.padding(12.dp).size(20.dp))
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text(microsoftAccount?.username ?: "Microsoft account", color = ForgePalette.text, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                            Text(if (microsoftAccount != null) "JAVA PROFILE VERIFIED" else "OPTIONAL ACCOUNT LINK", color = ForgePalette.muted, fontSize = 8.sp, fontWeight = FontWeight.Black)
                        }
                        if (microsoftAccount == null) {
                            Button(
                                onClick = onSignIn,
                                enabled = !authBusy,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = ForgePalette.surfaceSoft, contentColor = ForgePalette.lime)
                            ) {
                                Text(if (authBusy) "…" else "CONNECT", fontSize = 9.sp, fontWeight = FontWeight.Black)
                            }
                        } else {
                            Icon(Icons.Default.Verified, null, tint = ForgePalette.jade)
                        }
                    }
                    authError?.let { Text(it, color = ForgePalette.danger, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) }
                }
            }
        }

        item {
            ForgeCard(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        ForgeEyebrow("THE NEXT MILESTONE")
                        Text("Bring the world to life.", color = ForgePalette.text, fontSize = 17.sp, fontWeight = FontWeight.Black)
                        Text("Amethyst engine • Java runtime • Native launch", color = ForgePalette.muted, fontSize = 10.sp)
                    }
                    Surface(color = ForgePalette.amber.copy(alpha = .12f), shape = CircleShape) {
                        Icon(Icons.Default.Build, null, tint = ForgePalette.amber, modifier = Modifier.padding(12.dp).size(20.dp))
                    }
                }
                ForgeDivider()
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    ForgePill("IN DEVELOPMENT", ForgePalette.amber)
                    Spacer(Modifier.weight(1f))
                    TextButton(onClick = onOpenSettings) {
                        Text("DETAILS", color = ForgePalette.lime, fontSize = 9.sp, fontWeight = FontWeight.Black)
                        Icon(Icons.Default.ArrowForward, null, tint = ForgePalette.lime, modifier = Modifier.size(13.dp))
                    }
                }
            }
        }

        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("CRAFTED DIFFERENT.", color = ForgePalette.faint, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = 1.45.sp)
                Spacer(Modifier.weight(1f))
                Text("ZQURMFORGE  /  0.1.0", color = ForgePalette.faint, fontSize = 8.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ForgeQuickCard(
    title: String,
    value: String,
    caption: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ForgeCard(
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Row(Modifier.padding(13.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                ForgeEyebrow(title, ForgePalette.faint)
                Text(value, color = ForgePalette.text, fontSize = 14.sp, fontWeight = FontWeight.Black)
                Text(caption, color = ForgePalette.muted, fontSize = 9.sp)
            }
            Icon(icon, null, tint = ForgePalette.lime, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun ForgeVersionsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var versions by remember { mutableStateOf<List<MinecraftVersion>>(emptyList()) }
    var latestRelease by remember { mutableStateOf("") }
    var latestSnapshot by remember { mutableStateOf("") }
    var selectedId by remember { mutableStateOf(InstalledVersionStore.selected(context)) }
    var loading by remember { mutableStateOf(true) }
    var installing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var installMessage by remember { mutableStateOf("") }
    var progress by remember { mutableFloatStateOf(0f) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var filter by remember { mutableStateOf("All") }
    var search by remember { mutableStateOf("") }

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        try {
            val manifest = MinecraftVersionRepository.fetchManifest()
            versions = manifest.versions.filter {
                it.id.isNotBlank() && it.url.startsWith("https://") &&
                    it.type in setOf("release", "snapshot", "old_alpha", "old_beta")
            }
            latestRelease = manifest.latestRelease
            latestSnapshot = manifest.latestSnapshot
            if (selectedId.isBlank()) selectedId = latestRelease
        } catch (exception: Exception) {
            error = exception.localizedMessage ?: "Could not load Minecraft versions."
        } finally {
            loading = false
        }
    }

    val visibleVersions = versions.filter { version ->
        val matchesType = when (filter) {
            "Release" -> version.type == "release"
            "Snapshot" -> version.type == "snapshot" && !isForgeJokeVersion(version.id)
            "Alpha" -> version.type == "old_alpha"
            "Beta" -> version.type == "old_beta"
            "Joke" -> isForgeJokeVersion(version.id)
            else -> true
        }
        matchesType && (search.isBlank() || version.id.contains(search.trim(), ignoreCase = true))
    }
    val selectedVersion = versions.firstOrNull { it.id == selectedId }

    Column(
        modifier.fillMaxSize().background(ForgePalette.background).padding(horizontal = 17.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ForgeEyebrow("MOJANG MANIFEST / ARCHIVE")
                Text("VERSION VAULT", color = ForgePalette.text, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = -.8.sp)
            }
            ForgePill(if (loading) "SYNCING" else "${versions.size} BUILDS", ForgePalette.jade)
        }

        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            ForgeCard(Modifier.weight(1f)) {
                Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    ForgeEyebrow("LATEST RELEASE", ForgePalette.faint)
                    Text(latestRelease.ifBlank { "—" }, color = ForgePalette.lime, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    Text("Stable channel", color = ForgePalette.muted, fontSize = 9.sp)
                }
            }
            ForgeCard(Modifier.weight(1f)) {
                Column(Modifier.padding(13.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    ForgeEyebrow("LATEST SNAPSHOT", ForgePalette.faint)
                    Text(latestSnapshot.ifBlank { "—" }, color = ForgePalette.text, fontSize = 19.sp, fontWeight = FontWeight.Black)
                    Text("Experimental channel", color = ForgePalette.muted, fontSize = 9.sp)
                }
            }
        }

        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Find a version…", color = ForgePalette.faint, fontSize = 12.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = ForgePalette.lime) },
            trailingIcon = {
                if (search.isNotBlank()) {
                    IconButton(onClick = { search = "" }) { Icon(Icons.Default.Close, null, tint = ForgePalette.muted) }
                }
            },
            shape = RoundedCornerShape(15.dp),
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = ForgePalette.surface,
                focusedContainerColor = ForgePalette.surface,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = ForgePalette.lime,
                cursorColor = ForgePalette.lime,
                focusedTextColor = ForgePalette.text,
                unfocusedTextColor = ForgePalette.text
            )
        )

        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf("All", "Release", "Snapshot", "Alpha", "Beta", "Joke").forEach { item ->
                FilterChip(
                    selected = filter == item,
                    onClick = { filter = item },
                    label = { Text(item, fontSize = 9.sp, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = ForgePalette.lime.copy(alpha = .16f),
                        selectedLabelColor = ForgePalette.lime,
                        selectedLeadingIconColor = ForgePalette.lime,
                        containerColor = ForgePalette.surface,
                        labelColor = ForgePalette.muted
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = filter == item,
                        borderColor = ForgePalette.surfaceSoft,
                        selectedBorderColor = ForgePalette.lime.copy(alpha = .35f)
                    )
                )
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("BUILD CATALOGUE", color = ForgePalette.muted, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.4.sp)
            Spacer(Modifier.weight(1f))
            Text("${visibleVersions.size} RESULTS", color = ForgePalette.lime, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }

        if (loading) {
            LinearProgressIndicator(
                Modifier.fillMaxWidth(),
                color = ForgePalette.lime,
                trackColor = ForgePalette.surfaceRaised
            )
        }
        error?.let {
            Text(it, color = ForgePalette.danger, fontSize = 11.sp)
        }

        LazyColumn(
            Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(7.dp),
            contentPadding = PaddingValues(bottom = 5.dp)
        ) {
            items(visibleVersions, key = { it.id }) { version ->
                val selected = selectedId == version.id
                val accent = forgeVersionColor(version)
                Row(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(15.dp))
                        .background(if (selected) ForgePalette.lime.copy(alpha = .12f) else ForgePalette.surface)
                        .clickable(enabled = !installing) { selectedId = version.id; InstalledVersionStore.select(context, version.id) }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier.size(37.dp).background(
                            accent.copy(alpha = .13f),
                            RoundedCornerShape(11.dp)
                        ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(forgeVersionIcon(version), null, tint = accent, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(version.id, color = ForgePalette.text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(version.releaseTime.take(10), color = ForgePalette.faint, fontSize = 9.sp)
                    }
                    Text(
                        forgeVersionLabel(version),
                        color = accent,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = .65.sp
                    )
                    if (InstalledVersionStore.isInstalled(context, version.id)) {
                        Spacer(Modifier.width(7.dp))
                        ForgePill("INSTALLED", ForgePalette.jade)
                    }
                    if (selected) {
                        Spacer(Modifier.width(7.dp))
                        Icon(Icons.Default.CheckCircle, null, tint = ForgePalette.lime, modifier = Modifier.size(17.dp))
                    }
                }
            }
            if (!loading && visibleVersions.isEmpty()) {
                item {
                    ForgeCard(Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(7.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.SearchOff, null, tint = ForgePalette.faint, modifier = Modifier.size(28.dp))
                            Text("Nothing in this part of the archive.", color = ForgePalette.text, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Try another filter or search term.", color = ForgePalette.muted, fontSize = 10.sp)
                        }
                    }
                }
            }
        }

        ForgeCard(Modifier.fillMaxWidth()) {
            Row(
                Modifier.fillMaxWidth().padding(start = 13.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    ForgeEyebrow("SELECTED BUILD", ForgePalette.faint)
                    Text(selectedId.ifBlank { "Choose a version" }, color = ForgePalette.text, fontSize = 14.sp, fontWeight = FontWeight.Black)
                }
                Button(
                    onClick = {
                        val version = selectedVersion ?: return@Button
                        selectedId = version.id
                        InstalledVersionStore.select(context, version.id)
                        installing = true
                        error = null
                        progress = 0f
                        installMessage = "Preparing ${version.id}…"
                        scope.launch {
                            try {
                                val installed = MinecraftInstaller.install(context, version) { update ->
                                    progress = update.fraction
                                    installMessage = "${update.stage}: ${update.completed}/${update.total}"
                                }
                                installMessage = "${installed.versionId} downloaded and SHA-1 verified."
                            } catch (exception: Exception) {
                                error = exception.localizedMessage ?: "Installation failed."
                            } finally {
                                installing = false
                            }
                        }
                    },
                    enabled = selectedVersion != null && !installing && !loading,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 13.dp, vertical = 10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ForgePalette.lime,
                        contentColor = Color(0xFF18200F),
                        disabledContainerColor = ForgePalette.surfaceSoft,
                        disabledContentColor = ForgePalette.faint
                    )
                ) {
                    Icon(Icons.Default.Download, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(5.dp))
                    Text(if (installing) "…" else if (selectedVersion?.let { InstalledVersionStore.isInstalled(context, it.id) } == true) "REINSTALL" else "INSTALL", fontSize = 9.sp, fontWeight = FontWeight.Black)
                }
            }
            if (installing) {
                LinearProgressIndicator(
                    progress = { progress },
                    modifier = Modifier.fillMaxWidth(),
                    color = ForgePalette.lime,
                    trackColor = ForgePalette.surfaceRaised
                )
                Text(installMessage, color = ForgePalette.muted, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp))
            } else if (installMessage.isNotBlank()) {
                Text(installMessage, color = ForgePalette.jade, fontSize = 9.sp, modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp))
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("OFFICIAL MOJANG METADATA", color = ForgePalette.faint, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = .9.sp)
            Spacer(Modifier.weight(1f))
            TextButton(onClick = { refreshKey++ }, enabled = !loading && !installing, contentPadding = PaddingValues(horizontal = 7.dp, vertical = 0.dp)) {
                Icon(Icons.Default.Refresh, null, tint = ForgePalette.lime, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text("SYNC", color = ForgePalette.lime, fontSize = 8.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}

private fun isForgeJokeVersion(id: String): Boolean {
    val value = id.lowercase()
    return value.contains("20w14") ||
        value.contains("3d-shareware") ||
        value.contains("3d_shareware") ||
        value.contains("infinite") ||
        value.contains("joke")
}

private fun forgeVersionLabel(version: MinecraftVersion): String = when {
    isForgeJokeVersion(version.id) -> "JOKE"
    version.type == "old_alpha" -> "ALPHA"
    version.type == "old_beta" -> "BETA"
    version.type == "snapshot" -> "SNAPSHOT"
    else -> "RELEASE"
}

private fun forgeVersionColor(version: MinecraftVersion): Color = when {
    isForgeJokeVersion(version.id) -> ForgePalette.amber
    version.type == "old_alpha" -> Color(0xFFFF9C74)
    version.type == "old_beta" -> Color(0xFFBFA0FF)
    version.type == "snapshot" -> ForgePalette.jade
    else -> ForgePalette.lime
}

@Composable
private fun forgeVersionIcon(version: MinecraftVersion): androidx.compose.ui.graphics.vector.ImageVector = when {
    isForgeJokeVersion(version.id) -> Icons.Default.AutoAwesome
    version.type == "old_alpha" -> Icons.Default.Archive
    version.type == "old_beta" -> Icons.Default.Science
    version.type == "snapshot" -> Icons.Default.Terminal
    else -> Icons.Default.ViewInAr
}

@Composable
internal fun ForgeModsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var preflightReport by remember { mutableStateOf<ModPreflightReport?>(null) }
    var preflightBusy by remember { mutableStateOf(false) }
    val modsDirectory = remember { java.io.File(context.filesDir, "minecraft/mods") }
    LazyColumn(
        modifier.fillMaxSize().background(ForgePalette.background),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            ForgeEyebrow("CUSTOMIZE YOUR GAME")
            Text("MOD WORKSHOP", color = ForgePalette.text, fontSize = 25.sp, fontWeight = FontWeight.Black)
            Text("Your next favourite combination starts here.", color = ForgePalette.muted, fontSize = 11.sp)
        }
        item {
            Box(Modifier.fillMaxWidth().height(190.dp).clip(RoundedCornerShape(25.dp))) {
                ForgeLandscape(Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0x44070B08), Color(0xDD070B08)))))
                Column(Modifier.align(Alignment.BottomStart).padding(19.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    ForgePill("WORKSHOP / 002")
                    Text("SHAPE THE\nEXPERIENCE.", color = ForgePalette.text, fontSize = 26.sp, lineHeight = 27.sp, fontWeight = FontWeight.Black)
                }
            }
        }
        item {
            ForgeLoaderCard("FABRIC", "Lightweight and made for the modded scene.", "FAST • MODERN", ForgePalette.jade, Icons.Default.Speed)
        }
        item {
            ForgeLoaderCard("FORGE", "The classic ecosystem for large mod collections.", "CLASSIC • MODPACKS", ForgePalette.amber, Icons.Default.Build)
        }
        item {
            ForgeLoaderCard("NEOFORGE", "A modern continuation for newer Minecraft versions.", "MODERN • COMMUNITY", ForgePalette.lime, Icons.Default.AutoAwesome)
        }
        item {
            ForgeCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.HealthAndSafety, null, tint = ForgePalette.jade, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("MOD PREFLIGHT", color = ForgePalette.text, fontSize = 13.sp, fontWeight = FontWeight.Black)
                            Text("Check JAR integrity and obvious conflicts before launch.", color = ForgePalette.muted, fontSize = 9.sp)
                        }
                        ForgePill("EARLY", ForgePalette.jade)
                    }
                    Button(
                        onClick = {
                            scope.launch {
                                preflightBusy = true
                                preflightReport = withContext(Dispatchers.IO) {
                                    ModPreflightAnalyzer.scan(modsDirectory)
                                }
                                preflightBusy = false
                            }
                        },
                        enabled = !preflightBusy,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ForgePalette.surfaceSoft,
                            contentColor = ForgePalette.lime
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.FactCheck, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text(if (preflightBusy) "SCANNING…" else "SCAN MODS", fontSize = 10.sp, fontWeight = FontWeight.Black)
                    }
                    preflightReport?.let { report ->
                        Text("${report.scannedFiles} JAR files scanned", color = ForgePalette.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        if (report.issues.isEmpty()) {
                            Text("No obvious issues found. This is not a full compatibility guarantee.", color = ForgePalette.jade, fontSize = 10.sp)
                        } else {
                            report.issues.forEach { issue ->
                                val color = when (issue.severity) {
                                    ModIssueSeverity.ERROR -> ForgePalette.danger
                                    ModIssueSeverity.WARNING -> ForgePalette.amber
                                    ModIssueSeverity.INFO -> ForgePalette.muted
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                    Text(issue.title, color = color, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                    Text(issue.detail, color = ForgePalette.muted, fontSize = 9.sp, lineHeight = 13.sp)
                                    if (issue.fileNames.isNotEmpty()) {
                                        Text(issue.fileNames.joinToString(), color = ForgePalette.faint, fontSize = 8.sp)
                                    }
                                }
                            }
                        }
                    }
                    Text("This first scan checks the default mods folder only. Loader-aware dependency and game-version checks are not connected yet.", color = ForgePalette.faint, fontSize = 8.sp, lineHeight = 12.sp)
                }
            }
        }
        item {
            ForgeCard(Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Inventory2, null, tint = ForgePalette.lime, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("MODPACK LIBRARY", color = ForgePalette.text, fontSize = 13.sp, fontWeight = FontWeight.Black)
                        Text("Import and manage curated packs in a later milestone.", color = ForgePalette.muted, fontSize = 10.sp)
                    }
                    ForgePill("PLANNED", ForgePalette.amber)
                }
            }
        }
        item {
            Text(
                "Mod loading is not active yet. Loader installation and dependency handling will be connected after the Amethyst game runtime is integrated.",
                color = ForgePalette.faint,
                fontSize = 9.sp,
                lineHeight = 13.sp
            )
        }
    }
}

@Composable
private fun ForgeLoaderCard(
    title: String,
    description: String,
    tag: String,
    accent: Color,
    icon: androidx.compose.ui.graphics.vector.ImageVector
) {
    ForgeCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Surface(color = accent.copy(alpha = .13f), shape = RoundedCornerShape(14.dp)) {
                Icon(icon, null, tint = accent, modifier = Modifier.padding(12.dp).size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, color = ForgePalette.text, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = .9.sp)
                Text(description, color = ForgePalette.muted, fontSize = 10.sp, lineHeight = 14.sp)
                Text(tag, color = accent, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = .6.sp)
            }
            ForgePill("SOON", ForgePalette.faint)
        }
    }
}

@Composable
internal fun ForgeSettingsScreen(ram: Float, onRamChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val deviceProfile = remember { runCatching { DevicePerformanceAdvisor.inspect(context) }.getOrNull() }
    LazyColumn(
        modifier.fillMaxSize().background(ForgePalette.background),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        item {
            ForgeEyebrow("PERSONALIZE THE FORGE")
            Text("CONTROL ROOM", color = ForgePalette.text, fontSize = 25.sp, fontWeight = FontWeight.Black)
            Text("Fine-tune the launcher before the first launch.", color = ForgePalette.muted, fontSize = 11.sp)
        }
        item {
            ForgeCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(17.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(color = ForgePalette.lime.copy(alpha = .13f), shape = RoundedCornerShape(12.dp)) {
                            Icon(Icons.Default.Memory, null, tint = ForgePalette.lime, modifier = Modifier.padding(10.dp).size(19.dp))
                        }
                        Spacer(Modifier.width(11.dp))
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("MEMORY ALLOCATION", color = ForgePalette.text, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            Text("Saved preference • runtime adapter pending", color = ForgePalette.muted, fontSize = 9.sp)
                        }
                        Text("${ram.toInt()} GB", color = ForgePalette.lime, fontSize = 18.sp, fontWeight = FontWeight.Black)
                    }
                    Slider(
                        value = ram,
                        onValueChange = onRamChange,
                        valueRange = 1f..8f,
                        steps = 6,
                        colors = SliderDefaults.colors(
                            thumbColor = ForgePalette.lime,
                            activeTrackColor = ForgePalette.lime,
                            inactiveTrackColor = ForgePalette.surfaceSoft
                        )
                    )
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("1 GB", color = ForgePalette.faint, fontSize = 8.sp)
                        Text("8 GB", color = ForgePalette.faint, fontSize = 8.sp)
                    }
                }
            }
        }
        item {
            ForgeCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Speed, null, tint = ForgePalette.jade, modifier = Modifier.size(21.dp))
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("DEVICE PERFORMANCE PROFILE", color = ForgePalette.text, fontSize = 11.sp, fontWeight = FontWeight.Black)
                            Text("Measured hardware snapshot • advisory only", color = ForgePalette.muted, fontSize = 9.sp)
                        }
                        ForgePill(deviceProfile?.tier?.name?.replace('_', ' ') ?: "UNKNOWN", ForgePalette.jade)
                    }
                    if (deviceProfile != null) {
                        Text(
                            "${deviceProfile.primaryAbi} • ${deviceProfile.processorCores} CPU cores • ${deviceProfile.totalRamMb / 1024} GB RAM",
                            color = ForgePalette.text,
                            fontSize = 10.sp
                        )
                        Text(
                            "Starting targets: ${deviceProfile.suggestedRenderDistance} chunks • ${deviceProfile.suggestedSimulationDistance} simulation distance • ${(deviceProfile.suggestedResolutionScale * 100).toInt()}% resolution",
                            color = ForgePalette.muted,
                            fontSize = 9.sp,
                            lineHeight = 13.sp
                        )
                        Text(
                            "Runtime heap estimate: ${deviceProfile.suggestedJavaHeapMb} MB (not applied; native graphics memory still needs separate headroom).",
                            color = ForgePalette.faint,
                            fontSize = 8.sp,
                            lineHeight = 12.sp
                        )
                    } else {
                        Text("Could not read device capabilities on this Android build.", color = ForgePalette.muted, fontSize = 9.sp)
                    }
                }
            }
        }
        item {
            ForgeEyebrow("LAUNCHER")
        }
        item { ForgeSettingRow(Icons.Default.Palette, "Appearance", "Obsidian / Molten lime", ForgePalette.lime) }
        item { ForgeSettingRow(Icons.Default.Person, "Player profile", "Stored locally on this device", ForgePalette.jade) }
        item { ForgeSettingRow(Icons.Default.Folder, "Game directory", "ZqurmForge private game directory", ForgePalette.muted) }
        item {
            ForgeEyebrow("ENGINE STATUS")
        }
        item {
            ForgeCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("STANDALONE RUNTIME", color = ForgePalette.text, fontSize = 11.sp, fontWeight = FontWeight.Black)
                        Spacer(Modifier.weight(1f))
                        ForgePill("INTEGRATION", ForgePalette.amber)
                    }
                    ForgeStatusStep("Launcher interface", true)
                    ForgeStatusStep("Version metadata and downloads", true)
                    ForgeStatusStep("Java runtime and native libraries embedded", false)
                    ForgeStatusStep("Direct launch from ZqurmForge", false)
                    ForgeStatusStep("First launch on a physical device", false)
                }
            }
        }
        item {
            Text(
                "ZqurmForge is an independent, unofficial project. Minecraft is a trademark of Mojang Studios / Microsoft.",
                color = ForgePalette.faint,
                fontSize = 9.sp,
                lineHeight = 13.sp
            )
        }
    }
}

@Composable
private fun ForgeSettingRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    value: String,
    accent: Color
) {
    ForgeCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(title, color = ForgePalette.text, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                Text(value, color = ForgePalette.muted, fontSize = 9.sp)
            }
            Icon(Icons.Default.ChevronRight, null, tint = ForgePalette.faint, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun ForgeStatusStep(label: String, complete: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (complete) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
            null,
            tint = if (complete) ForgePalette.jade else ForgePalette.faint,
            modifier = Modifier.size(15.dp)
        )
        Spacer(Modifier.width(9.dp))
        Text(label, color = if (complete) ForgePalette.text else ForgePalette.muted, fontSize = 10.sp)
    }
}

@Composable
internal fun LocalProfileDialog(
    initialName: String,
    canDismiss: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    val valid = name.matches(Regex("[A-Za-z0-9_]{3,16}"))
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ForgePalette.surface,
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                ForgeEyebrow("PLAYER IDENTITY")
                Text(if (initialName.isBlank()) "Create your profile" else "Edit your profile", color = ForgePalette.text, fontWeight = FontWeight.Black, fontSize = 19.sp)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Pick a name and step into the world. No email, password or Microsoft account required.", color = ForgePalette.muted, fontSize = 12.sp, lineHeight = 17.sp)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.filter { char -> char.isLetterOrDigit() || char == '_' }.take(16) },
                    singleLine = true,
                    label = { Text("Player name") },
                    placeholder = { Text("Steve") },
                    supportingText = { Text("3–16 characters • letters, numbers, underscore") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    isError = name.isNotBlank() && !valid,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ForgePalette.lime,
                        focusedLabelColor = ForgePalette.lime,
                        cursorColor = ForgePalette.lime,
                        focusedTextColor = ForgePalette.text,
                        unfocusedTextColor = ForgePalette.text,
                        unfocusedBorderColor = ForgePalette.surfaceSoft
                    )
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name.trim()) },
                enabled = valid,
                colors = ButtonDefaults.buttonColors(
                    containerColor = ForgePalette.lime,
                    contentColor = Color(0xFF18200F),
                    disabledContainerColor = ForgePalette.surfaceSoft,
                    disabledContentColor = ForgePalette.faint
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("SAVE PROFILE", fontWeight = FontWeight.Black, fontSize = 10.sp)
            }
        },
        dismissButton = {
            if (canDismiss) TextButton(onClick = onDismiss) {
                Text("CANCEL", color = ForgePalette.muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    )
}
