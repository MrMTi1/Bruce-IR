package com.example.bruceir

import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.widget.*
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView

class BruceControlCenterActivity : AppCompatActivity() {

    private lateinit var tvStatus: TextView
    private lateinit var tvLog: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AppProfileManager.guardModule(this, AppProfileManager.ModuleGroup.BRUCE)) return
        window.statusBarColor = Color.rgb(7, 10, 15)
        window.navigationBarColor = Color.rgb(7, 10, 15)

        buildScreen()
        BruceBleIrLink.connect(this)
        BruceBleIrLink.setListener { status ->
            runOnUiThread {
                tvStatus.text = "Status: $status"
                tvStatus.setTextColor(if (BruceBleIrLink.isConnected) 0xFF43C59E.toInt() else 0xFFE53935.toInt())
            }
        }
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun buildScreen() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.rgb(7, 10, 15))
            clipToPadding = false
            setPadding(dp(18), dp(14), dp(18), dp(100))
        }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(root)
        setContentView(scroll)

        // Header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleStack = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleStack.addView(text("BRUCE HARDWARE CONTROL CENTER", 10f, 0xFF43C59E.toInt(), true))
        titleStack.addView(text("Panel Sterowania LilyGO", 24f, Color.WHITE, true).apply {
            setPadding(0, dp(3), 0, 0)
        })
        header.addView(titleStack, LinearLayout.LayoutParams(0, -2, 1f))

        val backButton = MaterialButton(this).apply {
            text = "←"
            setOnClickListener { finish() }
        }
        header.addView(backButton, LinearLayout.LayoutParams(dp(50), dp(46)))
        root.addView(header)

        tvStatus = text("Status: Łączenie z LilyGO...", 13f, 0xFF9EADBD.toInt()).apply {
            setPadding(0, dp(6), 0, dp(14))
        }
        root.addView(tvStatus)

        // 1. WIFI & EVIL PORTAL CARD
        val wifiCard = card()
        val wifiLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        wifiLayout.addView(text("👿 Wi-Fi & Evil Portal Control", 16f, Color.WHITE, true).apply { setPadding(0, 0, 0, dp(8)) })

        val btnEvil = button("🚀 Uruchom Evil Portal AP na LilyGO") {
            BruceBleIrLink.sendCustomCommand(this, "evilportal")
            appendLog("Wysłano: evilportal (Uruchomiono Evil Portal)")
            Toast.makeText(this, "Wysłano rozkaz uruchomienia Evil Portal", Toast.LENGTH_SHORT).show()
        }
        wifiLayout.addView(btnEvil, verticalParams(dp(4)))

        val btnWifiScan = button("📡 Skanuj sieci Wi-Fi w pobliżu") {
            BruceBleIrLink.sendCustomCommand(this, "wifi scan")
            appendLog("Wysłano: wifi scan")
            Toast.makeText(this, "Wysłano skanowanie Wi-Fi do LilyGO", Toast.LENGTH_SHORT).show()
        }
        wifiLayout.addView(btnWifiScan, verticalParams(dp(4)))
        wifiCard.addView(wifiLayout)
        root.addView(wifiCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        // 2. NRF24 & RF RADIO CARD
        val rfCard = card()
        val rfLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        rfLayout.addView(text("📊 NRF24 & RF Radio Control", 16f, Color.WHITE, true).apply { setPadding(0, 0, 0, dp(8)) })

        val btnNrfScan = button("📊 Uruchom Skaner Widma NRF24 (2.4GHz)") {
            BruceBleIrLink.sendCustomCommand(this, "nrf scan")
            appendLog("Wysłano: nrf scan")
            Toast.makeText(this, "Wysłano skanowanie NRF24", Toast.LENGTH_SHORT).show()
        }
        rfLayout.addView(btnNrfScan, verticalParams(dp(4)))

        val btnNrfJam = button("⚡ Test Zagłuszania RF (Channel 6)") {
            BruceBleIrLink.sendCustomCommand(this, "nrf jam 6")
            appendLog("Wysłano: nrf jam 6")
            Toast.makeText(this, "Wysłano jammer NRF24 na kanał 6", Toast.LENGTH_SHORT).show()
        }
        rfLayout.addView(btnNrfJam, verticalParams(dp(4)))
        rfCard.addView(rfLayout)
        root.addView(rfCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        // 3. BLE TV REMOTE CARD
        val tvCard = card()
        val tvLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        tvLayout.addView(text("📺 Bluetooth TV Remote Control", 16f, Color.WHITE, true).apply { setPadding(0, 0, 0, dp(8)) })

        val btnPairTv = button("🤝 Wymuś Tryb Parowania z TV (Smart TV Remote)") {
            BruceBleIrLink.sendCustomCommand(this, "remote pair")
            appendLog("Wysłano: remote pair")
            Toast.makeText(this, "Wysłano tryb parowania TV", Toast.LENGTH_SHORT).show()
        }
        tvLayout.addView(btnPairTv, verticalParams(dp(4)))
        tvCard.addView(tvLayout)
        root.addView(tvCard, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })

        // 4. LIVE RESPONSE LOG CARD
        val logCard = card()
        val logLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        logLayout.addView(text("📄 Ostatnia Odpowiedź z LilyGO", 14f, 0xFF43C59E.toInt(), true).apply { setPadding(0, 0, 0, dp(6)) })

        tvLog = text("Brak zdarzeń. Wybierz akcję powyżej...", 12f, 0xFFE0E0E0.toInt()).apply {
            setBackgroundResource(R.drawable.button_glass_bg)
            setPadding(dp(12), dp(10), dp(12), dp(10))
            typeface = android.graphics.Typeface.MONOSPACE
        }
        val logScroll = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(180)).apply { topMargin = dp(4) }
            addView(tvLog)
        }
        logLayout.addView(logScroll)

        BruceBleIrLink.setListener { status ->
            runOnUiThread {
                if (status.isNotBlank()) appendLog(status)
            }
        }

        logCard.addView(logLayout)
        root.addView(logCard)
    }

    private fun appendLog(msg: String) {
        tvLog.append("$msg\n")
    }

    private fun button(title: String, onClick: () -> Unit) = MaterialButton(this).apply {
        text = title
        setBackgroundColor(0xFF283545.toInt())
        setTextColor(Color.WHITE)
        setOnClickListener { onClick() }
    }

    private fun verticalParams(top: Int = 0) = LinearLayout.LayoutParams(-1, -2).apply {
        topMargin = top
    }

    private fun card() = MaterialCardView(this).apply {
        radius = dp(16).toFloat()
        setCardBackgroundColor(0xFF141B25.toInt())
        strokeColor = 0xFF283545.toInt()
        strokeWidth = dp(1)
        cardElevation = 0f
        setContentPadding(dp(14), dp(12), dp(14), dp(12))
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean = false) =
        TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            if (bold) setTypeface(typeface, android.graphics.Typeface.BOLD)
        }
}
