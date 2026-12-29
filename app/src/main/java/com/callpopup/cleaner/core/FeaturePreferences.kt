package com.callpopup.cleaner.core

import android.content.Context

object FeaturePreferences {
    private const val PREFS = "pocketpilot_preferences"
    const val TRUECALLER_KEY = "feature_truecaller"
    const val DARK_THEME_KEY = "dark_theme"
    const val SPAM_AGENT_KEY = "feature_spam_agent"
    const val SPAM_RUNNING_KEY = "spam_agent_running"
    const val SPAM_PAUSED_KEY = "spam_agent_paused"
    const val BLOCK_POPUP_KEY = "feature_block_popup"
    const val RAPIDO_MUTE_KEY = "feature_rapido_reached_mute"

    fun isEnabled(context: Context, key: String, default: Boolean = false): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(key, default)

    fun setEnabled(context: Context, key: String, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(key, enabled).apply()
    }
}
