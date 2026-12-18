package com.callpopup.cleaner.core

import android.content.Context

object FeaturePreferences {
    private const val PREFS = "pocketpilot_preferences"
    const val TRUECALLER_KEY = "feature_truecaller"
    const val DARK_THEME_KEY = "dark_theme"

    fun isEnabled(context: Context, key: String, default: Boolean = false): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(key, default)

    fun setEnabled(context: Context, key: String, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(key, enabled).apply()
    }
}
