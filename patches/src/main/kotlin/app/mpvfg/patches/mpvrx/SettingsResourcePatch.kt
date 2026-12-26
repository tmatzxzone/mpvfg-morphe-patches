package app.mpvfg.patches.mpvrx

import app.morphe.patcher.patch.resourcePatch
import app.mpvfg.patches.shared.Constants.COMPATIBILITY_MPVRX
import org.w3c.dom.Element

private const val SETTINGS_ACTIVITY_CLASS = "app.mpvfg.extension.FgSettingsActivity"

val settingsResourcePatch = resourcePatch(
    description = "Registers mpvFG FgSettingsActivity in AndroidManifest.xml and updates settings labels."
) {
    compatibleWith(COMPATIBILITY_MPVRX)

    execute {
        document("AndroidManifest.xml").use { doc ->
            val appNodes = doc.getElementsByTagName("application")
            if (appNodes.length > 0) {
                val app = appNodes.item(0) as Element
                val existing = app.getElementsByTagName("activity")
                var found = false
                for (i in 0 until existing.length) {
                    val el = existing.item(i) as Element
                    if (el.getAttribute("android:name") == SETTINGS_ACTIVITY_CLASS) {
                        found = true
                        break
                    }
                }
                if (!found) {
                    val act = doc.createElement("activity").apply {
                        setAttribute("android:name", SETTINGS_ACTIVITY_CLASS)
                        setAttribute("android:exported", "true")
                        setAttribute("android:label", "mpvFG Settings")
                        setAttribute("android:theme", "@android:style/Theme.DeviceDefault.NoActionBar")
                    }
                    val intentFilter = doc.createElement("intent-filter")
                    val action = doc.createElement("action").apply {
                        setAttribute("android:name", "app.mpvfg.extension.ACTION_FG_SETTINGS")
                    }
                    val category = doc.createElement("category").apply {
                        setAttribute("android:name", "android.intent.category.DEFAULT")
                    }
                    intentFilter.appendChild(action)
                    intentFilter.appendChild(category)
                    act.appendChild(intentFilter)
                    app.appendChild(act)
                }
            }
        }

        val stringsFile = get("res/values/strings.xml")
        if (stringsFile.isFile) {
            document("res/values/strings.xml").use { doc ->
                val strings = doc.getElementsByTagName("string")
                for (i in 0 until strings.length) {
                    val el = strings.item(i) as Element
                    when (el.getAttribute("name")) {
                        "pref_hall_of_fame_title" -> el.textContent = "Frame Generation"
                        "pref_hall_of_fame_summary" -> el.textContent = "MEMC-Vulkan GPU Frame Gen & Dual Profiles"
                    }
                }
            }
        }
    }
}
