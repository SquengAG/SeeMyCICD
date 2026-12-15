package com.squeng.seemycicd.adapters.platform

import com.squeng.seemycicd.domain.InstallChannel
import com.squeng.seemycicd.domain.InstallSource
import com.squeng.seemycicd.domain.InstallSourceLookup
import kotlin.coroutines.resume
import kotlin.coroutines.suspendCoroutine

/**
 * Implemented in Swift, by iosApp/iosApp/AppTransactionProbe.swift. StoreKit 2's AppTransaction,
 * which tells TestFlight from the App Store, has no Objective-C API, so Kotlin can't call it. The
 * adapter is therefore half Kotlin, half Swift.
 */
interface StoreEnvironmentProbe {
    /**
     * Calls [completion] once, on the main thread, with the channel and, if StoreKit couldn't
     * tell, why.
     */
    fun probe(completion: (InstallChannel, String?) -> Unit)
}

class IosInstallSourceLookup(private val probe: StoreEnvironmentProbe) : InstallSourceLookup {
    override suspend fun installSource(): InstallSource = suspendCoroutine { continuation ->
        probe.probe { channel, detail -> continuation.resume(InstallSource(channel, detail = detail)) }
    }
}
