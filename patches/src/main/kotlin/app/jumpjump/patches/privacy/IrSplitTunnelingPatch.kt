package app.jumpjump.patches.privacy

import app.jumpjump.patches.shared.Constants.COMPATIBILITY_JUMPJUMP
import app.jumpjump.patches.shared.Constants.EXTENSION_PACKAGE
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch

private const val MAIN_ACTIVITY = "Lapp/jumpjumpvpn/jumpjumpvpn/MainActivity;"
private const val STARTUP_HELPER = "$EXTENSION_PACKAGE/StartupHelper;"

@Suppress("unused")
val irSplitTunnelingPatch = patch(
    name = "Preset Iran Split Tunneling",
    description = "Pre-populates Split Tunneling bypass mode with 21 Iranian banking, telecom, shopping, and utility apps on first launch.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_JUMPJUMP)

    extendWith("extensions/extension.mpe")

    execute {
        val maClass = mutableClassDefBy(MAIN_ACTIVITY)
        val onCreate = maClass.methods.firstOrNull {
            it.name == "onCreate" && it.parameterTypes == listOf("Landroid/os/Bundle;")
        } ?: error("MainActivity.onCreate not found")

        onCreate.addInstructions(
            0,
            "invoke-static {p0}, $STARTUP_HELPER->initIrSplitTunneling(Landroid/content/Context;)V"
        )
    }
}
