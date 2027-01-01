# Persian Calendar desktop

Run with JDK 21 from the repository root using `./gradlew :desktop:run`.
Build a self-contained application for the host OS using `./gradlew :desktop:createDistributable`.
Keep the launcher and its runtime together in `desktop/build/compose/binaries/main/app/Persian Calendar`.

The desktop, browser and iOS apps share screens and state in `shared/src/nonAndroidMain` and use the same Compose components as Android in `shared/src/commonMain`.
The JVM implementation in `shared/src/desktopMain` stores notes and settings in the current user's Java Preferences under `com/byagowi/persiancalendar`.

Use Ctrl+F (Cmd+F on macOS) to search, the arrow keys to change days, and Page Up or Page Down to change months.
W, M, Y and A open the week, month, year and schedule views. Escape returns to the parent screen.

Run the desktop theme and keyboard tests with `./gradlew :shared:desktopTest`.
