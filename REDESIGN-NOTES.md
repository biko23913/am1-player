# Prism Music — Dark Glass Redesign Notes

Apple Music-inspired "Dark Glass" visual transformation. **Strictly visual**: every
click handler, playback call, queue operation, permission flow, persistence write
and route is byte-identical to the previous version. No data models, no playback
logic, no media scanning, no playlist/queue behavior was touched.

## Design direction

Deep black canvas, layered charcoal surfaces, translucent glass with hairline
edges, artwork-adaptive accent color (unchanged Palette pipeline), restrained
gloss and atmosphere, springy touch feedback, refined navigation transitions.
The app continues to follow the system light/dark setting; the dark scheme is the
flagship look and Now Playing is (as before) always presented in dark glass.

## What changed (by file)

### Theme foundation
- `ui/theme/Color.kt` — added a dark-glass surface ladder (`GlassSurfaceLow/Mid/High`,
  `GlassOutlineSoft`) for layered charcoal depth on pure black.
- `ui/theme/Theme.kt` — dark scheme now maps the full M3 surface-container ladder
  (deepest → highest); added rounded `PrismShapes` shape system (8/12/16/22/28 dp)
  so dialogs, sheets and switches match the design language. Light scheme untouched
  structurally.
- `ui/theme/Type.kt` — tightened letter-spacing on display/headline/title styles for
  a more editorial, Apple-like feel. Sizes unchanged.

### Glass system (`ui/glass/`)
- `Glass.kt` — new `Modifier.glassPanel(...)`: translucent tint + hairline border for
  panels where a full backdrop blur would be too heavy.
- `GlassSlider.kt` — haptic tick when the user starts scrubbing (tap or drag), soft
  shadow on the scrub knob. Gesture math and seek callbacks unchanged.
- `SegmentedControl.kt` — softer track wash (`onSurface` 6%), elevated indicator
  pill with subtle shadow. Same spring slide, same selection callbacks.
- `MiniPlayer.kt` — play/pause crossfade+scale (AnimatedContent), springy press on
  both buttons via the existing `pressScale`, artwork shadow tinted by the accent,
  top specular highlight, 20 dp corners, and a continuously-animated hairline
  progress bar (no more 300 ms jumps). Expand/dismiss animation curves refined in
  `AppRoot`.
- `GlassTabBar.kt` — **unchanged** (liquid-glass capsule redesign from the previous
  iteration is kept as-is).

### Components (`ui/components/`)
- `Components.kt` — `PillButton` (filled) gets a soft accent-tinted glow shadow;
  `EmptyState` icon sits in a tinted circle; `ArtistRow` avatar gradient softened.
- `Artwork.kt` — 1 dp hairline overlay for crisp cover edges on dark glass; softer
  vertical placeholder gradient. All shapes/sizes preserved.
- `SongRow.kt` — while the row's song is playing, the duration label is replaced by
  three gently dancing accent-colored bars (pure visual; menu button unchanged).
- `SongMenuSheet.kt` — context sheet surface uses `surfaceContainer` (theme-aware).

### Screens
- `ui/navigation/AppRoot.kt` — transition curves unified on Material easing
  (FastOutSlowIn in, LinearOutSlowIn out); Now Playing sheet slides up 420 ms with
  fade; mini player / tab bar exits smoothed. All routing, BackHandler, accent
  production and status-bar logic untouched.
- `ui/player/NowPlayingScreen.kt` — Up Next bar is now a hairline glass panel;
  queue bottom sheet uses deep charcoal with 28 dp top corners; artwork card gets a
  40 dp shadow with accent spot-light and 22 dp corners; favorite heart springs
  (1.25→1 bounce) with a crossfade between outline/filled glyphs.
- `ui/player/PlayerControls.kt` — every transport button has springy press-scale;
  play/pause keeps its existing scale crossfade; time labels use tabular numerals
  (`tnum`) so digits stop jittering while seeking; idle icon brightness 0.45→0.55.
- `ui/player/QueuePane.kt` — rows are rounded; the current row gets a soft accent
  wash. Tap-to-jump and remove actions unchanged.
- `ui/player/LyricsPane.kt` — inactive lyric lines slightly dimmer for stronger
  active-line focus. Sync logic untouched.
- `ui/home/HomeScreen.kt` — shelf song cards get accent-tinted artwork shadows.
- `ui/library/LibraryScreen.kt` — unchanged (already consistent).
- `ui/search/SearchScreen.kt` — search field becomes a filled glass field
  (6% wash, focus accent border, 16 dp corners).
- `ui/settings/SettingsScreen.kt` — settings groups are now iOS-style inset cards
  (surface wash + hairline border). All toggles/pickers work exactly as before.
- `ui/detail/DetailScreens.kt` — album header sits on an accent-tinted atmospheric
  wash (matching the artist header, softened). Content/logic unchanged.

## Deliberately not changed
- `MainActivity.kt`, `PrismApp.kt`, everything in `data/` (repository, stores,
  lyrics parsing, models), everything in `playback/` (Media3 service +
  PlayerConnection), `util/Format.kt`, launcher icons, `AndroidManifest.xml`.
- No new dependencies were added (Haze, Coil, Palette, Media3, Navigation,
  Material 3 — same versions as before).
- Routes, function/class names and public APIs keep their original names.
