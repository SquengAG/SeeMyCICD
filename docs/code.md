# Design & Implementation

For developers who want more than the README's summary: how the build passport is designed and
implemented, and why. The README's [Architecture](../README.md#architecture) section is the short
version.

## Modules

```mermaid
flowchart LR
    subgraph sharedLogic["sharedLogic (KMP: Android, iosArm64, iosSimulatorArm64)"]
        domain["domain<br/>(the hexagon)"]
        presentation
        adapters["adapters.github<br/>adapters.build<br/>adapters.platform"]
        roots["AndroidComposition<br/>IosComposition"]
        presentation --> domain
        adapters --> domain
        roots --> presentation
        roots --> adapters
    end
    sharedUI["sharedUI<br/>(Compose, Android only)"] --> presentation
    androidApp --> sharedUI
    androidApp --> roots
    iosApp["iosApp<br/>(SwiftUI)"] --> presentation
    iosApp --> roots
    iosApp -. "implements StoreEnvironmentProbe" .-> adapters
```

- `sharedLogic` is the only Kotlin Multiplatform module that targets iOS. It compiles to the
  static framework `SharedLogic`, which Xcode's *Compile Kotlin Framework* build phase builds and
  embeds.
- `sharedUI` targets Android only. It still applies the Compose Multiplatform plugin, as the
  wizard set it up.
- The arrows are compile-time dependencies. Nothing in `domain` points outward.

## Ports & Adapters

### The hexagon: `domain`

The domain depends on Kotlin's standard library and nothing else: no coroutines library, no
Ktor, no kotlinx.serialization. `suspend` is part of the language, and
`kotlin.coroutines.cancellation.CancellationException`, `kotlin.time.Instant` and
`kotlin.time.Clock` are part of the standard library (stable as of Kotlin 2.5).

**The model:**

- `BuildPassport`: version, build number, `CiProvenance?` (`null` for a local build) and the
  toolchain.
  - `isReleaseBuild` holds when `release.yml` built the binary *and* its build number is that
    run's number. The second condition matters because `release.yml` calls `test.yml`. The debug
    APK built inside that call runs under `release.yml`'s name and number but keeps the default
    build number, and it is no release.
- `CiProvenance`: what GitHub Actions' default variables said about the run. It derives the
  workflow file from `GITHUB_WORKFLOW_REF`, and the links to the commit and the run, including
  `/attempts/N` for re-runs.
- `InstallChannel` and `InstallSource`: how the binary got onto the device. `GOOGLE_PLAY` stands
  for every track on purpose. The binary can't know its track, because promotion moves the very
  same binary from track to track.
- `WorkflowRun`, `RunState`, `PipelineOverview`, `UpdateStatus` and `PipelineError`: the
  pipeline as far as the binary can see it.

**The ports:**

| Port | Kind | Adapters |
|---|---|---|
| `SeeMyCicd` | driving | used by `PassportPresenter` |
| `PlatformFacts` | driven | `AndroidPlatformFacts`, `IosPlatformFacts` |
| `InstallSourceLookup` | driven | `AndroidInstallSourceLookup`, `IosInstallSourceLookup` (with the Swift `AppTransactionProbe`) |
| `PipelineFeed` | driven | `GitHubPipelineFeed` |

**Domain rules worth knowing:**

- `updateStatus()` compares the newest successful `release.yml` run number with the installed
  build number. A non-release build is told about the newest release rather than compared with
  it.
- `SeeMyCicd.pipeline()` never throws, apart from cancellation. A `PipelineUnavailable` from the
  feed becomes `PipelineOverview.Unavailable` (see
  [Kotlin and Swift](#kotlin-and-swift) for why).
- `SeeMyCicd.installSource()` turns any failure into `UNKNOWN`.
- `SeeMyCicd.repository` is the repository that built the binary, so a fork's build shows the
  fork's pipeline. A local build falls back to `SquengAG/SeeMyCICD`.

**Why a package and not a subproject:** a separate Gradle subproject would let the build reject
a forbidden import. Here the hexagon is small and shares the module with its adapters, so the
boundary rests on convention and review. If it grows, moving `domain` into a KMP library
subproject of its own (with only `commonMain`) is mechanical. `sharedLogic` would then export it
in the iOS framework.

### `adapters.github`: the pipeline from GitHub's REST API

- Ktor 3 with kotlinx.serialization. The engine is passed in: OkHttp on Android, Darwin
  (`NSURLSession`) on iOS, `MockEngine` in tests.
- Two requests per refresh:
  - `GET /repos/{repo}/actions/runs?per_page=30` for the recent runs, of which the app shows ten
  - `GET /repos/{repo}/actions/workflows/release.yml/runs?status=success&per_page=1` for the
    newest release
- **Only runs this repository's own people can title.** The app shows each run's title and
  branch, so a stranger's words would reach every user's screen. App Review could see that as
  user-generated content without moderation (Guideline 1.2), and the age rating says there is
  none. So `isTitledByThisRepository()` leaves out:
  - runs whose `head_repository` differs from their `repository`: a fork's pull request runs
    here even before anyone approves it, with the fork's title and branch
  - runs of `pull_request_target`, `issues`, `issue_comment`, `discussion` and
    `discussion_comment`, which run on this repository's code but take their title from
    whoever opened or commented. No workflow here listens to them yet.
  - runs that don't say where their code comes from

  Asking for three times the runs keeps the list at ten when some are left out. Pull requests
  from the repository's own branches, Dependabot's included, still show.
- Headers: `Accept: application/vnd.github+json` and `X-GitHub-Api-Version: 2022-11-28`. Also
  a `User-Agent`, without which GitHub refuses requests.
- `expectSuccess = false` and a 15-second request timeout. The adapter maps responses itself:

  | Response | Becomes |
  |---|---|
  | 200 | runs (unknown JSON fields ignored) |
  | 404 | no runs: no such repository, or no such workflow, e.g. a fork without `release.yml` |
  | 429, or 403 with `x-ratelimit-remaining: 0` | `RateLimited`, with the reset time from `x-ratelimit-reset` |
  | any other non-2xx status | `HttpFailure(status)` |
  | an exception while connecting | `Unreachable(message)`, e.g. a wrong certificate behind a captive portal |
  | a body that doesn't parse | `Malformed(message)` |

- `status` and `conclusion` become one `RunState`. A run with status `waiting` is `WAITING`,
  which is what a run looks like while an environment's required reviewer hasn't approved yet.

### `adapters.build`: what the binary knows about its build

`sharedLogic/build.gradle.kts` registers `generateCiBuildInfo`, a task that writes
`CiBuildInfo.kt` into a generated `commonMain` source directory (`build/generated/ciBuildInfo`):

- **The values:** GitHub Actions' default variables (`GITHUB_SHA`, `GITHUB_RUN_ID`,
  `GITHUB_WORKFLOW_REF` and so on), the runner image's `ImageOS` and `ImageVersion`, plus
  Gradle's and AGP's versions. Outside GitHub Actions the variables are unset, and the constants
  are empty strings.
- **Configuration cache and build cache:** every value is a task input (a
  `MapProperty<String, String>` fed by `providers.environmentVariable(…)`), so both caches stay
  correct. A new commit or run regenerates the file; an unchanged environment doesn't. Nothing
  time-dependent goes in, because a timestamp would make every build different.
- **The same mechanism on both platforms:** on Android, Gradle runs inside the CI job. On iOS,
  `xcodebuild` passes its environment to the build phase that runs Gradle, so the same
  variables arrive there. Tested locally by setting `GITHUB_*` for `xcodebuild`.
- **Generated code:** values are escaped for Kotlin string literals (a branch name may contain
  `"` or `$`). `ImageOS` becomes `IMAGE_OS`.
- **No plugin:** BuildKonfig and similar plugins would do it, but forty lines of build script
  show what happens.

`GeneratedBuildInfo` (internal) turns the constants into a `CiProvenance?` through
`ciProvenanceOf(environment)`, which the tests exercise with plain maps.

### `adapters.platform`: what only the platform knows

**Android** (`androidMain`):

- `AndroidPlatformFacts` reads `PackageInfo` (`longVersionCode` from API 28 on) and
  `targetSdkVersion`, plus AGP's version from the generated constants.
- `AndroidInstallSourceLookup` asks `getInstallSourceInfo()` (API 30 and up) or
  `getInstallerPackageName()` below that. `classifyAndroidInstall()` decides:

  | Installer | Debuggable, not built by CI | Otherwise |
  |---|---|---|
  | `com.android.vending` | Google Play | Google Play |
  | none, or `com.android.shell` (Android Studio, `adb install`) | development machine | installed by hand |
  | a package installer | installed by hand | installed by hand |
  | anything else | that installer, by name | that installer, by name |

**iOS** (`iosMain`):

- `IosPlatformFacts` reads `NSBundle.mainBundle.infoDictionary`. Besides the version and build
  number, Xcode writes `DTXcode`, `DTXcodeBuild` and `DTSDKName` into every app it builds, so the
  binary knows its Xcode without anything being generated. `xcodeVersionOf("2601")` is `26.0.1`.
- `IosInstallSourceLookup` is the Kotlin half of an adapter whose other half is Swift.
  StoreKit 2's `AppTransaction` is what tells TestFlight (`.sandbox`) from the App Store
  (`.production`) and Xcode (`.xcode`), and it has no Objective-C API, so Kotlin/Native can't
  call it. Kotlin therefore declares `StoreEnvironmentProbe`, which
  `iosApp/iosApp/AppTransactionProbe.swift` implements. The probe takes a completion callback
  rather than being a suspend function, which is the simplest contract to implement from Swift.
  The Kotlin half wraps it in `suspendCoroutine`. On the Simulator, where `AppTransaction` fails
  when the app wasn't launched from Xcode, the probe falls back to "development machine". On a
  device, it passes on StoreKit's error, which *How it got here* shows in its note: an
  underlying error's domain and code if StoreKit attaches one, otherwise the `StoreKitError`
  itself, such as `StoreKit: unknown`. The first TestFlight build only said "Unknown", and
  finding the reason took the device's log in Console.app. That reason is StoreKit's
  (*Known limits*).

### Composition roots

`AndroidComposition.presenter(context)` and `IosComposition.presenter(probe)` are the only places
that know every adapter. They also pick the Ktor engine and `Clock.System`. Tests wire the same
classes with fakes instead.

## Presentation

`PassportPresenter` turns domain values into `PassportSection`s of `PassportRow`s: label, value,
detail, link and highlighting. It produces three sections: *This build*, *How it got here* and
*Live pipeline*.

- **The texts are written once for both platforms,** so Android and iOS can't drift apart, and
  they're tested once, in `commonTest`. The native UIs only lay them out.
- **The types are called `PassportSection` and `PassportRow`, not `Section` and `Row`,** because
  Swift sees Kotlin classes by their simple names, and `Section` would clash with SwiftUI's.
- **Error notes include the exception's message.** For a teaching app, "Hostname api.github.com
  not verified" (with the certificate a captive portal answered with) is worth more than a generic
  "offline".
- **Ages are rough** ("3 h ago"). That needs no time zone, so there's no kotlinx-datetime.

## The UIs

**Android** (`sharedUI`):

- `PassportViewModel` holds a `StateFlow<PassportUiState>`. *This build* is there at once. The
  install source and the pipeline load in `viewModelScope`, and a refresh while one is running
  is ignored.
- `App(presenter: () -> PassportPresenter, onShowLicenses: () -> Unit)` creates the view model
  once, so rotation doesn't create a new HTTP client. `PassportScreen` is stateless and has a
  preview.
- Pull to refresh is `PullToRefreshBox`. The first load shows the section's progress bar
  instead.
- *Open-source licenses*, at the end, calls `onShowLicenses`, which `MainActivity` answers by
  starting `androidApp`'s `LicensesActivity` ([below](#open-source-licences)).

**iOS** (`iosApp`):

- `ContentView` is a `List` of sections. The install source and the pipeline load in `.task`,
  and `.refreshable` gives pull to refresh.
- Rows with a link are `Link`s, which open in Safari.
- *Open-source licenses*, at the end, is a `NavigationLink` to `LicensesView`
  ([below](#open-source-licences)).

## Kotlin and Swift

What shaped the Kotlin API that Swift sees:

- **Suspend functions** appear in Swift as `async throws`. Swift must call them on the main thread
  (Kotlin/Native's default). SwiftUI's `.task` and `.refreshable` run there.
- **Exceptions:** a Kotlin exception other than `CancellationException` that reaches Swift
  crashes the app, unless the function declares it with `@Throws`. The functions Swift calls
  therefore return states and don't throw.
- **Kotlin interfaces become Objective-C protocols,** which Swift classes can implement (see
  `AppTransactionProbe`). A Kotlin function type such as `(InstallChannel, String?) -> Unit`
  becomes a Swift closure, `(InstallChannel, String?) -> Void`.
- **Enum entries** become lower camel case: `TESTFLIGHT` is `.testflight`, and
  `LOCAL_DEVELOPMENT` is `.localDevelopment`.
- **Objects** are reached through `.shared`: `IosComposition.shared.presenter(probe:)`.
- **Default arguments aren't exported,** so every constructor Swift might call has to be
  callable without them. Here only the composition roots construct things.
- **Swift 6 language mode** checks data races at compile time, and Kotlin's protocols carry no
  isolation or `Sendable` information. Swift 6 therefore refused to let `AppTransactionProbe`
  hand Kotlin's completion closure to a main-actor task. The probe is now `@MainActor`, and it
  conforms with `@preconcurrency StoreEnvironmentProbe`. Swift then checks at run time that
  Kotlin calls it on the main thread, which holds because Swift calls the suspend functions there
  and nothing in `sharedLogic` switches threads. Calling the presenter's suspend functions from
  SwiftUI needed no change.

## The Android release build

`androidApp/build.gradle.kts` turns a release run's facts into the bundle:

- **Version and build number:** `-Pseemycicd.versionName` and `-Pseemycicd.buildNumber`, which
  only `release.yml` passes: the tag without its `v`, and its own run number, which the iOS
  build gets too. Without them, `1.0` and `1`, the same defaults as `Config.xcconfig`. A build
  number that isn't a positive whole number stops the build.
- **Signing:** the `upload` signing config exists only when `ANDROID_UPLOAD_KEYSTORE_PATH` is
  set, with `ANDROID_UPLOAD_KEYSTORE_PASSWORD` and `ANDROID_UPLOAD_KEY_ALIAS`. Only
  `release.yml`'s job in the `testing` environment has them. Everywhere else, `bundleRelease`
  produces an unsigned bundle, which Play refuses, so no other build can be uploaded by mistake.
  The keystore is PKCS12, with one password for the keystore and the key.
- **R8** shrinks and obfuscates the release build, resources included. There are no keep rules
  of our own: kotlinx.serialization, Ktor, OkHttp and kotlinx.coroutines ship theirs, and R8
  reported no missing rules. `proguard-rules.pro` only keeps line numbers, so that crash
  reports read well once Play deobfuscates them with the mapping file, which the AAB carries
  in its `BUNDLE-METADATA`. On 11 December 2026 a
  release build showed all three sections on an Android 16 phone, the live pipeline included.
  The resource shrinker keeps the licence list, `raw/aboutlibraries.json`, because
  `LicensesActivity` refers to it by its ID.

To check a release build locally, sign it with a throwaway key, never the upload key:

```shell
keytool -genkeypair -keystore <scratch>/throwaway.p12 -storetype pkcs12 -alias upload \
  -keyalg RSA -keysize 2048 -validity 2 -storepass throwaway -dname 'CN=Throwaway'
ANDROID_UPLOAD_KEYSTORE_PATH=<scratch>/throwaway.p12 ANDROID_UPLOAD_KEYSTORE_PASSWORD=throwaway \
  ANDROID_UPLOAD_KEY_ALIAS=upload ./gradlew :androidApp:assembleRelease \
  -Pseemycicd.versionName=1.0.0 -Pseemycicd.buildNumber=7
```

A device with the debug build needs `adb uninstall com.squeng.seemycicd` first, because the two
builds are signed with different keys.

## The iOS release build

`release.yml`'s `ios` job builds the app in two steps, so that the build never sees any
signing material:

- **Archive, unsigned:** `xcodebuild archive` with `CODE_SIGNING_ALLOWED=NO`, and
  `MARKETING_VERSION` and `CURRENT_PROJECT_VERSION` on the command line: the tag without its
  `v`, and the run number, as on Android. They override `Config.xcconfig`'s `1.0` and `1`.
- **Export, signed:** `xcodebuild -exportArchive` with
  [`iosApp/ExportOptions.plist`](../iosApp/ExportOptions.plist): signed by hand, with the
  Apple Distribution certificate from the job's temporary keychain and the App Store profile
  `SeeMyCICD App Store`. Neither an account nor the API key is involved; the key only uploads.
  `manageAppVersionAndBuildNumber` is off, so the build number stays the run's.
- **Why not Apple's cloud signing:** the App Store Connect API key is an App Manager key, and
  only Admin keys may sign with cloud-managed certificates
  ([adopting.md](adopting.md#if-your-store-accounts-publish-other-apps-too)).

The *Compile Kotlin Framework* build phase runs during the archive, with the job's `GITHUB_*`
variables, so the release build knows its run and commit as on Android
([above](#adaptersbuild-what-the-binary-knows-about-its-build)).

To check the archive locally, without signing anything:

```shell
xcodebuild archive -project iosApp/iosApp.xcodeproj -scheme iosApp -configuration Release \
  -destination 'generic/platform=iOS' -archivePath <scratch>/SeeMyCICD.xcarchive \
  MARKETING_VERSION=1.0.2 CURRENT_PROJECT_VERSION=3 CODE_SIGNING_ALLOWED=NO
```

The binary is then `<scratch>/SeeMyCICD.xcarchive/Products/Applications/SeeMyCICD.app/SeeMyCICD`,
and `xcrun nm -u` on it lists the system functions it calls: the way to check that it needs no
privacy manifest (TODO.md, Stage 5).

## Open-source licences

Both apps contain other people's compiled code, and its licences come with conditions. Apache
2.0, under which nearly all of it is, asks whoever passes the code on to give every recipient a
copy of the licence, and the attribution notices a library ships. MIT asks for its copyright and
permission notice in every copy. Neither store asks for a licences screen; the licences do, and
the binary is what reaches the users. So each app lists its third-party libraries, each with its
licence's text, under *Open-source licenses* at the end of the passport.

[AboutLibraries](https://github.com/mikepenz/AboutLibraries) collects the lists while the apps
build, from what each build resolves, so a Dependabot update can't leave them behind:

- **Android:** AboutLibraries' Android plugin, on `:androidApp`, writes each variant's runtime
  classpath into the resource `raw/aboutlibraries.json`: 122 libraries in December 2026.
  `LicensesActivity` shows them with AboutLibraries' Material 3 list, and a tap on a library
  shows its licence's text in a dialog (`LibraryDetailMode.Dialog`). The list's default, a row
  that expands, offers *View license*, which opens the licence's URL in a browser instead of
  the text the build carries. It's an activity of its own, so the system's back gesture returns to the
  passport, and `sharedUI` knows nothing of AboutLibraries. The plugin on `:sharedLogic` writes
  a list for that library's Android resources too, but an app's resources win over a library's,
  so the bundle carries `androidApp`'s list only.
- **iOS:** the plugin, on `:sharedLogic`, exports `iosMain`'s dependencies, and
  `generateThirdPartyLicenses` writes them into the framework, where Swift reads them as
  `IosComposition.shared.thirdPartyLicenses`. `LicensesView` decodes that JSON with `Codable`,
  so no AboutLibraries code ships on iOS. 26 libraries in December 2026. Two things about the
  export:
  - The plugin only reads configurations called `…CompileClasspath` or `…RuntimeClasspath`.
    Kotlin/Native's are called `…CompileKlibraries`, so the plugin's own
    `exportLibraryDefinitionsIosArm64` exports nothing. The export reads `iosMain`'s metadata
    classpath instead (`variant = "metadataIosMain"`).
  - That classpath can resolve other versions than the framework links: atomicfu 0.23.1 instead
    of 0.33.0 in December 2026. So `generateThirdPartyLicenses` holds the export against
    `iosArm64CompileKlibraries`, the device framework's libraries. It takes their versions,
    leaves out what isn't linked, and fails on a linked library the export lacks. Kotlin's
    standard library comes with the compiler rather than being resolved, and is listed too.

The rules, the same on both platforms:

- **No network.** `offlineMode` keeps the plugin from asking GitHub's API, which would count
  against the 60 requests an hour, and SPDX for licence texts. The texts come from
  [`aboutlibraries/licenses/`](../aboutlibraries/licenses): Apache 2.0 as apache.org publishes
  it, and MIT as slf4j's own `LICENSE.txt`, because MIT's text carries the holder's copyright
  notice, which the plugin doesn't record.
- **Only licences someone has read.** Apache-2.0 is allowed, and MIT for slf4j alone
  (`org.slf4j`, which Ktor brings on Android). A library under any other licence, or another MIT
  library, fails the build: on Android through the plugin's strict mode, and on iOS through
  `generateThirdPartyLicenses`, because the export checks nothing. So CI stops a Dependabot
  update that brings one in. To let it in, read the licence, add its text to
  `aboutlibraries/licenses/` (with the copyright notice, if the licence needs one), and allow it
  in both `androidApp/build.gradle.kts` and `sharedLogic/build.gradle.kts`.
- **No NOTICE files.** No library in either list ships one (checked in December 2026), so the
  licence texts are all there is to pass on. Check a new library's jar or klib for
  `META-INF/NOTICE*`.
- **No BOMs** (`includePlatform = false`). They align versions and ship no code.

The plugin resolves the classpaths while Gradle configures the build, which Gradle reports as
"Configuration '…' was resolved during configuration time". That's a warning about the plugin's
performance, not an error.

## Tests

| Source set | Runs in CI on | Covers |
|---|---|---|
| `sharedLogic/commonTest` | Linux (JVM) and macOS (Kotlin/Native, iOS Simulator) | the domain rules, `ciProvenanceOf`, the GitHub adapter against `MockEngine` (requests, headers, every row of the mapping table above), the presenter's texts |
| `sharedLogic/androidHostTest` | Linux | `classifyAndroidInstall` |
| `sharedLogic/iosTest` | macOS | `IosPlatformFacts` with a given Info.plist, `xcodeVersionOf`, the generated licence list (the framework's libraries and none of Android's, each licence with its text) |
| `sharedUI/commonTest` (Android host) | Linux | `PassportViewModel`: the first load, and a refresh during a refresh, with `Dispatchers.setMain` |

The tests use hand-written fakes (`Fixtures.kt`), no mocking library, and a fixed clock.

## Known limits

- English only.
- Nothing is persisted. Every start reads the pipeline afresh, two requests against GitHub's 60
  an hour per IP address.
- The live pipeline needs a public repository (see [adopting.md](adopting.md)).
- The app can't tell which Play track it came from. That's not a bug, it's the point.
- On iOS, a TestFlight install says "Installed from: Unknown". In December 2026, StoreKit
  failed to read its `AppTransaction`: storekitd logged "Missing account token for
  AppTransaction request", then `SKInternalErrorDomain 13`, and retries are throttled. The app
  receives only `StoreKitError.unknown`, so its note says `StoreKit: unknown`, and the code is
  in the device's log alone. TODO.md, *Later*, has a workaround.
