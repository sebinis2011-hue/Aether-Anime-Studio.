# Argonautas

**Android-first, free and open creative studio for 2D animation and video production.**

The repository is being renamed by its owner. Until that rename is confirmed, GitHub still identifies it as `Aether-Anime-Studio.`.

## Current milestone: M1 foundation

The first release is deliberately focused on a working mobile animation core:

- Local project creation, opening, renaming and deletion.
- Drawing canvas with pencil, eraser and navigation gestures.
- Layers, frame cels, holds and onion skin.
- Timeline playback.
- Incremental autosave and crash recovery.
- Portable project format, PNG export and image-sequence export.

No feature is considered complete merely because its button exists.

## Engineering decisions

1. Start with Kotlin and Jetpack Compose. Keep domain logic independent from UI.
2. Define a stable project model and portable file format before integrating rendering engines.
3. Evaluate ToonCraft's engine in an isolated proof-of-concept before adopting it.
4. Evaluate alpha2 separately for compositing and video timeline work. Its Android API is treated as preview until verified on a real device.
5. Use Android Media3 for media playback and supported transformation/export tasks, not as a substitute for a complete professional multitrack editor.
6. Add local AI only after the editing core is stable and model licenses, memory use and thermal performance are checked.

## Device-first constraints

The first target is a modern ARM64 Android phone with limited sustained thermal and memory headroom. The app must use bounded caches, release temporary bitmaps, avoid keeping full-resolution frame histories in RAM, and save incrementally.

## Project principles

- Free to use, with no forced watermark or subscription.
- Local-first; no account or cloud service required for core editing.
- Mobile-first UI that scales to tablets.
- Simple, Advanced and Pro workspaces change presentation, never project data.
- Third-party code, models, fonts and assets retain their licenses and attribution.
- No Fate or other protected franchise assets are bundled without permission.

## Repository map

The codebase will grow only when a module has a real responsibility. Planned boundaries are documented in [the architecture decision](docs/architecture/0001-m1-foundation.md).

## License

The project's outbound license is **not finalized**. Until the license review is complete, do not assume the repository grants redistribution rights. Third-party notices will be recorded separately.
