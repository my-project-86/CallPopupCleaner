package com.callpopup.cleaner

import android.app.Activity
import android.os.Bundle
import android.content.Intent
import android.provider.Settings
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.view.accessibility.AccessibilityManager
import android.content.ComponentName

class MainActivity : Activity() {

    private lateinit var statusText: TextView
    private lateinit var enableButton: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 60, 40, 40)
        }

        layout.addView(TextView(this).apply {
            text = "CallPopup Cleaner"
            textSize = 26f
        })

        statusText = TextView(this).apply {
            textSize = 18f
            setPadding(0, 40, 0, 30)
        }
        layout.addView(statusText)

        enableButton = Button(this).apply {
            text = "Enable Accessibility Service"
            setOnClickListener {
                startActivity(
                    Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                )
            }
        }
        layout.addView(enableButton)

        setContentView(layout)
        updateStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::statusText.isInitialized) {
            updateStatus()
        }
    }

    private fun updateStatus() {
        val manager = getSystemService(
            ACCESSIBILITY_SERVICE
        ) as AccessibilityManager

        val expected = ComponentName(
            this,
            PopupAccessibilityService::class.java
        )

        val enabled = manager
            .getEnabledAccessibilityServiceList(
                android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK
            )
            .any {
                it.resolveInfo?.serviceInfo?.let { service ->
                    service.packageName == expected.packageName &&
                    service.name == expected.className
                } == true
            }

        if (enabled) {
            statusText.text =
                "Accessibility: ENABLED\n\nService permission is ON."
            enableButton.text = "Accessibility Enabled"
            enableButton.isEnabled = false
        } else {
            statusText.text =
                "Accessibility: DISABLED\n\nPlease enable the service."
            enableButton.text = "Enable Accessibility Service"
            enableButton.isEnabled = true
        }
    }
}
