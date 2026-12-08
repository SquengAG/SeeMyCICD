# Adopting SeeMyCICD

How another team can reuse this repository for their own Kotlin Multiplatform app, in one of two
ways:

- **[As a starting point](#a-the-whole-project-as-a-starting-point)** for a new app: clone it,
  rename it, and build your app where the build passport is.
- **[Just the pipeline](#b-just-the-github-directory)** for an app that already exists: copy
  `.github/` and adjust it.

After those come [the differences a private repository makes](#if-the-repository-is-private) and
[when to run jobs on your own or rented hardware](#self-hosted-and-third-party-runners).

Prices, plans and store rules below are as of December 2026. They change, so recheck them.

## What the pipeline assumes

The workflows expect the layout Android Studio's KMP wizard creates when it shares logic but
not UI:

- a shared KMP module with Android and iOS targets (here `sharedLogic`), whose
  `commonTest` runs as part of the Android host tests (`testAndroidHostTest`)
- an Android application module (here `androidApp`)
- an Xcode project (here `iosApp/iosApp.xcodeproj`) whose build phase runs
  `./gradlew :<shared module>:embedAndSignAppleFrameworkForXcode`, so that Xcode builds the Kotlin
  framework itself. This is "direct integration": no CocoaPods (whose trunk stopped taking new
  podspecs in December 2026) and no Swift package.

A Compose Multiplatform app, which shares the UI as well, fits too. It only changes the module
names.

## A. The whole project as a starting point

### Identifiers

Start with the ones that become permanent once a store has seen them:

| What | Where | Note |
|---|---|---|
| Android `applicationId` | `androidApp/build.gradle.kts` | Permanent on Google Play once the app exists there |
| iOS bundle ID | `iosApp/Configuration/Config.xcconfig` (`PRODUCT_BUNDLE_IDENTIFIER`) | Permanent once the App Store Connect record uses it |
| Apple team | `Config.xcconfig` (`TEAM_ID`) | Found in your developer account's *Membership details*. It isn't a secret |
| App name | `Config.xcconfig` (`PRODUCT_NAME`), `androidApp/src/main/res/values/strings.xml` (`app_name`) | |
| Kotlin package `com.squeng.seemycicd` | every module's sources, and the `namespace` in each module's `build.gradle.kts` | Also the package `generateCiBuildInfo` writes into (`sharedLogic/build.gradle.kts`) |
| The repository the app asks about | `FALLBACK_REPOSITORY` in `sharedLogic/.../Composition.kt` | Only for local builds. CI builds ask about the repository that built them |
| Badges and links | `README.md` | |

### In Android Studio

- **Renaming the package:** *Refactor → Rename* on `com.squeng.seemycicd`, in all three modules.
  Then change the path and the `package` line in `sharedLogic/build.gradle.kts`'s
  `generateCiBuildInfo` task by hand, because no refactoring reaches into the build script.
- **The Gradle JDK:** `gradle/gradle-daemon-jvm.properties` asks for Azul Zulu 21. If you change
  it (`./gradlew updateDaemonJvm --jvm-version=… --jvm-vendor=…`), change `distribution` and
  `java-version` in the workflows to match. Otherwise every CI run downloads a JDK first.
- **Running the iOS app from Android Studio:** the `iosApp` run configuration works, but Android
  Studio has been seen writing back an outdated `project.pbxproj`, undoing changes made outside
  it. Check `git diff` on that file before you commit.

### In Xcode

- **Signing & Capabilities:** keep *Automatically manage signing*. The team comes from `TEAM_ID`
  (`DEVELOPMENT_TEAM = ${TEAM_ID}`), so set it in `Config.xcconfig`, not in the target. The
  release lane signs automatically too, with an App Store Connect API key.
- **Keep the `iosApp` scheme shared.** It lives in
  `iosApp.xcodeproj/xcshareddata/xcschemes`. `xcodebuild` on a fresh runner finds only shared
  schemes.
- **The "Compile Kotlin Framework" build phase:** if your shared module isn't called
  `sharedLogic`, change the Gradle task path there. Leave *User Script Sandboxing* off
  (`ENABLE_USER_SCRIPT_SANDBOXING = NO`): Gradle writes outside what the sandbox allows.
- **The framework's name:** `baseName = "SharedLogic"` in `sharedLogic/build.gradle.kts` is what
  Swift imports (`import SharedLogic`).
- **Two settings this project chose on purpose:**
  - `TARGETED_DEVICE_FAMILY = 1`, i.e. iPhone only, so App Store Connect asks for no iPad
    screenshots. iPhone apps still run on iPads.
  - `INFOPLIST_KEY_ITSAppUsesNonExemptEncryption = NO`, so TestFlight builds don't wait for an
    export compliance answer. Declare `NO` only if your app uses no encryption beyond what's
    exempt, such as HTTPS through the operating system's own APIs. Otherwise answer Apple's
    questions properly.
- **The deployment target:** `IPHONEOS_DEPLOYMENT_TARGET` (18.2 here) decides which devices can
  install the app. It doesn't decide what CI builds with: since 28 April 2026, App Store uploads
  must be built with Xcode 26 or later.

### The app itself

Delete what you don't need, keeping the ports and adapters structure if you like it (see
[code.md](code.md)). Keep `generateCiBuildInfo` if you want your app to know which
run built it; a support screen is a good place for that. The *live pipeline* needs a public
repository (see below).

## B. Just the `.github/` directory

Copy `.github/workflows/test.yml`, `.github/workflows/codeql.yml` and `.github/dependabot.yml`.
The release and promotion workflows will join them in later stages ([TODO.md](../TODO.md)). Then
adjust:

| In | What | Here |
|---|---|---|
| `test.yml`, Linux job | The Gradle tasks: host tests per shared module, lint and the debug build of your app module | `:sharedLogic:testAndroidHostTest :sharedUI:testAndroidHostTest :androidApp:lintDebug :androidApp:assembleDebug` |
| `test.yml`, Linux job | The APK's path for the artifact | `androidApp/build/outputs/apk/debug/*.apk` |
| `test.yml`, macOS job | The iOS simulator tests of each shared module | `:sharedLogic:iosSimulatorArm64Test` |
| `test.yml`, `codeql.yml` | The Xcode project and scheme | `iosApp/iosApp.xcodeproj`, `iosApp` |
| `test.yml`, `codeql.yml` | The runner image and Xcode, which must exist on that image ([runner images](https://github.com/actions/runner-images)) | `macos-26`, `/Applications/Xcode_26.6.app` |
| all | The JDK, matching `gradle-daemon-jvm.properties` | `zulu` 21 |
| `codeql.yml` | The languages. CodeQL analyses Kotlin only up to the version it supports (2.4.x in December 2026), and only as compiled for the JVM. | `actions`, `swift` |
| `dependabot.yml` | Ecosystems: add `swift` for Swift packages, `bundler` if you use fastlane | `github-actions`, `gradle` |
| `schedule` | Spread the cron minutes, so not every repository runs at 05:23 | `23 5 * * 1`, `41 5 * * 1` |

Keep the safeguards:

- **Pin actions to commit SHAs.** When you change a version, resolve the tag to its commit
  (`git ls-remote https://github.com/actions/checkout.git 'refs/tags/v7.0.1^{}'`). Dependabot
  keeps the pins current after that.
- `persist-credentials: false` on every checkout, and `contents: read` unless a job needs more.
- Concurrency groups that include the event name.
- The zizmor job.

Then the repository settings: the ruleset on the default branch, approval for fork pull request
workflows, and turning CodeQL's default setup off (the GitHub section of
[TODO.md](../TODO.md#stage-3-accounts-stores-and-settings-paul-by-hand) lists them).

## If the repository is private

| Concern | Public repository | Private repository |
|---|---|---|
| GitHub-hosted runners | Standard runners are free, macOS included | Charged against a monthly allowance ($12 on Free, $18 on Pro and Team). Linux 2-core costs $0.006 a minute and macOS $0.062, about ten times as much. |
| Environments with secrets and tag rules | All plans | Pro, Team or Enterprise |
| Required reviewers on an environment (the gate before production) | All plans | Enterprise only |
| CodeQL (`codeql.yml`) | Free | Needs a GitHub Code Security licence, sold for Team and Enterprise |
| zizmor | Works | Works, in the mode used here (`advanced-security: false`) |
| Artifact attestations | Supported. Recorded in Sigstore's public transparency log. | Recorded in GitHub's own Sigstore instance, which has no public transparency log. Check that your plan includes them: GitHub's docs don't say. |
| Fork pull requests | Run the fork's version of a workflow: hence the approval setting | Only people with access can open them |
| The app's *live pipeline* | Reads GitHub's API without signing in | GitHub's API answers 404 without a token. **Never ship a token in an app.** Either drop the feature, or put a small backend with a read-only token in between (which also gets around the 60-requests-an-hour limit). |

The macOS lane decides the bill. To spend fewer macOS minutes:

- Run the macOS job only for pull requests to `main`, for `main` itself and for tags, not for
  every branch push.
- Skip it when only Android code changed (`paths` filters).
- Keep `cancel-in-progress` and the `~/.konan` cache.

Without required reviewers, there are two alternatives for gating production: leave promotion as
a click in Play Console and App Store Connect, or move to GitHub Enterprise.

## Self-hosted and third-party runners

**In a public repository, don't let anything a pull request can trigger run on your own
machine.** A fork's pull request runs the fork's copy of the workflow, so its author chooses
`runs-on`. Even with approval required, every fork's workflow change then needs a careful review
before you click approve. Hosted runners are free here anyway.

**In a private repository, the questions change.** Only people you've given access can push or
open pull requests, so a self-hosted runner becomes reasonable. And macOS minutes cost money:
10,000 macOS minutes a month come to about $620. Options:

- **Third-party macOS runners** that plug into GitHub Actions: WarpBuild, Depot, Namespace,
  Cirrus Runners and others. Often faster Apple Silicon. Switching means changing a label.
- **Your own Mac, e.g. a Mac mini or an idle Mac Studio:**
  - **Use throwaway VMs, not the host.** Tart, for example, gives each job a fresh macOS VM, so no
    job inherits another's state. Apple's licence allows two additional macOS instances per Apple
    computer, so that's at most two VM runners per Mac.
  - **Never on the Mac that holds your own Keychain, SSH keys or signing identity.**
  - **Register runners as ephemeral** (`./config.sh --ephemeral`) and in a runner group that
    only the repositories that need it can use.
  - **Adjust the workflow:** `runs-on: [self-hosted, macOS, ARM64]` (or your own label),
    `DEVELOPER_DIR` pointing at the Xcode you installed. `setup-java` works on self-hosted
    runners too.
  - **Rented cloud Macs come with Apple's licence terms.** On AWS, for example, the minimum lease
    for an EC2 Mac instance is 24 hours.
- **The Linux lane** is rarely worth self-hosting: it's cheap, and GitHub's Linux runners already
  have KVM for Android emulators.

Make the switch a setting rather than a commit by taking the label from a repository variable:
`runs-on: ${{ vars.MACOS_RUNNER || 'macos-26' }}`.

**What only your own hardware can do** is physical devices over USB: real-device tests on a
phone plugged in. Even then, keep those jobs out of pull-request workflows. Trigger them by tag
or by hand.

GitHub announced a platform fee for self-hosted runners in private repositories ($0.002 a minute)
in December 2025, then postponed it. Recheck before you plan around it.

Alternatives outside GitHub Actions exist too: Xcode Cloud (25 compute hours a month come with the
developer membership, but it's Apple-only), Bitrise, and TeamCity Cloud.
