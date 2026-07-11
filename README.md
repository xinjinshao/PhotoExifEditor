# Photo EXIF Editor

Photo EXIF Editor is a Kotlin + Jetpack Compose Android app for reading and editing photo metadata. It focuses on the EXIF fields people most often need to fix: date taken, GPS location, camera make/model, and image description.

## App guide

| Start with photos | Edit EXIF fields |
|---|---|
| ![Start with photos](AppGuide/01-select-photo.png) | ![Edit EXIF fields](AppGuide/02-edit-exif.png) |

| Pick GPS on a map | Apply changes in bulk |
|---|---|
| ![Pick GPS on a map](AppGuide/03-map-gps.png) | ![Apply changes in bulk](AppGuide/04-batch-apply.png) |

## Features

- Select a single image with Android's system file picker and edit its EXIF metadata.
- Select a folder, automatically load the first photo by file name, and optionally apply selected metadata changes to every photo in that folder.
- Batch mode lets the user choose which EXIF fields should be applied, so unchecked fields stay unchanged.
- Edit date taken using the consistent `yyyy-MM-dd HH:mm:ss` format.
- Edit GPS coordinates manually or choose a point on the in-app map.
- Search places when choosing GPS location. The app can use Google Places when a key is configured, and falls back to OpenStreetMap/Nominatim plus Android geocoding.
- Uses an OpenStreetMap-based native map view for stable in-app map display.
- Supports English and Simplified Chinese, following the system language.
- Uses Android Storage Access Framework instead of broad storage permissions.

## Tech stack

- Kotlin
- Jetpack Compose
- AndroidX ExifInterface
- osmdroid / OpenStreetMap map view
- Google Places SDK for optional place search
- Storage Access Framework

## Build

1. Open the project with Android Studio and use JDK 17.
2. Make sure `local.properties` contains your Android SDK path:

   ```properties
   sdk.dir=C\:\\Users\\your-name\\AppData\\Local\\Android\\Sdk
   ```

3. Optional: configure Google Places search by adding a Maps/Places API key:

   ```properties
   MAPS_API_KEY=your_api_key
   ```

   Without this key, the app still works and the map still displays. Place search will use the fallback providers.

4. Build:

   ```powershell
   .\gradlew.bat assembleDebug
   ```

## Notes about writable image formats

AndroidX ExifInterface can read multiple image formats, but write support depends on the format and the document provider. JPEG is the safest target for EXIF editing. PNG and WebP support may vary by Android version and provider. Folder batch operations report how many photos were actually updated.

## Repository assets

- `AppGuide/` contains promotional guide images for README and Google Play listing material.
- `artwork/` contains the launcher icon source images.
