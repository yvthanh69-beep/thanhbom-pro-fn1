package vn.thanhbom.profn1

import android.annotation.SuppressLint
import android.app.Presentation
import android.graphics.Color
import android.graphics.Rect
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import androidx.car.app.AppManager
import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.SurfaceCallback
import androidx.car.app.SurfaceContainer
import androidx.car.app.model.Action
import androidx.car.app.model.ActionStrip
import androidx.car.app.model.CarIcon
import androidx.car.app.model.Template
import androidx.car.app.navigation.model.NavigationTemplate
import androidx.core.graphics.drawable.IconCompat
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner

@SuppressLint("SetJavaScriptEnabled")
class SplitYoutubeMapScreen(ctx: CarContext) : Screen(ctx), SurfaceCallback {

    private var display: VirtualDisplay? = null
    private var presentation: Presentation? = null
    private var root: FrameLayout? = null
    private var ytWeb: WebView? = null
    private var miniMap: MiniMap? = null

    private var surfaceW = 0
    private var surfaceH = 0
    private var visibleRect: Rect? = null
    private var splitEnabled = true

    private val ui = Handler(Looper.getMainLooper())
    private var lastTouchX = 0f
    private var dragActive = false
    private var dragDownTime = 0L
    private var dragX = 0f
    private var dragY = 0f
    private var dragTargetMap = false

    private val endDrag = Runnable {
        if (dragActive) {
            dragActive = false
            val now = SystemClock.uptimeMillis()
            if (dragTargetMap) {
                miniMap?.dispatchTouch(dragX, dragY, MotionEvent.ACTION_UP, dragDownTime, now)
            } else {
                val e = MotionEvent.obtain(dragDownTime, now, MotionEvent.ACTION_UP, dragX, dragY, 0)
                ytWeb?.dispatchTouchEvent(e)
                e.recycle()
            }
        }
    }

    init {
        ctx.getCarService(AppManager::class.java).setSurfaceCallback(this)
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onDestroy(owner: LifecycleOwner) {
                teardown()
            }
        })
    }

    private fun icon(resId: Int) =
        CarIcon.Builder(IconCompat.createWithResource(carContext, resId)).build()

    override fun onGetTemplate(): Template {
        val strip = ActionStrip.Builder()
            .addAction(
                Action.Builder()
                    .setIcon(icon(R.drawable.ic_back))
                    .setOnClickListener { ytWeb?.goBack() }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setIcon(icon(R.drawable.ic_home))
                    .setOnClickListener { ytWeb?.loadUrl("https://m.youtube.com") }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setIcon(icon(R.drawable.ic_split))
                    .setOnClickListener {
                        splitEnabled = !splitEnabled
                        layoutViews()
                    }
                    .build()
            )
            .addAction(
                Action.Builder()
                    .setIcon(icon(R.drawable.ic_refresh))
                    .setOnClickListener {
                        ytWeb?.reload()
                        if (splitEnabled) miniMap?.centerOnGps()
                    }
                    .build()
            )
            .build()

        return NavigationTemplate.Builder()
            .setActionStrip(strip)
            .build()
    }

    override fun onSurfaceAvailable(container: SurfaceContainer) {
        val surface = container.surface ?: return
        surfaceW = container.width
        surfaceH = container.height

        if (display != null) {
            display?.surface = surface
            return
        }

        val dm = carContext.getSystemService(DisplayManager::class.java)
        val vd = dm.createVirtualDisplay(
            "ThanhbomProFn1",
            container.width,
            container.height,
            container.dpi,
            surface,
            0
        )
        display = vd

        presentation = Presentation(carContext, vd.display, android.R.style.Theme_DeviceDefault_NoActionBar).apply {
            val frame = FrameLayout(context).apply {
                setBackgroundColor(Color.BLACK)
            }

            val web = WebView(context).apply {
                setBackgroundColor(Color.BLACK)
                settings.apply {
                    javaScriptEnabled = true
                    domStorageEnabled = true
                    mediaPlaybackRequiresUserGesture = false
                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                    textZoom = 115
                }
                webChromeClient = WebChromeClient()
                webViewClient = WebViewClient()
                loadUrl("https://m.youtube.com")
            }

            val map = MiniMap(context)

            ytWeb = web
            miniMap = map
            root = frame

            frame.addView(web)
            frame.addView(map.view)
            setContentView(frame)
            show()
            layoutViews()
        }
    }

    override fun onVisibleAreaChanged(visibleArea: Rect) {
        visibleRect = visibleArea
        layoutViews()
    }

    override fun onSurfaceDestroyed(container: SurfaceContainer) {
        display?.surface = null
    }

    private fun layoutViews() {
        val r = visibleRect ?: Rect(0, 0, surfaceW, surfaceH)
        if (r.width() <= 0 || r.height() <= 0) return

        val totalW = r.width()
        val totalH = r.height()
        val left = r.left
        val top = r.top

        val ytW = if (splitEnabled) (totalW * 0.60f).toInt() else totalW
        val mapW = totalW - ytW

        ytWeb?.layoutParams = FrameLayout.LayoutParams(ytW, totalH).apply {
            leftMargin = left
            topMargin = top
        }

        val mm = miniMap
        if (mm != null) {
            if (splitEnabled && mapW > 50) {
                mm.start()
                mm.view.layoutParams = FrameLayout.LayoutParams(mapW, totalH).apply {
                    leftMargin = left + ytW
                    topMargin = top
                }
            } else {
                mm.stop()
                mm.view.layoutParams = FrameLayout.LayoutParams(0, 0)
            }
        }
    }

    override fun onClick(x: Float, y: Float) {
        lastTouchX = x
        val mm = miniMap
        val t = SystemClock.uptimeMillis()
        if (splitEnabled && mm != null && mm.containsX(x)) {
            val lp = mm.view.layoutParams as? FrameLayout.LayoutParams
            val localX = x - (lp?.leftMargin ?: 0)
            val localY = y - (lp?.topMargin ?: 0)
            mm.dispatchTouch(localX, localY, MotionEvent.ACTION_DOWN, t, t)
            mm.dispatchTouch(localX, localY, MotionEvent.ACTION_UP, t, t + 40L)
            return
        }
        val lp = ytWeb?.layoutParams as? FrameLayout.LayoutParams
        val localX = x - (lp?.leftMargin ?: 0)
        val localY = y - (lp?.topMargin ?: 0)
        ytWeb?.let { wv ->
            for (action in intArrayOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
                val e = MotionEvent.obtain(t, t, action, localX, localY, 0)
                wv.dispatchTouchEvent(e)
                e.recycle()
            }
        }
    }

    override fun onScroll(distanceX: Float, distanceY: Float) {
        val mm = miniMap
        val now = SystemClock.uptimeMillis()
        if (splitEnabled && mm != null && mm.containsX(lastTouchX)) {
            if (!dragActive) {
                dragActive = true
                dragTargetMap = true
                dragDownTime = now
                dragX = (mm.view.width / 2f).coerceAtLeast(10f)
                dragY = (mm.view.height / 2f).coerceAtLeast(10f)
                mm.dispatchTouch(dragX, dragY, MotionEvent.ACTION_DOWN, dragDownTime, now)
            }
            dragX -= distanceX
            dragY -= distanceY
            mm.dispatchTouch(dragX, dragY, MotionEvent.ACTION_MOVE, dragDownTime, now)
        } else {
            ytWeb?.scrollBy(distanceX.toInt(), distanceY.toInt())
        }
        ui.removeCallbacks(endDrag)
        ui.postDelayed(endDrag, 220)
    }

    private fun teardown() {
        ui.removeCallbacks(endDrag)
        ytWeb?.destroy()
        miniMap?.destroy()
        presentation?.dismiss()
        display?.release()
        ytWeb = null
        miniMap = null
        presentation = null
        display = null
        root = null
    }
}
