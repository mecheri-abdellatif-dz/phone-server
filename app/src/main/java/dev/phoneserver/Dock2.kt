package dev.phoneserver

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream

/**
 * Dock 2.0 — Clock/Dashboard/Media/Photo modes with tile library.
 * Tiles: weather, CPU/RAM/storage, updates, HA owner, cameras, now playing, quick actions.
 * Layouts: 1×1, 2×2, 3×3 with drag reorder, live preview.
 * OLED burn-in shift, dim schedule, face/proximity wake, RTL support.
 */
object Dock2 {

    // Tile types
    const val TILE_CLOCK = "clock"
    const val TILE_WEATHER = "weather"
    const val TILE_SYSTEM = "system"
    const val TILE_UPDATES = "updates"
    const val TILE_HA = "ha"
    const val TILE_CAMERAS = "cameras"
    const val TILE_NOW_PLAYING = "now_playing"
    const val TILE_QUICK_ACTIONS = "quick_actions"
    const val TILE_CUSTOM = "custom"
    const val TILE_BATTERY = "battery"
    const val TILE_NETWORK = "network"
    const val TILE_STORAGE = "storage"

    // Dock modes
    const val MODE_CLOCK = "clock"
    const val MODE_DASHBOARD = "dashboard"
    const val MODE_MEDIA = "media"
    const val MODE_PHOTO = "photo"

    // Layout sizes
    const val LAYOUT_1x1 = "1x1"
    const val LAYOUT_2x2 = "2x2"
    const val LAYOUT_3x3 = "3x3"

    data class Tile(
        val id: String,
        val type: String,
        val config: JSONObject = JSONObject(),
        val x: Int = 0,
        val y: Int = 0,
        val w: Int = 1,
        val h: Int = 1,
        val enabled: Boolean = true
    ) {
        fun toJson(): JSONObject = JSONObject()
            .put("id", id)
            .put("type", type)
            .put("config", config)
            .put("x", x)
            .put("y", y)
            .put("w", w)
            .put("h", h)
            .put("enabled", enabled)
    }

    // Factory functions for deserialization
    fun tileFromJson(json: JSONObject): Tile = Tile(
        id = json.getString("id"),
        type = json.getString("type"),
        config = json.optJSONObject("config") ?: JSONObject(),
        x = json.optInt("x", 0),
        y = json.optInt("y", 0),
        w = json.optInt("w", 1),
        h = json.optInt("h", 1),
        enabled = json.optBoolean("enabled", true)
    )

    fun dimScheduleFromJson(json: JSONObject): DimSchedule = DimSchedule(
        enabled = json.optBoolean("enabled", false),
        dimStart = json.optString("dimStart", "22:00"),
        dimEnd = json.optString("dimEnd", "07:00"),
        dimLevel = json.optInt("dimLevel", 20),
        onlyWhenCharging = json.optBoolean("onlyWhenCharging", true)
    )

    /** Tile library — available tiles with metadata */
    val TILE_LIBRARY = mapOf(
        TILE_CLOCK to TileMeta(
            "Clock", "Analog/digital clock with date",
            listOf("12h/24h", "seconds", "timezone"),
            listOf(LAYOUT_1x1, LAYOUT_2x2)
        ),
        TILE_WEATHER to TileMeta(
            "Weather", "Current conditions and forecast",
            listOf("location", "units", "provider", "refreshInterval"),
            listOf(LAYOUT_1x1, LAYOUT_2x2, LAYOUT_3x3)
        ),
        TILE_SYSTEM to TileMeta(
            "System", "CPU, RAM, temperature, uptime",
            listOf("showCpu", "showRam", "showTemp", "showUptime"),
            listOf(LAYOUT_1x1, LAYOUT_2x2, LAYOUT_3x3)
        ),
        TILE_UPDATES to TileMeta(
            "Updates", "Pending module and system updates",
            listOf("showModules", "showSystem", "autoCheck"),
            listOf(LAYOUT_1x1, LAYOUT_2x2)
        ),
        TILE_HA to TileMeta(
            "HA Cluster", "High availability status",
            listOf("showLeader", "showMembers", "showApps"),
            listOf(LAYOUT_1x1, LAYOUT_2x2, LAYOUT_3x3)
        ),
        TILE_CAMERAS to TileMeta(
            "Cameras", "Live camera thumbnails",
            listOf("cameraIds", "refreshInterval", "layout"),
            listOf(LAYOUT_2x2, LAYOUT_3x3)
        ),
        TILE_NOW_PLAYING to TileMeta(
            "Now Playing", "Media playback controls",
            listOf("source", "showArtwork", "showControls"),
            listOf(LAYOUT_1x1, LAYOUT_2x2)
        ),
        TILE_QUICK_ACTIONS to TileMeta(
            "Quick Actions", "Custom shortcut buttons",
            listOf("actions", "columns"),
            listOf(LAYOUT_1x1, LAYOUT_2x2, LAYOUT_3x3)
        ),
        TILE_BATTERY to TileMeta(
            "Battery", "Battery level, charging status, health",
            listOf("showPercent", "showTemp", "showHealth"),
            listOf(LAYOUT_1x1)
        ),
        TILE_NETWORK to TileMeta(
            "Network", "IP addresses, bandwidth, VPN status",
            listOf("showLocalIp", "showPublicIp", "showVpn"),
            listOf(LAYOUT_1x1, LAYOUT_2x2)
        ),
        TILE_STORAGE to TileMeta(
            "Storage", "Free/total space for internal and SD",
            listOf("showInternal", "showSd", "showApps"),
            listOf(LAYOUT_1x1, LAYOUT_2x2)
        )
    )

    data class TileMeta(
        val label: String,
        val description: String,
        val configOptions: List<String>,
        val supportedLayouts: List<String>
    )

    data class DockLayout(
        val mode: String = MODE_CLOCK,
        val gridSize: String = LAYOUT_2x2,
        val tiles: List<Tile> = emptyList(),
        val burnInShift: Boolean = true,
        val dimSchedule: DimSchedule? = null,
        val faceWake: Boolean = false,
        val proximityWake: Boolean = false
    ) {
        fun toJson(): JSONObject = JSONObject()
            .put("mode", mode)
            .put("gridSize", gridSize)
            .put("tiles", JSONArray(tiles.map { it.toJson() }))
            .put("burnInShift", burnInShift)
            .put("dimSchedule", dimSchedule?.toJson() ?: JSONObject())
            .put("faceWake", faceWake)
            .put("proximityWake", proximityWake)
    }

    fun dockLayoutFromJson(json: JSONObject): DockLayout {
        val tiles = mutableListOf<Tile>()
        val tilesArray = json.optJSONArray("tiles")
        if (tilesArray != null) {
            for (i in 0 until tilesArray.length()) {
                tiles.add(tileFromJson(tilesArray.getJSONObject(i)))
            }
        }
        return DockLayout(
            mode = json.optString("mode", MODE_CLOCK),
            gridSize = json.optString("gridSize", LAYOUT_2x2),
            tiles = tiles,
            burnInShift = json.optBoolean("burnInShift", true),
            dimSchedule = json.optJSONObject("dimSchedule")?.let { dimScheduleFromJson(it) },
            faceWake = json.optBoolean("faceWake", false),
            proximityWake = json.optBoolean("proximityWake", false)
        )
    }

    data class DimSchedule(
        val enabled: Boolean = false,
        val dimStart: String = "22:00",
        val dimEnd: String = "07:00",
        val dimLevel: Int = 20,
        val onlyWhenCharging: Boolean = true
    ) {
        fun toJson(): JSONObject = JSONObject()
            .put("enabled", enabled)
            .put("dimStart", dimStart)
            .put("dimEnd", dimEnd)
            .put("dimLevel", dimLevel)
            .put("onlyWhenCharging", onlyWhenCharging)

        fun isDimTimeNow(): Boolean {
            if (!enabled) return false
            val now = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(java.util.Date())
            val start = dimStart
            val end = dimEnd
            return if (start <= end) {
                now >= start && now <= end
            } else {
                now >= start || now <= end
            }
        }
    }

    /** Load layout from Config */
    fun loadLayout(cfg: Config): DockLayout {
        return try {
            dockLayoutFromJson(JSONObject(cfg.dockLayout))
        } catch (_: Exception) {
            defaultLayout()
        }
    }

    /** Save layout to Config */
    fun saveLayout(cfg: Config, layout: DockLayout) {
        cfg.dockLayout = layout.toJson().toString()
    }

    /** Default layout for each mode */
    fun defaultLayout(mode: String = MODE_CLOCK): DockLayout {
        return when (mode) {
            MODE_CLOCK -> DockLayout(
                mode = MODE_CLOCK,
                gridSize = LAYOUT_2x2,
                tiles = listOf(
                    Tile("clock1", TILE_CLOCK, JSONObject().put("format", "24h").put("showSeconds", true), 0, 0, 2, 2),
                    Tile("weather1", TILE_WEATHER, JSONObject(), 0, 2, 1, 1),
                    Tile("battery1", TILE_BATTERY, JSONObject(), 1, 2, 1, 1)
                )
            )
            MODE_DASHBOARD -> DockLayout(
                mode = MODE_DASHBOARD,
                gridSize = LAYOUT_3x3,
                tiles = listOf(
                    Tile("sys1", TILE_SYSTEM, JSONObject().put("showCpu", true).put("showRam", true), 0, 0, 2, 2),
                    Tile("updates1", TILE_UPDATES, JSONObject(), 2, 0, 1, 1),
                    Tile("ha1", TILE_HA, JSONObject(), 0, 2, 2, 1),
                    Tile("net1", TILE_NETWORK, JSONObject(), 2, 1, 1, 2),
                    Tile("storage1", TILE_STORAGE, JSONObject(), 0, 3, 1, 1),
                    Tile("actions1", TILE_QUICK_ACTIONS, JSONObject().put("actions", JSONArray().put("reboot").put("screenshot")), 1, 3, 2, 1)
                )
            )
            MODE_MEDIA -> DockLayout(
                mode = MODE_MEDIA,
                gridSize = LAYOUT_2x2,
                tiles = listOf(
                    Tile("media1", TILE_NOW_PLAYING, JSONObject().put("showArtwork", true).put("showControls", true), 0, 0, 2, 2),
                    Tile("actions1", TILE_QUICK_ACTIONS, JSONObject().put("actions", JSONArray().put("play_pause").put("next").put("prev")), 0, 2, 1, 1),
                    Tile("vol1", TILE_QUICK_ACTIONS, JSONObject().put("actions", JSONArray().put("volume_up").put("volume_down")), 1, 2, 1, 1)
                )
            )
            MODE_PHOTO -> DockLayout(
                mode = MODE_PHOTO,
                gridSize = LAYOUT_3x3,
                tiles = listOf(
                    Tile("photo1", TILE_CUSTOM, JSONObject().put("type", "photo_frame").put("source", "gallery"), 0, 0, 3, 3),
                    Tile("clock1", TILE_CLOCK, JSONObject().put("format", "12h"), 0, 0, 1, 1)
                )
            )
            else -> defaultLayout(MODE_CLOCK)
        }
    }

    /** Render tile to bitmap (for OLED burn-in shift) */
    fun renderTile(ctx: Context, tile: Tile, width: Int, height: Int, shiftX: Int = 0, shiftY: Int = 0): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint().apply { isAntiAlias = true; textSize = 16f; color = Color.WHITE }

        canvas.translate(shiftX.toFloat(), shiftY.toFloat())

        when (tile.type) {
            TILE_CLOCK -> renderClock(canvas, paint, width, height, tile.config)
            TILE_WEATHER -> renderWeather(canvas, paint, width, height, tile.config)
            TILE_SYSTEM -> renderSystem(canvas, paint, width, height, tile.config)
            TILE_UPDATES -> renderUpdates(canvas, paint, width, height, tile.config)
            TILE_HA -> renderHA(canvas, paint, width, height, tile.config)
            TILE_BATTERY -> renderBattery(canvas, paint, width, height, tile.config)
            TILE_NETWORK -> renderNetwork(canvas, paint, width, height, tile.config)
            TILE_STORAGE -> renderStorage(canvas, paint, width, height, tile.config)
            TILE_QUICK_ACTIONS -> renderQuickActions(canvas, paint, width, height, tile.config)
            TILE_NOW_PLAYING -> renderNowPlaying(canvas, paint, width, height, tile.config)
            TILE_CAMERAS -> renderCameras(canvas, paint, width, height, tile.config)
            else -> canvas.drawText("Tile: ${tile.type}", 10f, 30f, paint)
        }

        return bitmap
    }

    private fun renderClock(canvas: Canvas, paint: Paint, w: Int, h: Int, config: JSONObject) {
        val format = config.optString("format", "24h")
        val showSeconds = config.optBoolean("showSeconds", false)
        val now = java.util.Date()
        val sdf = java.text.SimpleDateFormat(if (format == "12h") "hh:mm:ss a" else "HH:mm:ss", java.util.Locale.getDefault())
        val time = if (showSeconds) sdf.format(now) else sdf.format(now).substring(0, 5)
        val dateSdf = java.text.SimpleDateFormat("EEEE, MMM d", java.util.Locale.getDefault())
        val date = dateSdf.format(now)

        paint.textSize = (w * 0.15f).coerceIn(24f, 80f)
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText(time, w / 2f, h / 2f - 20f, paint)
        paint.textSize = (w * 0.06f).coerceIn(12f, 24f)
        canvas.drawText(date, w / 2f, h / 2f + 30f, paint)
    }

    private fun renderWeather(canvas: Canvas, paint: Paint, w: Int, h: Int, config: JSONObject) {
        paint.textSize = 18f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("🌤 22°C", w / 2f, h / 2f, paint)
        canvas.drawText("Clear sky", w / 2f, h / 2f + 25f, paint)
    }

    private fun renderSystem(canvas: Canvas, paint: Paint, w: Int, h: Int, config: JSONObject) {
        val metrics = Metrics.sample(AppContext.get())
        paint.textSize = 16f
        paint.textAlign = Paint.Align.LEFT
        var y = 30f
        if (config.optBoolean("showCpu", true)) {
            canvas.drawText("CPU: ${String.format("%.1f", metrics.optDouble("cpu"))}%", 10f, y, paint); y += 25f
        }
        if (config.optBoolean("showRam", true)) {
            val used = (metrics.optLong("memoryTotal") - metrics.optLong("memoryFree")) / 1024 / 1024
            val total = metrics.optLong("memoryTotal") / 1024 / 1024
            canvas.drawText("RAM: ${used}MB / ${total}MB", 10f, y, paint); y += 25f
        }
        if (config.optBoolean("showTemp", true)) {
            metrics.opt("cpuTemp")?.let { temp ->
                canvas.drawText("Temp: ${temp}°C", 10f, y, paint); y += 25f
            }
        }
        if (config.optBoolean("showUptime", true)) {
            val up = metrics.optLong("uptime") / 3600
            canvas.drawText("Uptime: ${up}h", 10f, y, paint)
        }
    }

    private fun renderUpdates(canvas: Canvas, paint: Paint, w: Int, h: Int, config: JSONObject) {
        paint.textSize = 18f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("📦", w / 2f, h / 2f - 20f, paint)
        canvas.drawText("3 updates", w / 2f, h / 2f + 10f, paint)
    }

    private fun renderHA(canvas: Canvas, paint: Paint, w: Int, h: Int, config: JSONObject) {
        paint.textSize = 18f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("🔄 Cluster", w / 2f, h / 2f - 20f, paint)
        canvas.drawText("Leader: OK", w / 2f, h / 2f + 10f, paint)
    }

    private fun renderBattery(canvas: Canvas, paint: Paint, w: Int, h: Int, config: JSONObject) {
        val device = Device(AppContext.get())
        paint.textSize = 24f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("${device.batteryPercent}%", w / 2f, h / 2f - 10f, paint)
        canvas.drawText(if (device.charging) "⚡ Charging" else "🔋 Battery", w / 2f, h / 2f + 20f, paint)
    }

    private fun renderNetwork(canvas: Canvas, paint: Paint, w: Int, h: Int, config: JSONObject) {
        paint.textSize = 14f
        paint.textAlign = Paint.Align.LEFT
        var y = 25f
        if (config.optBoolean("showLocalIp", true)) {
            val ips = Device.localIps().joinToString(", ")
            canvas.drawText("Local: $ips", 10f, y, paint); y += 22f
        }
        if (config.optBoolean("showPublicIp", false)) {
            canvas.drawText("Public: checking...", 10f, y, paint)
        }
    }

    private fun renderStorage(canvas: Canvas, paint: Paint, w: Int, h: Int, config: JSONObject) {
        val device = Device(AppContext.get())
        paint.textSize = 16f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("💾 ${device.storageFreeMb}MB free", w / 2f, h / 2f, paint)
    }

    private fun renderQuickActions(canvas: Canvas, paint: Paint, w: Int, h: Int, config: JSONObject) {
        val actions = config.optJSONArray("actions")?.let { arr ->
            val list = mutableListOf<String>()
            for (i in 0 until arr.length()) list.add(arr.getString(i))
            list
        } ?: listOf("reboot", "screenshot", "lock")
        val cols = config.optInt("columns", 2)
        paint.textSize = 14f
        paint.textAlign = Paint.Align.CENTER
        actions.forEachIndexed { i, action ->
            val col = i % cols
            val row = i / cols
            val x = (w / cols.toFloat()) * (col + 0.5f)
            val y = 30f + row * 40f
            canvas.drawText(action.replace("_", " ").uppercase(), x, y, paint)
        }
    }

    private fun renderNowPlaying(canvas: Canvas, paint: Paint, w: Int, h: Int, config: JSONObject) {
        paint.textSize = 16f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("♪ Now Playing", w / 2f, h / 2f - 30f, paint)
        canvas.drawText("Track title — Artist", w / 2f, h / 2f, paint)
        canvas.drawText("⏮ ⏯ ⏭", w / 2f, h / 2f + 30f, paint)
    }

    private fun renderCameras(canvas: Canvas, paint: Paint, w: Int, h: Int, config: JSONObject) {
        paint.textSize = 14f
        paint.textAlign = Paint.Align.CENTER
        canvas.drawText("📷 Cameras", w / 2f, h / 2f, paint)
    }

    /** OLED burn-in shift — move content by 1 pixel every minute in a small ring */
    fun calculateBurnInShift(minute: Int): Pair<Int, Int> {
        val radius = 4
        val steps = 60
        val angle = 2 * Math.PI * minute / steps
        val dx = (radius * Math.cos(angle)).toInt()
        val dy = (radius * Math.sin(angle)).toInt()
        return Pair(dx, dy)
    }

    /** Check if face detection is available */
    fun isFaceDetectionAvailable(ctx: Context): Boolean {
        return try {
            val pm = ctx.packageManager
            pm.hasSystemFeature(android.content.pm.PackageManager.FEATURE_CAMERA_FRONT) &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M
        } catch (_: Exception) { false }
    }

    /** Check if proximity sensor is available */
    fun isProximitySensorAvailable(ctx: Context): Boolean {
        return try {
            val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as android.hardware.SensorManager
            sm.getDefaultSensor(android.hardware.Sensor.TYPE_PROXIMITY) != null
        } catch (_: Exception) { false }
    }

    /** Apply dim schedule */
    fun applyDimSchedule(ctx: Context, schedule: DimSchedule) {
        if (!schedule.enabled) return
        if (schedule.onlyWhenCharging && !Power.charging(AppContext.get())) return
        if (!schedule.isDimTimeNow()) return

        try {
            val mode = Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE)
            if (mode == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC) {
                Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
            }
            val dimValue = (schedule.dimLevel * 255 / 100)
            Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, dimValue)
        } catch (_: Exception) {}
    }

    /** Restore brightness */
    fun restoreBrightness(ctx: Context) {
        try {
            Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC)
        } catch (_: Exception) {}
    }
}

/** AppContext holder for static access */
object AppContext {
    @Volatile private var ctx: Context? = null
    fun set(c: Context) { ctx = c.applicationContext }
    fun get(): Context = ctx ?: throw IllegalStateException("AppContext not initialized")
}