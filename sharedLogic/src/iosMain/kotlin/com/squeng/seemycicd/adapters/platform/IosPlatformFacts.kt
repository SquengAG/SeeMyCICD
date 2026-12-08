package com.squeng.seemycicd.adapters.platform

import com.squeng.seemycicd.adapters.build.GeneratedBuildInfo
import com.squeng.seemycicd.domain.PlatformFacts
import com.squeng.seemycicd.domain.ToolchainFact
import platform.Foundation.NSBundle
import platform.UIKit.UIDevice

/**
 * Reads the app's Info.plist. Besides the version and build number, Xcode writes the Xcode and
 * SDK it built with into every app's Info.plist (`DTXcode`, `DTXcodeBuild`, `DTSDKName`).
 */
class IosPlatformFacts(
    private val info: Map<Any?, *>,
    systemVersion: String,
) : PlatformFacts {

    override val appVersion: String = string("CFBundleShortVersionString") ?: "?"

    override val buildNumber: Long = string("CFBundleVersion")?.toLongOrNull() ?: 0

    override val toolchain: List<ToolchainFact> = GeneratedBuildInfo.sharedToolchain + listOfNotNull(
        string("DTXcode")?.let { version ->
            ToolchainFact("Xcode", xcodeVersionOf(version) + (string("DTXcodeBuild")?.let { " ($it)" } ?: ""))
        },
        string("DTSDKName")?.let { ToolchainFact("SDK", it) },
        ToolchainFact("Running on", "iOS $systemVersion"),
    )

    private fun string(key: String): String? = info[key] as? String

    companion object {
        fun current(): IosPlatformFacts = IosPlatformFacts(
            info = NSBundle.mainBundle.infoDictionary.orEmpty(),
            systemVersion = UIDevice.currentDevice.systemVersion,
        )
    }
}

/** `DTXcode` packs Xcode's version into digits: `2660` is 26.6 and `2601` is 26.0.1. */
internal fun xcodeVersionOf(dtXcode: String): String {
    val packed = dtXcode.toIntOrNull() ?: return dtXcode
    val major = packed / 100
    val minor = packed / 10 % 10
    val patch = packed % 10
    return if (patch == 0) "$major.$minor" else "$major.$minor.$patch"
}
