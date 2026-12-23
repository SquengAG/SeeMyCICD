# SeeMyCICD

[![Test](https://github.com/SquengAG/SeeMyCICD/actions/workflows/test.yml/badge.svg)](https://github.com/SquengAG/SeeMyCICD/actions/workflows/test.yml)
[![CodeQL](https://github.com/SquengAG/SeeMyCICD/actions/workflows/codeql.yml/badge.svg)](https://github.com/SquengAG/SeeMyCICD/actions/workflows/codeql.yml)
[![OpenSSF Scorecard](https://api.scorecard.dev/projects/github.com/SquengAG/SeeMyCICD/badge)](https://scorecard.dev/viewer/?uri=github.com/SquengAG/SeeMyCICD)

A Kotlin Multiplatform app for Android and iOS that exists to demonstrate, and to teach,
**CI/CD for Kotlin Multiplatform apps**: from this GitHub repository to Google Play and the
App Store. It is published free of charge, in Switzerland only.

The app itself is a *build passport*. It shows:

- **This build:** which commit, which workflow run, which runner image and which toolchain
  produced the very binary it runs from
- **How it got here:** a development machine, a file installed by hand, Google Play, TestFlight
  or the App Store (StoreKit doesn't recognise TestFlight yet: see
  [Known limits](docs/code.md#known-limits))
- **Live pipeline:** the repository's newest workflow runs, read from GitHub's API, with the run
  that built this binary highlighted, and whether a newer release build has been uploaded
- **Open-source licenses:** the third-party libraries in the binary, each with its licence,
  listed by the build itself

Every stage of the pipeline changes what it shows.

## Project layout

Logic is shared, UI is native on each platform (this is not a Compose Multiplatform app):

- [`sharedLogic`](./sharedLogic/src) is the Kotlin Multiplatform code shared by both apps. It
  compiles for the JVM (Android) and to the static `SharedLogic` framework (iOS).
- [`sharedUI`](./sharedUI/src) is the Android app's Compose UI.
- [`androidApp`](./androidApp) is the Android entry point.
- [`iosApp`](./iosApp) is the SwiftUI app. Its *Compile Kotlin Framework* build phase runs
  `./gradlew :sharedLogic:embedAndSignAppleFrameworkForXcode`, so Xcode builds the Kotlin
  framework itself.
- [`aboutlibraries`](./aboutlibraries/licenses) holds the texts of the licences the apps'
  third-party libraries are under.

## The pipeline

Build once, then promote the same binary. Everything that needs no Apple tooling runs on Linux;
a single macOS lane does the rest.

```mermaid
flowchart TD
    repo["GitHub repository<br/>push · pull request · weekly · tag v*"]
    repo --> linux["Linux runner<br/>shared tests on the JVM, lint, AAB"]
    repo --> mac["macOS runner<br/>shared tests on Kotlin/Native, Xcode, IPA"]
    linux -- "tag v*: upload via API" --> play["Play internal track"]
    mac -- "tag v*: upload via API" --> tf["TestFlight internal testers"]
    play -- "promote the same build,<br/>after approval" --> prod["Play production<br/>staged rollout"]
    tf -- "submit the same build,<br/>after approval" --> store["App Store<br/>App Review, phased release"]
```

| Stage | Where | Status |
|---|---|---|
| Continuous integration: [`test.yml`](.github/workflows/test.yml) | every push, pull request to `main`, Mondays | ✅ |
| Code scanning: [`codeql.yml`](.github/workflows/codeql.yml), GitHub Actions and Swift | push and pull request to `main`, Mondays | ✅ |
| Dependency updates: [`dependabot.yml`](.github/dependabot.yml), actions and Gradle | weekly, after a 7-day cooldown | ✅ |
| Dependency graph: [`dependency-submission.yml`](.github/workflows/dependency-submission.yml), so Dependabot alerts cover Gradle | push to `main` | ✅ |
| Supply-chain rating: [`scorecard.yml`](.github/workflows/scorecard.yml), OpenSSF Scorecard | push to `main`, Mondays | ✅ |
| The build passport app (see [Architecture](#architecture)) | | ✅ |
| Release to Play's internal track and TestFlight: [`release.yml`](.github/workflows/release.yml) | tag `v*` | ✅ |
| Promotion to Play's production track: [`promote.yml`](.github/workflows/promote.yml) | by hand, from a release's tag, behind an approval | built; 1.0.7, the first production release, went through Play Console |
| Submission to the App Store | by hand, in App Store Connect | ✅ 1.0.7, the first, approved on 23 December 2026 |

The planned stages, and what has to be set up by hand for them, are in [TODO.md](TODO.md).

### Continuous integration

[`test.yml`](.github/workflows/test.yml) has three jobs:

- **Android (Linux):** the shared code's tests on the JVM (`commonTest` runs as part of the
  host tests), Android lint, and a debug APK kept as a workflow artifact for seven days.
- **iOS (macOS):** the shared code's tests as Kotlin/Native on the iOS Simulator, then the Xcode
  app built for the Simulator, which needs no signing. The runner image (`macos-26`) and the
  Xcode version are both pinned, so an upgrade is a commit rather than a surprise.
- **Workflow linter:** [zizmor](https://docs.zizmor.sh) checks the workflows themselves.

Supply-chain basics, in every workflow:

- every action is pinned to a commit SHA, with the tag in a comment for Dependabot
- the `GITHUB_TOKEN` is read-only unless a job needs more
- checkouts don't keep credentials (`persist-credentials: false`)
- `concurrency` cancels superseded runs, keyed on the event as well, so the Monday run and a push
  to `main` never cancel each other

Around the workflows:

- **Dependabot** proposes updates for the actions and the Gradle dependencies, each a week after
  its release. Its *alerts* about known vulnerabilities need the dependency graph, which GitHub
  can't work out from a Gradle build by itself. `dependency-submission.yml` resolves the build
  and submits it. The iOS app has no Swift packages: everything it depends on comes through
  Gradle.
- **Licences:** each build lists its third-party libraries and their licences for the apps'
  licences screen, and fails on a licence nobody has approved yet, so CI stops a Dependabot
  update that brings one in ([code.md](docs/code.md#open-source-licences)).
- **[OpenSSF Scorecard](https://scorecard.dev)** rates all of the above, weekly, and its
  findings appear in the Security tab next to CodeQL's.
- **[SECURITY.md](SECURITY.md)** says how to report a vulnerability: in a public issue for the
  apps, privately for the pipeline.
- The iOS app is built in **Swift 6 language mode**, which checks for data races at compile
  time.

Self-hosted runners would add nothing here. In a public repository, GitHub-hosted runners are
free, macOS included. A self-hosted runner on a public repository would also run the code of
any fork's pull request.

### Release

[`release.yml`](.github/workflows/release.yml) runs on a tag such as `v1.2.3`, which only admins
may create, and which nobody may move or delete afterwards:

- **Tag on main:** the tag has three numbers, and its commit is on `main`.
- **Test:** all of `test.yml`, so a release can only ship what passes CI.
- **Android bundle,** in the `testing` environment, which holds the upload key: the AAB with
  the tag's version and the run's number as its build number, signed, checked against the
  upload key's certificate, and attested, so that `gh attestation verify` can tell which run
  built a given file.
- **Upload to Play's internal track:** four requests to the Play Developer API, with `curl`,
  as a service account that the job reaches through Workload Identity Federation. No key for
  it exists anywhere, and this job never sees the upload key.
- **iOS app to TestFlight,** in the `testing` environment, which holds the distribution
  certificate, the App Store profile and the App Store Connect API key: the app archived
  unsigned with the same version and build number, so the build never sees any of them. Then
  signed from a keychain that exists for this run only, checked, attested, and uploaded with
  Apple's `altool`.

Nothing reaches production without a separate, approved promotion.

### Promotion

[`promote.yml`](.github/workflows/promote.yml) moves a build from Play's internal track to
production. It builds nothing, so production users get the very binary the testers had.

- **Started by hand, from the release's tag:** *Run workflow* → *Use workflow from* → *Tags*
  → `v1.2.3`, and a share of users: 10, 20, 50 or 100 %, or *halt*. Google's token exchange
  and the `production` environment accept only `v*` tags, so a run from `main` gets nowhere.
- **Behind an approval:** the `production` environment waits for a reviewer, and only it may
  act as the service account that may release to production.
- **A staged rollout:** the first run from a tag puts the build on production for that share
  of users, and Google reviews it. Later runs from the same tag raise the share, complete the
  rollout at 100 %, or halt it.
- **Updates only:** an app's very first production release can't be staged, and goes to
  everyone. And as long as Play has never published an app, its API takes no production
  release at all, so the first one is made in Play Console
  ([docs/adopting.md](docs/adopting.md#the-first-production-release)). SeeMyCICD's, 1.0.7
  (build 8), went that way on 21 December 2026.
- **No restarted reviews:** while Google reviews an earlier change, a run fails instead of
  cancelling that review, which is what Play's API would do by default.

The App Store gets the same build from TestFlight by hand, in App Store Connect, with notes for
App Review ([docs/store-texts.md](docs/store-texts.md#app-review-notes)). From the second version
on, a phased release paces the automatic updates.

## Architecture

The shared logic follows the Ports & Adapters pattern. The hexagon lives in `sharedLogic`'s
`commonMain`, kept apart by package (a convention rather than a separate Gradle subproject):

| Package (under `com.squeng.seemycicd`) | What | May depend on |
|---|---|---|
| `domain` | The model, the driven ports (`PlatformFacts`, `InstallSourceLookup`, `PipelineFeed`) and the driving port `SeeMyCicd` | Kotlin's standard library only |
| `presentation` | `PassportPresenter`: the texts both UIs show, so they say the same | `domain` |
| `adapters.github` | `GitHubPipelineFeed`: GitHub's REST API, with Ktor | `domain`, Ktor, kotlinx.serialization |
| `adapters.build` | The CI facts generated at build time (below) | `domain` |
| `adapters.platform` (androidMain, iosMain) | Version, toolchain and install source, from each platform | `domain`, platform APIs |
| `AndroidComposition`, `IosComposition` | The composition roots, which wire the adapters to the domain | everything |

One adapter is half Swift: StoreKit 2's `AppTransaction`, which tells TestFlight from the App
Store, has no Objective-C API, so Kotlin/Native can't call it. Kotlin declares
`StoreEnvironmentProbe`, and [`AppTransactionProbe.swift`](iosApp/iosApp/AppTransactionProbe.swift)
implements it.

**How the app knows which run built it:** `sharedLogic`'s `generateCiBuildInfo` task turns
GitHub Actions' default variables (`GITHUB_SHA`, `GITHUB_RUN_ID`, `ImageOS` and so on) into
constants in generated Kotlin. They are declared as task inputs, so the configuration cache and
the build cache stay correct. On Android, Gradle runs in the job itself. On iOS, `xcodebuild`
passes the job's environment to the Gradle build phase. Outside GitHub Actions the constants are
empty, and the app says it is a local build.

More detail on the design and the implementation, the Kotlin–Swift interop included:
[docs/code.md](docs/code.md).

## Reusing it

[docs/adopting.md](docs/adopting.md) explains how to start a new KMP app from this project, or to
take only its `.github/` directory into an existing one. It covers what to change in Android
Studio and Xcode, what changes if the repository is private, and when self-hosted or third-party
runners make sense.

Working on this repository with Claude Code? [CLAUDE.md](CLAUDE.md) has the conventions and the
pitfalls.

## Licence

The code is under the [MIT License](LICENSE): reuse it as you like, as long as copies keep the
copyright notice. The licence doesn't extend to Squeng AG's name or to the apps' store listings,
so an app built from this project needs its own name and identifiers.

## Running it locally

- Android app: `./gradlew :androidApp:assembleDebug`, or the run configuration in Android Studio.
  To see what a CI build looks like, install the debug APK from a run of
  [`test.yml`](.github/workflows/test.yml) instead.
- iOS app: open [`iosApp`](./iosApp) in Xcode and run the `iosApp` scheme, or the `iosApp` run
  configuration in Android Studio.
- What CI's Linux lane runs:

  ```shell
  ./gradlew :sharedLogic:testAndroidHostTest :sharedUI:testAndroidHostTest :androidApp:lintDebug :androidApp:assembleDebug
  ```

- What CI's macOS lane runs:

  ```shell
  ./gradlew :sharedLogic:iosSimulatorArm64Test
  xcodebuild build -project iosApp/iosApp.xcodeproj -scheme iosApp \
    -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO
  ```
