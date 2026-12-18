# FILE_MEMORY (key files; app/src/main/java/com/aura/widgets/)
- core/model/Design.kt — WidgetDesign, Element, ElementType, ColorRef, ClickAction, DesignJson, DesignValidator
- core/render/WidgetRenderer.kt — Canvas render → RenderResult(bitmap, live TextClock items, click hits)
- core/render/{DeviceData,Palette,IconPainter}.kt — real readings, Material You tokens, procedural icons
- core/templates/Templates.kt — built-in designs (+ B builder helpers)
- data/{Database,DesignRepository,Settings,DesignFilter}.kt — Room, repo (seed/save/bind/backup), DataStore+SecretStore, filtering
- widget/{WidgetUpdater,Providers,Actions,Pinning,ConfigureActivity}.kt — widget engine
- ui/{Theme,Preview,Vm,LibraryViewModel,Home,Explore}.kt, MainActivity.kt — Compose UI
(Git blob hashes: add when files stabilise.)

## Added 2026-12-18
- `media/Media.kt` MediaState, AuraNotificationListener · `core/model/Productivity.kt` Countdown/Todo · `data/CalendarData.kt` · `widget/Providers.kt` TodoReceiver, MediaReceiver
