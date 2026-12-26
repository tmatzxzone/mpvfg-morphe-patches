package app.mpvfg.patches.mpvrx

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.string

object MainActivityOnCreateFingerprint : Fingerprint(
    definingClass = "Lapp/gyrolet/mpvrx/MainActivity;",
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;")
)

object HallOfFameSerializerFingerprint : Fingerprint(
    filters = listOf(
        string("app.gyrolet.mpvrx.ui.preferences.HallOfFameScreen")
    )
)
