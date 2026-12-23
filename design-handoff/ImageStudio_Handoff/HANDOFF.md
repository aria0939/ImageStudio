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
