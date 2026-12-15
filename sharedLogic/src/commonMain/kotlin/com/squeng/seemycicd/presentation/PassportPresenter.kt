package com.squeng.seemycicd.presentation

import com.squeng.seemycicd.domain.InstallChannel
import com.squeng.seemycicd.domain.InstallSource
import com.squeng.seemycicd.domain.PipelineError
import com.squeng.seemycicd.domain.PipelineOverview
import com.squeng.seemycicd.domain.RunState
import com.squeng.seemycicd.domain.SeeMyCicd
import com.squeng.seemycicd.domain.UpdateStatus
import com.squeng.seemycicd.domain.WorkflowRun
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Instant

/** A titled group of rows, which both UIs lay out in their own way. */
data class PassportSection(
    val title: String,
    val rows: List<PassportRow>,
    val note: String? = null,
)

data class PassportRow(
    val label: String,
    val value: String,
    val detail: String? = null,
    /** A web page to open when the row is tapped. */
    val link: String? = null,
    val highlighted: Boolean = false,
)

/**
 * Turns what [SeeMyCicd] knows into text, once for both platforms. The Compose and SwiftUI code
 * only lay it out. The functions that suspend never throw, apart from cancellation.
 */
class PassportPresenter(
    private val app: SeeMyCicd,
    private val clock: Clock,
) {
    fun thisBuild(): PassportSection {
        val passport = app.passport()
        val provenance = passport.provenance
        val rows = buildList {
            add(PassportRow("Version", "${passport.appVersion} (build ${passport.buildNumber})"))
            if (provenance == null) {
                add(PassportRow("Built by", "a development machine, not CI"))
            } else {
                add(
                    PassportRow(
                        label = "Commit",
                        value = provenance.shortSha,
                        detail = provenance.refName.ifEmpty { null },
                        link = provenance.commitUrl,
                    ),
                )
                val attempt = if (provenance.runAttempt > 1) ", attempt ${provenance.runAttempt}" else ""
                add(
                    PassportRow(
                        label = "Run",
                        value = "${provenance.workflowName} #${provenance.runNumber}$attempt",
                        detail = listOf(
                            provenance.job.ifEmpty { null }?.let { "job $it" },
                            provenance.event.ifEmpty { null }?.let { "on $it" },
                        ).filterNotNull().joinToString(", ").ifEmpty { null },
                        link = provenance.runUrl,
                    ),
                )
                provenance.runnerImage?.let { add(PassportRow("Runner image", it)) }
            }
            passport.toolchain.forEach { add(PassportRow(it.tool, it.version)) }
        }
        val note = when {
            provenance == null ->
                "A local build. Builds made by CI show their commit, workflow run and runner here."
            passport.isReleaseBuild ->
                "A release build: its build number is the number of the release.yml run that built it, " +
                    "on Android and on iOS alike."
            else -> null
        }
        return PassportSection("This build", rows, note)
    }

    suspend fun howItGotHere(): PassportSection {
        val source = app.installSource()
        return PassportSection(
            title = "How it got here",
            rows = listOf(PassportRow("Installed from", channelName(source))),
            note = channelNote(source),
        )
    }

    suspend fun livePipeline(): PassportSection {
        val repositoryRow = PassportRow(
            label = "Repository",
            value = app.repository,
            link = "https://github.com/${app.repository}/actions",
        )
        return when (val overview = app.pipeline()) {
            is PipelineOverview.Available -> PassportSection(
                title = "Live pipeline",
                rows = listOf(updateRow(overview.update), repositoryRow) +
                    overview.recentRuns.map { runRow(it, isOwnRun = it.id == overview.ownRunId) },
                note = "The newest runs, read from GitHub without signing in.",
            )
            is PipelineOverview.Unavailable -> PassportSection(
                title = "Live pipeline",
                rows = listOf(repositoryRow),
                note = errorText(overview.reason),
            )
        }
    }

    private fun updateRow(update: UpdateStatus): PassportRow = when (update) {
        UpdateStatus.NoReleaseYet -> PassportRow(
            label = "Updates",
            value = "No release yet",
            detail = "release.yml has not succeeded so far.",
        )
        is UpdateStatus.NotAReleaseBuild -> PassportRow(
            label = "Updates",
            value = "Newest release: build ${update.latestRelease.runNumber}",
            detail = "Uploaded ${ago(update.latestRelease.createdAt)}. This binary isn't a release build.",
            link = update.latestRelease.url,
        )
        UpdateStatus.UpToDate -> PassportRow(
            label = "Updates",
            value = "Up to date",
            detail = "No release run is newer than this build.",
        )
        is UpdateStatus.NewerBuildUploaded -> PassportRow(
            label = "Updates",
            value = "Build ${update.latestRelease.runNumber} uploaded ${ago(update.latestRelease.createdAt)}",
            detail = "Testers get it first. Promotion decides when it reaches this device's track.",
            link = update.latestRelease.url,
            highlighted = true,
        )
    }

    private fun runRow(run: WorkflowRun, isOwnRun: Boolean): PassportRow = PassportRow(
        label = "${run.workflowName} #${run.runNumber}" + if (isOwnRun) " (this build)" else "",
        value = stateText(run.state),
        detail = listOfNotNull(
            run.title.ifEmpty { null },
            run.event + (run.branch?.let { " on $it" } ?: ""),
            ago(run.createdAt),
        ).joinToString(" · "),
        link = run.url,
        highlighted = isOwnRun,
    )

    private fun errorText(error: PipelineError): String = when (error) {
        is PipelineError.RateLimited ->
            "GitHub allows 60 requests an hour without signing in, and they are used up" +
                (error.resetsAt?.let { " until ${inFuture(it)}" } ?: "") + "."
        is PipelineError.HttpFailure -> "GitHub answered with HTTP status ${error.status}."
        is PipelineError.Unreachable -> "GitHub can't be reached. Is the device offline?" + technical(error.detail)
        is PipelineError.Malformed -> "GitHub's answer couldn't be read." + technical(error.detail)
    }

    private fun ago(then: Instant): String = ago(clock.now() - then)

    private fun inFuture(then: Instant): String {
        val duration = then - clock.now()
        return if (duration < 1.minutes) "a minute from now" else "${roughly(duration)} from now"
    }
}

internal fun ago(duration: Duration): String =
    if (duration < 1.minutes) "just now" else "${roughly(duration)} ago"

internal fun roughly(duration: Duration): String = when {
    duration < 1.hours -> "${duration.inWholeMinutes.coerceAtLeast(1)} min"
    duration < 1.days -> "${duration.inWholeHours} h"
    else -> "${duration.inWholeDays} d"
}

internal fun stateText(state: RunState): String = when (state) {
    RunState.WAITING -> "waiting"
    RunState.RUNNING -> "running"
    RunState.SUCCEEDED -> "succeeded"
    RunState.FAILED -> "failed"
    RunState.CANCELLED -> "cancelled"
    RunState.SKIPPED -> "skipped"
    RunState.OTHER -> "unknown"
}

internal fun channelName(source: InstallSource): String = when (source.channel) {
    InstallChannel.LOCAL_DEVELOPMENT -> "A development machine"
    InstallChannel.SIDELOADED -> "A file, installed by hand"
    InstallChannel.GOOGLE_PLAY -> "Google Play"
    InstallChannel.TESTFLIGHT -> "TestFlight"
    InstallChannel.APP_STORE -> "The App Store"
    InstallChannel.OTHER_INSTALLER -> source.installer ?: "Another installer"
    InstallChannel.UNKNOWN -> "Unknown"
}

internal fun channelNote(source: InstallSource): String? = when (source.channel) {
    InstallChannel.LOCAL_DEVELOPMENT -> "Run straight from Android Studio or Xcode."
    InstallChannel.SIDELOADED ->
        "For example the debug APK that every run of test.yml keeps as an artifact."
    InstallChannel.GOOGLE_PLAY ->
        "Internal testing or production: the binary can't tell, because promotion moves the very " +
            "same build from one track to the next."
    InstallChannel.TESTFLIGHT ->
        "Promoting it to the App Store means submitting this very build to App Review."
    InstallChannel.APP_STORE -> "This very build went through TestFlight and App Review first."
    InstallChannel.OTHER_INSTALLER -> null
    InstallChannel.UNKNOWN -> "The system couldn't tell." + technical(source.detail)
}

/** An error's message, for whoever is debugging. */
internal fun technical(detail: String?): String =
    detail?.takeIf { it.isNotBlank() }?.let { " (${it.take(200)})" } ?: ""
