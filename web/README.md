# Persian Calendar for the web

The Kotlin/Wasm app uses Compose Multiplatform. Android and web share the navigation rail,
seasonal header, adaptive layout rules, calendar grid, display options, search field,
event cards, converter controls, compass dial, astronomy charts, moon, map, globe,
settings rows and About content in `shared/src/commonMain`. The browser, desktop and iOS apps share screens and state in
`shared/src/nonAndroidMain`. Browser services live in `shared/src/wasmJsMain`, and the
`web` module hosts the Compose viewport. Run browser unit tests with
`./gradlew :shared:wasmJsBrowserTest`.

From the repository root with submodules initialized, run
`.\gradlew.bat :web:wasmJsBrowserDevelopmentRun` for development.
To build and serve the optimized distribution locally, run

```powershell
.\gradlew.bat :web:wasmJsBrowserDistribution
python -m http.server 8173 --bind 127.0.0.1 --directory web/build/dist/wasmJs/productionExecutable
```

Open [the calendar](http://127.0.0.1:8173) in a browser with WebAssembly GC support.
Serve the whole directory including `composeResources` and map `.wasm` to `application/wasm`.

The production distribution is an installable web app on HTTPS or localhost.
Visit it online once and let the service worker finish caching the calendar, fonts
and translations. Use the browser's Install option or Add to Home Screen to open
it in a standalone window. The calendar also works offline in a browser tab.
Open About to check for updates and see download status. Choose Restart when
the update is ready to reload the current tab. Updates also take effect after
closing all calendar tabs and reopening the app. Updates reuse cached assets that match the
new build's SHA-256 hashes and download only changed or missing files.
Development builds skip worker registration.

With Playwright and Chromium available to Node, run `node web/smoke.cjs` while the server
is running. Set `$env:BROWSER_CHANNEL = "msedge"` to use installed Edge.

The interface defaults to Persian. Choose a language in Settings under Interface and
Calendar. The choice is saved in this browser. The app temporarily overrides
`navigator.languages` while Compose handles the language change, then immediately
restores the browser value.
Event titles remain in their source language. Notes and saved shift names retain the text you entered.
Use the arrow keys to select days and Page Up or Page Down to change months.
W, M, Y and A open the week, month, year and schedule views. The calendar menu
also includes date selection, work shifts, week numbers and a secondary calendar.
Use Ctrl+F or Cmd+F to search enabled events, their aliases and local notes.
Select an hour to save a note. Saving an empty note removes it. Browser Back
returns to the previous view. Schedule printing captures the visible view.

Notes, calculator input, display settings, work shifts and manual coordinates
stay in browser storage. Save a city or coordinates with a UTC offset to enable
Qibla, prayer times, planetary hours and the local horoscope. Prayer times
default to the Tehran method. Settings also control calendar order, recurring
events, week layout, the Hijri offset and optional astronomical details.

On supported devices the compass uses absolute heading and the level uses tilt.
If the browser requires permission, enable the sensor from compass Help or the
level screen. Without an absolute heading the dial stays north-up. The rulers
use browser display units and are approximate. Use HTTPS or localhost for
sensor and geolocation access.

Use the astronomy menu to select a date, open either chart or view lunar crossings.
Open the map from the chart or its menu. The moon button lists all layers, including
the option to turn them off. Drag to pan or rotate the globe, and pinch or scroll to zoom.
Tap a point or select GPS to mark an origin, then enable direct path and tap a destination.
Only GPS requests browser location access. A map-only marker leaves the saved city unchanged.
Magnetic layers match Android's WMM-2020 model, extrapolated beyond 2025.

The About screen includes the FAQ, credits, licenses and an
email form that opens the configured mail client for review.

The bundled Noto Naskh Arabic UI (regular and bold from Android 15), Noto Sans Symbols and DSEG7 fonts are distributed
under the [SIL Open Font License](src/wasmJsMain/resources/OFL.txt).
The [Roboto Regular subset](src/wasmJsMain/resources/Roboto-LICENSE.txt) supplies Latin text and punctuation.
