# Persian Calendar for Android TV

The `:tv` application uses the existing `:shared` calendars, events, cities, translations and Compose renderers. It has its own landscape UI, launcher, settings and manifest. It requires Android 7.0 (API 24) or later and Leanback support. The phone and Wear applications have no dependency on this module.

## Remote controls

- Press the arrows to move focus and OK to select. Back dismisses a dialog, returns to the previous screen or moves focus to the navigation rail. Back from the rail exits.
- In the calendar grid, Left and Right follow the reading direction. Up and Down move by a week. OK opens the day's events.
- On the map, select **Move map**, pan with the arrows and press OK to keep the new Qibla origin. Back cancels the move. Geographic east stays on the right in both languages.
- Select a text field with OK to use the TV keyboard. Choose Done to return to the remote controls.

## Optional access

The calendar, city list, manual coordinates, prayer calculations, converter and maps work offline. Settings offers approximate foreground location on supported devices. Device calendar access requires a provider and explicit opt-in. Creating events opens an installed calendar editor when one is available. The TV app requests no calendar write access.

Prayer alerts use inexact alarms and are off by default. Android can delay alarms. Reminders more than 15 minutes late are skipped. The app restores enabled alerts after restart. Compass and level controls appear only with compatible sensors.

## Local verification

Run the following tasks from the project root.

```sh
./gradlew :tv:testDebugUnitTest :tv:lintDebug :tv:lintRelease
./gradlew :tv:assembleDebug :tv:assembleRelease :tv:bundleRelease
```

The JVM tests use Robolectric for Android resources, preferences, optional permissions and Compose D-pad navigation in Persian and English. They need no emulator. The debug application ID is `com.byagowi.persiancalendar.tv.debug`.

## Release

The release application ID is `com.byagowi.persiancalendar`. Before uploading to the [dedicated Android TV track](https://support.google.com/googleplay/android-developer/answer/13295490), confirm a globally unused version code in Play Console and use the existing release signing setup. The initial code `1000001` is provisional. Local release builds are unsigned unless signing is supplied externally.
