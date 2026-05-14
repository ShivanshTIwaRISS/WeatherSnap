# WeatherSnap 🌤️📸

A polished Android weather reporting app built with modern Android development practices.

## Features

- **Live Weather Search** — Search any city with autocomplete suggestions (cached to avoid redundant API calls)
- **Custom CameraX** — Built-in camera screen (no device camera intent) with live preview
- **Image Compression** — Captured images are compressed before saving, with original/compressed size display
- **Report Creation** — Combine weather snapshots with photos and notes into saveable reports
- **Saved Reports** — View all saved reports with full weather details, images, notes, and timestamps
- **Lifecycle Safety** — In-progress reports survive rotation and process death without data loss

## Tech Stack

| Category | Technology |
|---|---|
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Architecture | MVVM |
| State | ViewModel + StateFlow |
| Concurrency | Coroutines |
| DI | Hilt |
| Navigation | Navigation Compose |
| Network | Retrofit + Gson + OkHttp Logging |
| Database | Room |
| Camera | CameraX |
| Image Loading | Coil |

## API

Uses [Open-Meteo](https://open-meteo.com/) — **no API key required**.

- **Geocoding**: `https://geocoding-api.open-meteo.com/v1/search`
- **Weather**: `https://api.open-meteo.com/v1/forecast`

## Setup & Run

1. **Clone the repository**
   ```bash
   git clone <repo-url>
   cd WeatherSnap
   ```

2. **Open in Android Studio** (Hedgehog or newer recommended)

3. **Sync Gradle** — Android Studio will download all dependencies automatically

4. **Run the app** — Select a device/emulator and click Run (▶️)

> **Note**: Camera features require a physical device or an emulator with camera support.

## Project Structure

```
app/src/main/java/com/shivansh/weathersnap/
├── data/
│   ├── local/          # Room DB, DAO, Entity
│   ├── model/          # Domain models
│   ├── remote/         # Retrofit APIs & DTOs
│   └── repository/     # Repository layer
├── di/                 # Hilt DI modules
├── navigation/         # Nav graph & screen routes
├── ui/
│   ├── camera/         # CameraX custom camera
│   ├── report/         # Create report screen
│   ├── savedreports/   # Saved reports list
│   ├── theme/          # Material 3 theme
│   └── weather/        # Weather search screen
└── util/               # Image compression, weather codes
```

## Developer Judgment Challenge

### Problem
If the user selects weather → opens create report → captures a photo → enters notes → then rotates the device or backgrounds/reopens the app before saving, the in-progress report must still be recoverable without duplicates.

### Approach: SavedStateHandle Persistence

I use `SavedStateHandle` in `CreateReportViewModel` to persist all draft state across configuration changes and process death:

- **Weather snapshot**: Serialized as JSON and stored in SavedStateHandle. This ensures the exact weather data from when report creation started is preserved — never silently re-fetched.
- **Captured image path**: Persisted so the photo survives rotation.
- **Notes text**: Persisted keystroke-by-keystroke.
- **Draft ID (UUID)**: Generated once when report creation starts. Used to prevent duplicate saves — if `isSaved` is already `true` in SavedStateHandle, the save operation is skipped.

### Temp File Cleanup
- On successful save: the original (uncompressed) temp image is deleted; only the compressed copy is kept for the report.
- On discard (back navigation without saving): both temp files are cleaned up.
- Image files are stored in `filesDir/images/` (temp) and `filesDir/reports/` (permanent), preventing indefinite leaks.

### Tradeoffs
- **SavedStateHandle vs. Room draft table**: SavedStateHandle is simpler and sufficient for single-draft scenarios. A Room-based draft would be better if we needed multi-draft support or cross-device sync.
- **No ViewModel sharing**: Each screen has its own ViewModel. Data is passed via navigation arguments, keeping the architecture clean and testable.

## Bonus Features

- ✅ Unit tests for `WeatherRepository` and `WeatherViewModel`
- ✅ Debug-only network logging (OkHttp interceptor enabled only in `BuildConfig.DEBUG`)
- ✅ Offline fallback for saved reports (Room DB, reports viewable without internet)

## Testing

Run unit tests:
```bash
./gradlew test
```

## License

MIT License
