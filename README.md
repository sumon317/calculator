# Calu

A focused Android calculator: one Activity, offline, and lightweight.
It has a basic keypad, a scientific drawer, a settings hub (themes,
converters, currency, history) and home-screen widgets.

## Features

- Basic calculator with BODMAS + scientific precedence.
- Scientific drawer with configurable key packs (trig, inverse trig,
  hyperbolic, logs, powers/roots, constants, misc).
- DEG / RAD angle modes.
- Editable readout: tap the number to place the caret anywhere, then
  insert or delete at that position.
- Three hardware-finish themes: Espresso, Obsidian, Daylight.
- Settings hub: theme picker, scientific packs, unit converters,
  manual currency rates, history with a configurable limit.
- Converters: length, mass, volume, temperature, area, speed, time,
  data, plus a currency converter with user-entered rates.
- Persisted history with recall from Settings.
- Home-screen widgets: calculator, history, converter. Pin them from
  Settings > Widgets on Android 8+ (or add them from the launcher).
- All data stays private on the device. The cache is securely shredded
  every 24 hours.

## Project Structure

    app/src/main/java/com/calu/CalcActivity.java         app + settings UI + expression parser
    app/src/main/java/com/calu/CaluSettings.java         persisted settings/history/currency
    app/src/main/java/com/calu/Converters.java           pure unit + currency math
    app/src/main/java/com/calu/CalcWidgetProvider.java   home-screen calculator widget
    app/src/main/java/com/calu/HistoryWidgetProvider.java
    app/src/main/java/com/calu/ConverterWidgetProvider.java
    app/src/main/java/com/calu/CacheShredder.java        24h cache shredding
    app/src/main/res/                                   resources, widget layouts, icons
    app/src/main/AndroidManifest.xml                     manifest (minSdk 21, targetSdk 34)
    app/src/test/java/com/calu/EvalTest.java             offline parser/formatting tests
    app/src/test/java/com/calu/ConvertersTest.java       offline converter tests

## Build

Build the debug APK using Gradle:

```bash
./gradlew assembleDebug
```

Output APK will be at `app/build/outputs/apk/debug/app-debug.apk`.

## Test

Run unit tests via Gradle:

```bash
./gradlew test
```

## Keys

Portrait basic keypad: `C ( ) /`, `7 8 9 *`, `4 5 6 -`, `1 2 3 +`, `0 . backspace =`

SCI opens the scientific drawer. Which keys appear is controlled by
Settings > Scientific; the drawer scrolls when many packs are enabled.
Landscape has a unified deck that mixes basic and scientific keys.

- `%` is postfix (`50%` = 0.5); `^` is right-associative (`2^3^2` = 512).
- `sin/cos/tan` use the current angle mode; `asin/acos/atan` return it.
- `SQRT` is a prefix (`SQRT16` = 4).
- `x^2`, `x^3`, `1/x` and the nth root are postfix helpers.
- The expression survives the SCI/BASIC toggle and rotation.

## DEG vs RAD

- DEG: angles in degrees; a full turn is 360. `sin(90) = 1`.
- RAD: angles in radians; a full turn is 2π. `sin(90) ≈ 0.894`.

The DEG/RAD pill appears when the scientific drawer is open in portrait,
and always in landscape.

## Editing the readout

Tap the displayed number to place the caret; digits and operators are
then inserted at the caret. Swipe the readout (or press backspace) to
delete before the caret. Long-press the readout to copy the expression.

## Currency

Rates are manual by design because they change every day: pick a base
currency in Settings > Currency and type today's rate for each currency.
The values are stored privately on the device.

## Widgets

Home-screen widgets: calculator, history and converter. Pin them from
Settings > Widgets on Android 8.0+; on older versions add them from the
launcher's widget picker. The history and converter widgets mirror the
app's latest data; the calculator widget has its own keypad.

## Signing & release

Release signing is read from `keystore.properties` at the repo root (gitignored):

```properties
storeFile=calc-release.jks
storePassword=...
keyAlias=calc
keyPassword=...
```

Without that file, release builds fall back to the debug key so beta APKs stay
installable. When a `v*` tag is pushed, `.github/workflows/release.yml` rebuilds
the key from repository secrets (`RELEASE_KEYSTORE` base64,
`RELEASE_STORE_PASSWORD`, `RELEASE_KEY_PASSWORD`, `RELEASE_KEY_ALIAS`), builds
the APK and publishes it; tags containing beta/alpha/rc/pre are marked
pre-release.

Back up `calc-release.jks` and `keystore.properties`: losing them means the app
can never be updated under the same identity again.

## License

Calu - a minimal offline calculator for Android
Copyright (C) 2026 sumon317

This program is free software: you can redistribute it and/or modify
it under the terms of the GNU General Public License as published by
the Free Software Foundation, either version 3 of the License, or
(at your option) any later version.

This program is distributed in the hope that it will be useful,
but WITHOUT ANY WARRANTY; without even the implied warranty of
MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
GNU General Public License for more details.

Full license text: [LICENSE](LICENSE) (SPDX: GPL-3.0-or-later)
