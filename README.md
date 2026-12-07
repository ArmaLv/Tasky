# Tasky

A native Android app for capturing the things you need to buy and the things you need to do.
Organize tasks into color coded lists, set due dates and reminders, flag priorities, and break
work down into subtasks. Built with Kotlin and Jetpack Compose, with full Material You theming.

## Features

- **Multiple lists.** Create named, color coded lists such as Groceries, Work, or Home. Each task
  belongs to one list.
- **Rich tasks.** A task can have a title, notes, a priority (Low, Normal, High), a due date and
  time, a reminder, and checkable subtasks.
- **Reminders.** Get a notification at a task's due time. Reminders are rescheduled automatically
  after a device reboot.
- **Material You.** On Android 12 and above the color scheme is derived from the device wallpaper
  (dynamic color). A tuned brand palette is used as a fallback on older versions. Light and dark
  themes are both supported.
- **Fast task management.** Swipe a task away to delete it, with an Undo action that also restores
  its subtasks. Sort by your own order, due date, priority, or name. Completed tasks collapse into
  their own section.
- **Search.** Find tasks across every list by title or notes.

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

## Project structure

```
app/src/main/kotlin/com/tasky/app/
  data/        Room entities, DAOs, the database, and the repository
  di/          Hilt modules
  reminder/    Reminder scheduling, notifications, and receivers
  ui/          Compose screens (lists, tasks, edit, search), theme, and shared components
```

## License

No license has been set yet. Until a LICENSE file is added, the default copyright terms apply
and reuse is not granted.
