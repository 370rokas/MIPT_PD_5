package com.example.mipt_pd_5

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.drawable.BitmapDrawable
import android.location.Location
import android.location.LocationManager
import android.os.Bundle
import android.os.CancellationSignal
import android.view.View
import android.widget.EditText
import android.widget.TextView
import android.widget.Toast
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.drawable.toDrawable
import androidx.core.location.LocationManagerCompat
import androidx.core.util.Consumer
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import android.view.ViewGroup
import androidx.core.widget.doAfterTextChanged
import androidx.lifecycle.lifecycleScope
import com.google.android.material.chip.Chip
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import org.osmdroid.config.Configuration
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.CopyrightOverlay
import org.osmdroid.views.overlay.FolderOverlay
import org.osmdroid.views.overlay.Marker

private const val ALL = "Visos savivaldybės"

// ponytail: marker cap keeps osmdroid smooth; switch to SimpleFastPointOverlay if all 2444 must show at once.
private const val MAX_MARKERS = 500

class MainActivity : AppCompatActivity() {
    private lateinit var map: MapView
    private lateinit var division: Chip
    private lateinit var search: EditText
    private lateinit var count: TextView

    private var places = emptyList<Place>()
    private var divisions = emptyList<String>()
    private var selectedDivision: String? = null
    private val placeLayer = FolderOverlay()
    private val liveLayer = FolderOverlay()
    private var liveJob: Job? = null

    private val askLocation = registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) {
        if (it.values.any { granted -> granted }) weatherNearMe() else toast("Reikia vietos leidimo")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (FirebaseAuth.getInstance().currentUser == null) return toLogin()

        // OSM tile policy: needs a unique, app-identifying User-Agent ("com.example.*" gets the "Blocked" tile).
        Configuration.getInstance().userAgentValue = "LietuvosOrai-MIPT/1.0 (Android; osmdroid)"
        enableEdgeToEdge()
        setContentView(R.layout.activity_main)
        // Map draws edge-to-edge under the system bars; only the floating controls are inset.
        val gap = (8 * resources.displayMetrics.density).toInt()
        val fab = findViewById<View>(R.id.nearMe)
        val copyright = CopyrightOverlay(this) // "© OpenStreetMap contributors", required by the tile policy
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main)) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            findViewById<View>(R.id.topBar).updatePadding(top = bars.top + gap)
            fab.updateLayoutParams<ViewGroup.MarginLayoutParams> { bottomMargin = bars.bottom + 2 * gap }
            copyright.setOffset(gap, bars.bottom + gap)
            insets
        }

        map = findViewById(R.id.map)
        division = findViewById(R.id.division)
        search = findViewById(R.id.search)
        count = findViewById(R.id.count)

        map.setMultiTouchControls(true)
        map.controller.setZoom(7.8)
        map.controller.setCenter(GeoPoint(55.2, 23.9))
        map.overlays.add(placeLayer)
        map.overlays.add(copyright)

        load("vietovių") {
            places = fetchPlaces()
            divisions = places.map { it.division }.distinct().sorted()
            redraw()
        }

        division.setOnClickListener {
            if (divisions.isEmpty()) return@setOnClickListener
            MaterialAlertDialogBuilder(this)
                .setTitle("Savivaldybė")
                .setItems((listOf(ALL) + divisions).toTypedArray()) { _, i -> selectDivision(divisions.getOrNull(i - 1)) }
                .show()
        }
        division.setOnCloseIconClickListener { selectDivision(null) }
        search.doAfterTextChanged { redraw() }
        findViewById<Chip>(R.id.live).setOnCheckedChangeListener { _, on -> showLive(on) }
        findViewById<View>(R.id.nearMe).setOnClickListener {
            if (hasLocationPermission()) weatherNearMe()
            else askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
        }
        findViewById<View>(R.id.logout).setOnClickListener {
            FirebaseAuth.getInstance().signOut()
            toLogin()
        }
    }

    override fun onResume() { super.onResume(); map.onResume() }
    override fun onPause() { super.onPause(); map.onPause() }

    private fun selectDivision(d: String?) {
        selectedDivision = d
        division.text = d ?: ALL
        division.isCloseIconVisible = d != null
        redraw()
    }

    private fun redraw() {
        val div = selectedDivision
        val query = search.text.toString()
        val found = filterPlaces(places, div, query)
        // Too many: take every n-th (list is alphabetical, so this spreads evenly over the map).
        val step = maxOf(1, (found.size + MAX_MARKERS - 1) / MAX_MARKERS)
        val shown = found.filterIndexed { i, _ -> i % step == 0 }

        count.text = if (shown.size < found.size) "Rodoma ${shown.size} iš ${found.size} · patikslinkite paiešką"
        else "Vietovių: ${found.size}"

        placeLayer.items.clear()
        for (p in shown) placeLayer.add(Marker(map).apply {
            position = GeoPoint(p.lat, p.lon)
            title = p.name
            icon = dot
            setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            setOnMarkerClickListener { _, _ -> openWeather(p); true }
        })

        if ((div != null || query.isNotBlank()) && shown.isNotEmpty()) {
            if (shown.size == 1) map.controller.animateTo(GeoPoint(shown[0].lat, shown[0].lon), 12.0, 600L)
            else map.zoomToBoundingBox(BoundingBox.fromGeoPoints(shown.map { GeoPoint(it.lat, it.lon) }), true, 160)
        }
        map.invalidate()
    }

    private fun openWeather(p: Place) = load("prognozės") {
        val hours = fetchForecast(p.code)
        if (hours.isEmpty()) toast("Prognozės nėra") else showWeather(this, p, hours)
    }

    private fun showLive(on: Boolean) {
        if (!on) {
            map.overlays.remove(liveLayer)
            map.invalidate()
            return
        }
        map.overlays.add(liveLayer)
        if (liveLayer.items.isEmpty() && liveJob?.isActive != true) liveJob = load("matavimų") {
            for (s in fetchLiveTemps()) liveLayer.add(Marker(map).apply {
                position = GeoPoint(s.lat, s.lon)
                title = "${s.name}: %.1f °C".format(s.temp)
                icon = badge(s.temp)
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER)
            })
            map.invalidate()
        }
        map.invalidate()
    }

    /** One small shared dot for all place markers: far cheaper to draw than osmdroid's big default pin. */
    private val dot by lazy {
        val d = resources.displayMetrics.density
        val size = (14 * d).toInt()
        val bmp = createBitmap(size, size)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        Canvas(bmp).apply {
            paint.color = Color.WHITE; drawCircle(size / 2f, size / 2f, size / 2f, paint)
            paint.color = Color.rgb(25, 118, 210); drawCircle(size / 2f, size / 2f, size / 2f - 2 * d, paint)
        }
        bmp.toDrawable(resources)
    }

    /** Pill-shaped "3°" label filled with the temperature's color. */
    private fun badge(t: Double): BitmapDrawable {
        val d = resources.displayMetrics.density
        val text = "%.0f°".format(t)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE; textSize = 13 * d; typeface = Typeface.DEFAULT_BOLD; textAlign = Paint.Align.CENTER
        }
        val w = (paint.measureText(text) + 16 * d).toInt()
        val h = (22 * d).toInt()
        val bmp = createBitmap(w, h)
        Canvas(bmp).apply {
            drawRoundRect(0f, 0f, w.toFloat(), h.toFloat(), h / 2f, h / 2f,
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tempColor(t) })
            drawText(text, w / 2f, h / 2f - (paint.descent() + paint.ascent()) / 2, paint)
        }
        return bmp.toDrawable(resources)
    }

    private fun hasLocationPermission() = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
        .any { ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED }

    @SuppressLint("MissingPermission") // only called after hasLocationPermission() / the permission callback
    private fun weatherNearMe() {
        if (places.isEmpty()) return toast("Vietovės dar kraunamos")
        val lm = getSystemService(LocationManager::class.java)
        val enabled = lm.getProviders(true) // only enabled providers we hold permission for
        // GPS first: "fused" may hand back a minutes-old cached fix (e.g. after moving the emulator's location).
        // ponytail: GPS can take up to ~30 s indoors on a real phone; then the last-known fallback below kicks in.
        val provider = listOf(LocationManager.GPS_PROVIDER, "fused", LocationManager.NETWORK_PROVIDER)
            .firstOrNull { it in enabled } ?: return toast("Įjunkite vietos nustatymą")
        toast("Nustatoma vieta…")
        LocationManagerCompat.getCurrentLocation(lm, provider, null as CancellationSignal?, ContextCompat.getMainExecutor(this),
            Consumer<Location?> { loc ->
                val l = loc ?: enabled.mapNotNull { lm.getLastKnownLocation(it) }.maxByOrNull { it.time }
                if (l == null) return@Consumer toast("Nepavyko nustatyti vietos")
                val p = nearestPlace(places, l.latitude, l.longitude) ?: return@Consumer
                map.controller.animateTo(GeoPoint(p.lat, p.lon), 11.0, 800L)
                openWeather(p)
            })
    }

    /** Runs an API call on the UI scope; any failure becomes a toast instead of a crash. */
    private fun load(what: String, block: suspend () -> Unit) = lifecycleScope.launch {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (FirebaseAuth.getInstance().currentUser == null) return@launch toLogin() // session revoked mid-use
            toast("Nepavyko gauti $what: ${e.message}")
        }
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    private fun toLogin() {
        startActivity(Intent(this, LoginActivity::class.java))
        finish()
    }
}
