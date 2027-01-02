package com.ioslauncher.launcher.widget

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.Cursor
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Typeface
import android.net.Uri
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import android.provider.MediaStore
import android.view.Gravity
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.ioslauncher.launcher.R
import com.ioslauncher.launcher.ui.view.AnalogClockView
import com.ioslauncher.launcher.ui.view.BatteryGaugeView
import com.ioslauncher.launcher.util.LeaMaterial
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executors

/**
 * Builds the built-in LEA widgets. Every data source fails closed: a missing
 * permission or a network error shows a short German/English hint instead of
 * crashing the home screen.
 */
class BuiltinWidgetFactory(private val context: Context) {

    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()

    fun build(widget: HomeWidget, onNeedPermission: (String) -> Unit): LinearLayout {
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
        }
        when (BuiltinWidget.fromPref(widget.builtin)) {
            BuiltinWidget.CLOCK -> bindClock(root, widget.size)
            BuiltinWidget.WEATHER -> bindWeather(root)
            BuiltinWidget.CALENDAR -> bindCalendar(root, onNeedPermission)
            BuiltinWidget.BATTERY -> bindBattery(root)
            BuiltinWidget.PHOTOS -> bindPhotos(root, onNeedPermission)
            null -> root.addView(label(context.getString(R.string.widget_unavailable), 14f, false))
        }
        return root
    }

    private fun bindClock(root: LinearLayout, size: WidgetSize) {
        root.orientation = if (size == WidgetSize.SMALL) LinearLayout.VERTICAL else LinearLayout.HORIZONTAL
        root.gravity = Gravity.CENTER
        val dial = AnalogClockView(context)
        val dialSize = dp(if (size == WidgetSize.LARGE) 168 else if (size == WidgetSize.SMALL) 92 else 108)
        root.addView(dial, LinearLayout.LayoutParams(dialSize, dialSize))
        val copy = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(dp(10), 0, 0, 0)
        }
        val time = label("", if (size == WidgetSize.SMALL) 22f else 32f, true)
        val date = label("", 13f, false)
        copy.addView(time)
        copy.addView(date)
        if (size != WidgetSize.SMALL) root.addView(copy) else {
            root.addView(time)
            root.addView(date)
        }
        val tick = object : Runnable {
            override fun run() {
                val now = Date()
                time.text = SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
                date.text = SimpleDateFormat("EEEE, d. MMMM", Locale.getDefault()).format(now)
                if (root.isAttachedToWindow) main.postDelayed(this, 15_000L)
            }
        }
        root.addOnAttachStateChangeListener(object : android.view.View.OnAttachStateChangeListener {
            override fun onViewAttachedToWindow(v: android.view.View) {
                tick.run()
            }
            override fun onViewDetachedFromWindow(v: android.view.View) {
                main.removeCallbacks(tick)
            }
        })
        if (root.isAttachedToWindow) tick.run() else root.post(tick)
    }

    private fun bindWeather(root: LinearLayout) {
        root.background = null
        val temp = label("–°", 34f, true)
        val detail = label(context.getString(R.string.widget_weather_loading), 13f, false)
        root.addView(label(context.getString(R.string.widget_weather), 12f, false))
        root.addView(temp)
        root.addView(detail)
        val cached = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val cachedTemp = cached.getString(KEY_TEMP, null)
        if (cachedTemp != null) {
            temp.text = cachedTemp
            detail.text = cached.getString(KEY_DETAIL, "")
        }
        io.execute {
            val result = fetchWeather()
            main.post {
                if (result == null) {
                    if (cachedTemp == null) detail.text = context.getString(R.string.widget_weather_offline)
                } else {
                    temp.text = result.first
                    detail.text = result.second
                    root.background = weatherSky(result.second)
                    cached.edit().putString(KEY_TEMP, result.first).putString(KEY_DETAIL, result.second).apply()
                }
            }
        }
    }

    private fun fetchWeather(): Pair<String, String>? {
        return try {
            val url = URL(
                "https://api.open-meteo.com/v1/forecast?latitude=52.52&longitude=13.41" +
                    "&current=temperature_2m,weather_code&timezone=auto"
            )
            val connection = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
            }
            connection.inputStream.bufferedReader().use { reader ->
                val json = JSONObject(reader.readText())
                val current = json.getJSONObject("current")
                val degrees = current.getDouble("temperature_2m").toInt()
                val code = current.optInt("weather_code", 0)
                "$degrees°" to weatherLabel(code)
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun weatherSky(detail: String): android.graphics.drawable.Drawable {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        val night = hour < 7 || hour >= 20
        val rain = detail == context.getString(R.string.weather_rain) ||
            detail == context.getString(R.string.weather_storm)
        val top = when {
            night -> 0xFF1A2748.toInt()
            rain -> 0xFF4A6278.toInt()
            else -> 0xFF6EB6F0.toInt()
        }
        val bottom = when {
            night -> 0xFF0C1428.toInt()
            rain -> 0xFF243444.toInt()
            else -> 0xFF2A6CB0.toInt()
        }
        return LeaMaterial.panel(context, top, bottom, 18f)
    }

    private fun weatherLabel(code: Int): String = context.getString(
        when (code) {
            0 -> R.string.weather_clear
            in 1..3 -> R.string.weather_cloudy
            in 45..48 -> R.string.weather_fog
            in 51..67, in 80..82 -> R.string.weather_rain
            in 71..77, in 85..86 -> R.string.weather_snow
            in 95..99 -> R.string.weather_storm
            else -> R.string.weather_cloudy
        }
    )

    private fun bindCalendar(root: LinearLayout, onNeedPermission: (String) -> Unit) {
        val header = label(context.getString(R.string.widget_calendar), 12f, true)
        header.setTextColor(0xFFB42318.toInt())
        root.addView(header)
        if (!granted(Manifest.permission.READ_CALENDAR)) {
            val hint = label(context.getString(R.string.widget_calendar_permission), 14f, false)
            hint.setTextColor(0xFF3A2A24.toInt())
            root.addView(hint)
            root.setOnClickListener { onNeedPermission(Manifest.permission.READ_CALENDAR) }
            return
        }
        val events = nextEvents()
        if (events.isEmpty()) {
            val empty = label(context.getString(R.string.widget_calendar_empty), 15f, true)
            empty.setTextColor(0xFF2A211C.toInt())
            root.addView(empty)
        } else {
            events.take(3).forEach { (title, whenText) ->
                val titleView = label(title, 15f, true)
                val whenView = label(whenText, 12f, false)
                titleView.setTextColor(0xFF2A211C.toInt())
                whenView.setTextColor(0xFF6B5348.toInt())
                root.addView(titleView)
                root.addView(whenView)
            }
        }
    }

    private fun nextEvents(): List<Pair<String, String>> {
        val now = System.currentTimeMillis()
        val end = now + 7L * 24 * 60 * 60 * 1000
        val uri = CalendarContract.Instances.CONTENT_URI.buildUpon()
            .appendPath(now.toString())
            .appendPath(end.toString())
            .build()
        val projection = arrayOf(
            CalendarContract.Instances.TITLE,
            CalendarContract.Instances.BEGIN
        )
        val out = mutableListOf<Pair<String, String>>()
        var cursor: Cursor? = null
        try {
            cursor = context.contentResolver.query(
                uri, projection, null, null, CalendarContract.Instances.BEGIN + " ASC"
            )
            val format = SimpleDateFormat("EEE HH:mm", Locale.getDefault())
            while (cursor != null && cursor.moveToNext() && out.size < 3) {
                val title = cursor.getString(0)?.ifBlank { context.getString(R.string.widget_calendar) }
                    ?: context.getString(R.string.widget_calendar)
                out += title to format.format(Date(cursor.getLong(1)))
            }
        } catch (_: Exception) {
            return emptyList()
        } finally {
            cursor?.close()
        }
        return out
    }

    private fun bindBattery(root: LinearLayout) {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val manager = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val fromIntent = if (level >= 0 && scale > 0) (level * 100) / scale else -1
        val percent = if (fromIntent >= 0) fromIntent
        else manager?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: -1
        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        root.addView(label(context.getString(R.string.widget_battery), 12f, false))
        root.addView(label(if (percent >= 0) "$percent %" else "–", 32f, true))
        root.addView(BatteryGaugeView(context).apply { this.percent = percent.coerceAtLeast(0) })
        root.addView(
            label(
                context.getString(if (charging) R.string.widget_battery_charging else R.string.widget_battery_discharging),
                13f,
                false
            )
        )
    }

    private fun bindPhotos(root: LinearLayout, onNeedPermission: (String) -> Unit) {
        val permission = if (android.os.Build.VERSION.SDK_INT >= 33) {
            Manifest.permission.READ_MEDIA_IMAGES
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        root.addView(label(context.getString(R.string.widget_photos), 12f, false))
        if (!granted(permission)) {
            root.addView(label(context.getString(R.string.widget_photos_permission), 14f, false))
            root.setOnClickListener { onNeedPermission(permission) }
            return
        }
        val bitmap = latestPhoto()
        if (bitmap == null) {
            root.addView(label(context.getString(R.string.widget_photos_empty), 14f, false))
        } else {
            root.addView(
                ImageView(context).apply {
                    setImageBitmap(bitmap)
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    layoutParams = LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
                    )
                }
            )
        }
    }

    private fun latestPhoto(): Bitmap? {
        return try {
            val projection = arrayOf(MediaStore.Images.Media._ID)
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                projection,
                null,
                null,
                MediaStore.Images.Media.DATE_ADDED + " DESC"
            )?.use { cursor ->
                if (!cursor.moveToFirst()) return null
                val id = cursor.getLong(0)
                val uri = Uri.withAppendedPath(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id.toString())
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun granted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    private fun label(text: String, size: Float, bold: Boolean): TextView =
        TextView(context).apply {
            this.text = text
            textSize = size
            setTextColor(0xF2FFFFFF.toInt())
            if (bold) typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            fontFeatureSettings = "tnum"
            maxLines = 2
        }

    private fun dp(value: Int): Int =
        (value * context.resources.displayMetrics.density).toInt()

    private companion object {
        const val PREFS = "launcher_widget_cache"
        const val KEY_TEMP = "weather_temp"
        const val KEY_DETAIL = "weather_detail"
    }
}
