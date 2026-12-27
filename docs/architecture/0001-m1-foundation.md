# Architecture decision 0001: M1 foundation

**Status:** Accepted as the implementation direction; library integrations remain unapproved until proof-of-concept tests pass.  
**Date:** 2026-12-26

## Context

Argonautas aims to become a mobile creative studio spanning frame-by-frame animation and video editing. The initial target is an ARM64 Android phone, not a desktop workstation. The repository has design/audit material for three possible building blocks:

- ToonCraft: Rust animation model and renderer, with an Android Kotlin/Compose front end.
- alpha2: Rust composition and media engine with an Android AAR, but a preview-level mobile API.
- AndroidX Media3: Android media playback and transformation components.

Starting with all three creates unnecessary native build, ABI, GPU, memory and version risks before the product has a usable editor.

## Decision

### M1: Kotlin-first application

Build the first usable application with Kotlin and Jetpack Compose. Keep the project model, commands, history, persistence and file format in Kotlin modules with no Android UI dependency where practical.

Initial logical boundaries:

- `app`: Android entry point, navigation, permissions and lifecycle.
- `core/model`: project, canvas, layer, frame, cel and tool data.
- `core/editing`: editing commands, undo/redo and timeline operations.
- `core/storage`: project archive, atomic writes, journal and recovery.
- `feature/drawing`: canvas input and rendering surface.
- `feature/timeline`: frame/layer controls and playback.
- `feature/projects`: project library and project actions.

Create modules only when they contain code. A package boundary is acceptable before a Gradle module is justified.

### M1 acceptance criteria

- Create, open, rename and delete a local project.
- Draw and erase on a canvas.
- Add, rename, reorder, hide and delete layers.
- Create frames/cels, hold a cel across frames, and scrub the timeline.
- Display previous/next frame onion skin with adjustable opacity.
- Play a basic frame sequence.
- Persist edits incrementally and recover the last consistent state after a forced process death.
- Export a PNG and a numbered image sequence.
- No visible control may be a placeholder or a no-op.

### Project format

Use a versioned ZIP-based `.argonautas` archive with a manifest and asset payload. The manifest records schema version, canvas dimensions, frame rate, layer order, frame/cel references and asset hashes. Writes must be atomic: write a temporary archive, validate it, then replace the previous save. Keep a small recovery journal outside the archive while editing.

Do not serialize UI state as the source of truth. UI preferences may be stored separately.

### Engine integration gates

**ToonCraft:** First prove that the selected engine API can be built for Android ARM64, create a document, draw a stroke, save, reload and render it through a Kotlin-facing boundary. Pin an exact commit. Do not depend on unstable internal APIs without an adapter and tests.

**alpha2:** First prove AAR initialization, one still render, preview attachment/detachment and MP4 export on the target phone. Pin the AAR checksum and version. Treat mobile API changes as breaking until proven otherwise. Do not ship optional AI plugins until every model and asset license is reviewed.

**Media3:** Add only for a concrete media use case. Verify the exact stable artifact version in Google's Maven repository during CI. It is a media subsystem, not the editor's document model or complete multitrack engine.

Only one heavy renderer should be active at a time. Release surfaces and temporary buffers on lifecycle changes and memory pressure. Use proxies and bounded caches for large projects.

## Build and compatibility policy

- Target the user's Android 16 / API 36 device; use a compile SDK and Android Gradle Plugin combination documented as compatible at build time.
- Prefer JDK 17 where required by the selected Android Gradle Plugin.
- Pin Gradle, AGP, Kotlin, Compose and all AndroidX dependencies.
- Do not chase the newest version number blindly. A dependency update is accepted only after CI and device smoke tests.
- CI can validate compilation and JVM/unit tests. It cannot prove Vulkan, codec, stylus latency, thermal stability or GPU behavior on the user's phone.

## Risks and mitigations

| Risk | Mitigation |
|---|---|
| Native engines increase APK size and build fragility | Keep M1 Kotlin-first; integrate through adapters after isolated PoCs |
| GPU memory spikes | One active renderer, bounded bitmap cache, explicit surface release |
| App killed during editing | Atomic saves, journal and recovery tests |
| Engine APIs change | Pin versions/commits and maintain adapter tests |
| License obligations are missed | Maintain third-party inventory and review code, fonts, assets and models separately |
| UI looks complete while operations are missing | Acceptance tests for every visible control |

## License note

This decision does not choose Argonautas' outbound license. ToonCraft, alpha2, Media3 and their transitive dependencies retain their own license terms. A full dependency and asset audit is required before publishing a distributable release.
