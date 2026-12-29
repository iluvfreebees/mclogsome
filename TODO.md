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
- [x] Denoise/color-noise rework: temporal previous-frame blend (motion-masked, 3×3-averaged prev) + 5×5 bilateral luma + dedicated chroma blur — same shader in preview and export; queued exports auto-resume on launch
- [x] Single-clip trim: dual-handle range bar under the seek bar, playback loops inside the trim, exports bake the clip (session + job persisted)
- [x] Playback speed 0.25x–2x in the editor (detent at 1x), baked into exports via speed-changing audio/video effects; Share action on finished jobs
- [x] Text overlay: caption text/size/position in the Export page, live preview over the video, baked in at export via CanvasOverlay

## Copied from the UNMCRAWSOME screen recording (1:1)

- [x] Proxy cache generation (Transformer transcode, cached per video) — superseded: preview now always plays the full-res source (max quality, no proxy switching/DRS), so the editor no longer builds proxies on open; generation kept for a future timeline-scrubbing path
- [x] Output pills in the editor (BT.709 SDR / BT.709 / BT.2100 HLG / BT.2100 PQ), saved per video
- [x] Compare button in the editor top bar (tap); hold-video peek at the original frame retained
- [x] Triple-tap video cycles the letterbox background (black / white / grey)
- [x] Separate Technical LUT repository in Settings + Technical LUT tab; applied before the creative LUT, own intensity, saved per video
- [x] Settings depth: Storage (proxy cache size + clear), shader-cache toggle, Diagnostics (internal log, share/clear)
- [x] Home entry cards: Timeline / LOG Gallery / Export Jobs (Timeline shows a roadmap dialog until that engine lands; Export Jobs opens the real queue & history)
- [x] Aurora wave background behind the home/library (dim teal→purple ribbons; animated flowing version colour-sampled 1:1 from the reference recording)
- [x] Dedicated Export page with full tuning: source info, output, codec/quality/bitrate slider, frame rate, resolution, audio keep/none, destination folder, editable file name, size estimate; live render stats (progress %, render fps, frames done/total, elapsed, ETA)
- [x] Moving red/blue aurora waves behind the Export page
- [ ] Proxy actually drives timeline scrubbing (lands with the timeline milestone)
- [x] Output pills drive an actual output transform (HLG/PQ: shader OETF after linearize + BT.709→2020 primaries, BT.2020-tagged Main10 encode; SDR pills unchanged 8-bit)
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

- [x] Timeline v1: clip list with add/remove/reorder, playlist preview, composition export baking each clip's saved grade/trim/speed/caption; queued like single exports
- [x] Background music for timeline and single-clip exports: pick an audio file (Opus/MP3/FLAC…), loops underneath, volume 0–200%
- [x] Timeline per-clip trim/speed UI (expand a clip) + split at midpoint; clip trim/speed captured from the editor session at add time and persisted per clip
- [x] Bitrate "Source" copies the shot bitrate (probed via extractor/MediaStore size÷duration); Original = 100% of it, High/Medium/Low = 55/30/15%; Custom slider to 120Mbps
- [x] Export render engine (H.264 / HEVC via Media3 Transformer + custom GL grade effect, queue + history); 10-bit HEVC/HDR verified on S25+ (see Roadmap)
- [x] Denoise quality tiers Light/Standard/Heavy for luma + colour (Heavy: 7×7 taps, wider sigma, stronger temporal; slower, cleaner); adaptive preview scaling + dynamic resolution removed — preview is always full quality (supersedes the earlier adaptive/DRS approach)
- [x] Release signing + GitHub release APKs (signed with CN=iluvfreebees; keystore lives outside the repo)
- [x] 10-bit HEVC / HDR (HLG/PQ) output — verified on Galaxy S25+ (SM-S936U1) at full source resolution: direct plain-encoder factory (`c2.qti.hevc.encoder`, bypassing DefaultEncoderFactory which picks the size-capped `.hdr` variant or refuses the plain encoder), shader OETF (SDR white = 1000 nits), BT.2020/PQ/HLG tagging confirmed via MediaExtractor + ffprobe; pixel values match the SDR grade's PQ encoding

## Research notes

HDR / 10-bit (checked against Media3 1.8.0 jars):
- `Composition` has `HDR_MODE_KEEP_HDR`, `HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_MEDIACODEC/OPEN_GL`, `HDR_MODE_EXPERIMENTAL_FORCE_INTERPRET_HDR_AS_SDR`; `Composition.Builder.setHdrMode(...)` selects it. `C.ColorTransfer` has BT2100 PQ/HLG constants; `ColorInfo` carries transfer/range/matrix.
- Our grade shader ends with `clamp(color, 0.0, 1.0)` and LUTs expect 0..1 SDR — HDR needs that clamp removed plus an output transform (SDR→PQ/HLG OETF) at the end, and 16F render targets end-to-end.
- Preview path caps at RGB888 (default GLSurfaceView EGL config + SurfaceTexture). True 10-bit preview needs an RGBA10 EGL config and half-float FBOs. On the A52s test device none of this is verifiable (SDR panel, 8-bit H.264 samples) — do this work on the S25+ with a real 10-bit DirectLog clip.
- Encoder side: `VideoEncoderSettings.setEncodingProfileLevel` + HEVC Main10 capability query (`MediaCodecInfo.CodecCapabilities` profile levels, `COLOR_FormatYUV420Planar10` input) before promising 10-bit files.
- Output pills (BT.2100 HLG/PQ) currently only tag file names/job metadata; wiring them to real transforms should land together with the above.
