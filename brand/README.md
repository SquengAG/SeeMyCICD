# SeeMyCICD's icon and store screenshots

The mark is the S of SeeMyCICD drawn as a pipeline: a grey ring for the commit, the grey
first half of the track to a green ring for the build, and the green second half to a green
disc with a check, the app in the store. Before the build, everything is grey; after it, green.

## Palette

| Name | Hex | Use |
|---|---|---|
| ink | `#191C22` | Background, the same as Deposplit's |
| green | `#3DD68C` | The build, the second half and the check |
| grey | `#5A6270` | The commit and the first half |

The variants change only the colours: iOS's dark icon has a transparent background and the grey
`#474D59`; iOS's tinted icon is grayscale (`#7A7A7A` and `#E6E6E6`) on a transparent
background; Android's monochrome layer is white, with the first half at 50 % alpha.

## Geometry

In a 1024 × 1024 frame:

- The S is two arcs of radius 150, around (512, 362) and (512, 662). The track is 56 wide.
- The stations sit on the track: the commit at −30° on the upper arc (641.9, 287), the build
  where the arcs meet (512, 512), and the check at 150° on the lower arc (382.1, 737).
- The two rings have a radius of 60 and a stroke of 40. The final station is a disc of radius
  90, with the check cut out of it: (−40.1, 3), (−12.1, 31), (41.9, −27) from its centre,
  34 wide, with round caps and a round join. The cut-out is a real hole, so the transparent
  variants and Android's monochrome layer show what is behind it.
- Each half of the track ends inside a ring's stroke or under the disc, and never in a ring's
  hole or the check.

On Android, the adaptive icon's visible circle is the middle 72 of its 108 dp, so the mark is
scaled by 72/108 = 0.67 to cover as much of it as of the iOS icon. It stays well inside the
66 dp safe zone.

## Files

| File | What | Rules |
|---|---|---|
| `seemycicd-icon.svg` | The master: the mark on ink, square | iOS and Play round the corners themselves |
| `seemycicd-mark.svg` | The mark alone, transparent | For docs and slides |
| `iosApp/iosApp/Assets.xcassets/AppIcon.appiconset/` | `AppIcon-1024.png`, `-dark-` and `-tinted-` | The default icon has no alpha channel, or App Store Connect rejects it. Dark and tinted are transparent. |
| `androidApp/src/main/res/drawable/ic_launcher_*.xml` | Background, foreground and monochrome layers, as vectors | |
| `androidApp/src/main/res/mipmap-anydpi/` | The adaptive icon, as `ic_launcher` and `ic_launcher_round` | With `minSdk` 26, no PNGs and no `-v26` folder are needed |
| `play/icon-512.png` | Play Console's app icon | 512 × 512, no alpha, no rounded corners |
| `play/feature-graphic-1024x500.png` | Play Console's feature graphic | 1024 × 500, no alpha. The name in Space Grotesk Bold, the line below in Inter |
| `play/screenshots/` | Play's phone screenshots | 1080 × 1920 (9:16), no alpha |
| `app-store/screenshots/` | The App Store's iPhone screenshots | 1206 × 2622, for the slot *iPhone with Dynamic Island (medium display)*, no alpha |

The SVGs, the PNGs and the vector drawables were all generated from this geometry on
9 December 2026, and the PNGs rendered with headless Chrome. The files in `play/` and
`app-store/` are uploaded by hand, in Play Console's store listing and on App Store Connect's
version page.

## Store screenshots

Taken on 21 December 2026 from build 7 (1.0.6, release run 7). Each store gets the same three:
the passport's *This build*, its *Live pipeline*, and *Open-source licenses*. Play asks for at
least two, the App Store for at least one.

- **Play:** build 7 from the internal track, on the emulator `SeeMyCICD_9x16` (1080 × 1920,
  420 dpi, Android 17 with Google Play), signed in to a tester's Google account. System UI's
  demo mode fixed the status bar (10:00, full battery, Wi-Fi only), and
  `adb exec-out screencap -p` took the screenshots.
- **App Store:** there is no iPhone to take them on, so a Release build ran in an iPhone 17
  Pro Simulator (iOS 27.3). It was built with run 7's `GITHUB_*` variables, `ImageOS` and
  `ImageVersion`, and with `MARKETING_VERSION=1.0.6 CURRENT_PROJECT_VERSION=7`, so the
  passport shows what build 7 shows. Xcode writes its own version and SDK into `Info.plist`,
  so `DTXcode`, `DTXcodeBuild` and `DTSDKName` were then set to build 7's (`2660`, `17F113`,
  `iphoneos26.5`, as build 7's passport shows them on the iPad) and the app re-signed ad
  hoc. `xcrun simctl status_bar … override` fixed the status bar (9:41, full battery;
  `--batteryState charged` shows a bolt), and `xcrun simctl io … screenshot` took the
  screenshots. *How it got here* says "A development machine", because the Simulator can't
  know the App Store channel; it shows at the bottom of the first screenshot.
- **Scrolling and tapping:** `simctl` can't touch the screen, so Paul scrolled and tapped in
  the Simulator's window. Xcode 27 has no Simulator app any more: its simulators open in
  *DeviceHub* (`Xcode.app/Contents/Applications/DeviceHub.app`).
- **No alpha:** both stores refuse an alpha channel, and both tools' PNGs have one. So each
  screenshot was drawn onto an opaque RGB canvas with CoreGraphics before it was saved here.
