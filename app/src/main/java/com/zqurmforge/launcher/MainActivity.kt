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

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleMicrosoftRedirect(intent)
        LocalAccountStore.getPlayerName(this)?.takeIf { it.isNotBlank() }?.let { name ->
            AmethystLocalAccountBridge.selectLocalAccount(this, name)
        }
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
                        context.startActivity(Intent().setClassName(context, "net.kdt.pojavlaunch.LauncherActivity"))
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

        if (showLocalDialog) {
            LocalProfileDialog(
                initialName = localName,
                canDismiss = localName.isNotBlank(),
                onDismiss = { showLocalDialog = false },
                onSave = { name ->
                    LocalAccountStore.savePlayerName(context, name)
                    AmethystLocalAccountBridge.selectLocalAccount(context, name)
                    localName = name
                    accountMode = "Local"
                    showLocalDialog = false
                }
            )
        }
    }
}
