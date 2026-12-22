package vn.thanhbom.profn1

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.webkit.GeolocationPermissions
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

@SuppressLint("SetJavaScriptEnabled", "MissingPermission")
internal class MiniMap(private val ctx: Context) {
    private var lastLat = 21.0285
    private var lastLng = 105.8542
    private var loaded = false

    val web = WebView(ctx).apply {
        setBackgroundColor(Color.parseColor("#121212"))
        settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true
            setGeolocationEnabled(true)
            mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
            userAgentString = settings.userAgentString.replace("; wv", "")
            useWideViewPort = true
            loadWithOverviewMode = true
            builtInZoomControls = false
            displayZoomControls = false
        }
        webChromeClient = object : WebChromeClient() {
            override fun onGeolocationPermissionsShowPrompt(
                origin: String?,
                callback: GeolocationPermissions.Callback?
            ) {
                callback?.invoke(origin, true, false)
            }
        }
        webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                loaded = true
            }
        }
    }

    private val d = ctx.resources.displayMetrics.density

    private fun makeBtn(label: String, textSizeSp: Float = 20f, onClick: () -> Unit): TextView {
        val size = (44 * d).toInt()
        return TextView(ctx).apply {
            text = label
            textSize = textSizeSp
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(0xDD1A1D21.toInt())
                setStroke((1.5f * d).toInt(), 0x55FFFFFF.toInt())
            }
            layoutParams = LinearLayout.LayoutParams(size, size).apply {
                bottomMargin = (8 * d).toInt()
            }
            setOnClickListener { onClick() }
        }
    }

    private val statusChip = TextView(ctx).apply {
        text = "Google Maps · GPS"
        textSize = 11f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(Color.WHITE)
        setPadding((10 * d).toInt(), (4 * d).toInt(), (10 * d).toInt(), (4 * d).toInt())
        background = GradientDrawable().apply {
            cornerRadius = 20 * d
            setColor(0xCC121417.toInt())
            setStroke((1 * d).toInt(), 0x44FFFFFF.toInt())
        }
    }

    private val controls = LinearLayout(ctx).apply {
        orientation = LinearLayout.VERTICAL
        gravity = Gravity.END
        addView(makeBtn("+", 22f) { zoomBy(1) })
        addView(makeBtn("−", 22f) { zoomBy(-1) })
        addView(makeBtn("◎", 18f) { centerOnGps() })
    }

    private val divider = View(ctx).apply {
        setBackgroundColor(0xFF2C313A.toInt())
    }

    val view: FrameLayout = FrameLayout(ctx).apply {
        setBackgroundColor(Color.parseColor("#121212"))
        visibility = View.GONE
        addView(web, FrameLayout.LayoutParams(-1, -1))
        addView(divider, FrameLayout.LayoutParams((2 * d).toInt(), -1, Gravity.START))
        addView(statusChip, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.START).apply {
            leftMargin = (12 * d).toInt()
            topMargin = (10 * d).toInt()
        })
        addView(controls, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.END).apply {
            rightMargin = (12 * d).toInt()
            bottomMargin = (14 * d).toInt()
        })
    }

    private val listener = LocationListener { loc: Location ->
        lastLat = loc.latitude
        lastLng = loc.longitude
        if (!loaded) {
            loadGoogleMaps(lastLat, lastLng, 15)
        } else {
            statusChip.text = "GPS · ${(loc.speed * 3.6f).toInt()} km/h"
        }
    }

    fun start() {
        view.visibility = View.VISIBLE
        if (!loaded) {
            loadGoogleMaps(lastLat, lastLng, 15)
        }
        if (ctx.checkSelfPermission(android.Manifest.permission.ACCESS_FINE_LOCATION) !=
            android.content.pm.PackageManager.PERMISSION_GRANTED
        ) {
            statusChip.text = "Google Maps"
            return
        }
        runCatching {
            val lm = ctx.getSystemService(LocationManager::class.java)
            lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)?.let {
                lastLat = it.latitude
                lastLng = it.longitude
                if (!loaded) loadGoogleMaps(lastLat, lastLng, 15)
            }
            lm.requestLocationUpdates(
                LocationManager.GPS_PROVIDER,
                2000L,
                5f,
                listener,
                Looper.getMainLooper()
            )
        }
    }

    fun stop() {
        view.visibility = View.GONE
        runCatching { ctx.getSystemService(LocationManager::class.java).removeUpdates(listener) }
    }

    fun destroy() {
        stop()
        web.destroy()
    }

    private fun loadGoogleMaps(lat: Double, lng: Double, zoom: Int) {
        loaded = true
        web.loadUrl("https://www.google.com/maps/@$lat,$lng,${zoom}z")
    }

    fun centerOnGps() {
        statusChip.text = "Google Maps · GPS"
        loadGoogleMaps(lastLat, lastLng, 16)
    }

    private fun zoomBy(delta: Int) {
        val cur = web.url.orEmpty()
        val m = Regex("""@([\d.-]+),([\d.-]+),(\d+)""").find(cur)
        if (m != null) {
            val lat = m.groupValues[1].toDoubleOrNull() ?: lastLat
            val lng = m.groupValues[2].toDoubleOrNull() ?: lastLng
            val z = ((m.groupValues[3].toIntOrNull() ?: 15) + delta).coerceIn(3, 20)
            loadGoogleMaps(lat, lng, z)
        } else {
            val js = if (delta > 0) "document.querySelector('[aria-label*=Zoom in],[aria-label*=Phóng to]')?.click()"
                     else "document.querySelector('[aria-label*=Zoom out],[aria-label*=Thu nhỏ]')?.click()"
            web.evaluateJavascript(js, null)
        }
    }

    fun dispatchTouch(localX: Float, localY: Float, action: Int, downTime: Long, eventTime: Long) {
        val e = MotionEvent.obtain(downTime, eventTime, action, localX, localY, 0)
        view.dispatchTouchEvent(e)
        e.recycle()
    }

    fun containsX(surfaceX: Float): Boolean {
        if (view.visibility != View.VISIBLE || view.width <= 0) return false
        val left = (view.layoutParams as? FrameLayout.LayoutParams)?.leftMargin ?: 0
        return surfaceX >= left
    }
}
