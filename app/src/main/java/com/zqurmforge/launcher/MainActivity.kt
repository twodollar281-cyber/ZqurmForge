package com.zqurmforge.launcher

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import com.zqurmforge.core.InstalledVersionStore
import com.zqurmforge.core.LocalLaunchProfile
import com.zqurmforge.core.MinecraftLaunchPlanBuilder
import com.zqurmforge.core.RuntimeNotIntegrated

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
    var showRuntimeNotice by remember { mutableStateOf(false) }
    var runtimeNotice by remember { mutableStateOf("The embedded runtime is not ready.") }

    MaterialTheme(
        colorScheme = darkColorScheme(
            background = ForgePalette.background,
            surface = ForgePalette.surface,
            primary = ForgePalette.lime,
            secondary = ForgePalette.jade,
            onBackground = ForgePalette.text,
            onSurface = ForgePalette.text,
            error = ForgePalette.danger
        )
    ) {
        Scaffold(
            containerColor = ForgePalette.background,
            bottomBar = {
                ForgeBottomBar(
                    selected = selectedTab,
                    onSelect = { selectedTab = it }
                )
            }
        ) { padding ->
            when (selectedTab) {
                "Home" -> ForgeHomeScreen(
                    modifier = androidx.compose.ui.Modifier.padding(padding),
                    accountMode = accountMode,
                    onModeChange = { accountMode = it },
                    localName = localName,
                    microsoftAccount = AccountUiState.account,
                    authBusy = AccountUiState.busy,
                    authError = AccountUiState.error,
                    onEditLocal = { showLocalDialog = true },
                    onSignIn = {
                        try {
                            val url = MicrosoftAuthRepository.authorizationUrl(context)
                            context.startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(url)))
                        } catch (exception: Exception) {
                            AccountUiState.error = exception.localizedMessage ?: "Could not start Microsoft sign-in."
                        }
                    },
                    onPlay = {
                        val versionId = InstalledVersionStore.selected(context)
                        if (versionId.isBlank()) {
                            runtimeNotice = "Open VERSION VAULT, select a Minecraft version and install it first."
                        } else if (!InstalledVersionStore.isInstalled(context, versionId)) {
                            runtimeNotice = "Minecraft $versionId is not installed completely. Reinstall it from VERSION VAULT."
                        } else {
                            runCatching {
                                val root = java.io.File(context.filesDir, "minecraft")
                                val plan = MinecraftLaunchPlanBuilder.build(root, versionId, LocalLaunchProfile(localName))
                                val check = RuntimeNotIntegrated().check(plan.javaMajorVersion)
                                runtimeNotice = "Selected: $versionId\nJava required: ${plan.javaMajorVersion}\nClasspath entries: ${plan.classPath.size}\nNative archives: ${plan.nativeLibraries.size}\nMissing dependencies: ${plan.missingLibraries.size}\nUnresolved arguments: ${plan.unresolvedPlaceholders.size}\n\n${check.message}"
                            }.onFailure { exception ->
                                runtimeNotice = exception.localizedMessage ?: "Could not prepare Minecraft launch."
                            }
                        }
                        showRuntimeNotice = true
                    },
                    onOpenVersions = { selectedTab = "Versions" },
                    onOpenMods = { selectedTab = "Mods" },
                    onOpenSettings = { selectedTab = "Settings" }
                )
                "Versions" -> ForgeVersionsScreen(androidx.compose.ui.Modifier.padding(padding))
                "Mods" -> ForgeModsScreen(androidx.compose.ui.Modifier.padding(padding))
                else -> ForgeSettingsScreen(ram, { ram = it }, androidx.compose.ui.Modifier.padding(padding))
            }
        }

        if (showRuntimeNotice) {
            androidx.compose.material3.AlertDialog(
                onDismissRequest = { showRuntimeNotice = false },
                title = { androidx.compose.material3.Text("Runtime integration in progress") },
                text = { androidx.compose.material3.Text(runtimeNotice) },
                confirmButton = {
                    androidx.compose.material3.TextButton(onClick = { showRuntimeNotice = false }) {
                        androidx.compose.material3.Text("GOT IT")
                    }
                }
            )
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
