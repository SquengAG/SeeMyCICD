package com.squeng.seemycicd.adapters.platform

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.os.Build
import com.squeng.seemycicd.adapters.build.GeneratedBuildInfo
import com.squeng.seemycicd.domain.PlatformFacts
import com.squeng.seemycicd.domain.ToolchainFact

class AndroidPlatformFacts(context: Context) : PlatformFacts {
    private val packageInfo: PackageInfo = context.packageManager.packageInfo(context.packageName)

    override val appVersion: String = packageInfo.versionName ?: "?"

    override val buildNumber: Long =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode
        } else {
            @Suppress("DEPRECATION")
            packageInfo.versionCode.toLong()
        }

    override val toolchain: List<ToolchainFact> = GeneratedBuildInfo.sharedToolchain + listOf(
        ToolchainFact("Android Gradle plugin", GeneratedBuildInfo.ANDROID_GRADLE_PLUGIN_VERSION),
        ToolchainFact("Target SDK", "API ${context.applicationInfo.targetSdkVersion}"),
        ToolchainFact("Running on", "Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"),
    )
}

private fun PackageManager.packageInfo(packageName: String): PackageInfo =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        getPackageInfo(packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        getPackageInfo(packageName, 0)
    }
