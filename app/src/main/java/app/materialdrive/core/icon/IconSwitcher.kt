package app.materialdrive.core.icon

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager

/** Switches the launcher icon by enabling one activity-alias and disabling the rest. */
class IconSwitcher(private val context: Context) {
    private val pm get() = context.packageManager

    private fun component(icon: AppIcon) = ComponentName(context.packageName, icon.aliasName)

    fun current(): AppIcon = AppIcon.active { icon ->
        when (pm.getComponentEnabledSetting(component(icon))) {
            PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true
            PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> null
            else -> false
        }
    }

    fun set(icon: AppIcon) {
        // Enable the new alias first so there is never a moment with no launcher entry.
        pm.setComponentEnabledSetting(component(icon), PackageManager.COMPONENT_ENABLED_STATE_ENABLED, PackageManager.DONT_KILL_APP)
        AppIcon.entries.filter { it != icon }.forEach {
            pm.setComponentEnabledSetting(component(it), PackageManager.COMPONENT_ENABLED_STATE_DISABLED, PackageManager.DONT_KILL_APP)
        }
    }
}
