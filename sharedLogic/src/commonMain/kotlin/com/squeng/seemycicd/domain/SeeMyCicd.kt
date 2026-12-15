package com.squeng.seemycicd.domain

import kotlin.coroutines.cancellation.CancellationException

/** The driving port: everything the app can tell about itself. */
class SeeMyCicd(
    private val platform: PlatformFacts,
    /** `null` for a local build. */
    private val provenance: CiProvenance?,
    private val installSources: InstallSourceLookup,
    private val pipelineFeed: PipelineFeed,
    /** The repository to ask about a local build, which carries no repository of its own. */
    private val fallbackRepository: String,
) {
    /** The repository whose pipeline produced this binary, so that a fork's build shows the fork. */
    val repository: String get() = provenance?.repository ?: fallbackRepository

    fun passport(): BuildPassport = BuildPassport(
        appVersion = platform.appVersion,
        buildNumber = platform.buildNumber,
        provenance = provenance,
        toolchain = platform.toolchain,
    )

    suspend fun installSource(): InstallSource = try {
        installSources.installSource()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        InstallSource(InstallChannel.UNKNOWN, detail = e.message)
    }

    /** Never throws, apart from cancellation: the UIs, one of them in Swift, get a state to show. */
    suspend fun pipeline(): PipelineOverview = try {
        val recentRuns = pipelineFeed.recentRuns(repository, RECENT_RUNS)
        val latestRelease = pipelineFeed.latestSuccessfulRun(repository, BuildPassport.RELEASE_WORKFLOW_FILE)
        PipelineOverview.Available(
            recentRuns = recentRuns,
            ownRunId = provenance?.runId,
            update = updateStatus(passport(), latestRelease),
        )
    } catch (e: PipelineUnavailable) {
        PipelineOverview.Unavailable(e.reason)
    }

    companion object {
        const val RECENT_RUNS = 10
    }
}

fun updateStatus(passport: BuildPassport, latestRelease: WorkflowRun?): UpdateStatus = when {
    latestRelease == null -> UpdateStatus.NoReleaseYet
    !passport.isReleaseBuild -> UpdateStatus.NotAReleaseBuild(latestRelease)
    latestRelease.runNumber > passport.buildNumber -> UpdateStatus.NewerBuildUploaded(latestRelease)
    else -> UpdateStatus.UpToDate
}
