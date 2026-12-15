package com.squeng.seemycicd

import com.squeng.seemycicd.domain.CiProvenance
import com.squeng.seemycicd.domain.InstallChannel
import com.squeng.seemycicd.domain.InstallSource
import com.squeng.seemycicd.domain.InstallSourceLookup
import com.squeng.seemycicd.domain.PipelineFeed
import com.squeng.seemycicd.domain.PlatformFacts
import com.squeng.seemycicd.domain.RunState
import com.squeng.seemycicd.domain.ToolchainFact
import com.squeng.seemycicd.domain.WorkflowRun
import kotlin.time.Clock
import kotlin.time.Instant

val NOW: Instant = Instant.parse("2026-12-08T12:00:00Z")

object FixedClock : Clock {
    override fun now(): Instant = NOW
}

class FakePlatformFacts(
    override val appVersion: String = "1.2.3",
    override val buildNumber: Long = 1,
    override val toolchain: List<ToolchainFact> = listOf(ToolchainFact("Kotlin", "2.5.0")),
) : PlatformFacts

class FakeInstallSources(
    private val channel: InstallChannel = InstallChannel.GOOGLE_PLAY,
    private val detail: String? = null,
) : InstallSourceLookup {
    override suspend fun installSource(): InstallSource = InstallSource(channel, detail = detail)
}

class FakePipelineFeed(
    var recentRuns: List<WorkflowRun> = emptyList(),
    var latestRelease: WorkflowRun? = null,
    var failure: Exception? = null,
) : PipelineFeed {
    val requestedRepositories = mutableListOf<String>()

    override suspend fun recentRuns(repository: String, limit: Int): List<WorkflowRun> {
        requestedRepositories += repository
        failure?.let { throw it }
        return recentRuns.take(limit)
    }

    override suspend fun latestSuccessfulRun(repository: String, workflowFile: String): WorkflowRun? {
        requestedRepositories += repository
        failure?.let { throw it }
        return latestRelease?.takeIf { it.workflowFile == workflowFile }
    }
}

fun provenance(
    workflowFile: String = "test.yml",
    runId: Long = 1001,
    runNumber: Long = 42,
    runAttempt: Int = 1,
    repository: String = "SquengAG/SeeMyCICD",
) = CiProvenance(
    serverUrl = "https://github.com",
    repository = repository,
    commitSha = "0123456789abcdef0123456789abcdef01234567",
    refName = "main",
    workflowName = if (workflowFile == "release.yml") "Release" else "Test",
    workflowRef = "$repository/.github/workflows/$workflowFile@refs/heads/main",
    runId = runId,
    runNumber = runNumber,
    runAttempt = runAttempt,
    event = "push",
    job = "android",
    runnerImage = "ubuntu24 20261130.1",
)

fun run(
    id: Long = 2002,
    workflowFile: String = "release.yml",
    runNumber: Long = 12,
    state: RunState = RunState.SUCCEEDED,
    createdAt: Instant = NOW - kotlin.time.Duration.parse("3h"),
) = WorkflowRun(
    id = id,
    workflowName = if (workflowFile == "release.yml") "Release" else "Test",
    workflowFile = workflowFile,
    title = "set up continuous integration",
    runNumber = runNumber,
    runAttempt = 1,
    event = "push",
    state = state,
    branch = "main",
    commitSha = "fedcba9876543210fedcba9876543210fedcba98",
    createdAt = createdAt,
    url = "https://github.com/SquengAG/SeeMyCICD/actions/runs/$id",
)
