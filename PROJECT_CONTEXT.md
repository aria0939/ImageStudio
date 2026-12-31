# Image Studio project context

Baseline: [B66](https://github.com/aria0939/ImageStudio/commit/cb9cdca088707f69391d27eb0befbf4b83bf2ea1) on `release/b66-all-tools`. Paths and behavior below were checked against this revision. Read the section for your task. Use the current checkout to verify any later differences.

## Architecture and entry points

| Task | Start with |
| --- | --- |
| App startup, share/edit intents, relaunch | [AndroidManifest.xml](app/src/main/AndroidManifest.xml), [AppActivity.kt](app/src/main/java/com/t8rin/imagetoolbox/app/presentation/AppActivity.kt), [ImageToolboxApplication.kt](app/src/main/java/com/t8rin/imagetoolbox/app/presentation/components/ImageToolboxApplication.kt) |
| Route identity, deep links, back stack | [Screen.kt](core/ui/src/main/kotlin/com/t8rin/imagetoolbox/core/ui/utils/navigation/Screen.kt), [HandleDeeplinks.kt](core/ui/src/main/kotlin/com/t8rin/imagetoolbox/core/ui/utils/helper/HandleDeeplinks.kt), [RootComponent.kt](feature/root/src/main/java/com/t8rin/imagetoolbox/feature/root/presentation/screenLogic/RootComponent.kt), [ChildProvider.kt](feature/root/src/main/java/com/t8rin/imagetoolbox/feature/root/presentation/components/navigation/ChildProvider.kt) |
| Home, catalogue, initial image selection | [GlassStudio.kt](feature/main/src/main/java/com/t8rin/imagetoolbox/feature/main/presentation/components/GlassStudio.kt), [StudioImagePicker.kt](feature/main/src/main/java/com/t8rin/imagetoolbox/feature/main/presentation/components/StudioImagePicker.kt) |
| Settings and persistence | [core/settings](core/settings), [AndroidSettingsManager.kt](feature/settings/src/main/java/com/t8rin/imagetoolbox/feature/settings/data/AndroidSettingsManager.kt), [AppHistoryRepositoryImpl.kt](core/data/src/main/java/com/t8rin/imagetoolbox/core/data/history/AppHistoryRepositoryImpl.kt) |
| Processing and storage | [core/domain](core/domain) for contracts, [core/data](core/data) for Android implementations and Hilt bindings, [lib](lib) for codecs and reusable engines, [AndroidFileController.kt](core/data/src/main/java/com/t8rin/imagetoolbox/core/data/saving/AndroidFileController.kt) for writes |
| Module boundaries and dependencies | [settings.gradle.kts](settings.gradle.kts), [ARCHITECTURE.md](ARCHITECTURE.md), [feature convention plugin](build-logic/convention/src/main/kotlin/ImageToolboxLibraryFeaturePlugin.kt), [version catalog](gradle/libs.versions.toml) |

- `AppActivity` hosts `RootComponent`. Decompose starts at `Screen.Main`, and `ChildProvider` constructs feature components. Home tabs use Compose state. Activity restoration from a previous process resets to Home and skips replaying the old intent.
- Feature state uses Compose state and component-scoped coroutines through [BaseComponent](core/ui/src/main/kotlin/com/t8rin/imagetoolbox/core/ui/utils/BaseComponent.kt). [BaseHistoryComponent](core/ui/src/main/kotlin/com/t8rin/imagetoolbox/core/ui/utils/BaseHistoryComponent.kt) handles tool undo/redo snapshots. Preferences and usage history use DataStore. Keep transient picker/dialog state and persisted settings in their existing owners.
- The Studio picker validates readable URIs and uses `screensFor` to route ordered inputs. [WeightResizeComponent](feature/weight-resize/src/main/java/com/t8rin/imagetoolbox/feature/weight_resize/presentation/screenLogic/WeightResizeComponent.kt) decodes inputs and delegates byte-target encoding to [AndroidWeightImageScaler](feature/weight-resize/src/main/java/com/t8rin/imagetoolbox/feature/weight_resize/data/AndroidWeightImageScaler.kt). Standard exports collect per-file results through `FileController.save`. Ready to Upload validates encoded bytes and uses `writeVerifiedBytes` to compare the saved document with the reviewed bytes.

## Design references

Use [GlassNoir.kt](core/ui/src/main/kotlin/com/t8rin/imagetoolbox/core/ui/theme/GlassNoir.kt) for shared tokens and surfaces, [GlassProcessing.kt](core/ui/src/main/kotlin/com/t8rin/imagetoolbox/core/ui/theme/GlassProcessing.kt) for tool controls, and [StudioCatalogueStyle.kt](feature/main/src/main/java/com/t8rin/imagetoolbox/feature/main/presentation/components/StudioCatalogueStyle.kt) for catalogue styling. Localized resources are under [core/resources/src/main/res](core/resources/src/main/res).

[ImageStudio_Codex_GLM_Handoff.zip](ImageStudio_Codex_GLM_Handoff.zip) is the original design reference. If the required previews or specs are absent, extract without overwriting existing files using `unzip -n ImageStudio_Codex_GLM_Handoff.zip -d design-handoff`. Read only the matching preview/spec. Use [PROJECT_CONTEXT.md in the design handoff](design-handoff/ImageStudio_Handoff/PROJECT_CONTEXT.md) for historical mapping and the upstream reference.

## Status and known limits

| Evidence | Status at B66 |
| --- | --- |
| Source and history | B66 reworks All Tools and launcher exit. B65 adds PDF shortcuts and odd/even page selection. |
| CI | [Run 52832533756](https://github.com/aria0939/ImageStudio/actions/runs/52832533756) succeeded for this SHA on `redesign/glass-noir`, including FOSS debug, selected unit tests, and All Tools/cold relaunch emulator checks. |
| Confirmed workflow limitation | The FOSS workflow's job guards require `refs/heads/redesign/glass-noir`. The guarded jobs skip `release/b66-all-tools`. |
| Historical status | The tracked handoff predates B66. Use it for prior decisions and test scenarios. Verify unchecked items against current source and CI before calling them open defects. |
| Unverified | Physical-device behavior, signed APK upgrade compatibility, Market release behavior and full feature/codec coverage were outside the B66 evidence reviewed here. These are verification gaps. |

## Build and tests

The pinned toolchain declares JDK 21, Gradle 9.8.2, AGP 9.5.3, Kotlin 2.5.0, minimum API 24, compile SDK 37.2, and target API 37. [FOSS CI](.github/workflows/android_foss.yml) installs `platforms;android-37.2` and `build-tools;36.0.0`. It uses an API 35 x86_64 emulator for smoke tests. Use the Gradle wrapper and select the check that matches the change.

| Scope | Command |
| --- | --- |
| FOSS debug APK | `./gradlew :app:assembleFossDebug` |
| Compression and Ready to Upload | `./gradlew :feature:weight-resize:testFossDebugUnitTest` |
| Export review and Persian display | `./gradlew :core:ui:testFossDebugUnitTest --tests '*StudioExportReviewTest' --tests '*PersianDisplayTest'` |
| Exact saved bytes | `./gradlew :core:data:testFossDebugUnitTest --tests '*VerifiedReadbackTest'` |
| Image Preview selection | `./gradlew :feature:image-preview:testFossDebugUnitTest --tests '*PreviewSelectionTest'` |
| Catalogue shortcut compatibility with an attached emulator/device | `./gradlew :core:ui:connectedFossDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.t8rin.imagetoolbox.core.ui.utils.navigation.ScreenShortcutTest` |
| Persian resource audit | `python3 scripts/qa/persian_resource_audit.py` |

For other feature checks, consult [the FOSS workflow](.github/workflows/android_foss.yml) and the affected module's `src/test` or `src/androidTest`. Cross-feature instrumentation and macrobenchmarks have dedicated [instrumentation-tests](instrumentation-tests) and [benchmark](benchmark) modules.

## Release

- [App build configuration](app/build.gradle.kts) defines FOSS/Market flavors, debug/release/benchmark build types, and APK ABI splits. B66 uses base application ID `ru.tech.imageresizershrinker`, with `.debug` for debug. Release APK processing uses shrinking and the optional 7-Zip APK optimization task.
- [Market CI](.github/workflows/android_market.yml) is manually triggered and uses configured signing secrets to sign release APK artifacts. Check the authorized signing identity before delivering an update intended to install over an existing build.
- Obtain separate authorization for product naming, final app ID, signing, ads, consent, and store publishing. Preserve [LICENSE](LICENSE), upstream attribution, and third-party notices. The historical [handoff](design-handoff/ImageStudio_Handoff/HANDOFF.md) records license remediation as a production distribution gate. Recheck that status before release.
