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

## P0 device feedback and P1A

- Fast-forwarded to remote `072db547ce6bb84b931181ee0977e6091b915dd8` before editing. The ARM64 GitHub Actions workflow is identical to that revision.
- Implementation commit `2fef23719eac6617cc8da12df2f49767dfa5a05c`. Home Quick Tools are 112 dp and catalogue grid cards are 124 dp at default font scale. Larger fonts can expand the cards. Studio now uses bounded copy, short summary string resources, blue theme roles, scrollable catalogue controls, and a direct search entry from Home and the Tools tab.
- Added `StudioImagePicker.kt` to the Studio Compose launcher. The app-owned grid shows imported URIs, order badges, filename search, sorting, previews and a selection tray. Review provides accessible move and remove controls. The source buttons launch Android's photo/folder picker and the existing preferred picker. The source dialog retains native alternate sources, album browsing, and permission handling. Supported catalogue cards offer direct intake by long-press with the relevant single/multiple mode.
- Selection review checks that each input opens and is nonempty. The compatible tool chooser reuses upstream `screenList`, favorites, history and search. Direct intake checks the selected tool against `screensFor` and passes the ordered URI arguments in one navigation. File metadata can be unknown. Source cancellation keeps the current selection, and exit asks before discarding the workspace.
- `./gradlew :feature:main:compileFossDebugKotlin --no-daemon --console=plain` passed in 1m 20s (43 executed, 331 up-to-date) after moving generated FOSS KSP caches aside to resolve the snapshot mismatch. `git diff --check` passed and the CI workflow diff was empty. No connected device appeared in `adb devices`.

## DS-001 Compress (WeightResize) Glass Noir

- Implementation commit `cb4983ef0ee2a3100fa4c24c239535df8fcbe449` on `redesign/glass-noir`, based on `977b708436`.
- Redesigned `feature/weight-resize/.../WeightResizeContent.kt` using Glass Noir theme/panels: compact header with back/zoom, preview card with fit/checkerboard and Original/Output tabs, ordered 53dp lazy thumbnails with selection state, measured Original/Actual output cards, settings panel with all existing controls, persistent bottom bar, safe insets, RTL mirroring, adaptive wide layout, 48dp targets and resource-backed labels.
- Extended `WeightResizeComponent.kt` without changing the weight engine: tracks original size/format, computes actual output through `WeightImageScaler.scaleByMaxBytes` with debounce/cancellation, decodes a bounded 2048px output preview, invalidates on selection/settings changes, and loads the selected image at original size so measured output matches saving. No estimated sizes are shown; metadata/format caveats are disclosed in the UI.
- Added `core/resources/src/main/res/values/strings_studio_compress.xml` (default English resources). Existing pickers, sheets, dialogs, undo/redo, share/copy/edit, EXIF, format/scale/preset controls and save behavior are preserved.
- Validation: `git diff --check` passed; XML resource tag balance and referenced `R.string`/icon existence checked statically. No Kotlin compile, Gradle build or device test was possible because `java`, `javac`, `kotlinc`, `gradle` and `adb` are absent from this Termux environment. No full build was run.
- Next: run `./gradlew :feature:weight-resize:compileFossDebugKotlin --no-daemon --console=plain` where the Android toolchain is available, then smoke-test single/multiple selection, target modes, real output stats/preview, skipped/impossible targets, save/cancel/share/copy/edit, insets, large text, RTL and light/dark/system themes.

## DS-001-FIX (CI compile errors)

- CI run `51026108126` (job `157553237785`) failed at commit `4576395cf`. The errors were still present at that commit; they were not fixed before this task.
- Root cause 1: `GlassNoir.Action` is a `Brush` (vertical gradient), but three `Modifier.background(...)` calls in `WeightResizeContent.kt` mixed it with a `Color` branch. The `if` had no common type, so Compose found no `background` overload (`No applicable candidate`). Fixed by wrapping the plain-color branch in `SolidColor(...)`, so both branches are a `Brush`. Added the `androidx.compose.ui.graphics.SolidColor` import. Design unchanged: the selected/primary branch still paints the same gradient.
- Root cause 2: `WeightResizeComponent.kt` read `_saveIfSmaller.value`. `fileController.savable(...)` returns a `ReadWriteDelegate<Boolean>`, which exposes `get()` and delegate operators, not a `value` property. Fixed by reading the existing public property `saveIfSmaller` (line 120) instead.
- Validation: `git diff --check` passed. No Kotlin compiler, Gradle or Android SDK was available here, so the module was not compiled; CI had to confirm the fix.

## DS-001 CI build (verified)

- A new `Image Studio FOSS ARM64 Debug` run, `51119683184` (run 5, attempt 1), was dispatched on `redesign/glass-noir` at commit `9ace43f8c8e2baa8f00a339649d6ce2e1f990f57`. An older run was not replayed.
- Result: success. All ten steps passed, including `Build FOSS debug APKs` and `Upload ARM64 FOSS debug APK`. The build needed no repair attempt.
- Artifact `image-studio-foss-arm64-v8a-debug` (id `17573880775`) contains `image-toolbox-4.3.0-rc09-foss-arm64-v8a-debug.apk`, 174,786,782 bytes. The artifact ZIP is 170,126,883 bytes and expires on 2026-12-29.
- Run URL: https://github.com/aria0939/ImageStudio/actions/runs/51119683184
- The four DS-001-FIX corrections compile with no further change. Device smoke testing of the Compress screen is still open.

## DS-001 UI-only correction (2026-12-23)

- Starting head: `863863df13a884ca93ba159c514903eaf136ace0`. Restored `WeightResizeComponent.kt` byte-for-byte from pre-redesign checkpoint `977b70843659812b8a4138f194020a376b7ef530`. No engine changes.
- Retained Glass Noir preview, thumbnails, format and target controls, save/share/edit/copy and undo/redo; removed the added background target compression and output-preview tab. The displayed target is explicitly not a measured saved size. Advanced options remain available under an expandable section.
- Static checks: component byte equality, resource XML parsing and referenced string names, callback review, and git diff --check passed. Android compile and on-device behavior NOT verified: JDK 21 exists but Android SDK is not installed here.
- Next: dispatch FOSS ARM64 debug build on this revision and test JPEG at 500 KB, PNG, percent, switching images, save/share/copy, undo/redo, and dark/light. Check actual saved size and file opens. Do not start the next redesigned screen until this smoke test passes.

## DS-001 save-state repair (2026-12-23)

- User confirmed installed FOSS run #6 (`9e695c9b72ffd20528fb0999f6730bc737e31a01`): JPG saves, non-JPG formats remain in the save loading dialog. This reproduces after removal of background target encoding.
- Protected the existing save flow with request-aware finally cleanup and per-file save exception reporting; cancel invalidates the old request. No encoder, weight sizing algorithm, format selector, or save target behavior is replaced.
- Source investigation: the original WeightImageScaler uses up to 85 quality attempts and repeated 7% dimension reductions; some formats coerce requested quality to the same value or expose effort instead of quality. Heavy encoding remains a candidate cause, not a confirmed on-device diagnosis. A narrow algorithm optimization requires explicit agreement; do not claim this state cleanup resolves slow encodes.
- Static diff checks passed; compile and on-device testing outstanding. Verify save completion, errors/cancel, JPEG/PNG/WebP, same source and target, and actual saved files.

## P1B — Glass Noir processing batch (Build 8 candidate)

- Baseline c71a9cb2 (Build 7). User confirmed installation of persistent-signed Build 7 and successful Compress save. No changes to compression engine, original processing components, routes, or data.
- Reference: `ImageStudio_Codex_GLM_Handoff.zip`, `design/IMAGE_PROCESSING_SPEC.md`, `design/previews/compress-dark.jpg`, `design/DesignTokens.json`. Use existing native processing; original/output tabs, bounded 53dp thumbnails, gradient preview and section cards, actual source bytes and requested format (never fabricated saved size), advanced settings groups, native save and long-press options. Applied to Resize & Convert, Format Conversion and Limits Resize. Shared `GlassProcessing.kt` uses existing GlassNoir tokens, with responsive summary at large fonts.
- Incremented test versionCode to 289 and expanded FOSS debug push path filter to native feature/UI updates; no release signing changes in source.
- Static diff/resource/control checks passed; all original component callbacks and native control calls retained and engine files unchanged. Compile and device tests pending.
- Next: CI FOSS ARM64, re-sign final APK with persistent development certificate, verify package ID, code 289, signature and SHA-256. Install over signed B7 without uninstall, retain existing settings. Test Resize PNG with aspect lock and WebP output, Limits Resize, Format Conversion, undo/redo, save/share, EXIF, dark/light and prior Compress JPEG. Then native Editor/Before-After batch per design.

## P1C — Image Editor and Before/After (Build 9 candidate)

- Follow original 12-stage handoff design only; editor and compare references: `design/IMAGE_EDITOR_SPEC.md` and `design/BEFORE_AFTER_SPEC.md`, previews `editor-dark.jpg` and `compare-dark.jpg`.
- Glass Noir native Single Edit shell, image tabs, framed media, grouped native tool/resize/output/scaling panels, labelled scrollable toolbar for crop/filter/curves/draw/erase, existing save and all editor flows. Compare uses native five modes, top scrollable labelled mode controls, framed viewport, explicit before/after source byte cards and existing zoom, slider, pixel comparison, swap, rotate, share/export. No new encoders, no new editor engine or unsupported text layer algorithm.
- VersionCode 290. Added focused Compose instrumentation checks for output-tab readiness and advanced-control expand/collapse, plus CI Android emulator smoke job. Test job is an actual check, not a claim of device validation. B8 compile was still running when this batch was prepared; B9 incorporates B8 source.
- Static checks: component callback references retained, actual compare mode enum used, no domain/component files altered. CI/app/device results pending. Inspect real logs before publication.

## P1D — PDF Studio + test host repair (Build 10 candidate)

- Build 9 Android FOSS APK build job succeeded. Emulator actually started, but both Compose instrumentation tests failed before any assertions with ActivityScenario unable to resolve androidx.activity.ComponentActivity in the core UI test APK. Added explicit test-only activity manifest; no change to assertions or production Android manifest.
- PDF Studio follows original v7 design: existing native 31-entry catalogue, six dynamic groups, localized search and counts, Glass Noir hero cards, explicit Create/Open routes, preserved existing selected-file options and all native Screen route objects. Theme shared BasePdfToolContent and grouped native ImagesToPdf composer pages/output settings. No new paper-size, margin, page-number or OCR processing algorithm; use existing supported controls/routes.
- Home already exposes native Create PDF and PDF Studio shortcuts. Engines and all original component callbacks unchanged; resource XML parsed and callback/static route checks passed. Test versionCode 291. CI/build and actual instrumentation rerun pending.

## P1E — Library, Settings, Onboarding and native save/batch shells (Build 11 candidate)

- B10 compile found one nullable Screen.icon mismatch in PDF catalogue; fixed with existing PDF file icon fallback. Build 11 includes all B10 UI and test manifest changes.
- Library uses actual favorite tools, native recent tools (respects history preference), native workflow-entry shortcuts and real save statistics. Settings keeps every category, search, toggle and callback. First launch offers three skippable steps and real System/Dark/Light theme selection applied via the existing settings manager, retaining native FOSS update options. Usage statistics, save destination and Batch Rename adopt Glass Noir; native operations and confirmations unchanged.
- True global ordered batch workflow/preset persistence, new Ready-to-Upload validation and a new export review engine are not present in the existing native routes; they are not simulated or claimed complete. This batch stays within the approved UI redesign scope.
- VersionCode 292, compile/emulator smoke and signed update verification pending. No new signing key, package ID or engine changes.

## Build 12 compile repair

- B11 compile failed only on two onboarding toggle callback signatures. Restored the original lambda adapters for PreferenceRowSwitch; existing toggle behavior unchanged. VersionCode 293; cumulative compile and smoke pending.

## B12 verification and full-app visual QA

- B12 verified: generated ARM64 APK, two Compose smoke tests passed on Android 35 emulator; signed update has same persistent B7 signer, package and versionCode 293. Full-app device-wide launch, onboarding, screenshot and phone testing are separate checks. Added x86_64 full app launch and screenshot capture to emulator job; no app source or version change. No new release APK required for test-only commit.

## B13 — visual identity first pass (candidate)
- Source baseline 727d022dbdf119795b44ace55f71f0935f45b82f. Owner approved exact design fidelity, a distinct product and eventual AdMob. Last B12 actual 12-section comparison revealed compact Home, old launcher identity, settings contact-first, and unsolicited upstream Telegram promotion.
- Rendered the actual approved original SVG art as crisp native PNG resources (hero inherits fill:none from original prototype). Branded launcher/splash/title; same test application ID/signing setup, versionCode 294. Refined Home spacing, title size, hero, search hint, 102dp tiles and equal-width navigation; adaptive large fonts and native routes remain. Default search and compact categorized Settings matches prototype; existing opt-out settings remain. Upstream optional community promotion no longer interrupts editing, credits kept accessible at end of settings. Original copyright headers and LICENSE unchanged.
- Product roadmap documents real functional differentiation (Ready to Upload, true ordered batch and shared export), separate production app ID/authorities/privacy/signing and test-only AdMob/consent gates. These are pending, not simulated. CI compile/real emulator reference-sized screenshot verification pending.

## B14 — distinct Ready to Upload workflow (candidate)
- Adds a native guided single-image Ready to Upload entry matching the approved Home card. Uses existing WeightImageScaler/ImageGetter/ImageScaler, no changes to engine or ordinary Resize by Weight.
- Format JPG/PNG/WEBP, max width/height/KB, aspect-preserving no-upscale fit; validates actual encoded MIME, dimensions and bytes via BitmapFactory, shows real preview and output facts. Invalid limits/failed encode never show a success or enable saving. Uses Android CreateDocument to request a new destination, rejects exact source URI, writes the verified bytes through existing FileController and checks saved size and read-back byte equality. Metadata not copied, no original replacement/deletion. Cancellation is supported during preparation.
- First independent product capability, not complete ordered batch workflow. New pure requirement validation tests and real emulator route check from synthetic photo to saved-and-verified result with original SHA check. Other native routes remain. VersionCode 295, same test application ID/signing; compile/testing pending.

## B15 — genuine Batch Studio with ordered workflow (candidate)
- Added unique native BatchStudio route id 93 (Home, All Tools banner/catalogue, compatible image-picker actions, Library); old routes and ids untouched. Reuses native ImageGetter, scaler, rotate, grayscale filter provider and weight encoder; ordered Resize-to-fit, 90/180/270 rotation, grayscale; per-file final actual MIME/dimensions/bytes verified. User-controlled byte ceiling, configured native JPEG background and metadata stripping disclosed. Source count <=20, decoded input <=24 MP each, total prepared bytes <=32 MiB to avoid unbounded session memory. No silent truncation, independent errors, sequential processing, cooperative cancel retains completed results.
- Real setup/queue tabs inspired by original reference, thumbnails/order controls; local v1 config-only named presets (up to 20, no media/URIs); user explicitly chooses new document for individual verified output or deterministic stored CRC ZIP of verified outputs, check destination size and byte equality, reject exact source URI. No automatic original writes. Session prepared outputs not durable across process death (preset configs persist); private media not logged. Default native editor/weight mode unchanged. No production ads or upload.
- Added domain recipe order/preset/archive unit tests and actual emulator flow from picker to ZIP: validates CRC, ordered names, JPEG dimensions/bytes and unchanged fixture SHA. CI 45-minute emulator timeout for expanded QA. VersionCode 296; compile and real tests pending.

## B16 compile repair
- B15 compile failed because root navigation could not access internal BatchStudioContent across Gradle module boundaries. Made composable public like existing WeightResizeContent; no behavior change. VersionCode 297, CI pending.

- B14 actual emulator Ready-to-Upload verified image creation succeeded; test harness failed at Android DocumentsUI uppercase SAVE label. Use observed exact control and clean up abandoned external task before the next test. Keep save/readback and source-hash assertions. QA-only change, same app versionCode 297.

## B18 — studio-wide verified export review (candidate)
- Owner explicitly deferred AdMob and all store/publication preparation; roadmap updated. Design freedom granted for real product improvements, no policy concealment.
- Shared native StudioExportReview composable presents actual bytes, format, dimensions, optional original bytes/dimensions and measured reduction/growth, editable safe basename (fixed extension), verified state and new-document destination note. Actual facts only, never estimated savings. Dedicated Ready to Upload Requirements / Export & save tabs with original/actual preview comparison and real encoded metrics. Save still writes the exact verified encoded bytes; successful readback separate from preflight. Existing ordinary compressor untouched.
- Batch now builds the actual ZIP first and opens the same shared review with exact ZIP byte count and verified entry count. It saves the very same prepared bytes (no re-zip) with existing readback and original guard, clears archive on configuration changes and stays within defined session memory caps. Individual exports retained. Native product-specific review, not a cosmetic folder dialog.
- Added safe filename/facts unit tests, real Android preview tabs/ZIP review checks. VersionCode 298, same test application ID/signing, CI pending. No new ad or market code.

## B19 — independent editor workspace (candidate)
- Owner approved Home as already distinctive; preserve it. Replace inherited AdaptiveLayoutScreen chrome on Single Edit with an actual native creative-editor workspace: fixed explicit Image editor header and dimensions, persistent canvas with real original/processed toggle, compact labeled Creative / Resize / Export / Details inspector, user-selected operation tiles (crop/filter/curves/draw/erase), native transform bar, persistent undo/redo/pick/save bar, responsive wide canvas + inspector and keyboard-aware compact layout.
- Keeps all existing editing callbacks, crop/filter/draw/erase/curve sheets, native presets, RAW develop, resize/scale and format/quality, EXIF, reset, compare, zoom, share/copy/edit handoff, one-time picker and destination, undo/redo/cancel/save; no engine rewrite and no new forced output algorithm. Creative panels only display actual available tools. Save uses native verified-by-existing engine flow; no false claim of completed shared review for this legacy editor.
- Gallery emulator QA updated to exercise actual editor tabs. Home unaffected in this commit. No ads or production/store work. VersionCode 299; CI pending.

## B20 — verified document export and editor compile fix
- B17 actual UI showed prepared JPEG met the requirements, but the save verification failed. Fix the new-document path to write and compare exact bytes on the original SAF URI, without translating it into a MediaStore URI or depending on provider size metadata. Bounded byte readback; usage history only after successful verification with actual format/size. Keep source guard and separate save failure from encoding failure.
- B17 actual batch screenshot showed search input matching Batch processing; target the actual banner subtitle instead. Keep real workflow, rotation, CRC, size and original hashes in QA.
- B19 compiler rejected implicit BoxWithConstraints maxHeight inside Column: compute compact canvas height outside Column. No change to Home, no ads/store preparation. VersionCode 300; repeat CI and real emulator tests.

## B21 — document-first PDF workspace
- Remove the inherited adaptive root chrome. Independent Workspace and PDF tools tabs: direct create/open/pick native actions, task-focused category overview with live counts, then separate searchable categorized tool catalog. All existing PDF route options and file-first selection sheet are retained, no fake document functions. Back from catalog returns to workspace. Home unchanged. Add real PDF workspace/catalog/create-route screenshot QA. VersionCode 301; CI pending.

## B22 — resize and conversion workbench
- Three native processing routes (Resize & Convert, Resize by Limits, Format Conversion) now use an independent shared fixed canvas/scrolling inspector workspace, compact focus preview mode, wide two-pane layout, fixed save/repick controls and explicit alternate source/output options. Preserve all real component operations, original/output tabs, metadata, RAW, undo/redo, batch selection, native save and other dialogs. Home unchanged. VersionCode 302.

## B23 — visible save confirmation and actual output verification
- B21 real Android: all 12 JUnit tests passed; Batch workflow and ZIP export passed, including CRC, rotated geometry, cap and unchanged originals; PDF workspace, catalog and create route passed. Ready screenshot after save was byte-identical to pre-save review, where status was above scroll viewport; editor route opened but QA searched for wrong Resize label. B23 keeps success, failure and cancellation confirmation visible above persistent save button; retry after canceled destination, Save another copy after success, explicit destination-cancelled state. QA captures the Android destination, checks displayed success and pulls actual JPEG to validate dimensions, bytes and original source SHA. Editor QA uses observed Resize output label. VersionCode 303.

## B24 — processing action strip crash fix
- B23 actual gallery passed Ready to Upload, including pulled JPEG 51,239 bytes at 768×512 and unchanged originals; batch actual ZIP and editor/panel/PDF routes passed. Conversion workbench crashed to the native exception screen with IllegalStateException. All three native action slots already used their own horizontal scroll; the new outer horizontal scroll supplied unbounded width. B24 bounds each existing action strip and moves alternate sources/Save options into an explicit menu. Compose regression test nests a native horizontally scrolling action strip to exercise the exact constraint and verify save/source callbacks. Run all three conversion routes separately; collect expanded native exception detail and isolated logcat on crash. Home unchanged. VersionCode 304.

## B25 — user feedback: focused compression, media intake, elastic navigation
- B24 was tested by the user; old compression inspector and app-owned picker remained too close to the upstream layout. Replace single long inspector with four independent bottom dock modes (Preview, Target, Format, Options), compact photo summary, persistent save/repick, new empty-state start workflow. Existing weight component and native format/metadata/scale/preset/undo/share/selection/saving callbacks survive. Separate panel-local scrolling for constrained screens, no scrolling from one category to the next.
- Non-gallery media chooser gets compact album menu, optional extra-formats access notice rather than intrusive warning, top search/filter and spaced photo tiles with accessible filenames, persistent ordered selection tray with removal/clear and Pick action. Gallery mode, native media engine, semantic search, permissions, filters and storage unchanged.
- Home layout unchanged: only the selected destination indicator uses two spring phases to stretch and settle while moving between tabs; RTL-aware; accessible static fallback for larger fonts and rail. VersionCode 305. Static diff/XML/Python checks; real emulator and compile pending. Existing B24 exact signed build published as experimental prerelease. No ads or Play distribution.

## B26 — B25 actual Android feedback and QA correction
- B25 run 51493360647 compiled; app-owned native picker loaded, selected both fixtures, showed ordered tray and removed one successfully. Format tab separated from Target, Ready JPG and Batch ZIP readback passed, editor/PDF/resize/limits/format routes passed. Compress QA clicked the duplicated JPG summary which opened zoom, not the actual format chip. Correct the ambiguous summary label and make only explicit zoom button clickable. Target pane now uses available vertical space for a photo-first canvas, with size inspector immediately above the fixed dock; compact/IME uses bounded scroll. Preview mode expands its actual canvas. Native batch rename QA was blocked by periodic upstream donation dialog, observed actual UI XML; close that modal in isolated QA without changing manual upstream donation/credits. VersionCode 306; new compile and real Android smoke pending.

## B27 — horizontal Glass Tools and shared image selection
Based on verified B26 (71bfb8d11d3bad3d79419a5c79f39cf8d3d4c3da), versionCode 307.
- GlassStudio: separate pinned, scrollable single-row category strip and compact segmented Grid/List; spaced clipboard and overflow actions. Filter/order/favorites and Home navigation preserved.
- Common ImagePicker opens the app-owned B26 selector for standard single/multiple routes on supported Android; Home Browse, Ready and Batch use that same entry. Explicit system, gallery, files, camera and folder source choices remain; saved picker preference prioritizes alternatives. No additional permissions. Image-specific empty widget now uses a shared Glass surface.
- QA exercises horizontal strip, PDF selection across Grid/List, native single and multiple picker confirmation including Ready and Crop, with existing export and route verification.
- Static diff and Python syntax checked; compilation and emulator verification pending.

## B28 — workspace-wide UI audit and PDF document tools
Based on B27 verified commit 66af3940411c6e05ee457cb5339b2033280e1db5, code 308. Removed programmatic search autofocus from catalogue navigation and added consistent 12dp vertical spacing. Reviewed registered route types and presentation entry points (B28_ROUTE_AUDIT.md). Shared adaptive and canvas/sheet workspaces now use compact pinned Glass workspace header, themed working region and inset portrait action dock. File intake uses one clear document hero in PDF routes. Remove PDF pages uses source card and clear keep/remove counts, portrait page thumbnails, manual selection/reset and original native save. Shell changes reach many route families but specialized controls/direct screens still need specific review. Static diff/XML/QA syntax checks; compile and emulator pending.

## B35 — focused Resize & Convert, cold-start and Games retirement
Based on B34 verified application source (73b7eeda45e154f56f3d5dad0b5066e51429dc62), including QA-only branch checkpoint cd1d7d40eafd9873611e6c6b418eac05c6ffc4b5. VersionCode 315.
- New native fixed-image preview, size/format summary and four independent Resize, Format, Image, Options panels with spring-driven elastic indicators on the tabs and quick presets/format grids. Keep original picker, metadata, native image processing/format choices, save/share/compare/zoom, undo/redo and per-tab accessibility. Source and size estimates use real data.
- Cold process restoration discards previous navigation/loaded editor; same-process resume and recreation retain state. Retired Games runtime modules are not included in the app, routes removed, old saved ordering/shortcut IDs handled compatibly. Preserve normal settings, assistant and usage history. Prior signed B34 contains 1,089 unique game-package DEX descriptors; measure B35 to prove removal and actual size delta.
- Added real emulator re-launch after background process kill, actual Resize PNG export (384×256) with original SHA, tabs and negative Games search, settings-order/shortcut tests and geometry unit tests. Static checks completed; compile, tests, APK verification/signing and device screenshots pending. No production release.

## B66 · All tools and launcher

Commit cb9cdca088707f69391d27eb0befbf4b83bf2ea1 builds on B65. GlassStudio.kt and StudioCatalogueStyle.kt use 21 supplied vectors and two decorative PNGs in core/resources/src/main/res/drawable* (studio_catalog_*). Home composes sections lazily. Catalogue search reuses a bilingual index until configuration changes. ComposeActivity.kt animates the existing splash on launcher entry. gradle/libs.versions.toml increments versionCode to 346. No processing or export source changed.

[CI run 118](https://github.com/aria0939/ImageStudio/actions/runs/52832533756) passed all 29 jobs, including 77 unit and 14 connected tests, the focused catalogue and relaunch lane, and Persian light and dark checks. Inspected the emulator Home, All tools and PDF list screenshots. Physical-device launch timing and motion remain unmeasured.
