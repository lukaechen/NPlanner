# NPlanner 📝

**English** | [Deutsch](README.de.md)

**Plan routines. Log training. See progress.**

NPlanner is a native Android app for daily tasks, weekly goals and training. The design is inspired by Nothing OS: dark or light surfaces, dot-matrix type, clear icons, little text and short paths.

| | |
|---|---|
| **Platform** | Android 8.0+ (minSdk 26, targetSdk 35) |
| **Language / UI** | Kotlin, Jetpack Compose, Material 3 with custom components |
| **Data** | Room database (local) |
| **Backup** | Google Drive (app data folder) |
| **Build** | GitHub Actions, signed release APK, one GitHub Release per version |
| **Updates** | In-app update from GitHub Releases |
| **Interface** | German and English, Light / Dark / Auto |

The current version is set in `app/build.gradle.kts` (`versionName`) and in `MainActivity.kt` (`NPLANNER_VERSION`).

---

## Features

### Today & history
- Tasks with a fixed time, at intervals (from/to), all-day or one-time
- Flexible weekly goals (1 to 14 times per week), required and optional tasks
- Daily progress in four styles: **bars**, **ring**, **constellation** and **flower**
  - Constellation: one of the 88 official IAU constellations, changing daily
  - Flower: a different shape every day
- Short mechanical sounds and haptics when checking off a task (can be turned off, only when media volume is audible)
- History of past days based on saved daily snapshots

### Training
- Exercise library: weight, bodyweight, timed, cardio and AMRAP, filterable by muscle group
- Exercises with muscle map, description, steps and media
- Create exercises with AI (generate a prompt, import JSON)
- Workouts as Classic, AMRAP, For Time or EMOM
- Two ways to start: **Log** (quick entry) and **Live training** (guided flow with sets and rest)
- Records per exercise with best value, date and improvement

### Appearance
- Headings in **Ndot 47**, **NType 82** or **Literata**, body text in the system font
- Glass buttons with blur, matching the navigation bar
- Seasonal snow from December to February (Auto, On or Off)

### Home screen widgets
- Five widgets: daily progress, today's tasks, next task, history and training
- Each one is freely resizable from 1x1 up and lays itself out for its size
- Tasks are ticked off in the widget with the same logic as in the app; training starts live or as a log right from the widget
- Headings and figures follow the font setting (Ndot or NType/Literata variant)

### Journal
- Hidden page left of "Today" (swipe right), protected by its own PIN, optionally by fingerprint. The PIN locks the view only: the data is not encrypted, neither in the database nor in the Drive backup.
- Your own questions for the evening (daily, rotating or weekly), an intention for tomorrow, and an optional reminder
- Review with all answers and curves, a weekly review on Sunday and Monday
- Connections between scale questions and training, finished tasks and multiple-choice answers, from 14 entries per group; they show what occurs together, not a cause

### Backup
- Backup to Google Drive in the hidden app data folder (`drive.appdata`)
- Contents: Room database and app settings as a ZIP
- Automatically every 24 hours via WorkManager, or manually
- Requirement: an OAuth client of type Android in the Google Cloud Console with package name `at.lukaechen.nplanner` and the SHA-1 of the release signing key. If you build the app with your own key or package name, you need your own OAuth client.
- While the OAuth consent screen is in "Testing" status, only listed test users can sign in (max. 100), and the authorization expires after 7 days ([Google help](https://support.google.com/cloud/answer/15549945)). After that, the automatic backup fails until you reconnect in the app.

### Updates
- Checks on launch (at most once per hour, can be turned off) or on request whether a newer version is on GitHub
- Downloads the APK and hands it to the Android installer; data is kept

---

## Project structure

```
app/src/main/
├── java/at/lukaechen/nplanner/
│   ├── MainActivity.kt              # UI, navigation and most of the logic
│   ├── NPlannerDatabase.kt          # Room database and access layer
│   ├── NPlannerDriveBackup.kt       # Google Drive backup and restore
│   ├── NPlannerAppearance.kt        # Colors, type sizes, theme and language
│   ├── NPlannerConstellations.kt    # Data for the 88 IAU constellations
│   ├── NPlannerChime.kt             # Check-off sounds
│   ├── NPlannerUpdater.kt           # Update from GitHub Releases
│   ├── NPlannerDayLogic.kt          # Today's goals and ticking off (app and widgets)
│   ├── NPlannerWidgets.kt           # Home screen widgets (Jetpack Glance)
│   ├── NPlannerWidgetData.kt        # Widget data and pictures
│   ├── NPlannerJournal*.kt          # Journal: questions, entries, lock, review, reminder
│   └── NPlannerMuscleLabels.kt      # Muscle names
├── res/font/                        # ndot_47.ttf, ntype_82.ttf, literata_light.ttf
├── res/values*/nplanner_strings.xml # Strings (default = German, -en = English)
└── AndroidManifest.xml
.github/workflows/android.yml        # Build of the signed APK
```

### Data storage
All user data lives in the Room database `nplanner_room_v1.db` (tasks, exercises, workouts, sets, daily snapshots, journal, settings). The class `NPlannerPreferences` exposes the database through the familiar `SharedPreferences` interface, so the existing UI code stays unchanged. The Drive backup keeps its own status values separately in regular SharedPreferences.

---

## Build

There is no local Gradle wrapper. Builds run on GitHub Actions on every push and manually via *Run workflow*:

1. Set up Java 17, Android SDK 35 and Gradle 8.11.1
2. Restore the signing key from the repository secrets
3. Run `gradle :app:assembleRelease`
4. Verify the signature and upload the APK as artifact **NPlanner-Signed-APK**
5. Only on `main`: create GitHub Release `v<versionName>` with `NPlanner.apk` if none exists for this version yet

Required secrets: `NPLANNER_KEYSTORE_BASE64`, `NPLANNER_KEYSTORE_PASSWORD`, `NPLANNER_KEY_ALIAS`, `NPLANNER_KEY_PASSWORD`.

`versionCode` is derived from `versionName` (`1.2.3` = `1002003`). Builds of the same version get the same code, and a higher version always gets a higher one. So there is no downgrade error, no matter which branch an installed APK came from.

### In-app update
`NPlannerUpdater.kt` queries `releases/latest` from the GitHub API (the repo is public, no token needed), compares the tag with `NPLANNER_VERSION` and installs the APK via the `PackageInstaller`. The first time, Android asks for the "Install unknown apps" permission, and usually for a confirmation per update. An update is only offered if `versionName` was raised. The APK must be signed with the same key.

---

## Notes for changes

- Raise `versionName` and `NPLANNER_VERSION` together with every app change.
- Always add new texts as string resources in German and English.
- Consider light and dark mode and all heading fonts.
- Ndot 47 has no Ä and no ß. Word titles in this font accordingly.
- Keep or migrate existing IDs, data fields and setting keys.
- Prefer existing components over new Material default components.

## Ideas for later
- Wear OS companion app (on hold)

## License

NPlanner is licensed under the [PolyForm Noncommercial License 1.0.0](LICENSE), Copyright (c) 2026 Luke (GitHub: [lukaechen](https://github.com/lukaechen)). In short:

- Viewing, using, modifying and non-commercial sharing are allowed, with the license text and copyright notice.
- Commercial use is not allowed, for example selling the app, such as on Google Play.
- The software comes without warranty or liability ("as is"), to the extent permitted by law.

The code is publicly viewable ("source available"), but this is not an open source license as defined by the OSI. Third-party content such as constellation data and fonts has its own licenses, see [NOTICE.md](NOTICE.md). This summary is not legal advice; the text in [LICENSE](LICENSE) is binding.
