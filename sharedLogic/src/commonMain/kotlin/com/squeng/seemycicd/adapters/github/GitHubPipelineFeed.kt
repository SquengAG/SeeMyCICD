package com.squeng.seemycicd.adapters.github

import com.squeng.seemycicd.domain.PipelineError
import com.squeng.seemycicd.domain.PipelineFeed
import com.squeng.seemycicd.domain.PipelineUnavailable
import com.squeng.seemycicd.domain.RunState
import com.squeng.seemycicd.domain.WorkflowRun
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.HttpClientEngine
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.isSuccess
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json
import kotlin.coroutines.cancellation.CancellationException
import kotlin.time.Instant

/**
 * Reads a public repository's workflow runs from GitHub's REST API, without signing in. That
 * allows 60 requests an hour per IP address, and a refresh takes two.
 *
 * The engine is the platform's (OkHttp on Android, Darwin on iOS) or, in tests, a mock.
 */
class GitHubPipelineFeed(
    engine: HttpClientEngine,
    userAgent: String,
    private val apiUrl: String = "https://api.github.com",
) : PipelineFeed {

    private val client = HttpClient(engine) {
        expectSuccess = false
        install(ContentNegotiation) {
            json(Json { ignoreUnknownKeys = true })
        }
        install(HttpTimeout) {
            requestTimeoutMillis = 15_000
        }
        defaultRequest {
            header(HttpHeaders.Accept, "application/vnd.github+json")
            header("X-GitHub-Api-Version", API_VERSION)
            // GitHub refuses requests without a User-Agent.
            header(HttpHeaders.UserAgent, userAgent)
        }
    }

    /** Asks for more runs than [limit], so that the runs left out don't shorten the list. */
    override suspend fun recentRuns(repository: String, limit: Int): List<WorkflowRun> {
        val perPage = (limit * HEADROOM).coerceAtMost(MAX_PER_PAGE)
        return runs("$apiUrl/repos/$repository/actions/runs?per_page=$perPage") { all ->
            all.filter(WorkflowRunDto::isTitledByThisRepository).take(limit)
        }
    }

    override suspend fun latestSuccessfulRun(repository: String, workflowFile: String): WorkflowRun? =
        runs("$apiUrl/repos/$repository/actions/workflows/$workflowFile/runs?status=success&per_page=1")
            .firstOrNull()

    private suspend fun runs(
        url: String,
        select: (List<WorkflowRunDto>) -> List<WorkflowRunDto> = { it },
    ): List<WorkflowRun> {
        val response = guarded(PipelineError::Unreachable) { client.get(url) }
        when {
            // No such repository, or no such workflow yet: release.yml, for example, exists only
            // from Stage 4 of the plan on.
            response.status == HttpStatusCode.NotFound -> return emptyList()
            response.isRateLimited() ->
                throw PipelineUnavailable(PipelineError.RateLimited(response.rateLimitResetsAt()))
            !response.status.isSuccess() ->
                throw PipelineUnavailable(PipelineError.HttpFailure(response.status.value))
        }
        return guarded(PipelineError::Malformed) {
            select(response.body<WorkflowRunsResponse>().workflowRuns).map { it.toDomain() }
        }
    }

    private companion object {
        const val API_VERSION = "2022-11-28"

        /** Three times the runs asked for leaves room for a fork's pull request with a few pushes. */
        const val HEADROOM = 3

        /** GitHub's largest page. */
        const val MAX_PER_PAGE = 100
    }
}

/**
 * Whether the run's title and branch name come from this repository's own people. The app
 * shows both, so a stranger's words would reach every user's screen.
 *
 * - A pull request from a fork runs here, even before anyone approves it, but its code, title
 *   and branch come from the fork.
 * - Some events run on this repository's own code, yet take their title from whoever opened
 *   an issue, a discussion or a pull request, or commented on one. No workflow here listens
 *   to them, but a workflow added later might.
 *
 * A run that doesn't say where its code comes from is left out as well.
 */
internal fun WorkflowRunDto.isTitledByThisRepository(): Boolean =
    repository != null && headRepository?.id == repository.id && event !in EVENTS_TITLED_BY_ANYONE

private val EVENTS_TITLED_BY_ANYONE = setOf(
    "pull_request_target",
    "issues",
    "issue_comment",
    "discussion",
    "discussion_comment",
)

/** Runs [block], turning any failure but cancellation into a [PipelineUnavailable]. */
private inline fun <T> guarded(error: (String?) -> PipelineError, block: () -> T): T = try {
    block()
} catch (e: CancellationException) {
    throw e
} catch (e: PipelineUnavailable) {
    throw e
} catch (e: Exception) {
    throw PipelineUnavailable(error(e.message), e)
}

/**
 * GitHub answers 403 or 429 once the hourly allowance is used up, with no requests remaining,
 * and 429 alone for its secondary limits.
 */
private fun HttpResponse.isRateLimited(): Boolean =
    status == HttpStatusCode.TooManyRequests ||
        (status == HttpStatusCode.Forbidden && headers["x-ratelimit-remaining"] == "0")

private fun HttpResponse.rateLimitResetsAt(): Instant? =
    headers["x-ratelimit-reset"]?.toLongOrNull()?.let(Instant::fromEpochSeconds)

internal fun WorkflowRunDto.toDomain(): WorkflowRun = WorkflowRun(
    id = id,
    workflowName = name.orEmpty(),
    workflowFile = path.substringBefore('@').substringAfterLast('/'),
    title = displayTitle.orEmpty(),
    runNumber = runNumber,
    runAttempt = runAttempt,
    event = event,
    state = runStateOf(status, conclusion),
    branch = headBranch,
    commitSha = headSha,
    createdAt = Instant.parse(createdAt),
    url = htmlUrl,
)

/** https://docs.github.com/en/rest/actions/workflow-runs#list-workflow-runs-for-a-repository */
internal fun runStateOf(status: String?, conclusion: String?): RunState = when (status) {
    "completed" -> when (conclusion) {
        "success" -> RunState.SUCCEEDED
        "failure", "timed_out", "startup_failure" -> RunState.FAILED
        "cancelled" -> RunState.CANCELLED
        "skipped", "neutral" -> RunState.SKIPPED
        "action_required" -> RunState.WAITING
        else -> RunState.OTHER
    }
    "in_progress" -> RunState.RUNNING
    "queued", "waiting", "requested", "pending" -> RunState.WAITING
    else -> RunState.OTHER
}
