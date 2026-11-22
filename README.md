# TripBunch — Android

Independent native app (ADR-014). Spec lives in the backend/docs repo: `docs/`, `api/openapi.yaml`, `testdata/vectors/`.

## Modules

```
build-logic/convention      convention plugins: tripbunch.android.application | .library | .library.compose | .feature.ui, tripbunch.kotlin.jvm
app                         Application, MainActivity, root NavHost + bottom bar, hand-written DI (AppContainer)
designsystem                theme (generated tokens), components, icons, formatters, strings (generated)
core/model                  ids, Money, enums (pure Kotlin)
core/money                  split / convert / balance / settle (pure Kotlin, runs testdata/vectors)
core/sync                   public SyncRepository + use cases (in-memory placeholder)
feature/<d>/domain          d = user, trip, itinerary, expense, settlement, history (pure Kotlin)
feature/<d>/data            in-memory implementations, one public builder each
feature/<f>/ui              f = auth, trips, itinerary, expense, stats, members, history, settings, sync, update
```

## Generated sources (do not edit by hand)

```
python3 tools/generate_strings.py ../../docs/design-system/localization.json   # designsystem/src/main/res/values*/strings.xml
python3 tools/generate_tokens.py  ../../docs/design-system/tokens.json         # designsystem/.../theme/Tokens.kt
```
`strings_*_gaps.xml` hold copy missing from localization.json (TODO(design)): move them upstream, regenerate, delete.

## Placeholders

- Every `feature/<d>/data` repository is in-memory (`MutableStateFlow`) seeded from the wireframes, with a small write delay.
  Each method carries `// TODO(api): <operationId>`; swap for the generated OpenAPI client + Room.
- ponytail: `:core:database` (Room) and `:core:network` (openapi-generator, OkHttp, refresh `Authenticator`, 426 interceptor)
  are not created yet; add them when the API is wired. `:core:sync` has only the public `SyncRepository` + an in-memory outbox.
- `// TODO(setup):` marks platform integrations left as stubs: Credential Manager Google sign-in, CameraX + zxing QR scan,
  photo-picker QR decode, Crashlytics, WorkManager `SyncWorker`, App Links `assetlinks.json`, Be Vietnam Pro font,
  FileProvider for CSV attachments.
- Placeholder hooks: Google upgrade with id token `existing-account` simulates 409 IDENTITY_IN_USE; join token starting
  with `expired` simulates 410 JOIN_LINK_INVALID.

## Tests

`./gradlew :core:money:test` runs the shared money vectors (`core/money/src/test/resources/vectors`, copied from the spec repo).
Build: `./gradlew assembleDebug` (Gradle 8.11.1, AGP 8.7.3, Kotlin 2.1.0, JDK 17; `local.properties` needs `sdk.dir`).
