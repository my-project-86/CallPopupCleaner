package com.callpopup.cleaner

import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.view.WindowCompat
import com.callpopup.cleaner.ui.PocketPilotApp
import com.callpopup.cleaner.ui.PocketPilotTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.statusBarColor = AndroidColor.rgb(8, 15, 34)
        window.navigationBarColor = AndroidColor.rgb(8, 15, 34)
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightStatusBars = false
        WindowCompat.getInsetsController(window, window.decorView).isAppearanceLightNavigationBars = false

        setContent {
            PocketPilotTheme {
                PocketPilotApp()
            }
        }
    }
}
