package app.mpvfg.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object Constants {
    val COMPATIBILITY_MPVRX = Compatibility(
        name = "mpvRx",
        packageName = "app.gyrolet.mpvrx",
        apkFileType = ApkFileType.APK,
        appIconColor = 0x7C6CFF,
        targets = listOf(
            AppTarget(
                version = "3.4.0"
            ),
            AppTarget(
                version = null,
                isExperimental = true
            )
        )
    )
}
