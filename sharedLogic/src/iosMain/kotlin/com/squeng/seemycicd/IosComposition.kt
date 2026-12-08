package com.squeng.seemycicd

import com.squeng.seemycicd.adapters.build.GeneratedBuildInfo
import com.squeng.seemycicd.adapters.github.GitHubPipelineFeed
import com.squeng.seemycicd.adapters.platform.IosInstallSourceLookup
import com.squeng.seemycicd.adapters.platform.IosPlatformFacts
import com.squeng.seemycicd.adapters.platform.StoreEnvironmentProbe
import com.squeng.seemycicd.domain.SeeMyCicd
import com.squeng.seemycicd.presentation.PassportPresenter
import io.ktor.client.engine.darwin.Darwin
import kotlin.time.Clock

/**
 * iOS's composition root: the domain, wired to iOS's adapters. Swift calls it as
 * `IosComposition.shared.presenter(probe:)`, passing in the Swift half of the install-source
 * adapter.
 */
object IosComposition {
    fun presenter(probe: StoreEnvironmentProbe): PassportPresenter {
        val platform = IosPlatformFacts.current()
        val app = SeeMyCicd(
            platform = platform,
            provenance = GeneratedBuildInfo.provenance,
            installSources = IosInstallSourceLookup(probe),
            pipelineFeed = GitHubPipelineFeed(Darwin.create(), userAgent(platform.appVersion)),
            fallbackRepository = FALLBACK_REPOSITORY,
        )
        return PassportPresenter(app, Clock.System)
    }
}
