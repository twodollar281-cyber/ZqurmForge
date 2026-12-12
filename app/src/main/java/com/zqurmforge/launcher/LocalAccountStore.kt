package com.zqurmforge.launcher

import android.content.Context

/**
 * Offline/local profile storage. This is a display identity only; it does not
 * authenticate with Microsoft or prove ownership of Minecraft: Java Edition.
 */
object LocalAccountStore {
    private const val PREFS = "zqurmforge_local_profile"
    private const val KEY_PLAYER_NAME = "player_name"

    fun getPlayerName(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_PLAYER_NAME, null)

    fun savePlayerName(context: Context, name: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_PLAYER_NAME, name)
            .apply()
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .remove(KEY_PLAYER_NAME)
            .apply()
    }
}
