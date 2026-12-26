package app.mpvfg.patches.mpvrx

import app.morphe.patcher.patch.rawResourcePatch
import app.mpvfg.patches.shared.Constants.COMPATIBILITY_MPVRX
import java.util.logging.Logger

private val OLD_VULKAN = byteArrayOf(
    0, 'l'.code.toByte(), 'i'.code.toByte(), 'b'.code.toByte(), 'v'.code.toByte(),
    'u'.code.toByte(), 'l'.code.toByte(), 'k'.code.toByte(), 'a'.code.toByte(),
    'n'.code.toByte(), '.'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 0
)

private val NEW_VULKAN = byteArrayOf(
    0, 'l'.code.toByte(), 'i'.code.toByte(), 'b'.code.toByte(), 'v'.code.toByte(),
    'k'.code.toByte(), 's'.code.toByte(), 'h'.code.toByte(), 'i'.code.toByte(),
    'm'.code.toByte(), '.'.code.toByte(), 's'.code.toByte(), 'o'.code.toByte(), 0
)

private fun replaceBytes(data: ByteArray, oldBytes: ByteArray, newBytes: ByteArray): Int {
    require(oldBytes.size == newBytes.size)
    var count = 0
    val limit = data.size - oldBytes.size
    var i = 0
    while (i <= limit) {
        var match = true
        for (j in oldBytes.indices) {
            if (data[i + j] != oldBytes[j]) {
                match = false
                break
            }
        }
        if (match) {
            System.arraycopy(newBytes, 0, data, i, newBytes.size)
            count++
            i += oldBytes.size
        } else {
            i++
        }
    }
    return count
}

val nativeVulkanLayerPatch = rawResourcePatch(
    description = "Embeds MEMC-Vulkan layer (libVkLayer_lsfg.so) and libvkshim.so (arm64-v8a) and redirects Vulkan loader references."
) {
    compatibleWith(COMPATIBILITY_MPVRX)

    execute {
        val logger = Logger.getLogger("mpvFG")

        // Morphe Patcher lazily extracts files on request; explicitly request libmpv.so
        // (and libplacebo.so if present) so they are copied into the working directory.
        val targetLibs = listOf("libmpv.so", "libplacebo.so")
        var totalPatched = 0
        var hasArm64 = false

        for (soName in targetLibs) {
            val soFile = get("lib/arm64-v8a/$soName", copy = true)
            if (!soFile.isFile) continue
            hasArm64 = true
            val data = soFile.readBytes()
            val hits = replaceBytes(data, OLD_VULKAN, NEW_VULKAN)
            if (hits > 0) {
                soFile.writeBytes(data)
                totalPatched += hits
                logger.info("Patched $soName: redirected $hits libvulkan.so reference(s) -> libvkshim.so")
            }
        }

        if (!hasArm64) {
            logger.warning("Target APK does not contain lib/arm64-v8a/libmpv.so; skipping mpvFG native Vulkan layer.")
            return@execute
        }

        val cl = object {}.javaClass.classLoader
        for (soName in listOf("libVkLayer_lsfg.so", "libvkshim.so")) {
            val resPath = "lib/arm64-v8a/$soName"
            val dstFile = get(resPath, copy = false)
            dstFile.parentFile?.mkdirs()
            val stream = cl.getResourceAsStream(resPath)
                ?: error("Missing bundled native library resource: $resPath")
            stream.use { input ->
                dstFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            logger.info("Embedded $resPath (${dstFile.length()} bytes)")
        }

        if (totalPatched == 0) {
            logger.warning("No null-terminated libvulkan.so strings found in target arm64-v8a libraries")
        }
    }
}
