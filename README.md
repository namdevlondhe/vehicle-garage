# Vehicle Garage

[![CI](https://github.com/namdevlondhe/vehicle-garage/actions/workflows/ci.yml/badge.svg)](https://github.com/namdevlondhe/vehicle-garage/actions/workflows/ci.yml)
![Kotlin](https://img.shields.io/badge/Kotlin-2.0.21-7F52FF?logo=kotlin&logoColor=white)
![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)
![minSdk](https://img.shields.io/badge/minSdk-26-3DDC84?logo=android&logoColor=white)
[![License: MIT](https://img.shields.io/badge/License-MIT-blue.svg)](LICENSE)

**A complete Android app in Kotlin and Jetpack Compose, built with MVVM and Clean Architecture. Keep your cars in a
garage and see the safety recalls that cover them, using live data from NHTSA's public APIs.**

You can add a car by its VIN, which is checked on the device and then decoded online, or by year, make and model. The
app keeps every vehicle and its recalls offline, checks for new recalls twice a day in the background, and sends a
notification when one appears. Recalls that tell owners not to drive or to park outside are shown first, in red.

<p align="center"><img src="docs/demo.gif" width="320" alt="Adding a car by VIN, seeing its recalls, marking one done, adding a second car by make and model, then switching to dark theme"></p>

The GIF was recorded on an emulator against the live APIs with `scripts/record_demo.sh`. Every step is a real tap.

## Architecture

```mermaid
flowchart TB
    subgraph UI["UI layer: feature modules (Compose + ViewModel)"]
        G[feature:garage]
        A[feature:addvehicle]
        D[feature:vehicledetail]
        S[feature:settings]
    end
    subgraph Domain["Domain layer: core:domain (pure Kotlin)"]
        UC["Use cases<br/>DecodeVin · AddVehicle · ObserveGarage<br/>ObserveVehicleDetail · RefreshRecalls<br/>CheckAllRecalls · UpdateSettings …"]
        P["Ports<br/>VehicleRepository · RecallRepository<br/>CatalogRepository · SettingsRepository<br/>RecallCheckScheduler"]
        V[VinValidator]
    end
    subgraph Data["Data layer"]
        R["core:data<br/>offline-first repositories,<br/>error translation"]
        N["core:network<br/>Retrofit + kotlinx.serialization"]
        DB["core:database<br/>Room"]
        DS["core:datastore<br/>Preferences DataStore"]
        W["core:sync<br/>WorkManager + notifications"]
    end
    M["core:model (pure Kotlin)"]
    APP["app: Hilt graph, NavHost, theme"]

    APP --> UI
    UI --> UC
    UC --> P
    R -. implements .-> P
    DS -. implements .-> P
    W -. implements .-> P
    R --> N & DB
    W --> UC
    N --> API[("NHTSA vPIC + Recalls APIs")]
    UC & P & R --> M
```

**The dependency rule is enforced by the build.**
- `core:model` and `core:domain` are plain JVM modules, so Android classes don't compile there.
- Feature modules come from a convention plugin (`garage.android.feature`) that gives them `model`, `domain` and `designsystem`, but never `data`. A screen can only reach data through a use case.
- `app` is the only module that knows every feature. It wires them together through navigation callbacks, so features never import each other.

| Module | What it holds |
|---|---|
| `core:model` | `Vehicle`, `VehicleSpec`, `Recall`, `GarageItem`, `UserSettings` |
| `core:domain` | Use cases, repository interfaces, `VinValidator` (ISO 3779 check digit), `AppError` |
| `core:data` | `OfflineFirstVehicleRepository`, `OfflineFirstRecallRepository`, `CachedCatalogRepository`; maps Retrofit and IO errors to `AppError` |
| `core:network` | `VpicApi`, `RecallsApi`, DTOs and mappers, `NhtsaDataSource` |
| `core:database` | Room entities and DAOs. The garage counts open and urgent recalls in one SQL query. Schema exported to `schemas/` |
| `core:datastore` | `DataStoreSettingsRepository` |
| `core:sync` | `RecallSyncWorker` (`@HiltWorker`), `WorkManagerRecallCheckScheduler`, `RecallNotifier` |
| `core:designsystem` | Theme (light/dark), shared components, and `describe(error)` for user-facing error text |
| `core:testing` | In-memory fakes of every port, `MainDispatcherRule`, test data |
| `feature:*` | One screen each: a `ViewModel` exposing `StateFlow<UiState>` and one-off events, a stateless screen, a type-safe route |
| `build-logic` | Convention plugins shared by all modules (SDK levels, Compose, Hilt, feature wiring) |

### MVVM, the same way on every screen

- **State flows down.** Each ViewModel exposes one `StateFlow<…UiState>`, built with `stateIn(WhileSubscribed(5 s))` so it survives rotation. Screens are stateless composables that take that state plus callbacks, so tests and previews render them without a ViewModel.
- **Events flow up.** User actions are plain function calls. One-off results, such as "saved, open vehicle 7" or "removed, go back", travel through a `Channel` as events, not as state that has to be reset.
- **Offline first.** The Room database is the source of truth, and screens observe it. Network results are written into it, never shown directly. On the detail screen, cached recalls appear instantly. They are refreshed in the background only when the last check is more than 6 hours old, and a failed refresh shows a banner above the cached list.
- **Errors are domain types.** Repositories turn `IOException`, `HttpException` and decoding failures into `AppError` (`Offline`, `Server`, `VinNotDecoded`, `AlreadyInGarage` …). The UI turns those into text that says what to do next, through string resources.

## What the real API taught

Working against live data surfaced behaviour that a mock would have hidden. Each case is now covered by a test:

- **"No recalls" comes back as HTTP 400**, with a normal body (`{"Count":0,"Message":"Results returned successfully","results":[]}`). The data source treats a 400 with an empty `results` array as an empty answer; any other 400 is still an error.
- **vPIC answers every VIN**, even unreadable ones, with an error code and text. A spec is accepted only when a make, model and year came back, and the error text becomes the message the user sees.
- **The models list contains duplicates** (`Accord` twice for 2003 Honda), so models are deduplicated.
- **Most mistyped VINs never reach the network.** The 9th character is a check digit computed from the other 16, so one wrong character is caught on the device, which also says what the digit should be.

## Run it

Requirements: JDK 17 and the Android SDK (API 35). No API key is needed, because the NHTSA APIs are public.

```bash
./gradlew :app:assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

Or open the project in Android Studio and run the `app` configuration. `./gradlew :app:assembleRelease` builds a minified
(R8) APK signed with the debug key, about 2 MB, for trying the release build.

## Tests

```bash
./gradlew detekt unitTests
```

There are 50 tests. They all run on the JVM, using Robolectric where Android is involved, so CI needs no emulator.

| Area | What is covered |
|---|---|
| Domain | VIN validation, including real VINs, an `X` check digit, typos and normalisation. Garage ordering; recall ordering (open, then urgent, then newest); duplicate VINs; a failed recall fetch not failing the save; new-recall detection; settings driving the schedule |
| Network | MockWebServer serving **saved real NHTSA responses**: VIN decoding to a readable spec, unreadable VINs, recall dates and flags, duplicate models, the HTTP 400 "no recalls" quirk, server errors |
| Database | Open and urgent counts in the garage query, replacing a vehicle's recalls atomically, cascade delete, unique VIN |
| Data | Acknowledgements kept across refreshes, news reported only after the first check, transport errors mapped to `AppError`, makes cached for offline use |
| Sync | The worker notifies once per vehicle with new recalls, retries when every check failed, and Wi-Fi-only uses an unmetered network |
| ViewModels + Compose UI | Each screen's state machine, plus the rendered screen: VIN error messages, look-up and save, browse by make with exact-match selection, recall expansion and the toggleable "Mark as done" row, settings switches |

### Checked on a device

These were checked on an API 37 emulator, using both the debug build and the minified release build:
- adding by VIN and by make and model;
- 24 live recalls for a 2003 Accord;
- a model with no recalls;
- marking a recall as done;
- the background check, run through **Settings → Check all vehicles now**, posting "2 new recalls for 2003 HONDA Accord";
- tapping that notification to open the vehicle;
- dark theme.

## Data source

Vehicle data and recalls come from the U.S. National Highway Traffic Safety Administration:
[vPIC](https://vpic.nhtsa.dot.gov/api/) and the [Recalls API](https://www.nhtsa.gov/nhtsa-datasets-and-apis). This is a
sample app, not affiliated with NHTSA. Recalls are listed per make, model and year, so the app reminds users to confirm
with a dealer whether a recall applies to their exact VIN.

## License

[MIT](LICENSE) © 2026 Namdev Londhe
