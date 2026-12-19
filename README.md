# Is It AI?

An Android media-literacy quiz built in Kotlin and Jetpack Compose where players distinguish real photographs from AI-generated images, then inspect visual artifact annotations and source stories after every round.

## Architecture

- **UI layer (`ui/`):** Jetpack Compose with Material 3, edge-to-edge layout, light/dark Japandi palette (`ui/theme/`), Navigation Compose with bottom navigation (`ui/navigation/`), and interactive normalized-coordinate annotation overlays (`ui/components/AnnotationOverlay.kt`).
- **State layer (`viewmodel/`):** Three `ViewModel` classes (`GameViewModel`, `PackViewModel`, `SettingsViewModel`) backed by repository interfaces and Kotlin Coroutines/Flow so game rules, pack downloads, and user preferences are testable on the JVM with deterministic fakes.
- **Data layer (`data/`):**
  - **Offline core pack:** Twelve optimized WebP images and `content.json` ship inside `app/src/main/assets/` so the full quiz works with no network access.
  - **Optional remote packs:** `PackRepositoryImpl` downloads static JSON manifests and WebP packs from `BuildConfig.CONTENT_BASE_URL` (overridable via `-PcontentBaseUrl=...`), validates pack identifiers and file containment paths before writing to disk, and swaps temp directories atomically on completion.
  - **Persistence:** Jetpack DataStore Preferences (`UserPreferencesRepositoryImpl`) persists high scores, dark mode, and selected pack IDs.

## Tech Stack

- Kotlin 2.0.21, Jetpack Compose (Material 3), Navigation Compose
- Retrofit 2 + OkHttp disk cache + `kotlinx.serialization`
- Coil Compose for local asset and downloaded pack image loading
- Jetpack DataStore Preferences
- JUnit 4 + `kotlinx-coroutines-test` (JVM unit tests) and Compose UI tests (`androidTest`)

## Build and Test

Requires JDK 21 and Android SDK 36 (or Android Studio).

```bash
# Run JVM unit tests (26 tests across GameViewModel, PackViewModel, SettingsViewModel, and path safety)
./gradlew testDebugUnitTest

# Run Android Lint
./gradlew lintDebug

# Build debug APK
./gradlew assembleDebug
```

To point optional remote pack downloads at a custom static pack server at build time:

```bash
./gradlew assembleDebug -PcontentBaseUrl=https://your-host.example.com/packs/
```

## Fair Use and Attribution

Bundled core photographs and AI case studies carry photographer/creator attribution and educational commentary in `app/src/main/assets/content.json`. See `app/src/main/assets/fair_use_policy.txt` for the full non-commercial media-literacy fair use policy and removal contact details.

## License

Code is released under the [MIT License](LICENSE). Bundled third-party photographs remain the property of their respective copyright holders and are included strictly for non-commercial educational commentary.
