package com.callpopup.cleaner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.callpopup.cleaner.ui.PocketPilotApp
import com.callpopup.cleaner.ui.PocketPilotTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PocketPilotTheme {
                PocketPilotApp()
            }
        }
    }
}
