package com.squeng.seemycicd.domain

/** How the running binary got onto the device. */
enum class InstallChannel {
    /** Run from Android Studio or Xcode. */
    LOCAL_DEVELOPMENT,

    /** Installed by hand, e.g. the debug APK a CI run keeps as an artifact. */
    SIDELOADED,

    /**
     * Any of Google Play's tracks. The binary can't tell which one: promotion moves the same
     * build from internal testing to production.
     */
    GOOGLE_PLAY,
    TESTFLIGHT,
    APP_STORE,

    /** Some other store or installer, named in [InstallSource.installer]. */
    OTHER_INSTALLER,
    UNKNOWN,
}

data class InstallSource(
    val channel: InstallChannel,
    /** The installer's package name, where the platform tells. */
    val installer: String? = null,
    /** Why the platform couldn't tell, for [InstallChannel.UNKNOWN]: the error, for debugging. */
    val detail: String? = null,
)
