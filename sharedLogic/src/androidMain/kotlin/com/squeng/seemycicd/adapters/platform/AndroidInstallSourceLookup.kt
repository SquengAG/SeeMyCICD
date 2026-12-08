package com.squeng.seemycicd.adapters.platform

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import com.squeng.seemycicd.domain.InstallChannel
import com.squeng.seemycicd.domain.InstallSource
import com.squeng.seemycicd.domain.InstallSourceLookup

class AndroidInstallSourceLookup(
    private val context: Context,
    private val builtByCi: Boolean,
) : InstallSourceLookup {

    override suspend fun installSource(): InstallSource {
        val packageManager = context.packageManager
        val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            packageManager.getInstallSourceInfo(context.packageName).installingPackageName
        } else {
            @Suppress("DEPRECATION")
            packageManager.getInstallerPackageName(context.packageName)
        }
        val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
        return classifyAndroidInstall(installer, debuggable, builtByCi)
    }
}

/**
 * Play names itself as the installer, whichever track the build came from. Android Studio and
 * `adb install` name no installer, or the shell, so a debuggable build that CI didn't make counts as
 * local development.
 */
internal fun classifyAndroidInstall(installer: String?, debuggable: Boolean, builtByCi: Boolean): InstallSource =
    when (installer) {
        PLAY_STORE -> InstallSource(InstallChannel.GOOGLE_PLAY, installer)
        null, SHELL ->
            if (debuggable && !builtByCi) {
                InstallSource(InstallChannel.LOCAL_DEVELOPMENT, installer)
            } else {
                InstallSource(InstallChannel.SIDELOADED, installer)
            }
        in PACKAGE_INSTALLERS -> InstallSource(InstallChannel.SIDELOADED, installer)
        else -> InstallSource(InstallChannel.OTHER_INSTALLER, installer)
    }

private const val PLAY_STORE = "com.android.vending"
private const val SHELL = "com.android.shell"
private val PACKAGE_INSTALLERS = setOf("com.google.android.packageinstaller", "com.android.packageinstaller")
