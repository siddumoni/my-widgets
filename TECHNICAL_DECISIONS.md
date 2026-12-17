# TECHNICAL_DECISIONS
- **Single module** (not the 14 suggested): code cannot be compiled locally, so fewer Gradle modules = fewer CI failure modes. Package-by-layer keeps Clean Architecture boundaries; split later if needed.
- **Manual DI** (`AppContainer`) instead of Hilt: avoids KSP/Hilt version risk without a local build. Room is the only KSP user.
- **Bitmap + TextClock hybrid widgets**: arbitrary designs need Canvas; clocks must tick for free, so CLOCK/DATE are `TextClock` children positioned with `setViewLayoutMargin` (API 31). Font = one of 7 layout variants.
- **6x6 transparent click cells** give per-element PendingIntents inside one RemoteViews layout.
- **Multi-size RemoteViews** (API 31 `Map<SizeF,RemoteViews>`) from OPTION_APPWIDGET_SIZES; bitmap capped at ~0.9 MP.
- **Colours** are `ColorRef` (ARGB or Material You token) resolved at render → follows wallpaper theme.
- **API key** encrypted with Android Keystore AES-GCM; never in DataStore/backups. HTTPS only.
- **Weather**: Open-Meteo (no key), cached; location manual or optional permission.
- Pin flow stores pending design id; first update of the new widget id binds it.
