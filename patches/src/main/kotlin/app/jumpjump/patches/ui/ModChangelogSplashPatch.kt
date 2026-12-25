package app.jumpjump.patches.ui

import app.jumpjump.patches.shared.Constants.COMPATIBILITY_JUMPJUMP
import app.jumpjump.patches.shared.Constants.EXTENSION_PACKAGE
import app.jumpjump.patches.shared.stringRefValue
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val MAIN_ACTIVITY = "Lapp/jumpjumpvpn/jumpjumpvpn/MainActivity;"
private const val XVPN_PLUGIN = "Lapp/jumpjumpvpn/jumpjumpvpn/xvpn_core/XvpnCorePlugin;"
private const val SPLASH_HELPER = "$EXTENSION_PACKAGE/ModChangelogSplash;"
private const val STARTUP_HUD = "$EXTENSION_PACKAGE/StartupProgressHud;"

@Suppress("unused")
val modChangelogSplashPatch = patch(
    name = "Mod info, changelog & updates",
    description = "Shows a redesigned Bento Mod Info sheet on launch, adds a live startup stage HUD while the engine boots, a Home-only MOD pill, dynamic launcher shortcuts, and a GitHub Releases update checker that opens Morphe Manager.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_JUMPJUMP)

    extendWith("extensions/extension.mpe")

    execute {
        val maClass = mutableClassDefBy(MAIN_ACTIVITY)
        val onCreate = maClass.methods.firstOrNull {
            it.name == "onCreate" && it.parameterTypes == listOf("Landroid/os/Bundle;")
        } ?: error("MainActivity.onCreate not found")

        val impl = onCreate.implementation ?: error("MainActivity.onCreate has no implementation")
        val insns = impl.instructions.toList()
        val superIdx = insns.indexOfFirst {
            val mr = (it as? ReferenceInstruction)?.reference as? MethodReference
            it.opcode == Opcode.INVOKE_SUPER && mr?.name == "onCreate"
        }
        check(superIdx >= 0) { "super.onCreate not found in MainActivity.onCreate" }

        // Insert right after super.onCreate so no early branch skips startup HUD or changelog sheet.
        onCreate.addInstructions(
            superIdx + 1,
            """
                invoke-static {p0}, $STARTUP_HUD->attach(Landroid/app/Activity;)V
                invoke-static {p0}, $SPLASH_HELPER->showIfNeeded(Landroid/app/Activity;)V
            """
        )

        // Handle "Mod Info" dynamic shortcut when MainActivity is already running.
        val onNewIntent = maClass.methods.firstOrNull {
            it.name == "onNewIntent" && it.parameterTypes == listOf("Landroid/content/Intent;")
        }
        if (onNewIntent != null) {
            onNewIntent.addInstructions(
                0,
                "invoke-static {p0, p1}, $SPLASH_HELPER->handleNewIntent(Landroid/app/Activity;Landroid/content/Intent;)V"
            )
        }

        // Surface real Go core startup milestones in StartupProgressHud (zero-register static hooks).
        val pluginClass = mutableClassDefBy(XVPN_PLUGIN)
        var hookedProbeStart = false
        var hookedProbeDone = false
        for (method in pluginClass.methods) {
            val mImpl = method.implementation ?: continue
            val mInsns = mImpl.instructions.toList()

            if (!hookedProbeStart) {
                val strIdx = mInsns.indexOfFirst { it.stringRefValue() == "apiConfigLoaderStart" }
                if (strIdx >= 0) {
                    val sgetIdx = (strIdx + 1..minOf(strIdx + 8, mInsns.lastIndex)).firstOrNull {
                        val fr = (mInsns[it] as? ReferenceInstruction)?.reference as? FieldReference
                        mInsns[it].opcode == Opcode.SGET_OBJECT &&
                            fr?.definingClass == "Lapp/jumpjumpvpn/jumpjumpvpn/vpn/util/f;"
                    }
                    if (sgetIdx != null) {
                        method.addInstructions(sgetIdx, "invoke-static {}, $STARTUP_HUD->onApiProbeStart()V")
                        hookedProbeStart = true
                    }
                }
            }

            if (!hookedProbeDone) {
                val resIdx = mInsns.indexOfFirst {
                    val fr = (it as? ReferenceInstruction)?.reference as? FieldReference
                    it.opcode == Opcode.SGET_OBJECT && fr?.name == "APICONFIGLOADERRESULT"
                }
                if (resIdx >= 0) {
                    method.addInstructions(resIdx, "invoke-static {}, $STARTUP_HUD->onApiProbeDone()V")
                    hookedProbeDone = true
                }
            }
        }
        check(hookedProbeStart && hookedProbeDone) {
            "Failed to hook XvpnCorePlugin startup milestones: start=$hookedProbeStart done=$hookedProbeDone"
        }
    }
}
