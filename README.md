# McLogsome

McLogsome is a free, offline LOG video editor for Android (arm64-v8a), built for
shooting LOG on phones — Galaxy S25+, A52s, S21 Ultra — with MotionCam
DirectLog and grading it right on the device. No account, no subscription, no
paywall. Everything stays on your phone.

## What it does

- Edits LOG footage shot on phones (Samsung Log, Apple Log and other BT.709
  DirectLog profiles), open-gate 4:3 / 3:4 included
- **LUT library from your own folders** — import as many LUT folders as you
  like (`.cube`), browse them folder by folder with live previews rendered on
  your current frame, and heart your favourites
- Manual grading when you're not using a conversion LUT: Light, Color,
  Curves, Detail (denoise + color denoise) and Effects (vignette, clarity)
- Timeline editing: trim, split, stitch clips, text overlays, subtle per-clip
  speed, clip + music audio (Opus / MP3 / FLAC)
- Custom aspect ratios — presets (3:4, 4:3, 16:9, 9:16, 1:1, 2.39:1) plus
  your own, with Fit / Fill / manual pan-and-zoom reframing for open-gate
  footage
- Projects with autosave, and HEVC 10-bit / H.264 export with quality presets
  from Original down to Low

## Status

Early development. The DirectLog pipeline is verified against real phone
footage (2304x1728 open-gate, H.264, ~100 Mb/s, 24 fps). Video engine,
grading pipeline and timeline are being built now.

## Build

Requirements: JDK 17+, Android SDK 36, Gradle wrapper included.

```bash
./gradlew assembleDebug
```

Debug builds are arm64-v8a only and install on any modern Samsung Galaxy
running Android 8+.
