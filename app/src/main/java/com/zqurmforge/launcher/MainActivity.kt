package com.zqurmforge.launcher

import android.os.Bundle
import android.content.Intent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import androidx.lifecycle.lifecycleScope
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zqurmforge.core.EngineStatus
import com.zqurmforge.core.LauncherEngine
import com.zqurmforge.core.MinecraftVersion
import com.zqurmforge.core.MinecraftVersionRepository
import com.zqurmforge.core.MinecraftInstaller

private val Bg = Color(0xFF080D18)
private val Panel = Color(0xFF101A2B)
private val Accent = Color(0xFF398BFF)
private val Cyan = Color(0xFF71B7FF)
private val Muted = Color(0xFF9AA8BD)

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
    var selected by remember { mutableStateOf("Home") }
    var ram by remember { mutableFloatStateOf(4f) }
    val engine = remember { LauncherEngine() }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = Bg,
            surface = Panel,
            primary = Accent,
            secondary = Cyan
        )
    ) {
        Scaffold(
            containerColor = Bg,
            bottomBar = {
                NavigationBar(containerColor = Panel, contentColor = Color.White) {
                    listOf(
                        "Home" to Icons.Default.Home,
                        "Versions" to Icons.Default.ViewList,
                        "Mods" to Icons.Default.Extension,
                        "Settings" to Icons.Default.Settings
                    ).forEach { (label, icon) ->
                        NavigationBarItem(
                            selected = selected == label,
                            onClick = { selected = label },
                            icon = { Icon(icon, contentDescription = label) },
                            label = { Text(label) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Color.White,
                                selectedTextColor = Color.White,
                                indicatorColor = Accent.copy(alpha = .35f),
                                unselectedIconColor = Muted,
                                unselectedTextColor = Muted
                            )
                        )
                    }
                }
            }
        ) { padding ->
            when (selected) {
                "Home" -> HomeScreen(
                    engine.status,
                    Modifier.padding(padding),
                    account = AccountUiState.account,
                    authBusy = AccountUiState.busy,
                    authError = AccountUiState.error,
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
                "Mods" -> PlaceholderScreen("Mod Manager", "Fabric, Forge və modpack inteqrasiyası növbəti mərhələdə.", Modifier.padding(padding))
                else -> SettingsScreen(ram, { ram = it }, Modifier.padding(padding))
            }
        }
    }
}

@Composable
private fun HomeScreen(
    status: EngineStatus,
    modifier: Modifier = Modifier,
    account: MinecraftAccount?,
    authBusy: Boolean,
    authError: String?,
    onSignIn: () -> Unit
) {
    LazyColumn(
        modifier.fillMaxSize().background(Bg),
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("ZQURM FORGE", color = Color.White, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
                    Text("JAVA EDITION LAUNCHER", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                }
                Box(Modifier.size(42.dp).background(Panel, CircleShape), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Person, null, tint = Color.White)
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(18.dp)).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("MICROSOFT ACCOUNT", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
                Text(account?.username ?: "Not connected", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                if (account == null) {
                    Button(onClick = onSignIn, enabled = !authBusy, modifier = Modifier.fillMaxWidth()) {
                        Text(if (authBusy) "CONNECTING…" else "SIGN IN WITH MICROSOFT", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                    }
                } else {
                    Text("Minecraft Java profile verified", color = Cyan, fontSize = 11.sp)
                }
                authError?.let { Text(it, color = Color(0xFFFF8A8A), fontSize = 11.sp) }
            }
        }
        item {
            Box(
                Modifier.fillMaxWidth().height(205.dp)
                    .background(Brush.linearGradient(listOf(Color(0xFF163E70), Color(0xFF102B4B), Color(0xFF111B2C))), RoundedCornerShape(26.dp))
                    .padding(22.dp)
            ) {
                Column(Modifier.align(Alignment.BottomStart)) {
                    Text("YOUR NEXT", color = Color(0xFFC4B5FD), fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("ADVENTURE", color = Color.White, fontSize = 29.sp, fontWeight = FontWeight.Black)
                    Text("Minecraft: Java Edition", color = Color.White.copy(alpha = .75f), fontSize = 13.sp)
                }
                Icon(Icons.Default.FlashOn, null, tint = Cyan.copy(alpha = .8f), modifier = Modifier.align(Alignment.TopEnd).size(38.dp))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard("ENGINE", "Amethyst pending", Modifier.weight(1f))
                StatCard("CHANNEL", "Preview", Modifier.weight(1f))
            }
        }
        item {
            Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(22.dp)).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("GAME STATUS", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Spacer(Modifier.weight(1f))
                    Surface(color = Color(0xFF3B2A19), shape = CircleShape) {
                        Text("ENGINE SETUP", color = Color(0xFFFBBF24), fontSize = 9.sp, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp), fontWeight = FontWeight.Bold)
                    }
                }
                Text("Ready for integration", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                Text("Launcher interface is ready. The game runtime, Java runtimes and official account flow will be connected in the next development stage.", color = Muted, fontSize = 13.sp, lineHeight = 19.sp)
                Button(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(disabledContainerColor = Accent.copy(alpha = .35f))
                ) {
                    Icon(Icons.Default.PlayArrow, null)
                    Spacer(Modifier.width(8.dp))
                    Text("PLAY — ENGINE NOT CONNECTED", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
        item {
            Text("QUICK ACCESS", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTile("Versions", Icons.Default.ViewList, Modifier.weight(1f))
                QuickTile("Performance", Icons.Default.Speed, Modifier.weight(1f))
                QuickTile("Files", Icons.Default.Folder, Modifier.weight(1f))
            }
        }
        item {
            Text("ZqurmForge 0.1.0 • Unofficial Minecraft launcher", color = Muted.copy(alpha = .7f), fontSize = 10.sp)
        }
    }
}

@Composable
private fun StatCard(title: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(18.dp)).padding(15.dp)) {
        Text(title, color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(7.dp))
        Text(value, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun QuickTile(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, modifier: Modifier = Modifier) {
    Column(modifier.background(Panel, RoundedCornerShape(16.dp)).padding(13.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = Cyan, modifier = Modifier.size(23.dp))
        Spacer(Modifier.height(7.dp))
        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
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

    LaunchedEffect(refreshKey) {
        loading = true
        error = null
        try {
            val manifest = MinecraftVersionRepository.fetchManifest()
            versions = manifest.versions
            latestRelease = manifest.latestRelease
            latestSnapshot = manifest.latestSnapshot
            if (selectedId.isBlank()) selectedId = latestRelease
        } catch (exception: Exception) {
            error = exception.localizedMessage ?: "Could not load Minecraft versions."
        } finally {
            loading = false
        }
    }

    val selectedVersion = versions.firstOrNull { it.id == selectedId }
    Column(modifier.fillMaxSize().background(Bg).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Game versions", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
        Text("Select a Java Edition version to install", color = Muted, fontSize = 13.sp)
        if (loading) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = Accent, trackColor = Panel)
            Text("Loading versions from Mojang…", color = Muted, fontSize = 12.sp)
        }
        error?.let { message ->
            Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
                Text(message, color = Color(0xFFFF8A8A), modifier = Modifier.padding(14.dp), fontSize = 12.sp)
            }
        }
        if (versions.isNotEmpty()) {
            Surface(color = Panel, shape = RoundedCornerShape(16.dp)) {
                Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("LATEST RELEASE  •  $latestRelease", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text("Latest snapshot: $latestSnapshot", color = Muted, fontSize = 11.sp)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("AVAILABLE VERSIONS", color = Muted, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                Spacer(Modifier.weight(1f))
                Text("${versions.size} found", color = Muted, fontSize = 10.sp)
            }
            LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                items(versions.take(100), key = { it.id }) { version ->
                    val isSelected = selectedId == version.id
                    Surface(
                        color = if (isSelected) Accent.copy(alpha = .22f) else Panel,
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.fillMaxWidth().clickable(enabled = !installing) { selectedId = version.id }
                    ) {
                        Row(Modifier.padding(horizontal = 13.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(version.id, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(version.releaseTime.take(10), color = Muted, fontSize = 10.sp)
                            }
                            Text(version.type.uppercase(), color = if (version.type == "release") Cyan else Color(0xFFFBBF24), fontSize = 9.sp, fontWeight = FontWeight.Bold)
                            if (isSelected) {
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.Default.CheckCircle, null, tint = Cyan, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            if (installing) {
                Text(installMessage, color = Cyan, fontSize = 11.sp)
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
                            installMessage = "${installed.versionId} files downloaded and SHA-1 checked."
                        } catch (exception: Exception) {
                            error = exception.localizedMessage ?: "Installation failed."
                        } finally {
                            installing = false
                        }
                    }
                },
                enabled = selectedVersion != null && !installing && !loading,
                modifier = Modifier.fillMaxWidth().height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(Icons.Default.Download, null)
                Spacer(Modifier.width(8.dp))
                Text(if (installing) "DOWNLOADING…" else "INSTALL ${selectedId}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }
        OutlinedButton(onClick = { refreshKey++ }, enabled = !loading && !installing, modifier = Modifier.fillMaxWidth()) {
            Text("Refresh manifest")
        }
        Text("Downloads official Mojang metadata, client JAR, allowed library artifacts and asset objects. Android native extraction and game launch still require engine integration.", color = Muted, fontSize = 10.sp, lineHeight = 14.sp)
    }
}

@Composable
private fun SettingsScreen(ram: Float, onRamChange: (Float) -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(Bg).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Text("Settings", color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
        Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(20.dp)).padding(18.dp)) {
            Text("Memory allocation", color = Color.White, fontWeight = FontWeight.Bold)
            Text("${ram.toInt()} GB (preview setting)", color = Cyan, fontSize = 14.sp)
            Slider(value = ram, onValueChange = onRamChange, valueRange = 1f..8f, steps = 6)
            Text("This is a UI preview. It will be applied to the game runtime after engine integration.", color = Muted, fontSize = 11.sp)
        }
        SettingRow("Renderer", "Automatic (not connected)")
        SettingRow("Java runtime", "Managed by engine")
        SettingRow("Resolution", "Device default")
    }
}

@Composable
private fun SettingRow(title: String, value: String) {
    Column(Modifier.fillMaxWidth().background(Panel, RoundedCornerShape(16.dp)).padding(16.dp)) {
        Text(title, color = Color.White, fontWeight = FontWeight.SemiBold)
        Text(value, color = Muted, fontSize = 12.sp)
    }
}

@Composable
private fun PlaceholderScreen(title: String, description: String, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxSize().background(Bg).padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, color = Color.White, fontSize = 27.sp, fontWeight = FontWeight.Black)
        Text(description, color = Muted, fontSize = 14.sp)
        Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
            Text("This module is planned for a later milestone.", color = Color.White, modifier = Modifier.padding(18.dp))
        }
    }
}
