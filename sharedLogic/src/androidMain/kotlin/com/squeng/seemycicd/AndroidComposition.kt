package com.squeng.seemycicd

import android.content.Context
import com.squeng.seemycicd.adapters.build.GeneratedBuildInfo
import com.squeng.seemycicd.adapters.github.GitHubPipelineFeed
import com.squeng.seemycicd.adapters.platform.AndroidInstallSourceLookup
import com.squeng.seemycicd.adapters.platform.AndroidPlatformFacts
import com.squeng.seemycicd.domain.SeeMyCicd
import com.squeng.seemycicd.presentation.PassportPresenter
import io.ktor.client.engine.okhttp.OkHttp
import kotlin.time.Clock

/** Android's composition root: the domain, wired to Android's adapters. */
object AndroidComposition {
    fun presenter(context: Context): PassportPresenter {
        val applicationContext = context.applicationContext
        val provenance = GeneratedBuildInfo.provenance
        val platform = AndroidPlatformFacts(applicationContext)
        val app = SeeMyCicd(
            platform = platform,
            provenance = provenance,
            installSources = AndroidInstallSourceLookup(applicationContext, builtByCi = provenance != null),
            pipelineFeed = GitHubPipelineFeed(OkHttp.create(), userAgent(platform.appVersion)),
            fallbackRepository = FALLBACK_REPOSITORY,
        )
        return PassportPresenter(app, Clock.System)
    }
}
