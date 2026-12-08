# SeeMyCICD

[![Test](https://github.com/SquengAG/SeeMyCICD/actions/workflows/test.yml/badge.svg)](https://github.com/SquengAG/SeeMyCICD/actions/workflows/test.yml)
[![CodeQL](https://github.com/SquengAG/SeeMyCICD/actions/workflows/codeql.yml/badge.svg)](https://github.com/SquengAG/SeeMyCICD/actions/workflows/codeql.yml)

A Kotlin Multiplatform app for Android and iOS that exists to demonstrate, and to teach,
**CI/CD for Kotlin Multiplatform apps**: from this GitHub repository to Google Play and the
App Store. It is published free of charge, in Switzerland only.

The app itself is to become a *build passport*: it will show which commit, which workflow run
and which toolchain produced the very binary it runs from, how it got onto the device, and what
the pipeline has done since.

## Project layout

Logic is shared, UI is native on each platform (this is not a Compose Multiplatform app):

- [`sharedLogic`](./sharedLogic/src) is the Kotlin Multiplatform code shared by both apps. It
  compiles for the JVM (Android) and to the static `SharedLogic` framework (iOS).
- [`sharedUI`](./sharedUI/src) is the Android app's Compose UI.
- [`androidApp`](./androidApp) is the Android entry point.
- [`iosApp`](./iosApp) is the SwiftUI app. Its *Compile Kotlin Framework* build phase runs
  `./gradlew :sharedLogic:embedAndSignAppleFrameworkForXcode`, so Xcode builds the Kotlin
  framework itself.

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
| The build passport app | | planned |
| Release to Play's internal track and to TestFlight: `release.yml` | tag `v*` | planned |
| Promotion to production: `promote.yml` | manual, behind an approval | planned |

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

Self-hosted runners would add nothing here. In a public repository, GitHub-hosted runners are
free, macOS included. A self-hosted runner on a public repository would also run the code of
any fork's pull request.

## Running it locally

- Android app: `./gradlew :androidApp:assembleDebug`, or the run configuration in Android Studio.
- iOS app: open [`iosApp`](./iosApp) in Xcode and run the `iosApp` scheme.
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
