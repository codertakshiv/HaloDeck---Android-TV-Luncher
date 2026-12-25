# HaloDeck Brand Guidelines — Minimal Deck

## Concept
**Minimal Deck** pairs a thin rounded-square outline (the **Halo**) with a symmetrical 2×2 grid of rounded-square tiles (the **Deck** of applications). Three primary tiles share the foreground tone while the bottom-right tile uses Slate Gray (or the active theme accent in Accent Edition).

## Official Colors

| Role | Name | Hex |
| :--- | :--- | :--- |
| Primary Dark Surface | Midnight Graphite | `#15181E` |
| Primary Light Foreground | Ice White | `#F4F7FA` |
| Secondary Accent Tile | Slate Gray | `#8B98A8` |
| Optional Theme Accent | Cyan Accent | `#27C6EC` |

## Vector Geometry (`120 × 120` ViewBox)
- **Outer Halo**: `x=18, y=18`, `width=84, height=84`, `rx=24`, `stroke-width=3`
- **Internal Deck Tiles**: `25 × 25`, `rx=4` at `(33, 33)`, `(62, 33)`, `(33, 62)`, and `(62, 62)`
- **Adaptive Icon Safe Zone**: Scaled to `0.82` inside `108dp × 108dp` so all corners remain inside the `66dp` Android adaptive icon safe circle.

## Typography
- **Wordmark**: `HaloDeck` (exact camelCase capitalization)
- **Typeface**: System sans-serif (`Roboto` / `Segoe UI` / `SF Pro`), `SemiBold` or `Medium` weight, balanced letter spacing (`0.4sp`).
- **Optional Tagline**: *Simple. Smart. Seamless.* (do not include inside small UI pills, app icons, or TV banners).

## Usage Rules
- Maintain clear space around the `84×84` outline (`18` units minimum on `120×120`).
- Minimum display size: `16dp` (in-app symbol), `48dp` (launcher icon), `320×180dp` (Android TV banner).
- Do not stretch, skew, add heavy drop shadows, neon glow, or orange accents.
- **Halo Remote** uses the same `120×120` outline (`18,18, 84×84, rx=24`) with a 4-way directional pad and center Slate Gray OK dot.
