# CLAUDE.md

What a new session, Claude's or anyone else's, needs before working in this repository. Start
with [README.md](README.md). This file adds the working agreements and the things learnt the hard
way.

- What comes next: [TODO.md](TODO.md)
- How the app is built: [docs/code.md](docs/code.md)
- How to reuse the project or its workflows: [docs/adopting.md](docs/adopting.md)

## What this is

- A Kotlin Multiplatform app for Android and iOS that exists to demonstrate and teach CI/CD from
  GitHub to Google Play and the App Store. The pipeline is the product; the app makes each stage
  of it visible.
- It is published by Squeng AG, free of charge, **in Switzerland only**, which keeps the EU's
  Digital Services Act and similar rules out of scope.
- The logic is shared and the UIs are native: Compose on Android (`sharedUI`, Android only) and
  SwiftUI on iOS (`iosApp`). It is not a Compose Multiplatform app on iOS.
- The repository is public. Standard GitHub-hosted runners are therefore free, macOS included,
  and the app reads the pipeline from GitHub's API without signing in.

## Working agreements

- **Stage, then stop.** Paul reviews every change before it's committed. Don't commit or push
  unless he asks for exactly that.
- **A ruleset protects `main`:** no deletion and no force pushes, admins included. Never rewrite
  its history; a mistake gets a new commit.
- **Paul scaffolds Gradle subprojects himself.** Don't add, remove or rename modules.
- **Ports & Adapters.** The hexagon is the `domain` package in `sharedLogic/src/commonMain`, and
  it depends on Kotlin's standard library only. Frameworks such as Ktor go into `adapters`. The
  boundary is a package convention that nothing enforces, so keep to it. See
  [docs/code.md](docs/code.md).
- **Workflows:**
  - Pin every action to a commit SHA, with the tag in a comment: `uses: owner/repo@<sha> # vX.Y.Z`.
    Resolve the tag to the commit it points at, not to the tag object:
    `git ls-remote https://github.com/owner/repo.git 'refs/tags/vX.Y.Z^{}'` (an annotated tag
    lists two SHAs, and the `^{}` one is the commit).
  - Every checkout sets `persist-credentials: false`. Permissions are `contents: read` unless a
    job needs more.
  - `scorecard.yml` must keep to Scorecard's publishing rules: no `env`, no `run` steps, and only
    the actions its header lists. Otherwise Scorecard's API rejects the results, and the job
    fails.
  - Before staging a workflow change, run zizmor:
    `python3 -m venv <scratch>/zizmor && <scratch>/zizmor/bin/pip install zizmor`, then
    `<scratch>/zizmor/bin/zizmor --offline --persona=pedantic .github/`. CI runs it too.
- **Accounts and store settings are Paul's clicks.** That covers App Store Connect, Play Console,
  Google Cloud and the GitHub repository settings. Write down what to click (TODO.md); don't look
  for workarounds.
- Line endings are LF.

## Checking a change

What CI runs, locally:

```shell
# Linux lane
./gradlew :sharedLogic:testAndroidHostTest :sharedUI:testAndroidHostTest :androidApp:lintDebug :androidApp:assembleDebug
# macOS lane
./gradlew :sharedLogic:iosSimulatorArm64Test
xcodebuild build -project iosApp/iosApp.xcodeproj -scheme iosApp \
  -destination 'generic/platform=iOS Simulator' CODE_SIGNING_ALLOWED=NO
```

To see the app, install the Simulator build with `xcrun simctl install`, or the debug APK with
`adb install -r`. To see what a CI build shows without CI, set some `GITHUB_*` variables (e.g.
`GITHUB_SHA`, `GITHUB_RUN_ID`, `GITHUB_REPOSITORY`) for `./gradlew` or `xcodebuild`.

## Learnt the hard way

- **`.gitignore` used to ignore source packages called `build`.** Its `**/build/` is meant for
  Gradle's output, but the template's exception, `!src/**/build/`, only matched a `src/` at the
  repository's root. So the package `adapters.build` silently stayed out of commit `60dfe71`,
  and CI failed with "Unresolved reference 'build'" while local builds passed. The exception is
  now `!**/src/**/build/`. After adding files, check that
  `git ls-files --others --ignored --exclude-standard | grep /src/` prints nothing.
- **A job "cancelled" after about 15 minutes with "The job was not acquired by Runner of type
  hosted" means GitHub had no runner to spare,** usually macOS arm64 ones. Re-run the failed
  jobs later. The workflow doesn't need changing.
- **"unexpected result from transparency log" from `actions/attest` means Sigstore is in
  trouble,** not the workflow. On 2026-12-11, Sigstore's Rekor v1 log refused uploads with HTTP
  500 for hours. Check [status.sigstore.dev](https://status.sigstore.dev), wait for the fix,
  then re-run the failed jobs. Don't make the attestation optional to get a release out.
- **Gradle's "Plugin [id: …] was not found" can be a one-off.** On 2026-12-11 and again on
  2026-12-15, the release's Android job couldn't find `org.jetbrains.compose` 1.13.0, which
  Maven Central and the Plugin Portal had, and the next attempt found it. Only that job has
  failed this way: it builds without Gradle's cache, so it downloads every plugin, while the
  test jobs restore theirs. If the plugin's version exists, re-run the failed jobs before
  changing the build. The job now runs Gradle with `--stacktrace`, whose output names the
  cause that the message hides.
- **Android Studio can overwrite `iosApp/iosApp.xcodeproj/project.pbxproj`.** On 2026-12-08, its
  iOS support wrote back a copy it had read earlier, which undid `TARGETED_DEVICE_FAMILY = 1`
  and `INFOPLIST_KEY_ITSAppUsesNonExemptEncryption = NO`. After the iOS app has run from
  Android Studio, check `git diff` on that file before staging, and restore it only once Android
  Studio has closed the project.
- **Xcode 27 has no Simulator app.** Its simulators open in DeviceHub
  (`Xcode.app/Contents/Applications/DeviceHub.app`), so `open -a Simulator` fails. `simctl`
  still boots, installs, launches and takes screenshots, but can't scroll or tap.
- **"No such module 'SharedLogic'" from SourceKit is a false alarm.** The framework only exists
  once Gradle has built it during the Xcode build, and `xcodebuild` succeeds.
- **CodeQL doesn't support Kotlin 2.5 yet.** In December 2026 it handled Kotlin 1.8.0 to 2.4.x,
  so `codeql.yml` analyses GitHub Actions and Swift only. Its header says how to add Kotlin back.
- **CI pins `macos-26` with Xcode 26.6** (through `DEVELOPER_DIR`), because CodeQL's Swift
  support ends at Swift 6.3. Paul works locally with Xcode 27. When moving CI on, change
  `test.yml`, `codeql.yml` and `release.yml`'s `ios` job together. The pin has a deadline:
  from April 2027, App Store Connect takes only builds made with the iOS 27 SDK (warning
  90725 on build 5). See TODO.md, *Later*.
- **StoreKit can't tell a TestFlight install, and retrying doesn't help.** On Paul's iPad mini,
  `AppTransaction.shared` failed for builds 5 and 6 between 15 and 18 December 2026. storekitd
  logged "Missing account token for AppTransaction request", then `SKInternalErrorDomain 13`,
  and later reads are throttled. Others see the same on iOS 26.6. The app receives only
  `StoreKitError.unknown` and shows "Unknown" with "(StoreKit: unknown)", on purpose: it's a
  known issue (docs/code.md, *Known limits*), and TODO.md, *Later*, holds a workaround. The
  code is in the device's log alone. In Console.app, filter on `AppTransaction`, not on the
  app's name, which hides the line about the token.
- **Kotlin called from Swift must not throw.** Swift only receives `CancellationException` from a
  suspend function; any other exception crashes the app. That's why `SeeMyCicd.pipeline()`
  returns a sealed `PipelineOverview` instead of throwing. Swift calls the suspend functions on the
  main thread (SwiftUI's `.task` and `.refreshable` already do).
- **The iOS app is in Swift 6 language mode, and Kotlin's protocols carry no isolation.** A Swift
  class that implements one, like `AppTransactionProbe`, is `@MainActor` and conforms with
  `@preconcurrency`. Swift then traps at run time if Kotlin calls it off the main thread, so
  don't add `withContext` or other thread switches in front of such a call.
- **GitHub's API allows 60 unauthenticated requests an hour per IP address.** That count is
  shared with everything else on the same address, `curl` during development included. A refresh
  in the app costs two.
- **A repository without `release.yml` has no release.** The API's 404 for the workflow, as
  before Stage 4 or in a fork that dropped the file, is treated as "no release yet", not as an
  error.
- **An App Manager API key may not sign in Apple's cloud.** On 2026-12-15, the first iOS
  release (run 3) failed at the export with "Cloud signing permission error", then "No
  profiles for 'com.squeng.seemycicd' were found". Only Admin keys may use cloud-managed
  certificates, and a key has no option to allow it. So the `ios` job signs by hand, with a
  distribution certificate and an App Store profile (TODO.md, Stage 5). Don't switch it back
  to automatic signing while the key is App Manager.
- **GitHub's default shell ignores failures inside a pipeline.** On Linux and macOS, a step
  without `shell:` runs `bash -e {0}`, without `-o pipefail`, so `altool … | tee log` succeeds
  whatever altool does. `release.yml` sets `defaults: run: shell: bash`, which adds
  `-o pipefail`. Do the same before relying on a command in front of `| tee` elsewhere.
- **Never rename `release.yml`.** Its `run_number` is the build number on both platforms, and a
  renamed workflow starts counting from 1 again.
- **GitHub's OIDC subject for this repository carries IDs:**
  `repo:SquengAG@100080071/SeeMyCICD@1488347119:environment:testing`, not
  `repo:SquengAG/SeeMyCICD:environment:testing`. GitHub gives repositories created after
  mid-2026 immutable subject claims. A Google Cloud binding in the form with names only lets the
  token exchange succeed and the impersonation fail with "Permission
  'iam.serviceAccounts.getAccessToken' denied", and Google's IAM Troubleshooter only says
  "principal not found". On 2026-12-15 that failed the first automatic upload.
  `GET /repos/SquengAG/SeeMyCICD/actions/oidc/customization/sub` shows the prefix, without
  signing in.
- **Play's API can't make an app's first production release.** On 2026-12-21, *Promote* #1
  failed at the track update with "Only releases with status draft may be created on draft
  app.": until Play has published an app once, production takes nothing but drafts, whereas the
  internal track takes releases from the start. Nothing changed on Play, because the edit was
  never committed. The first release was promoted in Play Console instead (docs/adopting.md,
  *The first production release*); `promote.yml` does the updates. On the way, Play refused to
  save the release with "Füge zum Speichern eine vollständige Beschreibung hinzu", although
  the description was there: a store listing saved as a draft counts as unfinished until it's
  finished with *Weiter*.
- **A network that intercepts HTTPS breaks the live pipeline.** A captive portal, for example,
  answers with the wrong certificate. The app then shows the certificate error in the section's
  note. That isn't a bug. A lossy network makes it time out after 15 seconds instead ("Request
  timeout has expired"). On 2026-12-11 a guest Wi-Fi did that to the first R8 build, which
  worked as soon as the phone switched networks.
- **A phone can't hold two builds signed with different keys.** Android won't update an app
  with a build signed by another key. So a debug build, or a release build signed locally with a
  throwaway key, blocks the build from Play, and Play's blocks them. Uninstall first, which
  also deletes the app's data. On 2026-12-11 a throwaway-signed release build had to go before
  the first build from the internal track could be installed.
- **`dependency-submission.yml` fails with "The Dependency graph is disabled for this
  repository"** until the dependency graph is turned on in the repository's settings. That's
  a setting, not a workflow problem, although the repository is public.
- **Dependabot security updates are off on purpose.** For Gradle, Dependabot can't fix an
  indirect dependency, and on 2026-12-09 every attempt (eight alerts about the build tools'
  dependencies) became a failed run. Dependabot alerts and malware alerts stay on. See
  docs/adopting.md, *Security settings*.
- **Gradle 9.6 deprecated `by tasks.registering`.** Use `tasks.register<Type>("name") { }`.
- **Moving Android resources between folders can break the next build.** On 2026-12-09 the
  launcher icons moved from `drawable-v24/` and `mipmap-anydpi-v26/` to `drawable/` and
  `mipmap-anydpi/`. The incremental resource merge then left them out ("resource
  mipmap/ic_launcher not found"), and even after `:androidApp:clean` the build cache served the
  same broken merge. `./gradlew :androidApp:mergeDebugResources --rerun-tasks` fixed it.
- **`gradle/gradle-daemon-jvm.properties` asks for Azul Zulu 21**, so the workflows install
  `zulu` 21. Any other JDK makes Gradle download Zulu first.
- **A library under a new licence fails the build, on purpose.** AboutLibraries lists each
  build's libraries for the apps' *Open-source licenses*, and only Apache-2.0, and MIT for
  slf4j, are allowed. Don't just widen the list: the licence has to be read, and its text added
  to `aboutlibraries/licenses/`, in both build files (docs/code.md, *Open-source licences*).
- **AboutLibraries exports nothing for a Kotlin/Native target.** On 2026-12-21, its
  `exportLibraryDefinitionsIosArm64` wrote an empty list, because the plugin only reads
  configurations called `…CompileClasspath` or `…RuntimeClasspath`, and Kotlin/Native's are
  `…CompileKlibraries`. `sharedLogic` exports `metadataIosMain` instead and corrects it against
  what the framework links (`generateThirdPartyLicenses`). The plugin's strict mode also only
  works in its Android plugin, so that task checks the licences for iOS.
- **The Gradle daemon can die while Xcode links the framework** ("Gradle build daemon
  disappeared unexpectedly", on 2026-12-21, with other daemons still running). Run
  `./gradlew --stop`, then build again.
