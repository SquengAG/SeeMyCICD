# SeeMyCICD's icon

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

The SVGs, the PNGs and the vector drawables were all generated from this geometry on
9 December 2026, and the PNGs rendered with headless Chrome. The two files in `play/` are
uploaded by hand in Play Console, with the store listing.
