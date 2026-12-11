/**
 * NanzBeatles Project (C) 2026
 */

package com.ikyvortex.vortexmusic.utils

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

object IconUtils {
    fun setIcon(context: Context, enabled: Boolean) {
        val pm = context.packageManager
        val dynamic = ComponentName(context, "${context.packageName}.MainActivityAlias")
        val static = ComponentName(context, "${context.packageName}.MainActivityStatic")

        pm.setComponentEnabledSetting(
            dynamic,
            if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
            PackageManager.DONT_KILL_APP
        )
        pm.setComponentEnabledSetting(
            static,
            if (enabled) PackageManager.COMPONENT_ENABLED_STATE_DISABLED else PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
            PackageManager.DONT_KILL_APP
        )
    }

    fun recoverLauncherAliasIfPresetActive(context: Context) {
        runCatching {
            val pm = context.packageManager
            val pkg = context.packageName
            val baseAliases = listOf("$pkg.MainActivityAlias", "$pkg.MainActivityStatic")
            val styleAliases = LauncherIconStyle.entries.map { "$pkg.LauncherStyleAlias_${it.name}" }
            val anyEnabled = (baseAliases + styleAliases).any { cls ->
                pm.getComponentEnabledSetting(ComponentName(pkg, cls)) ==
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            }
            if (!anyEnabled) {
                pm.setComponentEnabledSetting(
                    ComponentName(pkg, "$pkg.MainActivityAlias"),
                    PackageManager.COMPONENT_ENABLED_STATE_ENABLED,
                    PackageManager.DONT_KILL_APP,
                )
            }
        }
    }
}
