# Adopting SeeMyCICD

How another team can reuse this repository for their own Kotlin Multiplatform app, in one of two
ways:

- **[As a starting point](#a-the-whole-project-as-a-starting-point)** for a new app: clone it,
  rename it, and build your app where the build passport is.
- **[Just the pipeline](#b-just-the-github-directory)** for an app that already exists: copy
  `.github/` and adjust it.

After those come [the security settings](#security-settings),
[how to read Scorecard's score](#reading-scorecards-score),
[the first release](#the-first-release) and
[the first production release](#the-first-production-release),
[the signing material to keep](#signing-material-what-to-keep),
[the differences a private repository makes](#if-the-repository-is-private),
[when to run jobs on your own or rented hardware](#self-hosted-and-third-party-runners), and
[what this project leaves out on purpose](#left-out-on-purpose).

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

### The licence

The code is under the [MIT License](../LICENSE). Keep its copyright notice in your copy; you
may add your own for your changes, and license your app as you like. Squeng AG's name and the
store listings aren't part of it, which is one more reason to change the identifiers below.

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
  release lane archives the app unsigned and signs it only when exporting, by hand, with a
  distribution certificate and an App Store profile
  ([below](#if-your-store-accounts-publish-other-apps-too)). An unsigned archive names no
  team, so `iosApp/ExportOptions.plist` repeats it as `teamID`, next to the profile's name:
  change both there too.
- **A privacy manifest** (`PrivacyInfo.xcprivacy`) is needed once the app, or anything linked
  into it, uses one of Apple's "required reason" APIs, such as `stat` or `UserDefaults`.
  This app uses none, and Stage 5 of [TODO.md](../TODO.md) shows how that was checked. With
  Compose Multiplatform on iOS or more libraries, check yours.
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
- **Swift 6 language mode** (`SWIFT_VERSION = 6.0`) checks for data races at compile time. Kotlin's
  protocols carry no isolation information, so a Swift class that implements one and is used
  from the main actor needs `@MainActor` and a `@preconcurrency` conformance (see
  `AppTransactionProbe.swift` and [code.md](code.md#kotlin-and-swift)).
- **The deployment target:** `IPHONEOS_DEPLOYMENT_TARGET` (18.2 here) decides which devices can
  install the app. It doesn't decide what CI builds with: since 28 April 2026, App Store uploads
  must be built with Xcode 26 or later.

### The app itself

Delete what you don't need, keeping the ports and adapters structure if you like it (see
[code.md](code.md)). Keep `generateCiBuildInfo` if you want your app to know which
run built it; a support screen is a good place for that. The *live pipeline* needs a public
repository (see below).

Replace the icons, which are SeeMyCICD's. [brand/README.md](../brand/README.md) lists every
file and the rules each must follow, such as no alpha channel in the iOS icon.

Keep the *Open-source licenses* screen, because your app passes on other people's code too, and
their licences ask for it ([code.md](code.md#open-source-licences)). Your dependencies may bring
licences other than Apache-2.0 and MIT. The build then fails and names them: read each licence,
add its text to `aboutlibraries/licenses/`, and allow it in `androidApp/build.gradle.kts` and
`sharedLogic/build.gradle.kts`. `MIT.json` carries slf4j's copyright notice, which is right
only for slf4j.

## B. Just the `.github/` directory

Copy `.github/` and `SECURITY.md`:

- `workflows/test.yml`: the two lanes and zizmor
- `workflows/codeql.yml`: code scanning
- `workflows/dependency-submission.yml`: the Gradle dependencies for the dependency graph
- `workflows/scorecard.yml`: OpenSSF Scorecard
- `workflows/release.yml`: the release lane, on tags `v*`. It needs the environments, the
  Google Cloud setup and the store accounts first (Stage 3 of [TODO.md](../TODO.md)). Its
  `ios` job also reads `iosApp/ExportOptions.plist`, outside `.github/`: copy that too.
  - Before you grant an environment *Workload Identity User* on a service account, look up
    the subject that your repository's jobs carry:
    `GET /repos/<owner>/<repository>/actions/oidc/customization/sub`, which needs no sign-in for
    a public repository. Repositories created after mid-2026 get GitHub's immutable subject
    claims, with IDs, such as `repo:SquengAG@100080071/SeeMyCICD@1488347119:environment:testing`.
    Older ones send `repo:<owner>/<repository>:environment:testing` unless they opt in.
  - A binding with the wrong subject fails late and says little. Google accepts the GitHub
    token, then refuses the service account's token with "Permission
    'iam.serviceAccounts.getAccessToken' denied", and its IAM Troubleshooter answers "principal
    not found".
- `workflows/promote.yml`: Play's internal track to production, started by hand from a
  release's tag. It needs the `production` environment, with a required reviewer, and its own
  service account (Stage 3 of [TODO.md](../TODO.md)). It does the updates: the app's first
  production release is made in Play Console ([below](#the-first-production-release)).
- `dependabot.yml`: version updates
- `SECURITY.md`: how to report a vulnerability. Rewrite it for your app (see below).
- the signing patterns at the end of `.gitignore` (`*.jks`, `*.keystore`, `*.p8`, `*.p12`,
  `*.mobileprovision`), so an upload keystore or an App Store Connect key can't be committed
  by accident ([what to keep of them instead](#signing-material-what-to-keep)), and the two
  after them (`*.aab`, `*.apk`), for bundles downloaded from a run

**Choose the reporting channel by what's at stake.** This project accepts public issues for the
apps, which have no accounts and no personal data. It asks for private reports only about the
pipeline, whose signing keys and store access could ship a tampered app. An app with accounts,
personal data or payments should take every security report privately. GitHub's private
vulnerability reporting does that for public repositories; a private repository needs another
channel, such as an email address that more than one person reads.

Then adjust:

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
| `schedule` | Spread the cron minutes, so not every repository runs at 05:23 | `23 5 * * 1`, `41 5 * * 1`, `59 5 * * 1` |
| `README.md` | The Scorecard badge's owner and repository | `github.com/SquengAG/SeeMyCICD` |
| `release.yml`, `android` job | The bundle task and its output, and your upload key's certificate (`keytool -list -v -keystore …` shows its SHA-256) | `:androidApp:bundleRelease`, `UPLOAD_CERTIFICATE_SHA256` |
| `release.yml`, `play` job | The package name, and the repository variable `PLAY_UPLOADS`, set to `true` once the first bundle is on Play | `com.squeng.seemycicd` |
| `promote.yml` | The package name | `com.squeng.seemycicd` |
| `release.yml`, `ios` job | The team, the bundle ID and the app's Apple ID in App Store Connect (*App Information*), plus the runner image and Xcode as in `test.yml` | `2R4VM7C354`, `com.squeng.seemycicd`, `6845942560` |
| `iosApp/ExportOptions.plist` | The team again, and the App Store profile's name for your bundle ID | `2R4VM7C354`, `SeeMyCICD App Store` |

Keep the safeguards:

- **Pin actions to commit SHAs.** When you change a version, resolve the tag to its commit
  (`git ls-remote https://github.com/actions/checkout.git 'refs/tags/v7.0.1^{}'`). Dependabot
  keeps the pins current after that.
- `persist-credentials: false` on every checkout, and `contents: read` unless a job needs more.
- Concurrency groups that include the event name.
- The zizmor job.
- `uses: $/.github/workflows/test.yml` where a workflow calls one of the repository's own, as
  `release.yml` does: `$/` is the repository at the commit that is running, so a release tests
  its tag's own code. zizmor asks for it (its `self-repository` audit). GitHub Enterprise
  Server doesn't support `$/`; there, `./.github/workflows/test.yml` does the same.
- `scorecard.yml` as it is: Scorecard's API rejects published results from a workflow that has
  `env`, write permissions at the top, `run` steps or actions outside a short list in its job.
  The file's header lists the rules.

Then the repository settings:

- the security settings, described in the [next section](#security-settings)
- the [rulesets on the release tags](#rulesets-on-the-release-tags), and the
  [Actions settings](#actions-settings)

### If your store accounts publish other apps too

Limit each repository's access to its own app as far as the stores allow. Play Console can limit
a service account to one app, and Stage 3 does that. App Store Connect can't limit a team API
key to particular apps: the key reaches every app of the team, so a leaked key could also upload
builds for the other apps and change their records. Give each repository a key of its own, with
the smallest role that works, so that one can be revoked without breaking the others. Keep it in
an environment that only release tags can deploy from.

This repository's key is an App Manager key rather than Admin, and that decides how the app is
signed. An App Manager key may not sign with Apple's cloud-managed certificates: the first iOS
release failed with "Cloud signing permission error" (Stage 5 of [TODO.md](../TODO.md)), and a
key, unlike a user, has no option to allow it. An Admin key could, but it can also manage the
team's users and certificates, for all its apps. So the release lane signs by hand, with an
Apple Distribution certificate and an App Store profile of this app's own, kept as secrets in
the `testing` environment, and uses the key only to upload. The price: the certificate's
private key lives in GitHub, and the certificate and the profile need renewing every year.

## Security settings

They're all on one page: the repository's *Settings* → *Security and quality* → *Advanced
Security*. Several are off by default, even in a public repository, and the workflows rely on
some of them. The labels below are GitHub's as of December 2026. If a setting can't be changed,
an organization-wide *security configuration* controls it (the organization's *Settings* →
*Advanced Security* → *Configurations*).

### Private vulnerability reporting

| Setting | Here | Why |
|---|---|---|
| Private vulnerability reporting | On | `SECURITY.md` sends reports about the pipeline through it. Anyone can then use *Security* → *Report a vulnerability*, and only the maintainers see the report. Public repositories only |

**Make sure the alerts reach someone.** GitHub only notifies admins about a private report, a
Dependabot alert or a secret if they **watch** the repository, for all activity or at least for
security alerts: *Watch* → *Custom* → *Security alerts*. Every maintainer should do that, and
check in their personal *Settings* → *Notifications* how the alerts reach them. To test it, open
the *Security* tab while signed out: it should offer *Report a vulnerability*.

### Dependency Scanning

| Setting | Here | Why |
|---|---|---|
| Dependency graph | On | It was off, although the repository is public. `dependency-submission.yml` fails until it's on, and Dependabot alerts need it |
| Automatic dependency submission | Disabled | GitHub's own job that resolves a Maven or Gradle build and submits it, with no workflow file. `dependency-submission.yml` does the same where it can be reviewed, linted and rated, with the JDK and action version this project pins. Use one or the other, not both. For a team that would rather have no workflow file, *Enabled* is a fine alternative |

### Dependabot

| Setting | Here | Why |
|---|---|---|
| Dependabot alerts | On | An alert in the *Security* tab for every dependency in the graph that has a published vulnerability, indirect ones included |
| Malware alerts | On | An alert when a dependency's version is a known malicious package, such as a hijacked release or a typosquat. It covers Maven, which includes Gradle's dependencies, but not GitHub Actions. Off by default |
| Dependabot auto-triage rules | GitHub's preset only ("1 rule enabled") | The preset dismisses low-impact alerts about development-scoped dependencies. `dependency-submission.yml` gives no dependency a scope, so here it dismisses nothing |
| Prevent direct alert dismissals | Off | It turns dismissing an alert into a request to organization owners or security managers. With one maintainer, that's a request to oneself; with several people triaging alerts, consider it |
| Dependabot security updates | Off | For Gradle, they rarely work and mostly fail visibly; see below |
| Grouped security updates | Off | Moot while security updates are off. With them on, one pull request per vulnerability is easier to review than a bundle |
| Dependabot version updates | Configured by `dependabot.yml` | Weekly, grouped per ecosystem, a week after each release |

**Why security updates are off.** Dependabot can only fix what it finds in the repository's
files. For Gradle, that's the dependencies declared in `gradle/libs.versions.toml`, and those
already get the weekly version updates. Nearly all of the graph's 500 or so packages are
indirect. When security updates were switched on here, Dependabot tried at once to fix eight
alerts about the build tools' own dependencies (the Android Gradle Plugin's classpath, Android
lint and Kotlin's Swift-export tooling, none of which ships in the apps). Each attempt became a
failed *Dependabot Updates* run, whose log said: *"This is an indirect dependency not
explicitly present in any manifest file, so Dependabot cannot update it."*

The alerts stay on, and they're what matters. A vulnerable indirect dependency gets fixed by
upgrading the dependency that brings it in, which the weekly version updates propose, or with a
version constraint in the build. A project whose dependencies are mostly direct, or that uses
Gradle's dependency locking (`gradle.lockfile`, which Dependabot can update), may well want
security updates on.

### Code Security

| Setting | Here | Why |
|---|---|---|
| CodeQL analysis | Advanced setup | That's `codeql.yml`, which builds the Swift the way `test.yml` does. With the default setup on, GitHub would reject the workflow's uploads |
| Other tools | Nothing to set | `scorecard.yml` uploads Scorecard's findings next to CodeQL's |
| Copilot Autofix | On | It suggests fixes for CodeQL alerts, to be reviewed like any change. Nothing changes without a maintainer |
| Prevent direct alert dismissals | Off | As for Dependabot: with one maintainer, a request to oneself |
| Check runs failure threshold | GitHub's defaults: *High or higher* for security alerts, *Only errors* for standard alerts | The severity at which CodeQL's check fails on a pull request. It only blocks merging once a ruleset requires code scanning results, which this project doesn't |

If the page says *"Code scanning configuration error"*, look at *Security* → *Code scanning* →
*Tool status*. Here it meant that the latest Swift analysis had been cancelled for lack of a macOS
runner; re-running the failed job is the fix.

### Secret Protection

| Setting | Here | Why |
|---|---|---|
| Secret Protection | On | Alerts in the *Security* tab for secrets found anywhere in the git history, issues and pull requests. Without it, GitHub only tells the provider ("partner alerts"), which may revoke the secret, but not you |
| Push protection | On | Rejects a push that contains a recognised secret before it reaches GitHub. In a public repository, bots find a new secret within minutes, so an alert afterwards is too late. Personal push protection is on by default for each account, but this switch covers every contributor. Off by default |

This repository wasn't offered validity checks, non-provider patterns or AI-detected secrets.
Where they are offered, they're worth turning on: they check whether a found secret still works,
and they find private keys, connection strings and passwords that belong to no particular provider.

Push protection only recognises secrets in known formats. A keystore is a binary file it can't
read, which is why `.gitignore` excludes signing material by file type as well.

### A ruleset on `main`

On another page: *Settings* → *Rules* → *Rulesets* → *New ruleset* → *New branch ruleset*.

| Setting | Here | Why |
|---|---|---|
| Enforcement status | Active | |
| Bypass list | Empty | So the rules apply to admins as well |
| Target branches | The default branch | |
| Restrict deletions, Block force pushes | On | `main` can't be deleted, and its history can't be rewritten. That keeps every commit a release was built from |
| Everything else | Off | Requiring pull requests, approvals or passing status checks would block a single maintainer's direct pushes. Worth it as soon as a second person reviews |

A ruleset rather than classic branch protection: Scorecard can read rulesets with the workflow's
default token, but classic branch protection only with a personal access token.

### Rulesets on the release tags

A `v*` tag starts a release, and its build is signed and uploaded. So only admins may create
one, and once it exists nobody may move or delete it, admins included. A ruleset's bypass list
applies to all its rules, so that takes two, both under *New ruleset* → *New tag ruleset*:

| Setting | *Release tags: who may create them* | *Release tags: never moved or deleted* |
|---|---|---|
| Enforcement status | Active | Active |
| Bypass list | *Organization admin* and *Repository admin*, *Always allow* | Empty |
| Target tags | Include by pattern: `v*` | Include by pattern: `v*` |
| Rules | Restrict creations | Restrict updates, Restrict deletions, Block force pushes |

The form pre-checks *Restrict deletions* and *Block force pushes*: untick them in the first
ruleset, where admins could bypass them.

When an admin pushes a tag, `git push` reports "Bypassed rule violations for refs/tags/v1.0.0:
Cannot create ref due to creations being restricted." That's the first ruleset at work: it lets
the admin through, and says so.

A tag pushed by mistake therefore stays. The fix is the next version, never a moved tag, so
every tag keeps pointing at the commit its build came from. The environments (`testing` and
`production`) and the Workload Identity Federation provider accept only `v*` tags as well.

### Actions settings

*Settings* → *Actions* → *General*:

| Setting | Here | Why |
|---|---|---|
| Approval for running fork pull request workflows from contributors | Require approval for all external contributors | A pull request from a fork runs the fork's version of a workflow. Somebody should read it first |
| Workflow permissions | Read repository contents and packages permissions | The default token can only read; each workflow asks for more where it needs it |
| Allow GitHub Actions to create and approve pull requests | Off | So that no workflow can approve its own changes |

GitHub's defaults for a new repository are the last two; check them anyway.

## The first release

Play's API can't upload an app's very first bundle. So the first release takes a few clicks,
and from the second on, a tag is all it takes:

1. Push the first tag, such as `v1.0.0`. Its run tests, builds, signs and attests the bundle,
   and skips the `play` job, because the repository variable `PLAY_UPLOADS` isn't set yet.
2. Download the run's artifact, a zip with the AAB inside, and upload the AAB in Play Console
   under *Test and release* → *Internal testing* → *Create new release*. Name the release as
   `release.yml` will name the next ones, `1.0.0 (1)`, rather than Play's suggestion
   `1 (1.0.0)`. Then roll it out, rather than leaving it a draft.
3. Set the repository variable `PLAY_UPLOADS` to `true`.

On the way, Play says a few things that sound worse than they are:

- **No testers.** Create an email list on the track's *Testers* tab. Play doesn't email the
  testers: copy the join link from the same tab and send it yourself.
- **Native code without debug symbols.** Compose brings AndroidX's
  `libandroidx.graphics.path.so`, which AndroidX ships without symbols. Unless the app has
  native code of its own, there's nothing to upload. R8's mapping file is inside the bundle,
  so Play can deobfuscate the app's own code without a separate upload.
- **A temporary name.** Until Google has reviewed the app, testers see it in Play as
  `<package name> (unreviewed)`. The app itself shows its own name.

A device that has the app signed with another key, such as a local build, must uninstall it
before installing from Play, and the other way round.

Then check:

- `gh attestation verify <the AAB> --repo <owner>/<repository>` accepts the downloaded AAB.
- A build installed from Play shows its build number, commit and run, and "Google Play".
- Play App Signing is on, and the package is registered for Android developer verification
  (Play does both by itself). Neither shows on the app's dashboard: Play App Signing is on the
  page that replaced *App integrity*, which links to it, and the verification is in the
  account's settings, outside any app. [TODO.md](../TODO.md), Stage 3, has the paths.

## The first production release

Play's API can't make an app's first production release either. As long as Play has never
published the app, it takes nothing but drafts on production, and `promote.yml` stops with
"Only releases with status draft may be created on draft app." without changing anything. So
the first production release, too, takes a few clicks, and from the second on, `promote.yml`
does the work:

1. Set production's countries.
2. Finish the store listing with *Next*, not *Save as draft*. A listing saved as a draft leaves
   the dashboard's store listing step open, and Play then refuses to save the release, with
   "Add a full description to save" even when there is one. The page after *Next* asks
   whether assets were made or edited with AI (below). Then *Save*.
3. *Internal testing* → the release → *Promote release* → *Production*. Play copies the
   bundle, the release's name and its notes. *Next*, then *Save*.
4. *Publishing overview*: check the list of changes, and send them for review. It holds the
   release, the countries, the store listing, the *App content* declarations and the store
   settings. Leave managed publishing off, so that approved changes go live without another
   click, `promote.yml`'s updates included.

SeeMyCICD's went that way on 21 December 2026, in Play Console's German UI, so the labels above
are translations. [TODO.md](../TODO.md), Stage 6, has the German ones.

- **AI-made assets.** Play asks whether the icon and the feature graphic were made or edited
  with AI, and labels in the Play Store those you declare. The declaration is yours. SeeMyCICD
  declares both, because an AI wrote their geometry.

## Signing material: what to keep

Setting up the release lane (Stages 3 and 5 of [TODO.md](../TODO.md)) leaves a handful of files
on the computer that made them, usually in `~/Downloads`. Three of them must be kept, and the
rest deleted. **GitHub's secrets can't be read back:** once a file is in the `testing`
environment, its backup is the only copy anyone can retrieve. The app signing key that users'
devices see is Google's, under Play App Signing, so there's nothing to keep for it.

**Keep:**

| File | What | Keep with it | Reaches | Lost, it costs |
|---|---|---|---|---|
| the upload keystore, e.g. `seemycicd-upload.jks` | the key Play accepts uploads from | its password (PKCS12 has one for the keystore and the key) and the alias | this app only | an upload key reset in Play Console, which Google has to approve |
| `distribution.p12` | the Apple Distribution certificate and its private key | its password, and the expiry date of the certificate and the profile, a year after their creation | every app of the team, given a profile for it | a new certificate and profile, and their secrets replaced |
| `AuthKey_<key ID>.p8` | the App Store Connect API key, unencrypted | the key ID and the issuer ID | every app of the team, as far as the key's role allows | revoking it, a new key, and its secrets replaced |

**Delete:**

- `distribution.key`: the certificate's private key, **unencrypted**, because the CSR's command
  has `-nodes`. It's inside the `.p12`.
- `distribution.csr`, `distribution.cer` and `distribution.pem`: the request and the
  certificate, which are public. The certificate is inside the `.p12` as well.
- the `.mobileprovision`: not secret, and the developer account offers it again
- bundles and IPAs downloaded from a run, for example to check their attestation

**How to keep them:**

- A password manager that holds files can hold all three, with their passwords. One that
  holds only logins, such as a browser's, keeps the passwords, and an encrypted disk image the
  files. macOS makes one without extra software, and asks for its password:
  ```shell
  hdiutil create -size 10m -fs APFS -encryption AES-256 \
    -volname "SeeMyCICD signing" SeeMyCICD-signing.dmg
  ```
  Put its password in the password manager, and a text file into the image next to the three
  files: the alias, the IDs, the expiry dates, what reaches the team's other apps, and the names
  of the entries that hold the passwords.
- Keep two copies, in different places, such as cloud storage and a USB stick. AES-256 makes
  the cloud copy safe; what matters is that both copies can't be lost together.
- Test a copy once, with the checks below. A backup nobody has opened is a hope, not a backup.
- One image per app, like one key per app, lets either app's material be handed over or
  cleaned up on its own. One image for all of a team's apps is simpler, and hardly riskier,
  since the Apple certificate and the API key reach all of them anyway.

**The checks** read the files without changing them. Run them in a terminal of your own, where
the passwords stay:

- `keytool -list -v -keystore <the .jks>`: the alias, and the SHA-256 fingerprint that
  `release.yml` checks (`UPLOAD_CERTIFICATE_SHA256`). A wrong password says "keystore password
  was incorrect".
- `/usr/bin/openssl pkcs12 -in distribution.p12 -info -noout`: "MAC verified OK", then a
  *Certificate bag* and a *Shrouded Keybag*, which is the encrypted private key. Its
  encryption is old (Triple DES), because macOS's `security` must import it, so the password
  should be long and random.
- `/usr/bin/openssl pkey -in AuthKey_<key ID>.p8 -noout`: no output means the key is intact.
  It has no password at all, so it depends on where it's kept.

**Deleting on a Mac:** with FileVault on, the disk is encrypted, and `rm` or an emptied Bin is
enough. Overwriting a file doesn't reliably erase it on an SSD anyway. A Time Machine backup
made in the meantime holds copies too.

**When they expire:** the certificate and the profile after a year. Renew them a month before,
replace the secrets, revoke the old certificate, and update the image (TODO.md, *Later*). The
upload key is valid as long as `keytool -validity` said (until 2054 here), and an API key
until it's revoked.

## Reading Scorecard's score

`scorecard.yml` publishes the score that the README's badge shows; the details are on
[scorecard.dev](https://scorecard.dev/viewer/?uri=github.com/SquengAG/SeeMyCICD). On 9 December
2026, it was 6.3 out of 10 at first, and 6.6 after the changes below. Some checks are low for
reasons a small project can't, or needn't, change:

| Check | Score | Why |
|---|---|---|
| Code-Review | 0 | It counts changes approved in a pull request by someone other than their author. One maintainer can't approve their own |
| Contributors | 3 | It counts the organizations that contribute. Here, there's one |
| Maintained | 0 | The repository is less than 90 days old. That passes with time, given activity |
| Branch-Protection | 3 | The ruleset on `main` (above) reaches the first tier: no deletion and no force pushes, admins included. The higher tiers need pull requests with approving reviews |
| Fuzzing | 0 | The apps' only untrusted input is GitHub's JSON, which kotlinx.serialization parses. Fuzzing that isn't worth an integration |
| CII-Best-Practices | 0 | The OpenSSF Best Practices badge is a self-assessment at [bestpractices.dev](https://www.bestpractices.dev). Optional |
| CI-Tests, Packaging, Signed-Releases | −1 (not counted) | Not measurable here: no pull requests, no packages, no GitHub releases |

Two checks needed a small change:

- **Binary-Artifacts** flags `gradle/wrapper/gradle-wrapper.jar` unless a workflow runs
  `gradle/actions/wrapper-validation` and that workflow has passed on the latest commit.
  `setup-gradle` validates the wrapper as well, but Scorecard only recognises the explicit
  step, so `test.yml` has one. After a push, though, Scorecard finishes before Test does, finds
  no passed run and scores 9. A run that starts once Test has passed, like the weekly one on
  Mondays, scores 10, which adds 0.1 to the total. Scoring 10 every time isn't worth what it
  would take: without the `push` trigger, the score would only update once a week, and
  starting Scorecard when Test finishes (`workflow_run`) uses a trigger that zizmor flags as
  dangerous.
- **Security-Policy** looks for words about vulnerabilities, disclosure and timelines in
  `SECURITY.md`, so it promises an acknowledgement within 28 days. That scores 10.

Two more remarks:

- **Vulnerabilities** can show 0 while Dependabot shows alerts. Scorecard looks at the declared
  dependencies; the dependency graph includes the indirect ones, build tools included.
- **Token-Permissions** warns about `contents: write` in `dependency-submission.yml`. The
  dependency submission API requires it, and the score stays 10.

## If the repository is private

| Concern | Public repository | Private repository |
|---|---|---|
| GitHub-hosted runners | Standard runners are free, macOS included | Charged against a monthly allowance ($12 on Free, $18 on Pro and Team). Linux 2-core costs $0.006 a minute and macOS $0.062, about ten times as much. |
| Environments with secrets and tag rules | All plans | Pro, Team or Enterprise |
| Rulesets (the one on `main`, and the two on release tags) | All plans | Pro, Team or Enterprise |
| Required reviewers on an environment (the gate before production) | All plans | Enterprise only |
| CodeQL (`codeql.yml`) | Free | Needs a GitHub Code Security licence, sold for Team and Enterprise |
| zizmor | Works | Works, in the mode used here (`advanced-security: false`) |
| Dependency graph and Dependabot alerts (`dependency-submission.yml`) | Free, once the dependency graph is on. It can be off even in a public repository, and the submission fails until it's on | Free as well, with the same switch |
| Secret scanning and push protection | Free | Need GitHub Secret Protection, sold for Team and Enterprise |
| OpenSSF Scorecard (`scorecard.yml`) | Free. Publishes a score and a badge | The action needs GitHub Advanced Security (Code Security), since it reports to code scanning. Its example for private repositories (`examples/scorecard-private.yml`) needs more read permissions and publishes nothing, so there's no badge. Without the licence, run Scorecard's command-line tool, locally or on a schedule, with a token that can read the repository |
| Private vulnerability reporting (`SECURITY.md`) | Free | Only for public repositories. Give another channel in `SECURITY.md`, e.g. an email address |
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

## Left out on purpose

Commonly recommended, and considered for this project:

- **SonarQube Cloud.** Free for public repositories with an open-source licence. It analyses Kotlin
  and Swift, though its documentation doesn't mention Kotlin Multiplatform. On top of CodeQL and
  the linters, it adds a dashboard, duplication and coverage trends, and a quality gate on pull
  requests. That gate pays off once changes arrive as pull requests, which they don't here yet.
  The price is an outside account and a token.
- **Gradle dependency verification** (`gradle/verification-metadata.xml`, checksums or signatures
  for every dependency). It is strong protection against a tampered artifact, but every Dependabot
  update then needs its checksums regenerated before it can build. Worth it for a team that
  ships often enough to automate that.
- **Dependency Review** on pull requests, which blocks a pull request that adds a vulnerable
  dependency. It needs pull requests too, and for Gradle a second, `workflow_run`-triggered
  workflow to submit the graph from a fork's pull request.
- **Linters** (detekt or ktlint, `swift format`) and warnings as errors. Planned under *Later* in
  [TODO.md](../TODO.md).
- **Swift packages in Dependabot** (`package-ecosystem: swift`). The iOS app here has none:
  everything it depends on comes through Gradle. Add it as soon as an app uses Swift packages.

What no tool updates: the pinned runner image and Xcode (`macos-26`, `Xcode_26.6.app`) and the JDK.
Moving those on is a deliberate commit.
