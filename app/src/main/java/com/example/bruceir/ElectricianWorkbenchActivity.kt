package com.example.bruceir

import android.content.ContentValues
import android.content.Context
import androidx.core.content.ContextCompat
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.*

class ElectricianWorkbenchActivity : AppCompatActivity(), SensorEventListener {

    private lateinit var sensorManager: SensorManager
    private var lightSensor: Sensor? = null
    private lateinit var tvLuxDisplay: TextView

    // Ohm
    private lateinit var spinnerOhmType: Spinner
    private lateinit var etOhmCosPhi: EditText
    private lateinit var etOhmVolt: EditText
    private lateinit var etOhmAmp: EditText
    private lateinit var etOhmRes: EditText
    private lateinit var etOhmPower: EditText
    private lateinit var tvOhmResult: TextView

    // Voltage Drop
    private lateinit var etDropCurrent: EditText
    private lateinit var etDropLength: EditText
    private lateinit var etDropArea: EditText
    private lateinit var tvDropResult: TextView

    // IPZ & Breaker
    private lateinit var etIpzVoltage: EditText
    private lateinit var etIpzZs: EditText
    private lateinit var spinnerBreaker: Spinner
    private lateinit var tvIpzResult: TextView

    // Load
    private lateinit var etLoadPower: EditText
    private lateinit var spinnerPhase: Spinner
    private lateinit var etLoadCosPhi: EditText
    private lateinit var tvLoadResult: TextView

    // Cable Sizing
    private lateinit var etCableCurrent: EditText
    private lateinit var etCableLength: EditText
    private lateinit var spinnerCableMat: Spinner
    private lateinit var spinnerCablePhase: Spinner
    private lateinit var tvCableResult: TextView

    // Lighting Installer
    private lateinit var etLightLength: EditText
    private lateinit var etLightWidth: EditText
    private lateinit var etLightCount: EditText
    private lateinit var spinnerLightLayout: Spinner
    private lateinit var tvLightResult: TextView
    private lateinit var diagramContainer: FrameLayout

    // Scale Calculator
    private lateinit var spinnerScale: Spinner
    private lateinit var etScaleCustom: EditText
    private lateinit var etScalePaperCm: EditText
    private lateinit var etScaleRealMeters: EditText
    private lateinit var tvScaleResult: TextView

    private val breakerOptionsFull = listOf(
        "B6 (Ia = 30A, Max Zs = 7.67 Ω)",
        "B10 (Ia = 50A, Max Zs = 4.60 Ω)",
        "B16 (Ia = 80A, Max Zs = 2.87 Ω)",
        "B20 (Ia = 100A, Max Zs = 2.30 Ω)",
        "B25 (Ia = 125A, Max Zs = 1.84 Ω)",
        "B32 (Ia = 160A, Max Zs = 1.44 Ω)",
        "B40 (Ia = 200A, Max Zs = 1.15 Ω)",
        "B50 (Ia = 250A, Max Zs = 0.92 Ω)",
        "B63 (Ia = 315A, Max Zs = 0.73 Ω)",
        "C6 (Ia = 60A, Max Zs = 3.83 Ω)",
        "C10 (Ia = 100A, Max Zs = 2.30 Ω)",
        "C16 (Ia = 160A, Max Zs = 1.44 Ω)",
        "C20 (Ia = 200A, Max Zs = 1.15 Ω)",
        "C25 (Ia = 250A, Max Zs = 0.92 Ω)",
        "C32 (Ia = 320A, Max Zs = 0.72 Ω)",
        "C40 (Ia = 400A, Max Zs = 0.58 Ω)",
        "C50 (Ia = 500A, Max Zs = 0.46 Ω)",
        "C63 (Ia = 630A, Max Zs = 0.36 Ω)",
        "D6 (Ia = 120A, Max Zs = 1.92 Ω)",
        "D10 (Ia = 200A, Max Zs = 1.15 Ω)",
        "D16 (Ia = 320A, Max Zs = 0.72 Ω)",
        "D20 (Ia = 400A, Max Zs = 0.58 Ω)",
        "D25 (Ia = 500A, Max Zs = 0.46 Ω)",
        "D32 (Ia = 640A, Max Zs = 0.36 Ω)",
        "D40 (Ia = 800A, Max Zs = 0.29 Ω)",
        "D50 (Ia = 1000A, Max Zs = 0.23 Ω)",
        "D63 (Ia = 1260A, Max Zs = 0.18 Ω)"
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (!AppProfileManager.guardModule(this, AppProfileManager.ModuleGroup.ELECTRICIAN)) return
        window.statusBarColor = Color.rgb(7, 10, 15)
        window.navigationBarColor = Color.rgb(7, 10, 15)

        sensorManager = getSystemService(Context.SENSOR_SERVICE) as SensorManager
        lightSensor = sensorManager.getDefaultSensor(Sensor.TYPE_LIGHT)

        buildScreen()
    }

    override fun onResume() {
        super.onResume()
        lightSensor?.let { sensorManager.registerListener(this, it, SensorManager.SENSOR_DELAY_UI) }
    }

    override fun onPause() {
        super.onPause()
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type == Sensor.TYPE_LIGHT) {
            val lux = event.values[0]
            tvLuxDisplay.text = String.format(Locale.getDefault(), "%.0f lx (%s)", lux, when {
                lux < 10 -> "Ciemno"
                lux < 400 -> "Biuro / Dom"
                lux < 1000 -> "Jasno"
                else -> "Pełne słońce"
            })
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    private fun buildScreen() {
        val scroll = ScrollView(this).apply {
            setBackgroundColor(Color.rgb(7, 10, 15))
            clipToPadding = false
            setPadding(dp(18), dp(14), dp(18), dp(130))
        }
        val root = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scroll.addView(root)
        setContentView(scroll)

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleStack = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        titleStack.addView(text(getString(R.string.elec_eyebrow), 10f, 0xFF43C59E.toInt(), true))
        titleStack.addView(text(getString(R.string.elec_title), 28f, Color.WHITE, true).apply {
            setPadding(0, dp(3), 0, 0)
        })
        header.addView(titleStack, LinearLayout.LayoutParams(0, -2, 1f))

        val backButton = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
            text = "←"
            setOnClickListener { finish() }
        }
        header.addView(backButton, LinearLayout.LayoutParams(dp(50), dp(46)))
        root.addView(header)

        root.addView(text(getString(R.string.elec_intro), 13f, 0xFF9EADBD.toInt()).apply {
            setPadding(0, dp(6), 0, dp(14))
        })

        // 0. INSPECTOR MODE LAUNCHER CARD
        val inspectorCard = card().apply {
            setOnClickListener {
                startActivity(Intent(this@ElectricianWorkbenchActivity, ElectricalInspectorActivity::class.java))
            }
        }
        val inspectorLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        inspectorLayout.addView(text("📋 Tryb Pomiarowca (Protokół Zs)", 16f, 0xFF43C59E.toInt(), true).apply { setPadding(0, 0, 0, dp(4)) })
        inspectorLayout.addView(text("Automatyczna numeracja obwodów, niezależny dobór zabezpieczeń, weryfikacja Pozytyw/Negatyw i zapis do pliku CSV.", 12f, 0xFF9EADBD.toInt()))
        inspectorCard.addView(inspectorLayout)

        // 1. FIXTURE LAYOUT CARD
        val lightCard = card()
        val lightLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        lightLayout.addView(text("💡 Rozmieszczenie Opraw dla Montera (w cm)", 16f, Color.WHITE, true).apply { setPadding(0, 0, 0, dp(8)) })
        etLightLength = inputField("Długość pomieszczenia L (m) [np. 6.0]")
        etLightWidth = inputField("Szerokość pomieszczenia W (m) [np. 4.0]")
        etLightCount = inputField("Liczba opraw (szt.) [np. 6]")
        spinnerLightLayout = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectricianWorkbenchActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Siatka / Prostokąt (Rzędy × Kolumny)", "W Jednej Linii (1 Rząd wzdłuż L)"))
            setBackgroundResource(R.drawable.button_glass_bg)
        }
        lightLayout.addView(etLightLength, verticalParams(dp(4)))
        lightLayout.addView(etLightWidth, verticalParams(dp(4)))
        lightLayout.addView(etLightCount, verticalParams(dp(4)))
        lightLayout.addView(spinnerLightLayout, verticalParams(dp(6)))
        val btnCalcLight = MaterialButton(this).apply {
            text = "Oblicz Rozstaw i Rysuj Rzut (cm)"
            setBackgroundColor(0xFF43C59E.toInt())
            setTextColor(Color.BLACK)
            setOnClickListener { calculateLightingInstaller() }
        }
        lightLayout.addView(btnCalcLight, verticalParams(dp(8)))
        val btnSaveDiagramPng = MaterialButton(this).apply {
            text = "🖼️ Zapisz Rzut 2D do Pliku (PNG)"
            setBackgroundColor(0xFF283545.toInt())
            setTextColor(Color.WHITE)
            setOnClickListener { saveDiagramAsPng() }
        }
        lightLayout.addView(btnSaveDiagramPng, verticalParams(dp(6)))
        tvLightResult = text("Wynik: Wpisz dane", 13f, 0xFF9EADBD.toInt()).apply { setPadding(0, dp(6), 0, 0) }
        lightLayout.addView(tvLightResult)
        diagramContainer = FrameLayout(this).apply { visibility = View.GONE }
        lightLayout.addView(diagramContainer, LinearLayout.LayoutParams(-1, dp(260)).apply { topMargin = dp(10) })
        lightCard.addView(lightLayout)

        // 2. LUX METER CARD
        val luxCard = card()
        val luxLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        luxLayout.addView(text("☀️ ${getString(R.string.elec_lux_title)}", 16f, Color.WHITE, true).apply { setPadding(0, 0, 0, dp(6)) })
        tvLuxDisplay = text("Sensors initializing...", 24f, 0xFF43C59E.toInt(), true).apply {
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(8))
        }
        luxLayout.addView(tvLuxDisplay)
        luxCard.addView(luxLayout)

        // 3. OHM'S LAW CARD
        val ohmCard = card()
        val ohmLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        ohmLayout.addView(text("⚡ ${getString(R.string.elec_ohm_title)}", 16f, Color.WHITE, true).apply { setPadding(0, 0, 0, dp(8)) })
        etOhmCosPhi = inputField("Współczynnik mocy cosφ [np. 0.95]")
        etOhmCosPhi.setText("1.0")
        etOhmCosPhi.isEnabled = false
        spinnerOhmType = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectricianWorkbenchActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Prąd Stały (DC, cosφ = 1.0)", "Prąd Zmienny (AC 1-Faza)"))
            setBackgroundResource(R.drawable.button_glass_bg)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    if (position == 0) {
                        etOhmCosPhi.setText("1.0")
                        etOhmCosPhi.isEnabled = false
                    } else {
                        etOhmCosPhi.setText("0.95")
                        etOhmCosPhi.isEnabled = true
                    }
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }
        etOhmVolt = inputField("Napięcie (V) [np. 230]")
        etOhmAmp = inputField("Prąd (A) [np. 10]")
        etOhmRes = inputField("Rezystancja (Ω)")
        etOhmPower = inputField("Moc (W)")
        ohmLayout.addView(spinnerOhmType, verticalParams(dp(4)))
        ohmLayout.addView(etOhmCosPhi, verticalParams(dp(4)))
        ohmLayout.addView(label("Wpisz dowolne 2 wartości:"))
        ohmLayout.addView(etOhmVolt, verticalParams(dp(4)))
        ohmLayout.addView(etOhmAmp, verticalParams(dp(4)))
        ohmLayout.addView(etOhmRes, verticalParams(dp(4)))
        ohmLayout.addView(etOhmPower, verticalParams(dp(4)))
        val btnCalcOhm = MaterialButton(this).apply {
            text = getString(R.string.elec_calc_ohm)
            setBackgroundColor(0xFF43C59E.toInt())
            setTextColor(Color.BLACK)
            setOnClickListener { calculateOhm() }
        }
        ohmLayout.addView(btnCalcOhm, verticalParams(dp(8)))
        tvOhmResult = text("Wynik: Wpisz dane", 13f, 0xFF9EADBD.toInt()).apply { setPadding(0, dp(6), 0, 0) }
        ohmLayout.addView(tvOhmResult)
        ohmCard.addView(ohmLayout)

        // 4. SCALE CALCULATOR CARD
        val scaleCard = card()
        val scaleLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        scaleLayout.addView(text("📐 Kalkulator Skali Rysunku / Planu (1:50, 1:100)", 16f, Color.WHITE, true).apply { setPadding(0, 0, 0, dp(8)) })
        etScaleCustom = inputField("Skala własna 1:X [np. 75]").apply { isEnabled = false }
        etScalePaperCm = inputField("Wymiar na planie (cm) [np. 4.5]")
        etScaleRealMeters = inputField("Wymiar w terenie (m) [np. 2.25]")
        val scaleWatcher = object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {
                calculateScale()
            }
            override fun afterTextChanged(s: android.text.Editable?) {}
        }
        etScaleCustom.addTextChangedListener(scaleWatcher)
        etScalePaperCm.addTextChangedListener(scaleWatcher)
        etScaleRealMeters.addTextChangedListener(scaleWatcher)
        spinnerScale = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectricianWorkbenchActivity, android.R.layout.simple_spinner_dropdown_item, listOf("1:50 (Plany instalacji)", "1:100 (Rzuty budynków)", "1:20 (Detale / Rozdzielnice)", "1:25", "1:200 (Zagospodarowanie terenu)", "1:500 (Działka / Przyłącza)", "1:1 (Skala rzeczywista)", "Własna skala (1:X)"))
            setBackgroundResource(R.drawable.button_glass_bg)
            onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                    etScaleCustom.isEnabled = (position == 7)
                    calculateScale()
                }
                override fun onNothingSelected(parent: AdapterView<*>?) {}
            }
        }
        scaleLayout.addView(spinnerScale, verticalParams(dp(4)))
        scaleLayout.addView(etScaleCustom, verticalParams(dp(4)))
        scaleLayout.addView(label("Wpisz wymiar z linijki (cm) LUB wymiar z terenu (m):"))
        scaleLayout.addView(etScalePaperCm, verticalParams(dp(4)))
        scaleLayout.addView(etScaleRealMeters, verticalParams(dp(4)))
        tvScaleResult = text("Wynik: Wpisz dane", 13f, 0xFF9EADBD.toInt()).apply { setPadding(0, dp(6), 0, 0) }
        scaleLayout.addView(tvScaleResult)
        scaleCard.addView(scaleLayout)

        // 5. CABLE SIZING CARD
        val cableCard = card()
        val cableLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        cableLayout.addView(text("🔌 Dobór Przekroju Przewodu (Sizing)", 16f, Color.WHITE, true).apply { setPadding(0, 0, 0, dp(8)) })
        etCableCurrent = inputField("Prąd obciążenia Ib (A) [np. 16]")
        etCableLength = inputField("Długość trasy L (m) [np. 25]")
        spinnerCableMat = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectricianWorkbenchActivity, android.R.layout.simple_spinner_dropdown_item, listOf("Miedź (Cu)", "Aluminium (Al)"))
            setBackgroundResource(R.drawable.button_glass_bg)
        }
        spinnerCablePhase = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectricianWorkbenchActivity, android.R.layout.simple_spinner_dropdown_item, listOf("1-Faza (230V)", "3-Fazy (400V)"))
            setBackgroundResource(R.drawable.button_glass_bg)
        }
        cableLayout.addView(etCableCurrent, verticalParams(dp(4)))
        cableLayout.addView(etCableLength, verticalParams(dp(4)))
        cableLayout.addView(spinnerCableMat, verticalParams(dp(6)))
        cableLayout.addView(spinnerCablePhase, verticalParams(dp(6)))
        val btnCalcCable = MaterialButton(this).apply {
            text = "Dobierz Przekrój Przewodu"
            setBackgroundColor(0xFF43C59E.toInt())
            setTextColor(Color.BLACK)
            setOnClickListener { calculateCableSizing() }
        }
        cableLayout.addView(btnCalcCable, verticalParams(dp(8)))
        tvCableResult = text("Wynik: Wpisz dane", 13f, 0xFF9EADBD.toInt()).apply { setPadding(0, dp(6), 0, 0) }
        cableLayout.addView(tvCableResult)
        cableCard.addView(cableLayout)

        // 6. VOLTAGE DROP CARD
        val dropCard = card()
        val dropLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        dropLayout.addView(text("📉 ${getString(R.string.elec_drop_title)}", 16f, Color.WHITE, true).apply { setPadding(0, 0, 0, dp(8)) })
        etDropCurrent = inputField("Prąd obciążenia (A) [np. 16]")
        etDropLength = inputField("Długość przewodu (m) [np. 25]")
        etDropArea = inputField("Przekrój przewodu (mm²) [np. 2.5]")
        dropLayout.addView(etDropCurrent, verticalParams(dp(4)))
        dropLayout.addView(etDropLength, verticalParams(dp(4)))
        dropLayout.addView(etDropArea, verticalParams(dp(4)))
        val btnCalcDrop = MaterialButton(this).apply {
            text = getString(R.string.elec_calc_drop)
            setBackgroundColor(0xFF43C59E.toInt())
            setTextColor(Color.BLACK)
            setOnClickListener { calculateVoltageDrop() }
        }
        dropLayout.addView(btnCalcDrop, verticalParams(dp(8)))
        tvDropResult = text("Wynik: Wpisz dane", 13f, 0xFF9EADBD.toInt()).apply { setPadding(0, dp(6), 0, 0) }
        dropLayout.addView(tvDropResult)
        dropCard.addView(dropLayout)

        // 7. IPZ & BREAKER CARD
        val ipzCard = card()
        val ipzLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        ipzLayout.addView(text("🛡️ ${getString(R.string.elec_ipz_title)}", 16f, Color.WHITE, true).apply { setPadding(0, 0, 0, dp(8)) })
        etIpzVoltage = inputField("Napięcie fazowe U0 (V) [np. 230]")
        etIpzZs = inputField("Zmierzona impedancja pętli Zs (Ω) [np. 1.2]")
        spinnerBreaker = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectricianWorkbenchActivity, android.R.layout.simple_spinner_dropdown_item, breakerOptionsFull)
            setBackgroundResource(R.drawable.button_glass_bg)
        }
        ipzLayout.addView(etIpzVoltage, verticalParams(dp(4)))
        ipzLayout.addView(etIpzZs, verticalParams(dp(4)))
        ipzLayout.addView(spinnerBreaker, verticalParams(dp(6)))
        val btnVerifyIpz = MaterialButton(this).apply {
            text = getString(R.string.elec_verify_ipz)
            setBackgroundColor(0xFF43C59E.toInt())
            setTextColor(Color.BLACK)
            setOnClickListener { verifyIpz() }
        }
        ipzLayout.addView(btnVerifyIpz, verticalParams(dp(8)))
        tvIpzResult = text("Wynik: Wpisz dane", 13f, 0xFF9EADBD.toInt()).apply { setPadding(0, dp(6), 0, 0) }
        ipzLayout.addView(tvIpzResult)
        ipzCard.addView(ipzLayout)

        // 8. LOAD CURRENT CARD
        val loadCard = card()
        val loadLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        loadLayout.addView(text("🔌 ${getString(R.string.elec_load_title)}", 16f, Color.WHITE, true).apply { setPadding(0, 0, 0, dp(8)) })
        etLoadPower = inputField("Moc urządzenia (W) [np. 2500]")
        spinnerPhase = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectricianWorkbenchActivity, android.R.layout.simple_spinner_dropdown_item, listOf("1-Faza (230V)", "3-Fazy (400V)"))
            setBackgroundResource(R.drawable.button_glass_bg)
        }
        etLoadCosPhi = inputField("Współczynnik mocy cosφ [np. 0.95]")
        etLoadCosPhi.setText("0.95")
        loadLayout.addView(etLoadPower, verticalParams(dp(4)))
        loadLayout.addView(spinnerPhase, verticalParams(dp(6)))
        loadLayout.addView(etLoadCosPhi, verticalParams(dp(6)))
        val btnCalcLoad = MaterialButton(this).apply {
            text = getString(R.string.elec_calc_load)
            setBackgroundColor(0xFF43C59E.toInt())
            setTextColor(Color.BLACK)
            setOnClickListener { calculateLoadAndBreaker() }
        }
        loadLayout.addView(btnCalcLoad, verticalParams(dp(8)))
        tvLoadResult = text("Wynik: Wpisz dane", 13f, 0xFF9EADBD.toInt()).apply { setPadding(0, dp(6), 0, 0) }
        loadLayout.addView(tvLoadResult)
        loadCard.addView(loadLayout)

        val luxCalcCard = buildLuxCalculatorCard()
        val busbarCard = buildBusbarCard()
        val rj45Card = buildRj45Card()

        // ADD COLLAPSIBLE SECTIONS TO ROOT
        addElecSection(root, "🛡️ OCHRONA PRZECIWPORAŻENIOWA & IPZ (Zabezpieczenia B/C/D & Zs)", listOf(inspectorCard, ipzCard, loadCard, ohmCard))
        addElecSection(root, "🔌 PRZEWODY, SPADKI NAPIĘCIA & SKRĘTKA LAN", listOf(cableCard, dropCard, rj45Card))
        addElecSection(root, "💡 OŚWIETLENIE, LUXY, OPRAWY & SKALA", listOf(lightCard, busbarCard, luxCard, luxCalcCard, scaleCard))
    }

    private fun addElecSection(root: LinearLayout, title: String, cards: List<View>) {
        val sectionHeader = text("▶  $title", 13f, 0xFF43C59E.toInt(), true).apply {
            setPadding(dp(4), dp(16), dp(4), dp(8))
        }
        val cardsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            visibility = View.GONE
        }
        cards.forEach { card ->
            cardsContainer.addView(card, LinearLayout.LayoutParams(-1, -2).apply { bottomMargin = dp(12) })
        }

        var isExpanded = false
        sectionHeader.setOnClickListener {
            isExpanded = !isExpanded
            val arrow = if (isExpanded) "▼" else "▶"
            val cleanTitle = sectionHeader.text.toString().replace(Regex("^[▼▶]\\s*"), "")
            sectionHeader.text = "$arrow  $cleanTitle"
            cardsContainer.visibility = if (isExpanded) View.VISIBLE else View.GONE
        }

        root.addView(sectionHeader)
        root.addView(cardsContainer)
    }

    private fun buildLuxCalculatorCard(): MaterialCardView {
        val luxCard = card()
        val luxLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        luxLayout.addView(text("💡 Kalkulator Oświetlenia (Wprost & Odwrotny)", 16f, Color.WHITE, true).apply { setPadding(0, 0, 0, dp(8)) })

        val spinnerCalcMode = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectricianWorkbenchActivity, android.R.layout.simple_spinner_dropdown_item, listOf(
                "1. Wymagana Liczba Lamp (Dla zadanego Luxu)",
                "2. Odwrotny Kalkulator: Ile Luxów uzyskam z moich lamp?"
            ))
            setBackgroundResource(R.drawable.button_glass_bg)
        }

        val etRoomLength = inputField("Długość pomieszczenia L (m) [np. 5.0]")
        etRoomLength.setText("5.0")
        val etRoomWidth = inputField("Szerokość pomieszczenia W (m) [np. 4.0]")
        etRoomWidth.setText("4.0")
        val etRoomHeight = inputField("Wysokość pomieszczenia H (m) [np. 2.8]")
        etRoomHeight.setText("2.8")

        val spinnerTargetLux = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectricianWorkbenchActivity, android.R.layout.simple_spinner_dropdown_item, listOf(
                "Biuro / Gabinet (500 lx)",
                "Salon / Pokój dzienny (300 lx)",
                "Kuchnia / Łazienka (400 lx)",
                "Garaż / Piwnica / Magazyn (200 lx)",
                "Korytarz / Schody (100 lx)"
            ))
            setBackgroundResource(R.drawable.button_glass_bg)
        }

        val etLampCount = inputField("Liczba posiadanych/zamontowanych lamp (szt.) [np. 4]")
        etLampCount.setText("4")
        etLampCount.visibility = View.GONE

        spinnerCalcMode.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(parent: AdapterView<*>?, view: View?, position: Int, id: Long) {
                if (position == 0) {
                    spinnerTargetLux.visibility = View.VISIBLE
                    etLampCount.visibility = View.GONE
                } else {
                    spinnerTargetLux.visibility = View.GONE
                    etLampCount.visibility = View.VISIBLE
                }
            }
            override fun onNothingSelected(parent: AdapterView<*>?) {}
        }

        val spinnerLightType = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectricianWorkbenchActivity, android.R.layout.simple_spinner_dropdown_item, listOf(
                "LED (~100 lm/W)",
                "Świetlówka / Compact (~75 lm/W)",
                "Żarowa / Halogen (~14 lm/W)"
            ))
            setBackgroundResource(R.drawable.button_glass_bg)
        }

        val spinnerInputMode = Spinner(this).apply {
            adapter = ArrayAdapter(this@ElectricianWorkbenchActivity, android.R.layout.simple_spinner_dropdown_item, listOf(
                "Moc jednej lampy w Watach (W)",
                "Strumień świetlny jednej lampy w Lumenach (lm)"
            ))
            setBackgroundResource(R.drawable.button_glass_bg)
        }

        val etLampVal = inputField("Wartość dla 1 lampy (np. 15W lub 1500lm)")
        etLampVal.setText("15")

        val tvLuxResult = text("Wynik: Wpisz dane pomieszczenia", 13f, 0xFF9EADBD.toInt()).apply { setPadding(0, dp(6), 0, 0) }

        val btnCalcLux = MaterialButton(this).apply {
            text = "Oblicz Parametry Oświetlenia"
            setBackgroundColor(0xFF43C59E.toInt())
            setTextColor(Color.BLACK)
            setOnClickListener {
                val l = etRoomLength.text.toString().toDoubleOrNull() ?: 5.0
                val w = etRoomWidth.text.toString().toDoubleOrNull() ?: 4.0
                val area = l * w

                val efficacy = when (spinnerLightType.selectedItemPosition) {
                    0 -> 100.0
                    1 -> 75.0
                    else -> 14.0
                }

                val inputVal = etLampVal.text.toString().toDoubleOrNull() ?: 15.0
                val isByLumens = spinnerInputMode.selectedItemPosition == 1

                val lampLumens = if (isByLumens) inputVal else inputVal * efficacy
                val lampWatts = if (isByLumens) inputVal / efficacy else inputVal

                if (spinnerCalcMode.selectedItemPosition == 0) {
                    val targetLux = when (spinnerTargetLux.selectedItemPosition) {
                        0 -> 500.0
                        1 -> 300.0
                        2 -> 400.0
                        3 -> 200.0
                        else -> 100.0
                    }
                    val totalLumensNeeded = (targetLux * area) / (0.65 * 0.8)
                    val requiredLampsCount = Math.ceil(totalLumensNeeded / lampLumens).toInt().coerceAtLeast(1)
                    val totalWattage = requiredLampsCount * lampWatts

                    tvLuxResult.text = String.format(
                        Locale.getDefault(),
                        "Powierzchnia: %.1f m² | Wymagane Lumeny: %.0f lm\nPotrzeba lamp: %d szt. (Łączna moc: %.0f W)",
                        area, totalLumensNeeded, requiredLampsCount, totalWattage
                    )
                } else {
                    val count = etLampCount.text.toString().toIntOrNull() ?: 4
                    val totalLumens = count * lampLumens
                    val estimatedLux = (totalLumens * 0.65 * 0.8) / area

                    val normEval = when {
                        estimatedLux >= 500 -> "Idealne do biura / pracy precyzyjnej (PN-EN 12464-1)"
                        estimatedLux >= 300 -> "Odpowiednie do salonu, kuchni, pracowni"
                        estimatedLux >= 200 -> "Odpowiednie do garażu, magazynu, łazienki"
                        else -> "Oświetlenie orientacyjne / korytarzowe"
                    }

                    tvLuxResult.text = String.format(
                        Locale.getDefault(),
                        "Powierzchnia: %.1f m² | Osiągalne natężenie: %.0f lx\nOcena: %s (Łącznie: %.0f lm, %.0f W)",
                        area, estimatedLux, normEval, totalLumens, count * lampWatts
                    )
                }
                tvLuxResult.setTextColor(0xFF43C59E.toInt())
            }
        }

        luxLayout.addView(spinnerCalcMode, verticalParams(dp(4)))
        luxLayout.addView(etRoomLength, verticalParams(dp(4)))
        luxLayout.addView(etRoomWidth, verticalParams(dp(4)))
        luxLayout.addView(etRoomHeight, verticalParams(dp(4)))
        luxLayout.addView(spinnerTargetLux, verticalParams(dp(6)))
        luxLayout.addView(etLampCount, verticalParams(dp(4)))
        luxLayout.addView(spinnerLightType, verticalParams(dp(6)))
        luxLayout.addView(spinnerInputMode, verticalParams(dp(6)))
        luxLayout.addView(etLampVal, verticalParams(dp(4)))
        luxLayout.addView(btnCalcLux, verticalParams(dp(8)))
        luxLayout.addView(tvLuxResult)

        luxCard.addView(luxLayout)
        return luxCard
    }

    private fun buildBusbarCard(): MaterialCardView {
        val busbarCard = card()
        val busbarLayout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        busbarLayout.addView(text("📏 Rozmierzanie Szynoprzewodów / Linii", 16f, Color.WHITE, true).apply { setPadding(0, 0, 0, dp(8)) })

        val etBusbarLength = inputField("Długość trasy L (m) [np. 4.0]")
        val etBusbarCount = inputField("Liczba uchwytów/wieszaków (szt.) [np. 5]")
        val tvBusbarResult = text("Wynik: Wpisz dane", 13f, 0xFF9EADBD.toInt()).apply { setPadding(0, dp(6), 0, 0) }

        val btnCalcBusbar = MaterialButton(this).apply {
            text = "Oblicz Rozstaw Uchwytów"
            setBackgroundColor(0xFF43C59E.toInt())
            setTextColor(Color.BLACK)
            setOnClickListener {
                val l = etBusbarLength.text.toString().toDoubleOrNull() ?: 4.0
                val n = etBusbarCount.text.toString().toIntOrNull() ?: 5
                if (n < 2) {
                    tvBusbarResult.text = "Liczba uchwytów musi wynosić min. 2!"
                    return@setOnClickListener
                }
                val pitch = (l * 100.0) / (n - 1)
                tvBusbarResult.text = String.format(Locale.getDefault(), "Rozstaw między uchwytami: %.1f cm (Co %.2f m)", pitch, pitch / 100.0)
                tvBusbarResult.setTextColor(0xFF43C59E.toInt())
            }
        }

        busbarLayout.addView(etBusbarLength, verticalParams(dp(4)))
        busbarLayout.addView(etBusbarCount, verticalParams(dp(4)))
        busbarLayout.addView(btnCalcBusbar, verticalParams(dp(8)))
        busbarLayout.addView(tvBusbarResult)

        busbarCard.addView(busbarLayout)
        return busbarCard
    }

    private fun buildRj45Card(): MaterialCardView {
        val rj45Card = card()
        val rj45Layout = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val titleText = text("🔌 Opis Wtyczki RJ45 (Standard T568B - Krok po Kroku)", 16f, Color.WHITE, true).apply {
            setPadding(0, 0, 0, dp(4))
            setOnClickListener { showRj45ImageDialog() }
        }
        rj45Layout.addView(titleText)

        val btnOpenImage = MaterialButton(this).apply {
            text = "📷 Kliknij, aby otworzyć pełny schemat graficzny (Obrazek)"
            setBackgroundColor(0xFF283545.toInt())
            setTextColor(0xFF43C59E.toInt())
            setOnClickListener { showRj45ImageDialog() }
        }
        rj45Layout.addView(btnOpenImage, verticalParams(dp(4)))

        rj45Layout.addView(text("Widok od lewej do prawej strony wtyku (zatrzask spodem do dołu):", 12f, 0xFF9EADBD.toInt()).apply { setPadding(0, dp(6), 0, dp(8)) })

        val pins = listOf(
            Triple("Pin 1 (TX+)", "Biało-Pomarańczowy", 0xFFFF8C00.toInt()),
            Triple("Pin 2 (TX-)", "Pomarańczowy", 0xFFE65100.toInt()),
            Triple("Pin 3 (RX+)", "Biało-Zielony", 0xFF4CAF50.toInt()),
            Triple("Pin 4", "Niebieski", 0xFF1976D2.toInt()),
            Triple("Pin 5", "Biało-Niebieski", 0xFF2196F3.toInt()),
            Triple("Pin 6 (RX-)", "Zielony", 0xFF2E7D32.toInt()),
            Triple("Pin 7", "Biało-Brązowy", 0xFF8D6E63.toInt()),
            Triple("Pin 8", "Brązowy", 0xFF4E342E.toInt())
        )

        pins.forEachIndexed { index, (pinName, colorName, colorHex) ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(6), dp(4), dp(6), dp(4))
                background = ContextCompat.getDrawable(this@ElectricianWorkbenchActivity, R.drawable.button_glass_bg)
            }

            val badge = TextView(this).apply {
                text = "${index + 1}"
                textSize = 12f
                setTextColor(Color.WHITE)
                gravity = Gravity.CENTER
                setTypeface(typeface, android.graphics.Typeface.BOLD)
                setBackgroundColor(0xFF283545.toInt())
            }
            row.addView(badge, LinearLayout.LayoutParams(dp(24), dp(24)))

            val colorBar = View(this).apply {
                setBackgroundColor(colorHex)
            }
            row.addView(colorBar, LinearLayout.LayoutParams(dp(16), dp(20)).apply { marginStart = dp(8); marginEnd = dp(8) })

            val pinLabel = text("$pinName: $colorName", 13f, Color.WHITE, true)
            row.addView(pinLabel, LinearLayout.LayoutParams(0, -2, 1f))

            rj45Layout.addView(row, verticalParams(dp(4)))
        }

        rj45Layout.addView(text("💡 Wskazówka: Standard T568B jest powszechnie stosowany w Europie do budowy sieci LAN i okablowania strukturalnego.", 11f, 0xFF43C59E.toInt()).apply { setPadding(0, dp(8), 0, 0) })
        rj45Card.addView(rj45Layout)
        return rj45Card
    }

    private fun showRj45ImageDialog() {
        val imageUrl = "https://media.cdn.kaufland.de/product-images/2048x2048/b317f05d3e2eed1fb0e0cc28e115116e.webp"
        val dialogView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(16), dp(16), dp(16))
            gravity = Gravity.CENTER
        }

        val progressBar = ProgressBar(this).apply {
            isIndeterminate = true
        }
        val imageView = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
            visibility = View.GONE
        }

        dialogView.addView(progressBar)
        dialogView.addView(imageView, LinearLayout.LayoutParams(-1, -2))

        val dialog = AlertDialog.Builder(this)
            .setTitle("🖼️ Graficzny Schemat Wtyku RJ45")
            .setView(dialogView)
            .setPositiveButton("Otwórz w przeglądarce") { _, _ ->
                try {
                    startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse(imageUrl)))
                } catch (_: Exception) {
                    Toast.makeText(this, "Nie można otworzyć przeglądarki", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Zamknij", null)
            .create()

        dialog.show()

        lifecycleScope.launch(Dispatchers.IO) {
            val bitmap = try {
                val conn = java.net.URL(imageUrl).openConnection() as java.net.HttpURLConnection
                conn.connectTimeout = 10000
                conn.readTimeout = 10000
                conn.inputStream.use { android.graphics.BitmapFactory.decodeStream(it) }
            } catch (_: Exception) {
                null
            }
            withContext(Dispatchers.Main) {
                progressBar.visibility = View.GONE
                if (bitmap != null) {
                    imageView.setImageBitmap(bitmap)
                    imageView.visibility = View.VISIBLE
                } else {
                    Toast.makeText(this@ElectricianWorkbenchActivity, "Nie udało się pobrać obrazka. Użyj przycisku przeglądarki.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun calculateLightingInstaller() {
        val l = etLightLength.text.toString().toDoubleOrNull() ?: 6.0
        val w = etLightWidth.text.toString().toDoubleOrNull() ?: 4.0
        val count = etLightCount.text.toString().toIntOrNull() ?: 6
        val isSingleLine = spinnerLightLayout.selectedItemPosition == 1

        if (count <= 0) {
            tvLightResult.text = "Liczba opraw musi być większa od 0!"
            return
        }

        val resultText: String
        val rows: Int
        val cols: Int

        if (isSingleLine) {
            rows = 1
            cols = count
            val spacingL = (l * 100.0) / count
            val edgeL = spacingL / 2.0
            resultText = String.format(Locale.getDefault(),
                "1 Rząd z %d oprawami:\n• Od krawędzi ściany do 1. oprawy: %.1f cm\n• Odległość między oprawami: %.1f cm",
                count, edgeL, spacingL)
        } else {
            cols = Math.ceil(Math.sqrt(count.toDouble())).toInt().coerceAtLeast(1)
            rows = Math.ceil(count.toDouble() / cols).toInt().coerceAtLeast(1)

            val spacingL = (l * 100.0) / cols
            val edgeL = spacingL / 2.0
            val spacingW = (w * 100.0) / rows
            val edgeW = spacingW / 2.0

            resultText = String.format(Locale.getDefault(),
                "Siatka %d Rzędów × %d Kolumn (%d opraw):\n• Osie wzdłuż L (%m): Brzeg %.1f cm | Rozstaw %.1f cm\n• Osie wzdłuż W (%m): Brzeg %.1f cm | Rozstaw %.1f cm",
                rows, cols, count, l, edgeL, spacingL, w, edgeW, spacingW)
        }

        tvLightResult.text = resultText
        tvLightResult.setTextColor(0xFF43C59E.toInt())

        diagramContainer.removeAllViews()
        val diagramView = CeilingDiagramView(this).apply {
            roomLength = l
            roomWidth = w
            nL = cols
            nW = rows
        }
        diagramContainer.addView(diagramView)
        diagramContainer.visibility = View.VISIBLE
    }

    private fun saveDiagramAsPng() {
        if (diagramContainer.childCount == 0 || diagramContainer.visibility != View.VISIBLE) {
            Toast.makeText(this, "Najpierw oblicz rozstaw opraw, aby wygenerować rzut!", Toast.LENGTH_SHORT).show()
            return
        }
        val view = diagramContainer.getChildAt(0) ?: return
        val bitmap = android.graphics.Bitmap.createBitmap(view.width, view.height, android.graphics.Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        view.draw(canvas)

        val filename = "rzut_oswietlenia_${System.currentTimeMillis()}.png"
        val success: Boolean

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, filename)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Pomiary")
            }
            val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            success = if (uri != null) {
                contentResolver.openOutputStream(uri)?.use { os ->
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, os)
                }
                true
            } else false
        } else {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Pomiary")
            if (!dir.exists()) dir.mkdirs()
            val file = File(dir, filename)
            file.outputStream().use { os ->
                bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, os)
            }
            success = true
        }

        if (success) {
            Toast.makeText(this, "Zapisano rzut 2D w Zdjęcia/Pomiary/\n$filename", Toast.LENGTH_LONG).show()
        } else {
            Toast.makeText(this, "Błąd zapisu pliku!", Toast.LENGTH_SHORT).show()
        }
    }

    private class CeilingDiagramView(context: Context) : View(context) {
        var roomLength: Double = 6.0
        var roomWidth: Double = 4.0
        var nL: Int = 3
        var nW: Int = 2

        private val bgPaint = Paint().apply { color = 0xFF141B25.toInt(); style = Paint.Style.FILL }
        private val borderPaint = Paint().apply { color = 0xFF43C59E.toInt(); style = Paint.Style.STROKE; strokeWidth = 6f }
        private val gridPaint = Paint().apply { color = 0xFF283545.toInt(); style = Paint.Style.STROKE; strokeWidth = 3f; pathEffect = DashPathEffect(floatArrayOf(10f, 10f), 0f) }
        private val lampPaint = Paint().apply { color = 0xFFFFD54F.toInt(); style = Paint.Style.FILL }
        private val textPaint = Paint().apply { color = Color.WHITE; textSize = 24f; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
        private val tapeTextPaint = Paint().apply { color = 0xFF00E5FF.toInt(); textSize = 19f; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
        private val spacingTextPaint = Paint().apply { color = 0xFFFF9800.toInt(); textSize = 19f; isFakeBoldText = true; textAlign = Paint.Align.CENTER }
        private val dimPaint = Paint().apply { color = 0xFF9EADBD.toInt(); textSize = 20f; textAlign = Paint.Align.CENTER }

        override fun onDraw(canvas: Canvas) {
            super.onDraw(canvas)
            if (width <= 0 || height <= 0 || roomLength <= 0.0 || roomWidth <= 0.0) return

            val paddingLeft = 80f
            val paddingTop = 65f
            val paddingRight = 95f
            val paddingBottom = 65f

            val availableW = width - (paddingLeft + paddingRight)
            val availableH = height - (paddingTop + paddingBottom)

            val scale = Math.min(availableW / roomLength.toFloat(), availableH / roomWidth.toFloat())
            val rectW = (roomLength * scale).toFloat()
            val rectH = (roomWidth * scale).toFloat()

            val left = paddingLeft + (availableW - rectW) / 2f
            val top = paddingTop + (availableH - rectH) / 2f
            val right = left + rectW
            val bottom = top + rectH

            canvas.drawRect(left, top, right, bottom, bgPaint)
            canvas.drawRect(left, top, right, bottom, borderPaint)

            val dL_cm = (roomLength * 100.0) / nL
            val aL_cm = dL_cm / 2.0
            val dW_cm = (roomWidth * 100.0) / nW
            val aW_cm = dW_cm / 2.0

            val colCenters = FloatArray(nL)
            for (i in 0 until nL) {
                val distMeters = (aL_cm + i * dL_cm) / 100.0
                colCenters[i] = (left + distMeters * scale).toFloat()
                canvas.drawLine(colCenters[i], top, colCenters[i], bottom, gridPaint)
            }

            val rowCenters = FloatArray(nW)
            for (j in 0 until nW) {
                val distMeters = (aW_cm + j * dW_cm) / 100.0
                rowCenters[j] = (top + distMeters * scale).toFloat()
                canvas.drawLine(left, rowCenters[j], right, rowCenters[j], gridPaint)
            }

            var lampIndex = 1
            for (j in 0 until nW) {
                for (i in 0 until nL) {
                    val cx = colCenters[i]
                    val cy = rowCenters[j]
                    canvas.drawCircle(cx, cy, 18f, lampPaint)
                    canvas.drawText("$lampIndex", cx, cy + 7f, textPaint)
                    lampIndex++
                }
            }

            canvas.drawText(String.format(Locale.getDefault(), "L = %.2f m", roomLength), left + rectW / 2f, top - 25f, dimPaint)
            canvas.drawText(String.format(Locale.getDefault(), "Brzeg: %.0f cm | Rozstaw: %.0f cm", aL_cm, dL_cm), left + rectW / 2f, bottom + 30f, spacingTextPaint)
            canvas.drawText(String.format(Locale.getDefault(), "W = %.2f m", roomWidth), right + 45f, top + rectH / 2f, dimPaint)
        }
    }

    private fun calculateOhm() {
        val isAc = spinnerOhmType.selectedItemPosition == 1
        val cosPhi = if (isAc) etOhmCosPhi.text.toString().toDoubleOrNull() ?: 0.95 else 1.0

        val v = etOhmVolt.text.toString().toDoubleOrNull()
        val i = etOhmAmp.text.toString().toDoubleOrNull()
        val r = etOhmRes.text.toString().toDoubleOrNull()
        val p = etOhmPower.text.toString().toDoubleOrNull()

        var calcV = v
        var calcI = i
        var calcR = r
        var calcP = p

        when {
            v != null && i != null -> {
                calcR = v / i
                calcP = v * i * cosPhi
            }
            v != null && r != null -> {
                calcI = v / r
                calcP = (v * v / r) * cosPhi
            }
            v != null && p != null -> {
                calcI = p / (v * cosPhi)
                calcR = v / calcI
            }
            i != null && r != null -> {
                calcV = i * r
                calcP = i * i * r * cosPhi
            }
            i != null && p != null -> {
                calcV = p / (i * cosPhi)
                calcR = calcV / i
            }
            r != null && p != null -> {
                calcV = Math.sqrt((p * r) / cosPhi)
                calcI = calcV / r
            }
            else -> {
                tvOhmResult.text = "Wprowadź co najmniej 2 znane wartości!"
                return
            }
        }

        tvOhmResult.text = String.format(Locale.getDefault(),
            "• Napięcie U: %.2f V\n• Prąd I: %.2f A\n• Rezystancja R: %.2f Ω\n• Moc P: %.2f W (cosφ = %.2f)",
            calcV ?: 0.0, calcI ?: 0.0, calcR ?: 0.0, calcP ?: 0.0, cosPhi)
        tvOhmResult.setTextColor(0xFF43C59E.toInt())
    }

    private fun calculateScale() {
        val paperCm = etScalePaperCm.text.toString().toDoubleOrNull()
        val realM = etScaleRealMeters.text.toString().toDoubleOrNull()

        val scaleFactor = when (spinnerScale.selectedItemPosition) {
            0 -> 50.0
            1 -> 100.0
            2 -> 20.0
            3 -> 25.0
            4 -> 200.0
            5 -> 500.0
            6 -> 1.0
            else -> etScaleCustom.text.toString().toDoubleOrNull() ?: 50.0
        }

        if (paperCm != null && paperCm > 0) {
            val calcRealMeters = (paperCm * scaleFactor) / 100.0
            tvScaleResult.text = String.format(Locale.getDefault(),
                "Skala 1:%.0f ➔ Rysunek %.2f cm = Terrain %.2f m (%.0f cm)",
                scaleFactor, paperCm, calcRealMeters, calcRealMeters * 100.0)
        } else if (realM != null && realM > 0) {
            val calcPaperCm = (realM * 100.0) / scaleFactor
            tvScaleResult.text = String.format(Locale.getDefault(),
                "Skala 1:%.0f ➔ Terrain %.2f m = Rysunek %.2f cm (%.1f mm)",
                scaleFactor, realM, calcPaperCm, calcPaperCm * 10.0)
        } else {
            tvScaleResult.text = String.format(Locale.getDefault(), "Wpisz wymiar na planie (cm) lub w terenie (m). Skala: 1:%.0f", scaleFactor)
        }
        tvScaleResult.setTextColor(0xFF43C59E.toInt())
    }

    private fun calculateCableSizing() {
        val current = etCableCurrent.text.toString().toDoubleOrNull() ?: 16.0
        val length = etCableLength.text.toString().toDoubleOrNull() ?: 25.0
        val isAlu = spinnerCableMat.selectedItemPosition == 1
        val is3Phase = spinnerCablePhase.selectedItemPosition == 1

        val stdSections = doubleArrayOf(1.5, 2.5, 4.0, 6.0, 10.0, 16.0, 25.0, 35.0, 50.0, 70.0, 95.0, 120.0)
        val selectedArea = stdSections.firstOrNull { area ->
            val gamma = if (isAlu) 35.0 else 56.0
            val voltage = if (is3Phase) 400.0 else 230.0
            val dropVolts = if (is3Phase) {
                (Math.sqrt(3.0) * length * current * 0.95) / (gamma * area)
            } else {
                (2.0 * length * current * 0.95) / (gamma * area)
            }
            val dropPercent = (dropVolts / voltage) * 100.0
            dropPercent <= 3.0
        } ?: 120.0

        val matStr = if (isAlu) "Aluminium (Al)" else "Miedź (Cu)"
        val phaseStr = if (is3Phase) "3-Fazy (400V)" else "1-Faza (230V)"

        tvCableResult.text = String.format(Locale.getDefault(),
            "Rekomendowany przekrój: %.1f mm² (%s)\n• Zasilanie: %s | Ib = %.1f A | L = %.0f m\n• Spadek napięcia poniżej dopuszczalnych 3.0%%",
            selectedArea, matStr, phaseStr, current, length)
        tvCableResult.setTextColor(0xFF43C59E.toInt())
    }

    private fun calculateVoltageDrop() {
        val current = etDropCurrent.text.toString().toDoubleOrNull() ?: 16.0
        val length = etDropLength.text.toString().toDoubleOrNull() ?: 25.0
        val area = etDropArea.text.toString().toDoubleOrNull() ?: 2.5

        if (area <= 0) {
            tvDropResult.text = "Przekrój przewodu musi być większy od 0!"
            return
        }

        val gammaCu = 56.0
        val u0 = 230.0
        val dropVolts = (2.0 * length * current * 0.95) / (gammaCu * area)
        val dropPercent = (dropVolts / u0) * 100.0

        val isOk = dropPercent <= 3.0
        val evalStr = if (isOk) "🟢 ZGODNY Z NORMĄ (ΔU ≤ 3%)" else "🔴 PRZEKROCZONO SPADEK (ΔU > 3%)"

        tvDropResult.text = String.format(Locale.getDefault(),
            "Spadek napięcia ΔU: %.2f V (%.2f%%)\n• Ocena: %s",
            dropVolts, dropPercent, evalStr)
        tvDropResult.setTextColor(if (isOk) 0xFF43C59E.toInt() else 0xFFE53935.toInt())
    }

    private fun verifyIpz() {
        val u0 = etIpzVoltage.text.toString().toDoubleOrNull() ?: 230.0
        val zs = etIpzZs.text.toString().toDoubleOrNull() ?: 1.2
        val selPos = spinnerBreaker.selectedItemPosition

        val (iaMult, inRating, name) = when (selPos) {
            0 -> Triple(5.0, 6.0, "B6")
            1 -> Triple(5.0, 10.0, "B10")
            2 -> Triple(5.0, 16.0, "B16")
            3 -> Triple(5.0, 20.0, "B20")
            4 -> Triple(5.0, 25.0, "B25")
            5 -> Triple(5.0, 32.0, "B32")
            6 -> Triple(5.0, 40.0, "B40")
            7 -> Triple(5.0, 50.0, "B50")
            8 -> Triple(5.0, 63.0, "B63")
            9 -> Triple(10.0, 6.0, "C6")
            10 -> Triple(10.0, 10.0, "C10")
            11 -> Triple(10.0, 16.0, "C16")
            12 -> Triple(10.0, 20.0, "C20")
            13 -> Triple(10.0, 25.0, "C25")
            14 -> Triple(10.0, 32.0, "C32")
            15 -> Triple(10.0, 40.0, "C40")
            16 -> Triple(10.0, 50.0, "C50")
            17 -> Triple(10.0, 63.0, "C63")
            18 -> Triple(20.0, 6.0, "D6")
            19 -> Triple(20.0, 10.0, "D10")
            20 -> Triple(20.0, 16.0, "D16")
            21 -> Triple(20.0, 20.0, "D20")
            22 -> Triple(20.0, 25.0, "D25")
            23 -> Triple(20.0, 32.0, "D32")
            24 -> Triple(20.0, 40.0, "D40")
            25 -> Triple(20.0, 50.0, "D50")
            else -> Triple(20.0, 63.0, "D63")
        }

        val ia = iaMult * inRating
        val maxZs = u0 / ia
        val isPositive = zs <= maxZs

        val evalStr = if (isPositive) "🟢 POZYTYWNY (SWZ spełniony)" else "🔴 NEGATYWNY (Przekroczona impedancja Zs!)"

        tvIpzResult.text = String.format(Locale.getDefault(),
            "Weryfikacja dla %s (Ia = %.0f A):\n• Max dopuszczalne Zs: %.2f Ω | Zmierzona Zs: %.2f Ω\n• Wynik: %s",
            name, ia, maxZs, zs, evalStr)
        tvIpzResult.setTextColor(if (isPositive) 0xFF43C59E.toInt() else 0xFFE53935.toInt())
    }

    private fun calculateLoadAndBreaker() {
        val power = etLoadPower.text.toString().toDoubleOrNull() ?: 2500.0
        val is3Phase = spinnerPhase.selectedItemPosition == 1
        val cosPhi = etLoadCosPhi.text.toString().toDoubleOrNull() ?: 0.95

        val current = if (is3Phase) {
            power / (Math.sqrt(3.0) * 400.0 * cosPhi)
        } else {
            power / (230.0 * cosPhi)
        }

        val recBreakerIn = when {
            current <= 6.0 -> "6A (In)"
            current <= 10.0 -> "10A (In)"
            current <= 16.0 -> "16A (In)"
            current <= 20.0 -> "20A (In)"
            current <= 25.0 -> "25A (In)"
            current <= 32.0 -> "32A (In)"
            current <= 40.0 -> "40A (In)"
            current <= 50.0 -> "50A (In)"
            else -> "63A (In)"
        }

        val phaseStr = if (is3Phase) "3-Fazy (400V)" else "1-Faza (230V)"

        tvLoadResult.text = String.format(Locale.getDefault(),
            "Obliczony prąd obciążenia Ib: %.2f A (%s)\n• Rekomendowany prąd znamionowy In: %s",
            current, phaseStr, recBreakerIn)
        tvLoadResult.setTextColor(0xFF43C59E.toInt())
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

    private fun label(value: String) = text(value, 12f, 0xFF9EADBD.toInt()).apply {
        setPadding(0, dp(6), 0, dp(2))
    }

    private fun inputField(hintText: String) = EditText(this).apply {
        hint = hintText
        setHintTextColor(0xFF748397.toInt())
        setTextColor(Color.WHITE)
        textSize = 14f
        inputType = InputType.TYPE_CLASS_NUMBER or InputType.TYPE_NUMBER_FLAG_DECIMAL
        setBackgroundResource(R.drawable.button_glass_bg)
        setPadding(dp(12), dp(10), dp(12), dp(10))
    }
}
