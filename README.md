# Tasky

A native Android app for capturing the things you need to buy and the things you need to do.
Organize tasks into color coded lists, set due dates and reminders, flag priorities, and break
work down into subtasks. Built with Kotlin and Jetpack Compose, with full Material You theming.

## Screenshots

| Lists | Tasks | Edit task | Subtasks |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/lists.png" width="240" alt="Lists screen with two color coded lists"> | <img src="docs/screenshots/tasks.png" width="240" alt="Tasks in the Shop list"> | <img src="docs/screenshots/edit.png" width="240" alt="Editing a task with a due date and reminder"> | <img src="docs/screenshots/subtasks.png" width="240" alt="Editing a task with subtasks"> |

## Features

- **Multiple lists.** Create named, color coded lists such as Groceries, Work, or Home. Each task
  belongs to one list.
- **Rich tasks.** A task can have a title, notes, a priority (Low, Normal, High), a due date and
  time, a reminder, and checkable subtasks.
- **Reminders.** Get a notification at a task's due time or ahead of it, and snooze it from the
  notification. Reminders are rescheduled automatically after a device reboot.
- **Repeating tasks.** Repeat a task daily, weekly, monthly, or yearly, at any interval.
- **Material You.** On Android 12 and above the color scheme is derived from the device wallpaper
  (dynamic color). A tuned brand palette is used as a fallback on older versions. Light and dark
  themes are both supported.
- **Fast task management.** Swipe a task away to delete it, with an Undo action that also restores
  its subtasks. Sort by your own order, due date, priority, or name. Completed tasks collapse into
  their own section.
- **Search.** Find tasks across every list by title or notes.
- **Bulk actions.** Select several tasks to complete, move, or delete them together.
- **Drag to reorder.** Long press to rearrange lists, or tasks when sorted by your own order.
- **Settings.** Choose the theme, toggle dynamic color, and set the default reminder lead time.
- **In-app updates.** Check for a new GitHub release and install it from Settings.

## Tech stack

- **Language:** Kotlin (K2 compiler), coroutines and Flow
- **UI:** Jetpack Compose with Material 3
- **Architecture:** MVVM with a repository layer and unidirectional data flow
- **Persistence:** Room
- **Dependency injection:** Hilt
- **Navigation:** Navigation Compose
- **Background work:** WorkManager and AlarmManager for reminders
- **Build:** Gradle (Kotlin DSL) with a version catalog

## Requirements

- Android Studio (latest stable) or the Android command line tools
- JDK 21
- Android SDK Platform 36 and build tools 36.1.0
- Minimum device: Android 8.0 (API 26). Target and compile SDK: 36.

## Getting started

Clone the repository and build the debug APK with the Gradle wrapper:

```bash
./gradlew assembleDebug
```

The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

To install and run on a connected device or emulator:

```bash
./gradlew installDebug
```

On Windows, use `gradlew.bat` in place of `./gradlew`.

## Testing

Run the JVM unit tests (due date logic, task sorting, and the repository):

```bash
./gradlew testDebugUnitTest
```

Run the instrumented tests (Room database behavior and a Compose UI test) on a connected device
or emulator:

```bash
./gradlew connectedDebugAndroidTest
```

Run Android lint:

```bash
./gradlew lintDebug
```

## Continuous integration

Every push to `main` and every pull request runs the CI workflow in
[`.github/workflows/ci.yml`](.github/workflows/ci.yml):

- a build job that assembles the debug APK, runs the unit tests, and runs lint, then uploads the
  APK and the reports as artifacts
- an instrumented test job that boots an emulator and runs the on device tests

## Releases

Pushing a tag that starts with `v` (for example `v1.0.0`) triggers the release workflow in
[`.github/workflows/release.yml`](.github/workflows/release.yml). It builds a signed release APK
and publishes a GitHub Release with the APK attached and auto generated notes.

Signing happens on the CI runner from a keystore you provide through repository secrets, so no
keystore or password is ever committed. Set this up once:

1. Generate an upload keystore (keep the resulting file private and backed up):

   ```bash
   keytool -genkeypair -v -keystore release.keystore -alias tasky \
     -keyalg RSA -keysize 2048 -validity 10000
   ```

2. Add four repository secrets. The most reliable way is the GitHub CLI, which sets each value
   directly through the API with no file, clipboard, or editor in between (run from the folder
   that holds `release.keystore`):

   ```bash
   gh secret set KEYSTORE_BASE64 --body "$(base64 -w0 release.keystore)"   # Linux or macOS
   gh secret set KEYSTORE_PASSWORD
   gh secret set KEY_ALIAS
   gh secret set KEY_PASSWORD
   ```

   On Windows PowerShell:

   ```powershell
   gh secret set KEYSTORE_BASE64 --body ([Convert]::ToBase64String([IO.File]::ReadAllBytes("release.keystore")))
   gh secret set KEYSTORE_PASSWORD
   gh secret set KEY_ALIAS
   gh secret set KEY_PASSWORD
   ```

   The three commands without `--body` prompt for the value so it is not echoed.

   If you set `KEYSTORE_BASE64` by hand in the web UI instead, make sure the base64 is clean,
   single stream text. In particular, do not produce it with `> file.txt` redirection in Windows
   PowerShell: that writes UTF-16 with a byte order mark, which makes the decoded keystore invalid
   on the runner (`Tag number over 30 is not supported`). The release workflow validates the
   decoded keystore and fails early with a clear message if the secret is not clean.

   The four secrets are:

   | Secret | Value |
   | --- | --- |
   | `KEYSTORE_BASE64` | base64 of `release.keystore` |
   | `KEYSTORE_PASSWORD` | the keystore (store) password |
   | `KEY_ALIAS` | the key alias (for example `tasky`) |
   | `KEY_PASSWORD` | the key password |

3. Bump `versionCode` and `versionName` in [`app/build.gradle.kts`](app/build.gradle.kts), commit,
   then tag and push:

   ```bash
   git tag v1.0.0
   git push origin v1.0.0
   ```

The build reads the keystore through environment variables. When those variables are absent (any
local build, or the regular CI build job) the release signing config is skipped, so day to day
builds are unaffected.

## Project structure

```
app/src/main/kotlin/com/tasky/app/
  data/        Room entities, DAOs, the database, the repository, and preferences
  di/          Hilt modules
  reminder/    Reminder scheduling, notifications, and receivers
  ui/          Compose screens (lists, tasks, edit, search, settings), theme, and shared components
  update/      Release check and in-app update install
```

## License

Released under the [MIT License](LICENSE).
