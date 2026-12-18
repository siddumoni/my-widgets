# Aura Widgets

A customisation platform for Android home screens: design native widgets in a visual Studio, start from 15 templates, turn installed apps into launcher-style widgets, and (optionally) describe a widget in plain language to an AI provider you configure.

> Status: early but functional. See [PROJECT_STATUS.md](PROJECT_STATUS.md) for exactly what is implemented, what is partial and what is missing. Nothing here has been tested on a physical device yet; CI builds and runs unit tests on every push.

## Features
- **Widgets** (2×2, 4×2, 4×1, 4×4, freely resizable): one renderer for previews and the home screen. Clock/date use the launcher's own `TextClock` so they tick with zero wake-ups; battery events refresh instantly; everything else refreshes on a WorkManager schedule you choose (15 min–3 h).
- **Studio**: add/move/duplicate/hide/layer/group elements, undo/redo, gradient or image backgrounds, Material You colour tokens, per-element tap actions.
- **Explore**: search, categories, favourites, recents, grid/list, realistic previews, "Add to home screen" via the launcher pin flow.
- **Apps**: browse launchable apps, favourites, optional usage-based recents, create single/dock/grid widgets.
- **System controls**: real state and real controls only where Android allows (flashlight, volume, brightness*, rotation*, DND*; *optional special access). Everything else opens the correct Settings screen; the UI says which.
- **Settings explorer** and **Quick Settings tiles** (flashlight, Internet panel, volume panel, favourite app, settings shortcut).
- **Weather** (Open-Meteo, no key, manual city, cached) and **device info** (battery, storage, RAM, network, uptime…).
- **AI assistant**: bring your own OpenAI-compatible or Anthropic endpoint/model/key. Output is validated before it is rendered. Without a provider an offline keyword generator is used and labelled as such.
- **Backup**: export/import designs and appearance settings as JSON (API keys are never exported).

## Architecture
Single Gradle module, package-by-layer (Clean Architecture boundaries): `core` (model/render/templates/weather) · `data` (Room, DataStore, Keystore secrets, repositories) · `widget` (AppWidget providers, updater, pin flow, actions) · `system` (capabilities, tiles, apps) · `ai` · `ui` (Compose + Material 3, MVVM). Decisions: [TECHNICAL_DECISIONS.md](TECHNICAL_DECISIONS.md).

Stack: Kotlin 2.0, Jetpack Compose, Material 3, Room, DataStore, WorkManager, kotlinx.serialization, coroutines. minSdk 31 (Android 12), target/compile 35.

## Build
```
./gradlew testDebugUnitTest lintDebug assembleDebug
```
Requires JDK 17 and the Android SDK (platform 35). CI (`.github/workflows/ci.yml`) does the same and uploads the debug APK as the `aura-widgets-debug-apk` artifact on the Actions tab. A manual **Release** workflow builds a release APK/AAB when signing secrets are configured (see below).

### Release signing
Add repository secrets `SIGNING_KEYSTORE_BASE64`, `SIGNING_KEYSTORE_PASSWORD`, `SIGNING_KEY_ALIAS`, `SIGNING_KEY_PASSWORD`, then run the *Release* workflow. Without them it produces an unsigned build.

## Install
Download the APK artifact from the latest successful Actions run, allow installs from your browser/file manager, install, open Aura, then long-press the home screen > Widgets > Aura Widgets (or use Explore > Add to home screen).

## Permissions
No dangerous permission is needed to install or use widgets. `INTERNET` (weather, optional AI), `ACCESS_NETWORK_STATE`/`ACCESS_WIFI_STATE` (read connectivity), `NFC`/`BLUETOOTH_CONNECT` (read state; Bluetooth prompts at runtime), and optional special accesses you grant yourself in system settings: Modify system settings (brightness/rotation), Do Not Disturb access, Usage access. All are explained and revocable in **Settings > Permissions**.

## AI configuration
Settings > AI assistant: choose provider, endpoint (https), model name and API key. Requests go directly from your device to the provider. Keys are Keystore-encrypted and excluded from backups.

## Known platform limits
- Home-screen widgets are RemoteViews: no blur, no continuous animation, no arbitrary Compose; clock fonts are limited to seven families/weights.
- Wi-Fi, mobile data, Bluetooth, NFC, airplane mode and hotspot cannot be toggled by apps on modern Android; Aura opens the right panel instead.
- Apps cannot add Quick Settings tiles silently; Android 13+ shows a confirmation prompt, older versions use the manual editor.
- Update frequency is governed by Android and your launcher; clocks are exact, other data refreshes on the interval you choose.
- Media-session widgets, notes/to-do/calendar widgets and further template families are not implemented yet.

## Troubleshooting
- *Widget shows the loading clock*: open Aura once, then remove and re-add the widget.
- *Weather shows “Set weather location”*: Settings > Weather > pick a city.
- *“Add to home screen” does nothing*: your launcher lacks pinning; use the launcher's widget picker and choose a design when asked.
- *AI errors*: check endpoint, model name and key; the message from the provider is shown.

## Signed release build (optional)

Debug APKs from CI are signed with a throwaway debug key, so Play Protect may warn when you sideload them
(More details > Install anyway). For a stable signing identity, create your own keystore **on your own machine**:

```bash
keytool -genkeypair -v -keystore aura-release.jks -alias aura \
  -keyalg RSA -keysize 2048 -validity 10000
base64 -w0 aura-release.jks > aura-release.b64   # macOS: base64 -i aura-release.jks
```

On Windows PowerShell (keytool comes with a JDK or Android Studio's `jbr\bin`):

```powershell
$kt = "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe"   # or "keytool" if a JDK is on PATH
& $kt -genkeypair -v -keystore aura-release.jks -alias aura -keyalg RSA -keysize 2048 -validity 10000
[Convert]::ToBase64String([IO.File]::ReadAllBytes("aura-release.jks")) | Set-Content aura-release.b64 -NoNewline
```

Then in GitHub: Settings > Secrets and variables > Actions, add:

| Secret | Value |
|---|---|
| `SIGNING_KEYSTORE_BASE64` | contents of `aura-release.b64` |
| `SIGNING_KEYSTORE_PASSWORD` | keystore password |
| `SIGNING_KEY_ALIAS` | `aura` |
| `SIGNING_KEY_PASSWORD` | key password |

Run Actions > Release > Run workflow and download the signed APK/AAB from the run's artifacts.
Never commit the `.jks` file or passwords (both are git-ignored / secret-only). Keep a backup of the keystore:
updates must be signed with the same key.
