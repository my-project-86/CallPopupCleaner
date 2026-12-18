package com.callpopup.cleaner.features.truecaller

import android.content.ComponentName
import android.content.Context
import android.view.accessibility.AccessibilityManager
import com.callpopup.cleaner.PopupAccessibilityService
import com.callpopup.cleaner.core.FeaturePreferences

object TruecallerFeature {
    const val preferenceKey = FeaturePreferences.TRUECALLER_KEY

    fun isEnabled(context: Context): Boolean =
        FeaturePreferences.isEnabled(context, preferenceKey, true)

    fun setEnabled(context: Context, enabled: Boolean) =
        FeaturePreferences.setEnabled(context, preferenceKey, enabled)

    fun hasAccessibilityPermission(context: Context): Boolean {
        val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        val expected = ComponentName(context, PopupAccessibilityService::class.java)
        return manager.getEnabledAccessibilityServiceList(android.accessibilityservice.AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { info ->
                info.resolveInfo?.serviceInfo?.let {
                    it.packageName == expected.packageName && it.name == expected.className
                } == true
            }
    }
}
