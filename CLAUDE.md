# Aura Widgets — project instructions (read first every session)

Premium Android home-screen widget platform. Package `com.aura.widgets`, minSdk 31, target/compile 35, Kotlin 2.0.21, Compose + Material 3, Gradle Kotlin DSL (version catalog in `gradle/libs.versions.toml`).

## Workflow rules
- **No local Android SDK / Maven access in the authoring sandbox.** Code cannot be compiled locally. GitHub Actions (`.github/workflows/ci.yml`) is the only build. After each push read CI via
  `curl -s https://api.github.com/repos/siddumoni/my-widgets/actions/runs?per_page=3` (public repo) and, on failure, the check-run annotations
  (`/repos/siddumoni/my-widgets/check-runs/<job_id>/annotations`) which carry the first Gradle errors. Never claim tests/build passed unless CI says `success`.
- Session start: read this file, PROJECT_STATUS.md, tail of WORK_LOG.md, `git status`, `git log -5`. Continue at "Exact next task". Don't redo completed work.
- Before ending/context limit: update PROJECT_STATUS.md, append WORK_LOG.md, commit, push.
- Commits end with the Co-Authored-By / Claude-Session trailers given by the harness. Push to `main`. Never commit secrets.
- Token discipline: targeted reads (`rg`, line ranges); FILE_MEMORY.md is the index of key files.

## Architecture (single `app` module, package-by-layer; see TECHNICAL_DECISIONS.md)
- `core/model` serialisable `WidgetDesign` (+validator) · `core/render` one Canvas renderer used by widgets AND previews · `core/templates`
- `data` Room (designs, bindings), DataStore settings, Keystore `SecretStore`, `DesignRepository`
- `widget` AppWidget providers (2x2/4x2/4x1/4x4), `WidgetUpdater`, WorkManager refresh, pin flow, click `Actions`
- `ui` Compose screens/theme; `system` (capability registry, tiles); `ai` (assistant)
- Widgets = bitmap (ImageView) + live `TextClock` overlays (clock/date tick with zero wake-ups) + 6x6 transparent click cells.

## Rules
- Real data only; no fake toggles. Use official APIs/settings intents; state platform limits in UI and docs.
- Event-driven updates; WorkManager periodic (>=15 min) only. No foreground services, no polling loops.
- No hard-coded keys. AI/weather config user-supplied; API key encrypted via Keystore.
- Keep business logic out of composables; ViewModels via `auraViewModel {}` factory (manual DI in `AppContainer`).

## Commands (CI runs these)
`./gradlew testDebugUnitTest lintDebug assembleDebug`

## Known platform limits
RemoteViews cannot do blur, continuous animation or arbitrary Compose; clock fonts limited to 7 pre-baked TextClock variants; update frequency governed by Android/launcher.
