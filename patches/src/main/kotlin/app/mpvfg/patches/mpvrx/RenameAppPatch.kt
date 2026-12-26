package app.mpvfg.patches.mpvrx

import app.morphe.patcher.patch.resourcePatch
import app.mpvfg.patches.shared.Constants.COMPATIBILITY_MPVRX
import org.w3c.dom.Element

@Suppress("unused")
val renameAppPatch = resourcePatch(
    name = "mpvFG app name",
    description = "Renames the launcher app label from mpvRx to mpvFG.",
    default = false
) {
    compatibleWith(COMPATIBILITY_MPVRX)

    execute {
        val stringsFile = get("res/values/strings.xml")
        if (!stringsFile.isFile) return@execute
        document("res/values/strings.xml").use { doc ->
            val strings = doc.getElementsByTagName("string")
            for (i in 0 until strings.length) {
                val el = strings.item(i) as Element
                if (el.getAttribute("name") == "app_name") {
                    el.textContent = "mpvFG"
                    break
                }
            }
        }
    }
}
