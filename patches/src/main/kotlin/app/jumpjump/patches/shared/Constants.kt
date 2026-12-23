package app.jumpjump.patches.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility

object Constants {
    const val PACKAGE_NAME = "app.jumpjumpvpn.jumpjumpvpn"
    const val EXTENSION_PACKAGE = "Lapp/jumpjump/extension"

    val COMPATIBILITY_JUMPJUMP = Compatibility(
        name = "JumpJump VPN",
        packageName = PACKAGE_NAME,
        apkFileType = ApkFileType.APK,
        appIconColor = 0x2563EB,
        targets = listOf(
            AppTarget(version = "3.6.5"),
        )
    )

    val COMPATIBILITY_JUMPJUMP_365 = Compatibility(
        name = "JumpJump VPN",
        packageName = PACKAGE_NAME,
        apkFileType = ApkFileType.APK,
        appIconColor = 0x2563EB,
        targets = listOf(
            AppTarget(
                version = "3.6.5",
                description = "Exact native offsets verified for JumpJump VPN 3.6.5 (arm64-v8a)."
            ),
        )
    )
}
