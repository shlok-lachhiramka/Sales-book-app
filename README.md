# Sales Book

A simple offline Android app that replaces the shop's paper sales register.

- **One sheet per day** with serial no., item, quantity, amount and Cash / Online.
- **Three totals** at the bottom of every sheet: overall, cash and online.
- **End sale day** closes the sheet. It can be reopened and edited any time.
- **Voice entry**: tap *Speak* and say e.g. “School bag 2 piece 900 cash” or
  “टिफिन दो सौ पचास ऑनलाइन”. Plain speech-to-text (Hindi + English), no AI.
  The form opens filled in so it can be checked before saving.
- **History** of every day, month and year, with best-selling items.
- **Item suggestions** from past sales, and the last price is filled in automatically.
- **Share** a day's sales on WhatsApp.
- **Backup / restore** to a file, and **export to Excel (CSV)**.
- Works fully offline. All data stays on the phone.

## Install on the phone

1. Open the latest run of the **Build APK** workflow in the repo's *Actions* tab.
2. Download the `SalesBook-apk` artifact, unzip it, and send the `.apk` to the phone.
3. Open it on the phone and allow “Install unknown apps” when asked.

New versions install over the old one and keep all records, because every APK is
signed with the same key (`app/salesbook.keystore`, kept in the repo on purpose
since the app is never published).

For voice without internet: Google app → Settings → Voice → Offline speech
recognition → download Hindi and English (India).

## Develop

- Kotlin, Jetpack Compose (Material 3), Room database.
- `./gradlew assembleRelease` builds `app/build/outputs/apk/release/app-release.apk`.
- `./gradlew testDebugUnitTest` runs the voice parser and screenshot tests; add
  `-Proborazzi.test.record=true` to also save screenshots of every screen to `screenshots/`.
- Voice parsing rules live in `app/src/main/java/com/shlok/salesbook/voice/VoiceParser.kt`.
- When the database changes, bump the version in `AppDatabase` and add a migration so
  existing records are kept.
