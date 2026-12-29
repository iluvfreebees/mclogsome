# McLogsome

McLogsome is a free, offline LOG video editor for Android (arm64-v8a), built for
shooting LOG on phones — Galaxy S25+, A52s, S21 Ultra — with MotionCam
DirectLog and grading it right on the device. No account, no subscription, no
paywall. Everything stays on your phone.

<p>
  <img src="docs/shots/home.png" width="300">
  <img src="docs/shots/editor.png" width="300">
  <img src="docs/shots/export.png" width="300">
</p>

## What it does

- Edits LOG footage shot on phones (Samsung Log, Apple Log and other BT.709
  DirectLog profiles), open-gate 4:3 / 3:4 included
- **LUT library from your own folders** — creative LUTs and technical
  conversion LUTs (Log → Rec.709 etc.) live in separate repositories in
  Settings. Browse folder by folder with live previews rendered on your
  current frame, heart your favourites. Technical LUTs apply before creative
  ones, each with its own intensity
- Full manual grading: Light, Color (temperature/tint), HSL wheels +
  per-colour controls, Curves, Detail (clarity/texture/sharpness/dehaze),
  Effects (bloom, lens flare, grain, vignette, chromatic aberration)
- **Denoise that works in preview and export**: temporal previous-frame
  blend plus spatial bilateral luma and a dedicated chroma-noise pass
- Single-clip **trim** with dual handles — playback loops inside the trim
  and exports bake it in. Playback **speed** 0.25x–2x in the editor,
  baked into exports too
- **Timeline**: stitch clips in order, reorder, split at midpoint, trim
  and speed-ramp each clip, add looping background music (Opus/MP3/FLAC),
  and export the whole thing with every clip's saved grade baked in
- **Text overlays**: caption text/size/position, live over the preview,
  burned into exports
- Custom aspect ratios — presets (3:4, 4:3, 16:9, 9:16, 1:1, 2.39:1) plus
  your own, with Fit / Fill / manual pan-and-zoom reframing for open-gate
  footage
- Export page with real tuning: output (BT.709 SDR / BT.709 / BT.2100 HLG /
  BT.2100 PQ), H.264 or HEVC, quality Original–Low, bitrate Source or a
  custom slider, frame rate, resolution, audio keep/none, destination
  folder (default `Movies/McLogsome`) and an editable file name. Exports
  land in a queue & history with live render fps, frames and ETA
- Per-video autosave (Resume or Start new), proxy cache built on open so
  grading starts instantly

## Status

v0.5.0 adds per-clip mute, music volume, proxy-based preview playback
and adaptive preview denoise on top of the timeline (stitch, split,
per-clip trim/speed, background music), text overlays and the quality
pass (denoise rework, anti-banding dither, VBR exports). On the roadmap:
10-bit HEVC export and real HDR output transforms. See
[TODO.md](TODO.md).

## Install

Grab the APK from [Releases](https://github.com/iluvfreebees/mclogsome/releases),
sideload it (arm64-v8a, Android 8+), allow video access, then add your LUT
folders from the gear icon on the home screen.

## Build

Requirements: JDK 17+, Android SDK 36, Gradle wrapper included.

```bash
./gradlew assembleDebug
./gradlew assembleRelease
```

Release builds pick up signing from
`~/.config/mclogsome/release.properties` when present (kept outside the
repo), and stay unsigned otherwise.
