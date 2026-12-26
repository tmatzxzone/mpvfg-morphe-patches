package app.mpvfg.patches.mpvrx

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.PatchException
import app.morphe.patcher.patch.bytecodePatch
import app.mpvfg.patches.shared.Constants.COMPATIBILITY_MPVRX
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.StringReference
import com.android.tools.smali.dexlib2.iface.reference.TypeReference

private const val AUTO_INIT_CLASS = "Lapp/mpvfg/extension/LsfgAutoInit;"
private const val SETTINGS_CLASS = "Lapp/mpvfg/extension/FgSettingsActivity;"
private const val HALL_OF_FAME_NAME = "app.gyrolet.mpvrx.ui.preferences.HallOfFameScreen"

@Suppress("unused")
val frameGenerationPatch = bytecodePatch(
    name = "mpvFG Frame Generation",
    description = "Adds the MEMC-Vulkan frame generation engine, dual 8-bit/10-bit profiles, auto-config init, and mpvFG settings activity to mpvRx.",
    default = true
) {
    compatibleWith(COMPATIBILITY_MPVRX)

    dependsOn(
        nativeVulkanLayerPatch,
        settingsResourcePatch
    )

    extendWith("extensions/extension.mpe")

    execute {
        // 1. Hook MainActivity.onCreate(Bundle) to initialize config & store host Activity.
        MainActivityOnCreateFingerprint.method.addInstructions(
            0,
            """
                invoke-static {p0}, $AUTO_INIT_CLASS->ensureConfig(Landroid/content/Context;)V
                invoke-static {p0}, $SETTINGS_CLASS->setHost(Landroid/app/Activity;)V
            """
        )

        // 2. Locate the obfuscated HallOfFameScreen class from its @Serializable descriptor string.
        val serializerMethod = HallOfFameSerializerFingerprint.method
        val serializerInsns = serializerMethod.implementation?.instructions?.toList()
            ?: throw PatchException("HallOfFame serializer method has no implementation.")

        val nameIdx = serializerInsns.indexOfFirst { insn ->
            insn is ReferenceInstruction &&
                (insn.reference as? StringReference)?.string == HALL_OF_FAME_NAME
        }
        if (nameIdx < 0) {
            throw PatchException("Could not find string '$HALL_OF_FAME_NAME' in serializer method.")
        }

        val hallOfFameClassType = ((nameIdx - 1) downTo maxOf(0, nameIdx - 8))
            .mapNotNull { i ->
                val insn = serializerInsns[i]
                if (insn.opcode == Opcode.SGET_OBJECT && insn is ReferenceInstruction) {
                    val fieldRef = insn.reference as? FieldReference
                    if (fieldRef?.name == "INSTANCE") fieldRef.definingClass else null
                } else {
                    null
                }
            }
            .firstOrNull()
            ?: throw PatchException("Could not resolve HallOfFameScreen INSTANCE class near '$HALL_OF_FAME_NAME'.")

        val hallOfFameClass = mutableClassDefBy(hallOfFameClassType)

        // 3. Find HallOfFameScreen.Content(int, Composer) -> void.
        val contentMethod = hallOfFameClass.methods.firstOrNull { m ->
            m.returnType == "V" &&
                m.parameterTypes.size == 2 &&
                m.parameterTypes[0] == "I"
        } ?: throw PatchException(
            "Could not find Composable Content(int, Composer) method on $hallOfFameClassType."
        )

        // 4. Find the first check-cast to a java.util.List (LocalBackStack.current / NavBackStack).
        val contentInsns = contentMethod.implementation?.instructions?.toList()
            ?: throw PatchException("HallOfFameScreen.Content() has no implementation.")

        val backStackCastIndex = contentInsns.indexOfFirst { insn ->
            if (insn.opcode != Opcode.CHECK_CAST || insn !is ReferenceInstruction) return@indexOfFirst false
            val targetType = (insn.reference as? TypeReference)?.type ?: return@indexOfFirst false
            if (targetType == "Ljava/util/List;") return@indexOfFirst true
            classDefByOrNull(targetType)?.interfaces?.contains("Ljava/util/List;") == true
        }
        if (backStackCastIndex < 0) {
            throw PatchException("Could not find NavBackStack check-cast in $hallOfFameClassType.${contentMethod.name}.")
        }

        val backStackReg = (contentInsns[backStackCastIndex] as OneRegisterInstruction).registerA

        // 5. Redirect to FgSettingsActivity and pop HallOfFameScreen from the back stack.
        contentMethod.addInstructions(
            backStackCastIndex + 1,
            """
                invoke-static/range {v$backStackReg .. v$backStackReg}, $SETTINGS_CLASS->openAndPop(Ljava/util/List;)V
            """
        )
    }
}
