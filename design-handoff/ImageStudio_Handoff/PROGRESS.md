# Progress

## P0 scope

- Extracted and checked the Glass Noir v12 archive; used the Home light/dark screenshots, library preview, v12 prototype Home and catalogue markup, design tokens, mapping and implementation spec.
- `core/ui/.../theme/GlassNoir.kt` provides dark/light palettes, gradients and panels. The existing Night Mode preference still resolves System, Dark and Light. The P0 theme applies within the Studio surfaces.
- `feature/main/.../components/GlassStudio.kt` implements Home, All Tools, the saved-tool entry and adaptive navigation. The catalogue uses the native grouped registry, PDF child routes, full search registry including SVG children, existing search matching, saved favorites and tool ordering. Grid/list preference persists locally.
- `MainContentImpl.kt` opens Studio from the existing launcher and retains the native launcher/reorder and shortcut controls through All Tools → Tool options → Organize tools. `MainTopAppBar.kt` shares the current Android picker, one-time source chooser and route sheet with Home. Clipboard intake, Settings, recent history and route callbacks remain native. Added localized-resource keys in `core/resources/src/main/res/values/strings_glass_studio.xml`.
- Home links to the existing native PDF tools. Ready to Upload, the new Batch Processing workflow and redesigned Settings/library internals remain future phases.

## Compatibility with the 4.2.0 design reference

The branch baseline is `af56900800`, on upstream parent `b0bca90113` (4.3.0-rc09). Current top-level grouping is Edit 10, Create 20, Image 11 on Android 8+ (10 on Android 7), Tools 18. The 4.2.0 presentation mapping is 10/19/12/14. Current Create includes Screenshot Framing. Tools adds Emoji Kitchen, SVG Tools, TIFF Tools and Arcade Games. The reference `SvgMaker` entry corresponds to Images to SVG under the current SVG Tools parent, alongside Editor and Optimizer. PDF still supplies 31 default options. The current native registry also merges SVG children and deduplicates all routes by ID. The UI derives routes and counts from that registry and the active filter.

## Checkpoint log

- Baseline `./gradlew :app:assembleFossDebug --no-daemon` passed before the P0 edits.
- `unzip -tq ImageStudio_Codex_GLM_Handoff.zip` passed.
- P0 implementation commit `8ad54749585cd9bed658ae39676a647322c2c301` on `redesign/glass-noir`.
- First build attempt encountered the shell sandbox's read-only Kotlin daemon directory. The authorized rerun encountered stale generated KSP snapshots in `:core:domain:kspFossDebugKotlin`. Moved the generated FOSS debug KSP caches to `/workspace/scratch/glass-noir-ksp.vRmj4t`.
- Post-change `./gradlew :app:assembleFossDebug --no-daemon` passed in 1m 40s (154 executed, 2308 up-to-date). The universal FOSS debug APK includes the Studio resources and both new Compose classes, exposes the existing launcher activity, and passed `apksigner verify --verbose` (v2, one signer). `git diff --cached --check` passed.
- Device smoke remains open. `adb devices` listed no devices, and the workspace Android SDK has no emulator installed.
