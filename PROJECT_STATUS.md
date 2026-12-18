# Project status (updated 2026-12-18)

CI (`./gradlew testDebugUnitTest lintDebug assembleDebug`) is green on `main` at c8c82d5. Nothing has been run on a real device.

## Done
- Build/CI, release workflow (optional signing via GitHub Secrets), README
- Widget engine (4 providers, bitmap + TextClock overlays incl. per-element time zone, click grid, pin flow, WorkManager refresh)
- Home, Explore, Widget Studio (+ editors for note/todo/countdown), System controls, 5 Quick Settings tiles, Apps, Settings Explorer, Settings/backup, Permissions
- Weather (Open-Meteo), AI assistant (BYO key, offline generator)
- Media widgets: `media/Media.kt` (MediaSessionManager via NotificationListenerService access, transport via MediaReceiver)
- Productivity: NOTE, TODO (tap to tick, TodoReceiver), COUNTDOWN, CALENDAR_NEXT/AGENDA (READ_CALENDAR, optional), world clock (tz), clock/calculator shortcuts
- 22 built-in templates; unit tests: Design, History, Factory/Settings, Ai, Weather, Productivity

## Exact next task
1. More distinct theme families to reach 15 styles (neumorphic/futuristic/premium dark exist once each; add Wi-Fi, Bluetooth, Volume, Brightness designs for empty Explore categories)
2. Studio: resize handles / pinch
3. Tidy: unused `tileApp`/`tileSetting` in AppSettings; trivial assertion in `appGridBuildsClickableIcons`
4. Inspect lint warnings; Room/ViewModel tests (need Robolectric/instrumented)
5. Final delivery report

## Known gaps
- Media/calendar widgets need user-granted notification access / calendar permission; untested on device
- Reminders category has only the countdown; habit tracker, stopwatch widget not implemented
