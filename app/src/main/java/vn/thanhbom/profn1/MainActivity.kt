package vn.thanhbom.profn1

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat

class MainActivity : AppCompatActivity() {

    private lateinit var statusText: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val d = resources.displayMetrics.density
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor("#0F1115"))
            setPadding((24 * d).toInt(), (48 * d).toInt(), (24 * d).toInt(), (24 * d).toInt())
        }

        val title = TextView(this).apply {
            text = "Thanhbom pro fn1"
            textSize = 26f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "YouTube + Google Maps Web chia đôi màn hình cho Android Auto\nKhông cần Root · Không khóa 30 km/h"
            textSize = 14f
            setTextColor(Color.parseColor("#A0A8B8"))
            gravity = Gravity.CENTER
            setPadding(0, (10 * d).toInt(), 0, (28 * d).toInt())
        }

        statusText = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#4ADE80"))
            gravity = Gravity.CENTER
            setPadding((16 * d).toInt(), (14 * d).toInt(), (16 * d).toInt(), (14 * d).toInt())
            background = GradientDrawable().apply {
                cornerRadius = 16 * d
                setColor(Color.parseColor("#1A1E26"))
                setStroke((1 * d).toInt(), Color.parseColor("#2E3545"))
            }
        }

        val permBtn = Button(this).apply {
            text = "Cấp quyền Vị trí GPS"
            isAllCaps = false
            textSize = 15f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(Color.WHITE)
            background = GradientDrawable().apply {
                cornerRadius = 12 * d
                setColor(Color.parseColor("#2563EB"))
            }
            layoutParams = LinearLayout.LayoutParams(-1, (50 * d).toInt()).apply {
                topMargin = (20 * d).toInt()
            }
            setOnClickListener {
                ActivityCompat.requestPermissions(
                    this@MainActivity,
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    ),
                    1001
                )
            }
        }

        val note = TextView(this).apply {
            text = "Cách cài lên xe:\n" +
                    "1. Cài file APK bằng KingInstaller (chế độ Shizuku).\n" +
                    "2. Bật Nguồn không xác định trong Android Auto.\n" +
                    "3. Cắm cáp vào xe → Mở biểu tượng Thanhbom pro fn1."
            textSize = 13f
            setTextColor(Color.parseColor("#CBD5E1"))
            setPadding(0, (28 * d).toInt(), 0, 0)
            setLineSpacing(6f, 1.15f)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(statusText, LinearLayout.LayoutParams(-1, -2))
        root.addView(permBtn)
        root.addView(note)
        setContentView(root)

        updateStatus()
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        updateStatus()
    }

    private fun updateStatus() {
        val hasGps = ContextCompat.checkSelfPermission(
            this, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        statusText.text = if (hasGps) {
            "✓ Đã cấp quyền GPS — Sẵn sàng kết nối Hyundai Creta"
        } else {
            "! Chưa cấp quyền GPS — Hãy bấm nút bên dưới để bản đồ tự định vị"
        }
        statusText.setTextColor(
            if (hasGps) Color.parseColor("#4ADE80") else Color.parseColor("#FBBF24")
        )
    }
}
