# McLogsome TODO

## Current batch

- [x] LUT previews load faster (fast parser, bounded cache, limited parallelism)
- [x] Selected LUT shows a highlighted outline
- [x] LUT picker scrolls horizontally (swipe sideways like a scroller)
- [x] Heart icon subtle: outline only, smaller, no filled circle background
- [x] Remove the Import .cube button from the LUTs tab (folders live in Settings)
- [x] Tool toggles become icon + label (bottom style), not rectangle chips
- [x] Crop tab: aspect presets + custom ratio, Fit/Fill, zoom, pan X/Y
- [x] Denoise gets its own tab (separate from Detail)
- [x] HSL tab: rainbow wheel(s), per-colour discs, Hue/Saturation/Luminance per colour with colour picker
- [x] Colour tab temperature slider shows visible warmth (blue → orange gradient track)
- [x] Double-tap slider = haptic thock reset (already resets; add the heavy tick)
- [x] Thinner sliders (custom thin track)
- [x] Session autosave includes crop + HSL state
- [x] HSL color wheels: Shadows/Midtones/Highlights stacked vertically, big wheels, per-wheel Intensity + Luminance sliders
- [x] Bloom + Light streaks effects
- [x] Temperature slider at the top of the Color tab with visible warmth gradient
- [x] Effects rework: Glow/Fade removed, Bloom threshold+gain fixed, Lens flare replaces Light streaks, Bloom/Streak temperature sub-sliders, Grain size/roughness
- [x] Midtones + Pivot + Highlight compression in Light; Temperature/Tint moved out of Light to Color (Tint gradient, Kelvin readout)
- [x] Clarity/Texture/Sharpness reworked per Adobe model (midtone local contrast, thresholded unsharp)
- [x] Denoise preview-scale radius so it is visible in preview
- [x] Pinch zoom on video (pinch back out returns to original framing)
- [x] Drag handle above tabs (drag down collapse / up expand, follows finger 1:1)
- [x] Hold video 0.5s for original frame with haptic, no label

## Copied from the UNMCRAWSOME screen recording (1:1)

- [x] Proxy cache: background transcode on editor open (H.264, max 1280px) with "Building proxy cache N%" overlay, cached per video
- [x] Output pills in the editor (BT.709 SDR / BT.709 / BT.2100 HLG / BT.2100 PQ), saved per video
- [x] Compare button in the editor top bar (tap); hold-video peek at the original frame retained
- [x] Triple-tap video cycles the letterbox background (black / white / grey)
- [x] Separate Technical LUT repository in Settings + Technical LUT tab; applied before the creative LUT, own intensity, saved per video
- [x] Settings depth: Storage (proxy cache size + clear), shader-cache toggle, Diagnostics (internal log, share/clear)
- [x] Home entry cards: Timeline / LOG Gallery / Export Jobs (Timeline & Export Jobs show a roadmap dialog until those engines land)
- [x] Aurora wave background behind the home/library (dim teal→purple ribbons, static)
- [ ] Proxy actually drives timeline scrubbing (lands with the timeline milestone)
- [ ] Output pills drive the export transform (lands with the export render engine)
- Not copied (intentional): MCRAW/RAW modes and DCP repository — McLogsome is LOG-only

## Recently done

- [x] Negative ranges: Clarity, Texture, Dehaze, Sharpness, Vignette (-100..100)
- [x] 1D LUT black-and-white bug fixed (per-channel 1D baking)
- [x] Luma tone curve with gentle S-curve default
- [x] Frame counter on the seek timeline (Fcurrent/total)
- [x] Double-tap slider resets to default
- [x] Scroll-driven panel sizing; no Collapse button
- [x] Square (uncurved) video frame
- [x] Slider haptics, +/- value signs, snap-to-zero
- [x] Export button next to the video title (+ options sheet)
- [x] Panel expand/collapse + video resize animations
- [x] Settings page: accent colours, backgrounds, LUT folders
- [x] LUT folder library with live thumbnails + favourites
- [x] Resume vs Start new prompt with per-video autosave

## Roadmap

- [ ] Timeline editing: trim, split, stitch, text overlays, speed, music (Opus/MP3/FLAC)
- [ ] Export render engine (HEVC 10-bit / H.264) wired to the Export sheet
- [ ] Adaptive denoise quality (live preview vs export pass)
- [ ] Release signing + GitHub release APKs
