package com.aura.widgets.system

import android.app.PendingIntent
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.hardware.camera2.CameraManager
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.aura.widgets.R
import com.aura.widgets.widget.Actions

/** Tile targets live in plain SharedPreferences so a TileService can read them without suspending. */
object TileConfig {
    private fun p(ctx: Context) = ctx.getSharedPreferences("aura_tiles", Context.MODE_PRIVATE)
    fun app(ctx: Context): String = p(ctx).getString("app", "") ?: ""
    fun setting(ctx: Context): String = p(ctx).getString("setting", "android.settings.SETTINGS") ?: "android.settings.SETTINGS"
    fun setApp(ctx: Context, pkg: String) = p(ctx).edit().putString("app", pkg).apply()
    fun setSetting(ctx: Context, action: String) = p(ctx).edit().putString("setting", action).apply()
}

abstract class LaunchTile : TileService() {
    abstract fun label(): String
    abstract fun intent(): Intent?
    open fun active() = false

    override fun onStartListening() = refresh()

    protected fun refresh() {
        qsTile?.apply {
            label = label()
            state = if (intent() == null) Tile.STATE_UNAVAILABLE else if (active()) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            updateTile()
        }
    }

    override fun onClick() {
        val i = intent()?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) ?: return
        if (Build.VERSION.SDK_INT >= 34) {
            startActivityAndCollapse(PendingIntent.getActivity(this, 0, i, PendingIntent.FLAG_IMMUTABLE))
        } else {
            @Suppress("DEPRECATION") startActivityAndCollapse(i)
        }
    }
}

class InternetTile : LaunchTile() {
    override fun label() = "Internet"
    override fun intent() = Actions.settingsIntent(this, SettingsCatalog.PANEL_INTERNET)
}

class VolumeTile : LaunchTile() {
    override fun label() = "Volume"
    override fun intent() = Actions.settingsIntent(this, SettingsCatalog.PANEL_VOLUME)
}

class AppTile : LaunchTile() {
    override fun label(): String {
        val pkg = TileConfig.app(this)
        return if (pkg.isEmpty()) "Choose app" else try {
            packageManager.getApplicationInfo(pkg, 0).loadLabel(packageManager).toString()
        } catch (_: Exception) { "Aura app" }
    }
    override fun intent(): Intent? {
        val pkg = TileConfig.app(this)
        return if (pkg.isEmpty()) Intent(this, com.aura.widgets.MainActivity::class.java) else packageManager.getLaunchIntentForPackage(pkg)
    }
}

class SettingTile : LaunchTile() {
    override fun label() = SettingsCatalog.byAction(TileConfig.setting(this))?.title ?: "Settings"
    override fun intent() = Actions.settingsIntent(this, TileConfig.setting(this))
}

class FlashlightTile : TileService() {
    private var cb: CameraManager.TorchCallback? = null

    override fun onStartListening() {
        qsTile?.apply { label = "Flashlight"; state = if (Torch.available(this@FlashlightTile)) Tile.STATE_INACTIVE else Tile.STATE_UNAVAILABLE; updateTile() }
        cb = Torch.register(this) { on ->
            qsTile?.apply { state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE; updateTile() }
        }
    }

    override fun onStopListening() {
        cb?.let { Torch.unregister(this, it) }
        cb = null
    }

    override fun onClick() {
        Torch.set(this, qsTile?.state != Tile.STATE_ACTIVE)
    }
}

object TileInstaller {
    data class Entry(val cls: Class<*>, val title: String, val iconRes: Int, val description: String)

    val entries = listOf(
        Entry(FlashlightTile::class.java, "Flashlight", R.drawable.ic_tile_flash, "Toggles the torch."),
        Entry(InternetTile::class.java, "Internet", R.drawable.ic_tile_wifi, "Opens the Wi-Fi / mobile data panel."),
        Entry(VolumeTile::class.java, "Volume", R.drawable.ic_tile_volume, "Opens the volume panel."),
        Entry(AppTile::class.java, "Favourite app", R.drawable.ic_tile_app, "Launches the app you choose below."),
        Entry(SettingTile::class.java, "Settings shortcut", R.drawable.ic_tile_settings, "Opens the settings screen you choose below."),
    )

    val canPrompt get() = Build.VERSION.SDK_INT >= 33

    /** Android 13+ shows a system confirmation dialog; earlier versions need the manual Quick Settings editor. */
    fun request(ctx: Context, e: Entry, result: (String) -> Unit) {
        if (!canPrompt) { result("Open Quick Settings, tap the pencil, and drag “${e.title}” into your tiles."); return }
        val sbm = ctx.getSystemService(StatusBarManager::class.java)
        sbm.requestAddTileService(ComponentName(ctx, e.cls), e.title, Icon.createWithResource(ctx, e.iconRes), ctx.mainExecutor) { r ->
            result(
                when (r) {
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED -> "Tile added"
                    StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED -> "Tile is already in Quick Settings"
                    else -> "Not added"
                },
            )
        }
    }
}
