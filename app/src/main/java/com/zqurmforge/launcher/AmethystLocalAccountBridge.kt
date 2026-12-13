package com.zqurmforge.launcher

import android.content.Context
import java.util.UUID

/**
 * Bridges the ZqurmForge local display profile into Amethyst's native offline account store.
 * Reflection keeps the standalone UI module buildable while enabling the bridge in the
 * merged Amethyst application.
 */
object AmethystLocalAccountBridge {
    fun selectLocalAccount(context: Context, username: String): Boolean = runCatching {
        require(username.matches(Regex("[A-Za-z0-9_]{3,16}"))) {
            "Invalid local Minecraft username."
        }

        val accountClass = Class.forName("net.kdt.pojavlaunch.value.MinecraftAccount")
        val account = accountClass.getDeclaredConstructor().newInstance()
        accountClass.getField("username").set(account, username)
        accountClass.getField("accessToken").set(account, "0")
        accountClass.getField("clientToken").set(account, "0")
        val offlineUuid = UUID.nameUUIDFromBytes("OfflinePlayer:$username".toByteArray(Charsets.UTF_8))
            .toString().replace("-", "")
        accountClass.getField("profileId").set(account, offlineUuid)
        accountClass.getMethod("save").invoke(account)

        val profileClass = Class.forName("net.kdt.pojavlaunch.PojavProfile")
        profileClass.getMethod("setCurrentProfile", Context::class.java, Any::class.java)
            .invoke(null, context, username)
        true
    }.getOrElse { error ->
        // In the standalone UI-only APK, Amethyst classes are absent. The merged runtime
        // build contains them; any actual bridge error is logged for diagnostics.
        android.util.Log.w("ZqurmForge", "Could not sync local account to Amethyst", error)
        false
    }
}
