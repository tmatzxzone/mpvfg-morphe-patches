package app.mpvfg.patches.mpvrx

import app.morphe.patcher.patch.rawResourcePatch
import app.mpvfg.patches.shared.Constants.COMPATIBILITY_MPVRX
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.logging.Logger

private fun elfVaddrToFileOffset(data: ByteArray, vaddr: Long): Int? {
    if (data.size < 64) return null
    if (data[0] != 0x7f.toByte() || data[1] != 'E'.code.toByte() ||
        data[2] != 'L'.code.toByte() || data[3] != 'F'.code.toByte()
    ) return null
    val buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
    val phoff = buf.getLong(32)
    val phentsize = buf.getShort(54).toInt() and 0xFFFF
    val phnum = buf.getShort(56).toInt() and 0xFFFF
    for (i in 0 until phnum) {
        val base = (phoff + i * phentsize).toInt()
        if (base + 56 > data.size) break
        val pType = buf.getInt(base)
        if (pType != 1) continue // PT_LOAD
        val pOff = buf.getLong(base + 8)
        val pVaddr = buf.getLong(base + 16)
        val pFilesz = buf.getLong(base + 32)
        if (vaddr in pVaddr until (pVaddr + pFilesz)) {
            return (pOff + (vaddr - pVaddr)).toInt()
        }
    }
    return null
}

@Suppress("unused")
val p010FixPatch = rawResourcePatch(
    name = "mpvFG 10-bit P010 hardware decode fix",
    description = "Fixes the swapped COLOR_FormatYUVP010 (0x36) / AV_PIX_FMT_P010LE (0x9e) mapping in libavcodec.so when matching the known mpvRx FFmpeg build.",
    default = true
) {
    compatibleWith(COMPATIBILITY_MPVRX)

    execute {
        val logger = Logger.getLogger("mpvFG")
        val soFile = get("lib/arm64-v8a/libavcodec.so")
        if (!soFile.isFile) {
            logger.warning("lib/arm64-v8a/libavcodec.so not found; skipping P010 fix.")
            return@execute
        }
        val data = soFile.readBytes()
        val buf = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN)
        var changed = false

        val offTab = elfVaddrToFileOffset(data, 0x174278L)
        if (offTab != null && offTab + 8 <= data.size &&
            buf.getInt(offTab) == 0x9e && buf.getInt(offTab + 4) == 0x36
        ) {
            buf.putInt(offTab, 0x36)
            buf.putInt(offTab + 4, 0x9e)
            changed = true
        }

        val offCmp = elfVaddrToFileOffset(data, 0x7e82d8L)
        if (offCmp != null && offCmp + 4 <= data.size &&
            buf.getInt(offCmp) == 0x71027abf
        ) {
            buf.putInt(offCmp, 0x7100dabf)
            changed = true
        }

        if (changed) {
            soFile.writeBytes(data)
            logger.info("Applied P010 hardware decode fix to libavcodec.so")
        } else {
            logger.warning("libavcodec.so does not match the expected P010 offset signatures (different FFmpeg build); skipped safely.")
        }
    }
}
