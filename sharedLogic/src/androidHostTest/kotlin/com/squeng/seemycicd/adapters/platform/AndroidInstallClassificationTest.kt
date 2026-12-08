package com.squeng.seemycicd.adapters.platform

import com.squeng.seemycicd.domain.InstallChannel
import kotlin.test.Test
import kotlin.test.assertEquals

class AndroidInstallClassificationTest {

    private fun channel(installer: String?, debuggable: Boolean = false, builtByCi: Boolean = true) =
        classifyAndroidInstall(installer, debuggable, builtByCi).channel

    @Test
    fun playNamesItselfWhicheverTrackTheBuildCameFrom() {
        assertEquals(InstallChannel.GOOGLE_PLAY, channel("com.android.vending"))
    }

    @Test
    fun aDebugBuildFromTheIdeIsLocalDevelopment() {
        assertEquals(InstallChannel.LOCAL_DEVELOPMENT, channel(null, debuggable = true, builtByCi = false))
        assertEquals(InstallChannel.LOCAL_DEVELOPMENT, channel("com.android.shell", debuggable = true, builtByCi = false))
    }

    @Test
    fun ciDebugApkInstalledWithAdbIsSideloaded() {
        assertEquals(InstallChannel.SIDELOADED, channel(null, debuggable = true, builtByCi = true))
    }

    @Test
    fun anApkOpenedOnTheDeviceIsSideloaded() {
        assertEquals(InstallChannel.SIDELOADED, channel("com.google.android.packageinstaller"))
    }

    @Test
    fun anyOtherInstallerIsNamed() {
        val source = classifyAndroidInstall("com.example.store", debuggable = false, builtByCi = true)
        assertEquals(InstallChannel.OTHER_INSTALLER, source.channel)
        assertEquals("com.example.store", source.installer)
    }
}
