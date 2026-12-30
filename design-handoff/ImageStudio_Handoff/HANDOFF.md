## P1D — PDF Studio + test host repair (Build 10 candidate)

- Build 9 Android FOSS APK build job succeeded. Emulator actually started, but both Compose instrumentation tests failed before any assertions with ActivityScenario unable to resolve androidx.activity.ComponentActivity in the core UI test APK. Added explicit test-only activity manifest; no change to assertions or production Android manifest.
- PDF Studio follows original v7 design: existing native 31-entry catalogue, six dynamic groups, localized search and counts, Glass Noir hero cards, explicit Create/Open routes, preserved existing selected-file options and all native Screen route objects. Theme shared BasePdfToolContent and grouped native ImagesToPdf composer pages/output settings. No new paper-size, margin, page-number or OCR processing algorithm; use existing supported controls/routes.
- Home already exposes native Create PDF and PDF Studio shortcuts. Engines and all original component callbacks unchanged; resource XML parsed and callback/static route checks passed. Test versionCode 291. CI/build and actual instrumentation rerun pending.

## P1C — Image Editor and Before/After (Build 9 candidate)

- Follow original 12-stage handoff design only; editor and compare references: `design/IMAGE_EDITOR_SPEC.md` and `design/BEFORE_AFTER_SPEC.md`, previews `editor-dark.jpg` and `compare-dark.jpg`.
- Glass Noir native Single Edit shell, image tabs, framed media, grouped native tool/resize/output/scaling panels, labelled scrollable toolbar for crop/filter/curves/draw/erase, existing save and all editor flows. Compare uses native five modes, top scrollable labelled mode controls, framed viewport, explicit before/after source byte cards and existing zoom, slider, pixel comparison, swap, rotate, share/export. No new encoders, no new editor engine or unsupported text layer algorithm.
- VersionCode 290. Added focused Compose instrumentation checks for output-tab readiness and advanced-control expand/collapse, plus CI Android emulator smoke job. Test job is an actual check, not a claim of device validation. B8 compile was still running when this batch was prepared; B9 incorporates B8 source.
- Static checks: component callback references retained, actual compare mode enum used, no domain/component files altered. CI/app/device results pending. Inspect real logs before publication.

## P1B — Glass Noir processing batch (Build 8 candidate)

- Baseline c71a9cb2 (Build 7). User confirmed installation of persistent-signed Build 7 and successful Compress save. No changes to compression engine, original processing components, routes, or data.
- Reference: `ImageStudio_Codex_GLM_Handoff.zip`, `design/IMAGE_PROCESSING_SPEC.md`, `design/previews/compress-dark.jpg`, `design/DesignTokens.json`. Use existing native processing; original/output tabs, bounded 53dp thumbnails, gradient preview and section cards, actual source bytes and requested format (never fabricated saved size), advanced settings groups, native save and long-press options. Applied to Resize & Convert, Format Conversion and Limits Resize. Shared `GlassProcessing.kt` uses existing GlassNoir tokens, with responsive summary at large fonts.
- Incremented test versionCode to 289 and expanded FOSS debug push path filter to native feature/UI updates; no release signing changes in source.
- Static diff/resource/control checks passed; all original component callbacks and native control calls retained and engine files unchanged. Compile and device tests pending.
- Next: CI FOSS ARM64, re-sign final APK with persistent development certificate, verify package ID, code 289, signature and SHA-256. Install over signed B7 without uninstall, retain existing settings. Test Resize PNG with aspect lock and WebP output, Limits Resize, Format Conversion, undo/redo, save/share, EXIF, dark/light and prior Compress JPEG. Then native Editor/Before-After batch per design.

## DS-001 save-state repair (2026-12-23)

- User confirmed installed FOSS run #6 (`9e695c9b72ffd20528fb0999f6730bc737e31a01`): JPG saves, non-JPG formats remain in the save loading dialog. This reproduces after removal of background target encoding.
- Protected the existing save flow with request-aware finally cleanup and per-file save exception reporting; cancel invalidates the old request. No encoder, weight sizing algorithm, format selector, or save target behavior is replaced.
- Source investigation: the original WeightImageScaler uses up to 85 quality attempts and repeated 7% dimension reductions; some formats coerce requested quality to the same value or expose effort instead of quality. Heavy encoding remains a candidate cause, not a confirmed on-device diagnosis. A narrow algorithm optimization requires explicit agreement; do not claim this state cleanup resolves slow encodes.
- Static diff checks passed; compile and on-device testing outstanding. Verify save completion, errors/cancel, JPEG/PNG/WebP, same source and target, and actual saved files.

## DS-001 UI-only correction (2026-12-23)

- Starting head: `863863df13a884ca93ba159c514903eaf136ace0`. Restored `WeightResizeComponent.kt` byte-for-byte from pre-redesign checkpoint `977b70843659812b8a4138f194020a376b7ef530`. No engine changes.
- Retained Glass Noir preview, thumbnails, format and target controls, save/share/edit/copy and undo/redo; removed the added background target compression and output-preview tab. The displayed target is explicitly not a measured saved size. Advanced options remain available under an expandable section.
- Static checks: component byte equality, resource XML parsing and referenced string names, callback review, and git diff --check passed. Android compile and on-device behavior NOT verified: JDK 21 exists but Android SDK is not installed here.
- Next: dispatch FOSS ARM64 debug build on this revision and test JPEG at 500 KB, PNG, percent, switching images, save/share/copy, undo/redo, and dark/light. Check actual saved size and file opens. Do not start the next redesigned screen until this smoke test passes.

# DS-001 Compress screen handoff

Implementation commit `cb4983ef0ee2a3100fa4c24c239535df8fcbe449` on `redesign/glass-noir`, based on `977b708436`. Only the native Compress / Resize by Weight screen was redesigned with Glass Noir; the weight engine, all options/dialogs/actions and other screens are unchanged. Changed files are `WeightResizeContent.kt`, `WeightResizeComponent.kt` and `core/resources/src/main/res/values/strings_studio_compress.xml`. See `PROGRESS.md` for details.

- Validation: `git diff --check`, resource XML tag balance, and referenced resource/icon existence checks passed. Kotlin compilation and device validation are blocked in this Termux environment because `java`, `javac`, `kotlinc`, `gradle` and `adb` are not in PATH; no full Gradle build was run.
- Next: run `./gradlew :feature:weight-resize:compileFossDebugKotlin --no-daemon --console=plain` in a toolchain-enabled workspace, then smoke-test the Compress screen on a device (single/multiple selection, measured output, skipped/impossible targets, cancellation, save/share/copy/edit, insets, RTL, large text, light/dark/system).

# P0 corrections and P1A handoff

Latest implementation commit `2fef23719eac6617cc8da12df2f49767dfa5a05c` on `redesign/glass-noir`, based on remote `072db547ce`. P0 corrections and the app-owned native picker workspace are implemented. The working ARM64 GitHub Actions workflow is preserved. See `PROGRESS.md` for the change list.

- Verification: `./gradlew :feature:main:compileFossDebugKotlin --no-daemon --console=plain` passed (1m 20s). No fresh APK was assembled. No Android device was available for retesting.
- Next: use the existing FOSS Actions workflow on `redesign/glass-noir` and check card sizing, large fonts, blue selections, IME/system insets and catalogue search. From Home choose photos or long-press a supported catalogue card. Check system and alternate sources, cancellation, duplicate imports, review order, inaccessible files, compatible routes, Back/rotation and TalkBack. Source albums remain in the native source UI.
- Processing, editor, compare and Ready to Upload implementation remain deferred.

## Original P0 checkpoint

`redesign/glass-noir` implementation commit `8ad54749585cd9bed658ae39676a647322c2c301`. P0.1 and P0.2 implementation and build validation are complete. This handoff is committed separately. See `PROGRESS.md` for the list of changed files and the 4.2.0 mapping comparison.

- `./gradlew :app:assembleFossDebug --no-daemon` passed in 1m 40s using the existing JDK 21, Gradle 9.8.2 and Android SDK 37.2. APK: `app/build/outputs/apk/foss/debug/image-toolbox-4.3.0-rc09-foss-universal-debug.apk`. Launcher, Studio resources/classes and v2 signature verified.
- Next P0 step when an Android device is available: install that APK and verify startup, Home/All Tools/Favorites navigation, Dark/Light/System switching, search with native aliases, grid/list and favorite persistence, PDF and SVG child routes, picker/clipboard handoff, Back and Settings. Check phone/tablet, RTL, large text and TalkBack. Current blocker is the absence of a connected device or installed emulator.
- The original ZIP remains the design source. Restore the extracted reference files with `unzip -n ImageStudio_Codex_GLM_Handoff.zip -d design-handoff`. The mutable checkpoint files are tracked separately.

## B25 feedback checkpoint
VersionCode 305, on redesign/glass-noir following B24 commit 40a1e347a8f042b7eeb23edf7b361955e65cbb1d. Focused changes listed in PROGRESS.md. Verify build, native picker two media selection + remove and confirm, Compress Preview/Target/Format/Options, native save and other existing routes; inspect real gallery captures. Sign only a passing ARM64 build with the previous test certificate, not a Play production release.

## B27 feedback
VersionCode 307 after B26 commit 71bfb8d11d3bad3d79419a5c79f39cf8d3d4c3da. Verify full Android FOSS workflow and actual app-owned results for Home, Ready, Crop, conversion and other existing routes. Inspect Tools horizontal strip and ability to select PDF then switch Grid/List. Check explicit alternate system picker and permission denial on device. Keep same test signature; no production release or ads.

## B28
Build code 308. Shared workspace scaffolds, file entry, bottom bar, and PDF page removal redesigned; catalogue search only on explicit tap and improved spacing. Test keyboard absence at entry and repeat Tools tap, PDF removal using three-page synthetic fixture, original source preserved and actual export, crop/editor/conversion/Ready and batch regressions. Use audit inventory for further independent layouts, not cosmetic-only changes. No production Play/ads. Deliver only after verified tests, same test signature.

## B35 handoff checkpoint
VersionCode 315. User requested launch Home after closing, exact approved Resize & Convert preview layout/elastic selection, and full Games removal. Inspect changed files and exact GitHub Actions run for this revision, test actual native PNG export and process-death Home launch; test old data/shortcut migration. Check DEX for zero core/games and feature/arcade_games runtime descriptors. Compare size with signed B34 (175617574 bytes), inspect actual screenshots and sign with previous test certificate after verified build and tests. Retain Apache and all required notices; production distribution remains blocked pending license remediation. If a test fails, fix source or observed test-harness issue, never weaken functionality assertions.

## B66 · cb9cdca088707f69391d27eb0befbf4b83bf2ea1

Build 118 passed 29/29 jobs. The locally signed ARM64 test APK has versionCode 346 and SHA-256 b9fb4080cc895482ef36c7bfe2b8fd11caa8b4f86b3305feeee7e8e1fab9d367. Verified v2 signature, matching B64 certificate and package, and byte-identical payload entries against CI. The raw CI debug artifact has a different signer. No release published.

The direct cold-start smoke test launches the activity without the launcher category. Check the 310 ms splash exit by tapping the launcher icon on hardware with animations enabled and disabled. Time repeated cold starts and catalogue scroll frames before claiming a speedup. Test an in-place B64 upgrade on a spare device.
