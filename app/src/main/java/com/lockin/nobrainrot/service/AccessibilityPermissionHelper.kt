package com.lockin.nobrainrot.service

import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import com.lockin.nobrainrot.data.model.SupportedApp

object AccessibilityPermissionHelper {

    fun isAccessibilityServiceEnabled(context: Context): Boolean {
        val am = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager
            ?: return false

        val expectedComponent = ComponentName(context, ShortFormBlockerService::class.java)
        val enabledServices = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
        val matchesList = enabledServices.any { info ->
            val serviceInfo = info.resolveInfo?.serviceInfo ?: return@any false
            serviceInfo.packageName == expectedComponent.packageName &&
                serviceInfo.name == expectedComponent.className
        }
        if (matchesList) return true

        // Secondary check against Settings.Secure string for immediate accuracy right after toggle.
        val enabledSetting = Settings.Secure.getString(
            context.contentResolver,
            Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false

        val flat = expectedComponent.flattenToString()
        val shortFlat = expectedComponent.flattenToShortString()
        return enabledSetting.split(':').any {
            it.equals(flat, ignoreCase = true) || it.equals(shortFlat, ignoreCase = true)
        }
    }

    fun openAccessibilitySettings(context: Context) {
        val intent = Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun isAppInstalled(context: Context, app: SupportedApp): Boolean {
        return try {
            context.packageManager.getPackageInfo(app.packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        }
    }
}
