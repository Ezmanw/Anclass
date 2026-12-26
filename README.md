# Anclass

A timer for Android that can look like any era of Android or iOS. One real timer, 33 looks: switch
while it's running and it keeps counting. The era is chosen in settings.

- **Android** 1, 2, 4 to 12, 14 to 17 (3 was tablet-only and 13 barely changed, so both are skipped)
- **iOS** 1 to 18 (Liquid Glass comes later)

## Build

    ./gradlew assembleDebug            # app/build/outputs/apk/debug/app-debug.apk
    ./gradlew recordRoborazziDebug     # tests + a render of every era in app/build/screenshots

## Layout

- `Timer.kt`: the timer engine, alarm and notification. Knows nothing about eras.
- `Era.kt`: the list of eras.
- `ui/App.kt`: the settings screen, and which renderer draws which era.
- `ui/Classic.kt` (Android 1-2), `Holo.kt` (4), `Material.kt` (5-11), `MaterialYou.kt` (12-17),
  `Gloss.kt` (iOS 1-6), `Flat.kt` (iOS 7-18).

To add an era, add it to `Era.kt` and give it a style in one of the renderers.

## Fonts

Roboto, Google Sans Flex, Inter and Arimo (SIL Open Font License 1.1) and Droid Sans (Apache 2.0), from
Google Fonts. Inter and Arimo stand in for San Francisco and Helvetica, which can't be redistributed.

Not affiliated with Google or Apple.
