package com.example.mipt_pd_5

import android.app.Activity
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.card.MaterialCardView
import com.google.android.material.color.MaterialColors
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import com.google.android.material.R as M

private val LT = Locale.forLanguageTag("lt")
private val MEDIUM = Typeface.create("sans-serif-medium", Typeface.NORMAL)

private fun utcMillis(s: String): Long =
    SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.parse(s)!!.time

/** Header gradient (top-left → bottom-right) matching the sky. */
private fun skyColors(code: String?, night: Boolean): IntArray {
    val c = code.orEmpty()
    return when {
        "thunder" in c -> intArrayOf(0xFF1F2933.toInt(), 0xFF4A3B6B.toInt())
        night -> intArrayOf(0xFF0B1A3A.toInt(), 0xFF2C4A86.toInt())
        "snow" in c -> intArrayOf(0xFF4F6D8F.toInt(), 0xFF9DB7D5.toInt())
        "rain" in c || "sleet" in c || "hail" in c -> intArrayOf(0xFF37474F.toInt(), 0xFF6C8796.toInt())
        c == "cloudy" || c == "fog" -> intArrayOf(0xFF4F6B7A.toInt(), 0xFF93A8B5.toInt())
        c == "clear" -> intArrayOf(0xFF1565C0.toInt(), 0xFF5EB3F6.toInt())
        else -> intArrayOf(0xFF2F6FB0.toInt(), 0xFF8DB4D6.toInt()) // partly cloudy
    }
}

fun showWeather(activity: Activity, place: Place, allHours: List<Hour>) {
    // The API list starts a few hours in the past; start from the current hour.
    val hourAgo = System.currentTimeMillis() - 3_600_000
    val hours = allHours.dropWhile { utcMillis(it.timeUtc) <= hourAgo }.ifEmpty { allHours }
    val now = hours.first()
    val d = activity.resources.displayMetrics.density
    fun dp(x: Int) = (x * d).toInt()

    val v = activity.layoutInflater.inflate(R.layout.sheet_weather, null)
    fun text(id: Int, s: String) { v.findViewById<TextView>(id).text = s }
    fun color(attr: Int) = MaterialColors.getColor(v, attr)
    val surface = color(M.attr.colorSurfaceContainerHigh)
    val onSurface = color(M.attr.colorOnSurface)
    val muted = color(M.attr.colorOnSurfaceVariant)
    val night = isNight(utcMillis(now.timeUtc), place.lat, place.lon)

    // Header
    v.findViewById<View>(R.id.header).background =
        GradientDrawable(GradientDrawable.Orientation.TL_BR, skyColors(now.condition, night)).apply {
            val r = 28 * d // matches the Material 3 bottom-sheet corner
            cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
        }
    text(R.id.title, place.name)
    text(R.id.subtitle, place.division)
    text(R.id.temp, deg(now.temp))
    text(R.id.emoji, conditionEmoji(now.condition, night))
    text(R.id.summary, listOf(conditionLabel(now.condition), "jaučiasi kaip ${deg(now.feelsLike)}")
        .filter { it.isNotEmpty() }.joinToString(" · "))

    // 2×2 detail tiles
    fun tile(row: Int, label: String, value: String, sub: String) {
        v.findViewById<LinearLayout>(row).addView(MaterialCardView(activity).apply {
            radius = 20 * d; cardElevation = 0f; strokeWidth = 0
            setCardBackgroundColor(surface)
            layoutParams = LinearLayout.LayoutParams(0, WRAP_CONTENT, 1f).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) }
            addView(LinearLayout(activity).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(16), dp(14), dp(16), dp(14))
                addView(TextView(activity).apply { text = label; textSize = 13f; setTextColor(muted) })
                addView(TextView(activity).apply { text = value; textSize = 22f; typeface = MEDIUM; setTextColor(onSurface) })
                addView(TextView(activity).apply { text = sub; textSize = 12f; setTextColor(muted) })
            })
        })
    }
    tile(R.id.tiles1, "💨  Vėjas", "%.0f m/s %s".format(now.wind, windArrow(now.windDir)), "gūsiai iki %.0f m/s".format(now.gust))
    tile(R.id.tiles1, "💧  Drėgmė", "${now.humidity} %", "santykinė")
    tile(R.id.tiles2, "🧭  Slėgis", "%.0f hPa".format(now.pressure), "jūros lygyje")
    tile(R.id.tiles2, "☔  Krituliai", "%.1f mm".format(now.precip), "per valandą")

    // Next 24 h as pills; "now" highlighted
    val strip = v.findViewById<LinearLayout>(R.id.hours)
    val hourFmt = SimpleDateFormat("HH", LT)
    val accent = color(M.attr.colorPrimaryContainer)
    val onAccent = color(M.attr.colorOnPrimaryContainer)
    hours.take(24).forEachIndexed { i, h ->
        val t = utcMillis(h.timeUtc)
        val fg = if (i == 0) onAccent else onSurface
        strip.addView(LinearLayout(activity).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(14), dp(12), dp(14), dp(12))
            background = GradientDrawable().apply { cornerRadius = 22 * d; setColor(if (i == 0) accent else surface) }
            layoutParams = LinearLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT).apply { marginEnd = dp(8) }
            addView(TextView(activity).apply { text = if (i == 0) "Dabar" else hourFmt.format(t); textSize = 13f; setTextColor(fg) })
            addView(TextView(activity).apply {
                text = conditionEmoji(h.condition, isNight(t, place.lat, place.lon)); textSize = 26f
                setPadding(0, dp(6), 0, dp(6))
            })
            addView(TextView(activity).apply { text = deg(h.temp); textSize = 16f; typeface = MEDIUM; setTextColor(fg) })
        })
    }

    v.findViewById<TempChartView>(R.id.chart).points = hours.map { utcMillis(it.timeUtc) to it.temp }

    BottomSheetDialog(activity).apply {
        setContentView(v)
        behavior.state = BottomSheetBehavior.STATE_EXPANDED
        behavior.skipCollapsed = true
        show()
    }
}

/** Temperature over time: cold-to-warm line with a soft fill, a "now" dot and a tick at each local midnight. */
class TempChartView(context: Context, attrs: AttributeSet?) : View(context, attrs) {
    var points: List<Pair<Long, Double>> = emptyList()
        set(value) { field = value.filter { !it.second.isNaN() }; invalidate() }

    private val d = resources.displayMetrics.density
    private val muted = MaterialColors.getColor(this, M.attr.colorOnSurfaceVariant)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE; strokeWidth = 3 * d; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND
    }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)
    private val dot = Paint(Paint.ANTI_ALIAS_FLAG)
    private val grid = Paint().apply { color = muted; alpha = 40; strokeWidth = d }
    private val label = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = muted; textSize = 12 * d }
    private val dayLabel = Paint(label).apply { textAlign = Paint.Align.CENTER }
    private val dayFmt = SimpleDateFormat("EEE", LT)

    override fun onDraw(c: Canvas) {
        if (points.size < 2) return
        val left = 30 * d; val top = 10 * d; val bottom = height - 22 * d; val right = width - 6 * d
        val t0 = points.first().first; val t1 = points.last().first
        val lo = points.minOf { it.second }; val hi = points.maxOf { it.second }
        val span = (hi - lo).coerceAtLeast(1.0)
        fun x(t: Long) = left + (t - t0).toFloat() / (t1 - t0) * (right - left)
        fun y(v: Double) = bottom - ((v - lo) / span).toFloat() * (bottom - top)

        // Midnight ticks, weekday label centred in each day
        val cal = Calendar.getInstance().apply {
            timeInMillis = t0
            set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
            add(Calendar.DAY_OF_MONTH, 1)
        }
        while (cal.timeInMillis < t1) {
            val tx = x(cal.timeInMillis)
            c.drawLine(tx, top, tx, bottom, grid)
            val name = dayFmt.format(cal.time)
            cal.add(Calendar.DAY_OF_MONTH, 1)
            val end = minOf(x(cal.timeInMillis), right)
            if (end - tx > 24 * d) c.drawText(name, (tx + end) / 2, height - 4 * d, dayLabel)
        }
        if (lo < 0 && hi > 0) c.drawLine(left, y(0.0), right, y(0.0), grid)
        c.drawText(deg(hi), 0f, top + label.textSize / 2, label)
        c.drawText(deg(lo), 0f, bottom, label)

        val path = Path()
        points.forEachIndexed { i, (t, v) -> if (i == 0) path.moveTo(x(t), y(v)) else path.lineTo(x(t), y(v)) }
        val area = Path(path).apply { lineTo(x(t1), bottom); lineTo(x(t0), bottom); close() }
        fill.shader = LinearGradient(0f, top, 0f, bottom,
            (tempColor(hi) and 0xFFFFFF) or 0x66000000, tempColor(lo) and 0xFFFFFF, Shader.TileMode.CLAMP)
        line.shader = LinearGradient(0f, top, 0f, bottom, tempColor(hi), tempColor(lo), Shader.TileMode.CLAMP)
        c.drawPath(area, fill)
        c.drawPath(path, line)

        val (nt, nv) = points.first()
        dot.color = Color.WHITE; c.drawCircle(x(nt), y(nv), 7 * d, dot)
        dot.color = tempColor(nv); c.drawCircle(x(nt), y(nv), 4.5f * d, dot)
    }
}
