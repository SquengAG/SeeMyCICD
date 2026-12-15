package com.squeng.seemycicd.presentation

import com.squeng.seemycicd.FakeInstallSources
import com.squeng.seemycicd.FakePipelineFeed
import com.squeng.seemycicd.FakePlatformFacts
import com.squeng.seemycicd.FixedClock
import com.squeng.seemycicd.NOW
import com.squeng.seemycicd.domain.CiProvenance
import com.squeng.seemycicd.domain.InstallChannel
import com.squeng.seemycicd.domain.PipelineError
import com.squeng.seemycicd.domain.PipelineUnavailable
import com.squeng.seemycicd.domain.SeeMyCicd
import com.squeng.seemycicd.provenance
import com.squeng.seemycicd.run
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class PassportPresenterTest {

    private fun presenter(
        provenance: CiProvenance? = null,
        buildNumber: Long = 1,
        feed: FakePipelineFeed = FakePipelineFeed(),
        channel: InstallChannel = InstallChannel.GOOGLE_PLAY,
        installDetail: String? = null,
    ) = PassportPresenter(
        SeeMyCicd(
            platform = FakePlatformFacts(buildNumber = buildNumber),
            provenance = provenance,
            installSources = FakeInstallSources(channel, installDetail),
            pipelineFeed = feed,
            fallbackRepository = "SquengAG/SeeMyCICD",
        ),
        FixedClock,
    )

    @Test
    fun aLocalBuildSaysSo() {
        val section = presenter(provenance = null).thisBuild()
        assertEquals(PassportRow("Version", "1.2.3 (build 1)"), section.rows.first())
        assertEquals(PassportRow("Built by", "a development machine, not CI"), section.rows[1])
        assertTrue(section.note!!.startsWith("A local build."))
    }

    @Test
    fun aCiBuildLinksToItsCommitAndRun() {
        val rows = presenter(provenance(runAttempt = 2)).thisBuild().rows
        assertEquals(
            PassportRow(
                label = "Commit",
                value = "0123456",
                detail = "main",
                link = "https://github.com/SquengAG/SeeMyCICD/commit/0123456789abcdef0123456789abcdef01234567",
            ),
            rows[1],
        )
        assertEquals(
            PassportRow(
                label = "Run",
                value = "Test #42, attempt 2",
                detail = "job android, on push",
                link = "https://github.com/SquengAG/SeeMyCICD/actions/runs/1001/attempts/2",
            ),
            rows[2],
        )
        assertEquals(PassportRow("Runner image", "ubuntu24 20261130.1"), rows[3])
        assertEquals(PassportRow("Kotlin", "2.5.0"), rows[4])
    }

    @Test
    fun aReleaseBuildExplainsItsBuildNumber() {
        val section = presenter(provenance("release.yml", runNumber = 12), buildNumber = 12).thisBuild()
        assertTrue(section.note!!.startsWith("A release build"))
    }

    @Test
    fun googlePlayCantTellItsTrack() = runTest {
        val section = presenter(channel = InstallChannel.GOOGLE_PLAY).howItGotHere()
        assertEquals(PassportRow("Installed from", "Google Play"), section.rows.single())
        assertTrue(section.note!!.contains("can't tell"))
    }

    @Test
    fun anUnknownInstallSourceSaysWhy() = runTest {
        val section = presenter(
            channel = InstallChannel.UNKNOWN,
            installDetail = "StoreKit: SKInternalErrorDomain 13",
        ).howItGotHere()
        assertEquals(PassportRow("Installed from", "Unknown"), section.rows.single())
        assertEquals("The system couldn't tell. (StoreKit: SKInternalErrorDomain 13)", section.note)
    }

    @Test
    fun theRunThatBuiltThisBinaryIsHighlighted() = runTest {
        val feed = FakePipelineFeed(recentRuns = listOf(run(id = 1001, workflowFile = "test.yml", runNumber = 42), run(id = 999)))
        val rows = presenter(provenance(runId = 1001), feed = feed).livePipeline().rows

        val own = rows.single { it.highlighted }
        assertEquals("Test #42 (this build)", own.label)
        assertEquals("succeeded", own.value)
        assertEquals("set up continuous integration · push on main · 3 h ago", own.detail)
        assertEquals("https://github.com/SquengAG/SeeMyCICD/actions/runs/1001", own.link)
    }

    @Test
    fun aNewerReleaseIsHighlighted() = runTest {
        val feed = FakePipelineFeed(latestRelease = run(runNumber = 13))
        val update = presenter(provenance("release.yml", runNumber = 12), buildNumber = 12, feed = feed)
            .livePipeline().rows.first()

        assertEquals("Build 13 uploaded 3 h ago", update.value)
        assertTrue(update.highlighted)
    }

    @Test
    fun theRepositoryLinksToItsActions() = runTest {
        val repository = presenter().livePipeline().rows.single { it.label == "Repository" }
        assertEquals("SquengAG/SeeMyCICD", repository.value)
        assertEquals("https://github.com/SquengAG/SeeMyCICD/actions", repository.link)
    }

    @Test
    fun aRateLimitSaysWhenItEnds() = runTest {
        val feed = FakePipelineFeed(failure = PipelineUnavailable(PipelineError.RateLimited(NOW + 12.minutes)))
        val section = presenter(feed = feed).livePipeline()
        assertEquals(
            "GitHub allows 60 requests an hour without signing in, and they are used up until 12 min from now.",
            assertNotNull(section.note),
        )
    }

    @Test
    fun anUnreachableGitHubShowsTheTechnicalReason() = runTest {
        // A network that intercepts HTTPS, as a captive portal does, answers with the wrong certificate.
        val feed = FakePipelineFeed(
            failure = PipelineUnavailable(PipelineError.Unreachable("Hostname api.github.com not verified")),
        )
        assertEquals(
            "GitHub can't be reached. Is the device offline? (Hostname api.github.com not verified)",
            presenter(feed = feed).livePipeline().note,
        )
    }

    @Test
    fun agesAreRough() {
        assertEquals("just now", ago(30.seconds))
        assertEquals("1 min ago", ago(1.minutes))
        assertEquals("59 min ago", ago(59.minutes))
        assertEquals("2 h ago", ago(150.minutes))
        assertEquals("3 d ago", ago((3 * 24 * 60 + 5).minutes))
    }
}
