# Project status (updated 2026-12-18)

CI (`./gradlew testDebugUnitTest lintDebug assembleDebug`) is green on `main` at f63ffe6. Nothing has been run on a real device.

## Done
- Build/CI, release workflow (optional signing via GitHub Secrets), README
- Widget engine (4 providers, bitmap + TextClock overlays incl. per-element time zone, click grid, pin flow, WorkManager refresh)
- Home, Explore, Widget Studio (+ editors for note/todo/countdown), System controls, 5 Quick Settings tiles, Apps, Settings Explorer, Settings/backup, Permissions
- Weather (Open-Meteo), AI assistant (BYO key, offline generator)
- Media widgets: `media/Media.kt` (MediaSessionManager via NotificationListenerService access, transport via MediaReceiver)
- Productivity: NOTE, TODO (tap to tick, TodoReceiver), COUNTDOWN, CALENDAR_NEXT/AGENDA (READ_CALENDAR, optional), world clock (tz), clock/calculator shortcuts
- 31 built-in templates (23 styles, every Explore category covered); Studio corner-handle resize
- (earlier) 22 built-in templates; unit tests: Design, History, Factory/Settings, Ai, Weather, Productivity

## Exact next task
Feature-complete for v1. Remaining: on-device QA, Room/ViewModel/Compose tests (need Robolectric or instrumented runner), lint-warning review, pinch-to-scale in Studio, per-widget media/calendar polish.

## Known gaps
- Media/calendar widgets need user-granted notification access / calendar permission; untested on device
- Stopwatch is a shortcut to the system timer app, not a live in-widget stopwatch (RemoteViews limit)
