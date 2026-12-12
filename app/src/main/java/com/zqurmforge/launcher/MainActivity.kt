package com.zqurmforge.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.lifecycleScope
import com.zqurmforge.core.EngineStatus
import com.zqurmforge.core.LauncherEngine
import com.zqurmforge.core.MinecraftInstaller
import com.zqurmforge.core.MinecraftVersion
import com.zqurmforge.core.MinecraftVersionRepository
import kotlinx.coroutines.launch

private val Bg = Color(0xFF070B13)
private val Panel = Color(0xFF111A29)
private val PanelRaised = Color(0xFF18253A)
private val Accent = Color(0xFF4B8DFF)
private val Cyan = Color(0xFF69D4F5)
private val Muted = Color(0xFF91A0B6)
private val TextPrimary = Color(0xFFF3F6FC)
private val Good = Color(0xFF75D6AE)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleMicrosoftRedirect(intent)
        setContent { ZqurmForgeApp() }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleMicrosoftRedirect(intent)
    }

    private fun handleMicrosoftRedirect(intent: Intent?) {
        val callback = intent?.data ?: return
        if (callback.scheme != "com.zqurmforge.launcher" || callback.host != "oauth2redirect") return
        lifecycleScope.launch {
            AccountUiState.busy = true
            AccountUiState.error = null
            try {
                AccountUiState.account = MicrosoftAuthRepository.completeSignIn(this@MainActivity, callback)
            } catch (exception: Exception) {
                AccountUiState.error = exception.localizedMessage ?: "Microsoft sign-in failed."
            } finally {
                AccountUiState.busy = false
            }
        }
    }
}

private object AccountUiState {
    var account by mutableStateOf<MinecraftAccount?>(null)
    var busy by mutableStateOf(false)
    var error by mutableStateOf<String?>(null)
}

@Composable
private fun ZqurmForgeApp() {
    val context = LocalContext.current
    var selectedTab by remember { mutableStateOf("Home") }
    var ram by remember { mutableFloatStateOf(4f) }
    var accountMode by remember { mutableStateOf("Local") }
    var localName by remember { mutableStateOf(LocalAccountStore.getPlayerName(context).orEmpty()) }
    var showLocalDialog by remember { mutableStateOf(localName.isBlank()) }
    val engine = remember { LauncherEngine() }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Bg,
            surface = Panel,
            primary = Accent,
            secondary = Cyan,
            onBackground = TextPrimary,
            onSurface = TextPrimary
        )
    ) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(
                    containerColor = Color(0xFF0D1421),
                    contentColor = TextPrimary,
                    tonalElevation = 0.dp
                ) {
                    listOf(
                        Triple("Home", Icons.Default.Home, "HOME"),
                        Triple("Versions", Icons.Default.ViewList, "VERSIONS"),
                        Triple("Mods", Icons.Default.Extension, "MODS"),
                        Triple("Settings", Icons.Default.Tune, "SETTINGS")
                    ).forEach { (tab, icon, label) ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Cyan,
                                indicatorColor = Accent.copy(alpha = .25f),
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            when (selectedTab) {
                "Home" -> HomeScreen(
                    status = engine.status,
                    modifier = Modifier.padding(padding),
                    accountMode = accountMode,
                    onModeChange = { accountMode = it },
                    localName = localName,
                    microsoftAccount = AccountUiState.account,
                    authBusy = AccountUiState.busy,
                    authError = AccountUiState.error,
                    onCreateLocal = { name ->
                        LocalAccountStore.savePlayerName(context, name)
                        localName = name
                        accountMode = "Local"
                        showLocalDialog = false
                    },
                    onEditLocal = { showLocalDialog = true },
                    onSignIn = {
                        try {
                            val url = MicrosoftAuthRepository.authorizationUrl(context)
                            context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                        } catch (exception: Exception) {
                            AccountUiState.error = exception.localizedMessage ?: "Could not start Microsoft sign-in."
                        }
                    }
                )
                "Versions" -> VersionsScreen(Modifier.padding(padding))
                "Mods" -> FeatureScreen(
                    "MOD LIBRARY",
                    "MAKE IT YOURS",
                    "Mod loader and modpack support will appear here after the Amethyst runtime bridge is connected.",
                    Icons.Default.Extension,
                    Modifier.padding(padding)
                )
                else -> SettingsScreen(ram, { ram = it }, Modifier.padding(padding))
            }
        }

        if (showLocalDialog) {
            LocalProfileDialog(
                initialName = localName,
                canDismiss = localName.isNotBlank(),
                onDismiss = { showLocalDialog = false },
                onSave = { name ->
                    LocalAccountStore.savePlayerName(context, name)
                    localName = name
                    accountMode = "Local"
                    showLocalDialog = false
                }
            )
        }
    }
}

@Composable
private fun HomeScreen(
    status: EngineStatus,
    modifier: Modifier = Modifier,
    accountMode: String,
    onModeChange: (String) -> Unit,
    localName: String,
    microsoftAccount: MinecraftAccount?,
    authBusy: Boolean,
    authError: String?,
    onCreateLocal: (String) -> Unit,
    onEditLocal: () -> Unit,
    onSignIn: () -> Unit
) {
    LazyColumn(
        modifier.fillMaxSize().background(Bg),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 22.dp, bottom = 26.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ZQURM", color = TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
                    Text("F O R G E   /   JAVA LAUNCHER", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                }
                Surface(color = PanelRaised, shape = CircleShape) {
                    Row(Modifier.padding(horizontal = 11.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(7.dp).background(Good, CircleShape))
                        Spacer(Modifier.width(7.dp))
                        Text("PREVIEW", color = Good, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                    }
                }
            }
        }
        item {
            Box(
                Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(27.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF173F69), Color(0xFF142944), Color(0xFF101827))))
            ) {
                Box(Modifier.align(Alignment.TopEnd).padding(18.dp).size(92.dp).clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Cyan.copy(alpha = .28f), Color.Transparent))))
                Column(Modifier.align(Alignment.BottomStart).padding(22.dp)) {
                    Text("YOUR WORLD.", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 2.4.sp)
                    Text("YOUR RULES.", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black, letterSpacing = -.8.sp)
                    Spacer(Modifier.height(7.dp))
                    Text("Minecraft: Java Edition", color = Color.White.copy(alpha = .75f), fontSize = 12.sp)
                }
                Surface(
                    Modifier.align(Alignment.TopEnd).padding(18.dp),
                    color = Color.White.copy(alpha = .08f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Default.FlashOn, null, tint = Cyan, modifier = Modifier.padding(12.dp).size(25.dp))
                }
            }
        }
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("PLAYER PROFILE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.7.sp)
                Spacer(Modifier.weight(1f))
                Text("ACCOUNT", color = Muted.copy(alpha = .65f), fontSize = 9.sp, letterSpacing = 1.sp)
            }
            Row(
                Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf("Local", "Microsoft").forEach { mode ->
                    val active = accountMode == mode
                    Surface(
                        modifier = Modifier.weight(1f).clickable { onModeChange(mode) },
                        color = if (active) PanelRaised else Color.Transparent,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(Modifier.padding(vertical = 11.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                            Icon(if (mode == "Local") Icons.Default.Person else Icons.Default.Cloud, null,
                                tint = if (active) Cyan else Muted, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(mode.uppercase(), color = if (active) TextPrimary else Muted, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                        }
                    }
                }
            }
            if (accountMode == "Local") {
                Row(
                    Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(48.dp).background(Brush.linearGradient(listOf(Accent, Color(0xFF314A8C))), RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Person, null, tint = Color.White, modifier = Modifier.size(26.dp))
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(localName.ifBlank { "No local profile" }, color = TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("OFFLINE PROFILE  •  NO EMAIL", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Bold, letterSpacing = .7.sp)
                    }
                    IconButton(onClick = onEditLocal) {
                        Icon(Icons.Default.Edit, "Edit player name", tint = Muted)
                    }
                }
                if (localName.isBlank()) {
                    Button(onClick = { onCreateLocal("Player") }, modifier = Modifier.fillMaxWidth()) { Text("CREATE LOCAL PROFILE") }
                }
            } else {
                Row(
                    Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(48.dp).background(PanelRaised, RoundedCornerShape(15.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Cloud, null, tint = Cyan, modifier = Modifier.size(25.dp))
                    }
                    Spacer(Modifier.width(13.dp))
                    Column(Modifier.weight(1f)) {
                        Text(microsoftAccount?.username ?: "Connect Microsoft", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(if (microsoftAccount != null) "JAVA PROFILE VERIFIED" else "FOR JAVA EDITION OWNERS", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                    if (microsoftAccount == null) {
                        Button(onClick = onSignIn, enabled = !authBusy, contentPadding = PaddingValues(horizontal = 13.dp, vertical = 9.dp)) {
                            Text(if (authBusy) "…" else "CONNECT", fontSize = 10.sp, fontWeight = FontWeight.Black)
                        }
                    } else {
                        Icon(Icons.Default.CheckCircle, null, tint = Good)
                    }
                }
                authError?.let { Text(it, color = Color(0xFFFF8B94), fontSize = 11.sp) }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                InfoTile("ENGINE", "AMETHYST", Icons.Default.Memory, Modifier.weight(1f))
                InfoTile("PROFILE", if (accountMode == "Local") "LOCAL" else "MICROSOFT", Icons.Default.Badge, Modifier.weight(1f))
                InfoTile("BUILD", "0.1.0", Icons.Default.Bolt, Modifier.weight(1f))
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("GAME ENGINE", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                    Spacer(Modifier.weight(1f))
                    Surface(color = Color(0xFF3A2C1A), shape = CircleShape) {
                        Text("INTEGRATION", color = Color(0xFFFFC46B), fontSize = 8.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                    }
                }
                Text("Almost ready.", color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Black)
                Text("Profiles and version management are being prepared. The Android Java runtime and Amethyst launch bridge are not connected yet.", color = Muted, fontSize = 12.sp, lineHeight = 18.sp)
                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(disabledContainerColor = Accent.copy(alpha = .28f), disabledContentColor = Color.White.copy(alpha = .6f))
                ) {
                    Icon(Icons.Default.PlayArrow, null)
                    Spacer(Modifier.width(8.dp))
                    Text("GAME ENGINE NOT CONNECTED", fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = .7.sp)
                }
            }
        }
        item {
            Text("BUILT FOR THE WAY YOU PLAY", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                MiniFeature(Icons.Default.History, "CLASSIC\nVERSIONS", Modifier.weight(1f))
                MiniFeature(Icons.Default.Extension, "MOD\nSUPPORT", Modifier.weight(1f))
                MiniFeature(Icons.Default.Tune, "FINE\nCONTROL", Modifier.weight(1f))
            }
        }
        item { Text("ZqurmForge is an independent, unofficial launcher.", color = Muted.copy(alpha = .65f), fontSize = 9.sp) }
    }
}

@Composable
private fun InfoTile(title: String, value: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(16.dp)).padding(12.dp)) {
        Icon(icon, null, tint = Cyan, modifier = Modifier.size(17.dp))
        Spacer(Modifier.height(9.dp))
        Text(title, color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Bold, letterSpacing = .8.sp)
        Text(value, color = TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun MiniFeature(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(15.dp)).padding(12.dp)) {
        Icon(icon, null, tint = Cyan, modifier = Modifier.size(20.dp))
        Spacer(Modifier.height(9.dp))
        Text(label, color = TextPrimary, fontSize = 9.sp, fontWeight = FontWeight.Black, lineHeight = 12.sp)
    }
}

@Composable
private fun LocalProfileDialog(
    initialName: String,
    canDismiss: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    val valid = name.matches(Regex("[A-Za-z0-9_]{3,16}"))
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text(if (initialName.isBlank()) "CREATE PLAYER" else "EDIT PLAYER", color = TextPrimary, fontWeight = FontWeight.Black) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Choose an in-game name. No email, password or Microsoft account needed.", color = Muted, fontSize = 12.sp)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.filter { char -> char.isLetterOrDigit() || char == '_' }.take(16) },
                    singleLine = true,
                    label = { Text("Player name") },
                    placeholder = { Text("Steve") },
                    supportingText = { Text("3–16 characters • letters, numbers, underscore") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Ascii),
                    isError = name.isNotBlank() && !valid,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Cyan,
                        focusedLabelColor = Cyan,
                        cursorColor = Cyan
                    )
                )
            }
        },
        confirmButton = {
            Button(onClick = { onSave(name.trim()) }, enabled = valid) { Text("SAVE PROFILE") }
        },
        dismissButton = {
            if (canDismiss) TextButton(onClick = onDismiss) { Text("CANCEL", color = Muted) }
        }
    )
}

private fun isJokeVersion(id: String): Boolean {
    val normalized = id.lowercase()
    return normalized.contains("20w14") || normalized.contains("3d shareware") || normalized.contains("infinite") || normalized.contains("joke")
}

@Composable
private fun VersionsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var versions by remember { mutableStateOf<List<MinecraftVersion>>(emptyList()) }
    var latestRelease by remember { mutableStateOf("") }
    var latestSnapshot by remember { mutableStateOf("") }
    var selectedId by remember { mutableStateOf("") }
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
            // Keep every official Mojang manifest entry, including legacy Alpha/Beta
            // and special snapshots. Ignore only malformed/unknown manifest records.
            versions = manifest.versions.filter { it.id.isNotBlank() && it.url.startsWith("https://") && it.type in setOf("release", "snapshot", "old_alpha", "old_beta") }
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
        val matchesFilter = when (filter) {
            "Release" -> version.type == "release"
            "Snapshot" -> version.type == "snapshot"
            "Alpha" -> version.type == "old_alpha"
            "Beta" -> version.type == "old_beta"
            "Joke" -> isJokeVersion(version.id)
            else -> true
        }
        matchesFilter && (search.isBlank() || version.id.contains(search.trim(), ignoreCase = true))
    }
    val selectedVersion = versions.firstOrNull { it.id == selectedId }

    Column(modifier.fillMaxSize().background(Bg).padding(horizontal = 17.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("VERSION VAULT", color = TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = -.5.sp)
        Text("Every era. Every build. Your choice.", color = Muted, fontSize = 12.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            Column(Modifier.weight(1f).background(Panel, RoundedCornerShape(15.dp)).padding(13.dp)) {
                Text("LATEST RELEASE", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                Text(latestRelease.ifBlank { "—" }, color = Cyan, fontSize = 17.sp, fontWeight = FontWeight.Black)
            }
            Column(Modifier.weight(1f).background(Panel, RoundedCornerShape(15.dp)).padding(13.dp)) {
                Text("LATEST SNAPSHOT", color = Muted, fontSize = 8.sp, fontWeight = FontWeight.Black, letterSpacing = .8.sp)
                Text(latestSnapshot.ifBlank { "—" }, color = TextPrimary, fontSize = 17.sp, fontWeight = FontWeight.Black)
            }
        }
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            placeholder = { Text("Search versions…", color = Muted) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Muted) },
            trailingIcon = { if (search.isNotBlank()) IconButton(onClick = { search = "" }) { Icon(Icons.Default.Close, null) } },
            colors = OutlinedTextFieldDefaults.colors(
                unfocusedContainerColor = Panel,
                focusedContainerColor = Panel,
                unfocusedBorderColor = Color.Transparent,
                focusedBorderColor = Accent
            )
        )
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("All", "Release", "Snapshot", "Alpha", "Beta", "Joke").forEach { item ->
                FilterChip(
                    selected = filter == item,
                    onClick = { filter = item },
                    label = { Text(item, fontSize = 9.sp, fontWeight = FontWeight.Bold) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Accent.copy(alpha = .28f),
                        selectedLabelColor = TextPrimary
                    )
                )
            }
        }
        if (loading) {
            LinearProgressIndicator(Modifier.fillMaxWidth(), color = Accent, trackColor = Panel)
        }
        error?.let { Text(it, color = Color(0xFFFF8B94), fontSize = 11.sp) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("OFFICIAL MOJANG BUILDS", color = Muted, fontSize = 9.sp, fontWeight = FontWeight.Black, letterSpacing = 1.1.sp)
            Spacer(Modifier.weight(1f))
            Text("${visibleVersions.size} VERSIONS", color = Cyan, fontSize = 9.sp, fontWeight = FontWeight.Black)
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            items(visibleVersions, key = { it.id }) { version ->
                val isSelected = selectedId == version.id
                val typeColor = when (version.type) {
                    "old_alpha" -> Color(0xFFFFA86B)
                    "old_beta" -> Color(0xFFC4A7FF)
                    "snapshot" -> Color(0xFFFFD078)
                    else -> Cyan
                }
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(if (isSelected) Accent.copy(alpha = .19f) else Panel)
                        .clickable(enabled = !installing) { selectedId = version.id }
                        .padding(horizontal = 13.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(Modifier.size(36.dp).background(if (isSelected) Accent.copy(alpha = .28f) else PanelRaised, RoundedCornerShape(11.dp)), contentAlignment = Alignment.Center) {
                        Icon(
                            when (version.type) {
                                "old_alpha" -> Icons.Default.Archive
                                "old_beta" -> Icons.Default.Science
                                "snapshot" -> Icons.Default.AutoAwesome
                                else -> Icons.Default.ViewInAr
                            },
                            null,
                            tint = typeColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(Modifier.width(11.dp))
                    Column(Modifier.weight(1f)) {
                        Text(version.id, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text(version.releaseTime.take(10), color = Muted, fontSize = 9.sp)
                    }
                    Text(
                        when (version.type) {
                            "old_alpha" -> "ALPHA"
                            "old_beta" -> "BETA"
                            else -> version.type.uppercase()
                        },
                        color = typeColor,
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = .6.sp
                    )
                    if (isSelected) {
                        Spacer(Modifier.width(7.dp))
                        Icon(Icons.Default.CheckCircle, null, tint = Cyan, modifier = Modifier.size(17.dp))
                    }
                }
            }
            if (!loading && visibleVersions.isEmpty()) {
                item { Text("No versions match this filter.", color = Muted, modifier = Modifier.padding(16.dp)) }
            }
        }
        if (installing) {
            Text(installMessage, color = Cyan, fontSize = 10.sp)
            LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth(), color = Accent, trackColor = Panel)
        }
        Button(
            onClick = {
                val version = selectedVersion ?: return@Button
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
            modifier = Modifier.fillMaxWidth().height(49.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(Icons.Default.Download, null)
            Spacer(Modifier.width(8.dp))
            Text(if (installing) "INSTALLING…" else "INSTALL ${selectedId}", fontWeight = FontWeight.Black, fontSize = 11.sp)
        }
        OutlinedButton(onClick = { refreshKey++ }, enabled = !loading && !installing, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(7.dp))
            Text("REFRESH VERSION MANIFEST", fontSize = 9.sp, fontWeight = FontWeight.Bold)
        }
        Text("Legacy Alpha/Beta and special official snapshots are retained. Only supported official manifest types are shown. Game launching still requires the Amethyst runtime bridge.", color = Muted, fontSize = 9.sp, lineHeight = 13.sp)
    }
}

@Composable
private fun SettingsScreen(ram: Float, onRamChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(Bg).padding(19.dp), verticalArrangement = Arrangement.spacedBy(15.dp)) {
        Text("CONTROL CENTER", color = TextPrimary, fontSize = 25.sp, fontWeight = FontWeight.Black)
        Text("Tune your launcher experience.", color = Muted, fontSize = 12.sp)
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Memory, null, tint = Cyan)
                Spacer(Modifier.width(9.dp))
                Text("MEMORY ALLOCATION", color = TextPrimary, fontWeight = FontWeight.Black, fontSize = 11.sp)
            }
            Spacer(Modifier.height(10.dp))
            Text("${ram.toInt()} GB", color = Cyan, fontSize = 24.sp, fontWeight = FontWeight.Black)
            Slider(value = ram, onValueChange = onRamChange, valueRange = 1f..8f, steps = 6)
            Text("Preview only — applied after the game runtime is integrated.", color = Muted, fontSize = 10.sp)
        }
        SettingRow(Icons.Default.Speed, "Renderer", "Automatic • pending engine")
        SettingRow(Icons.Default.Terminal, "Java runtime", "Managed by Amethyst integration")
        SettingRow(Icons.Default.AspectRatio, "Resolution", "Device default")
        SettingRow(Icons.Default.Security, "Account privacy", "Local profiles stay on this device")
    }
}

@Composable
private fun SettingRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, value: String) {
    Row(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = Cyan, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(13.dp))
        Column {
            Text(title, color = TextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            Text(value, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun FeatureScreen(title: String, headline: String, description: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(Bg).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text(title, color = TextPrimary, fontSize = 24.sp, fontWeight = FontWeight.Black, letterSpacing = .5.sp)
        Box(Modifier.fillMaxWidth().height(180.dp).background(Brush.linearGradient(listOf(Color(0xFF193D67), Panel)), RoundedCornerShape(24.dp)), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = Cyan, modifier = Modifier.size(62.dp))
        }
        Text(headline, color = TextPrimary, fontSize = 22.sp, fontWeight = FontWeight.Black)
        Text(description, color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
        Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
            Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Construction, null, tint = Color(0xFFFFC46B))
                Spacer(Modifier.width(10.dp))
                Text("COMING WITH ENGINE INTEGRATION", color = Color(0xFFFFC46B), fontSize = 9.sp, fontWeight = FontWeight.Black)
            }
        }
    }
}
