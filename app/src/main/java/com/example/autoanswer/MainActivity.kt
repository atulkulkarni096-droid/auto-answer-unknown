package com.example.autoanswer

import android.Manifest
import android.animation.ObjectAnimator
import android.animation.PropertyValuesHolder
import android.animation.ValueAnimator
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.media.MediaPlayer
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import java.io.File
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var tts: TextToSpeech? = null
    private var mediaPlayer: MediaPlayer? = null
    private var currentlyPlayingPath: String? = null
    private val testHandler = Handler(Looper.getMainLooper())
    private var testRunnable: Runnable? = null
    private var pulseAnimator: ObjectAnimator? = null
    private var isMarathi: Boolean = true
    private var currentTab: Int = 0
    private var scheduleStartHour: Int = 22
    private var scheduleEndHour: Int = 7

    private lateinit var subtitleText: TextView
    private lateinit var langBtn: Button
    private lateinit var statusHeroTitle: TextView
    private lateinit var statusHeroStats: TextView
    private lateinit var statusDot: View

    private lateinit var autoAnswerSwitch: Switch
    private lateinit var delayLabel: TextView
    private lateinit var delaySeekBar: SeekBar
    private lateinit var voiceSwitch: Switch
    private lateinit var speakerSwitch: Switch
    private lateinit var recordCallsSwitch: Switch
    private lateinit var greetingInput: EditText
    private lateinit var chipLabel: TextView
    private lateinit var saveButton: Button
    private lateinit var testVoiceButton: Button
    private lateinit var testCallButton: Button
    private lateinit var testCallStatusText: TextView

    private lateinit var scheduleSwitch: Switch
    private lateinit var scheduleStartLabel: TextView
    private lateinit var scheduleStartValueText: TextView
    private lateinit var scheduleEndLabel: TextView
    private lateinit var scheduleEndValueText: TextView

    private lateinit var permTitle: TextView
    private lateinit var permStatusText: TextView
    private lateinit var fixPermBtn: Button

    private lateinit var blockTitle: TextView
    private lateinit var blockInput: EditText
    private lateinit var addBlockBtn: Button
    private lateinit var clearBlockBtn: Button
    private lateinit var blocklistText: TextView

    private lateinit var historyTitle: TextView
    private lateinit var historyText: TextView
    private lateinit var clearHistoryBtn: Button
    private lateinit var recordingsTitle: TextView
    private lateinit var recordingsContainer: LinearLayout

    private lateinit var homePage: ScrollView
    private lateinit var blockPage: ScrollView
    private lateinit var historyPage: ScrollView

    private lateinit var tabHomeBtn: Button
    private lateinit var tabBlockBtn: Button
    private lateinit var tabHistoryBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("auto_answer_prefs", Context.MODE_PRIVATE)
        isMarathi = prefs.getString("lang", "mr") == "mr"
        scheduleStartHour = prefs.getInt("schedule_start_hour", 22).coerceIn(0, 23)
        scheduleEndHour = prefs.getInt("schedule_end_hour", 7).coerceIn(0, 23)

        val outerLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundResource(R.drawable.bg_kesari_gradient)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.MATCH_PARENT
            )
        }

        val topSection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(40, 44, 40, 20)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, 24)
        }

        val logoView = ImageView(this).apply {
            setImageResource(R.drawable.ic_app_logo)
            layoutParams = LinearLayout.LayoutParams(96, 96).apply { marginEnd = 20 }
        }

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val titleText = TextView(this).apply {
            text = "AutoAnswerUnknown"
            textSize = 19f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FFF7ED"))
        }
        subtitleText = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#FED7AA"))
        }
        titleCol.addView(titleText)
        titleCol.addView(subtitleText)

        fun makeButtonBg(hex: String, radius: Float = 22f): GradientDrawable {
            return GradientDrawable().apply {
                setColor(Color.parseColor(hex))
                cornerRadius = radius
            }
        }

        langBtn = Button(this).apply {
            textSize = 12f
            isAllCaps = false
            setTextColor(Color.WHITE)
            background = makeButtonBg("#4A2C1D", 32f)
            setPadding(24, 10, 24, 10)
            setOnClickListener {
                isMarathi = !isMarathi
                prefs.edit().putString("lang", if (isMarathi) "mr" else "en").apply()
                applyLanguage()
            }
        }

        header.addView(logoView)
        header.addView(titleCol)
        header.addView(langBtn)

        fun makeCard(bgHex: String = "#CC261812", strokeHex: String = "#66FB923C"): LinearLayout {
            val bg = GradientDrawable().apply {
                setColor(Color.parseColor(bgHex))
                cornerRadius = 28f
                setStroke(2, Color.parseColor(strokeHex))
            }
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = bg
                setPadding(32, 30, 32, 30)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 20 }
            }
        }

        val heroCard = makeCard("#E62D1A12", "#99FB923C")
        val heroRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        statusDot = View(this).apply {
            layoutParams = LinearLayout.LayoutParams(24, 24).apply { marginEnd = 16 }
        }
        statusHeroTitle = TextView(this).apply {
            textSize = 16f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FFF7ED"))
        }
        heroRow.addView(statusDot)
        heroRow.addView(statusHeroTitle)

        statusHeroStats = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#FDBA74"))
            setPadding(0, 10, 0, 0)
        }
        heroCard.addView(heroRow)
        heroCard.addView(statusHeroStats)

        topSection.addView(header)
        topSection.addView(heroCard)

        val contentFrame = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        val kesariThumbTint = ColorStateList.valueOf(Color.parseColor("#F59E0B"))
        val kesariTrackTint = ColorStateList.valueOf(Color.parseColor("#66FB923C"))

        fun styleSwitch(sw: Switch) {
            sw.thumbTintList = kesariThumbTint
            sw.trackTintList = kesariTrackTint
        }

        // --- TAB 1: HOME ---
        homePage = ScrollView(this).apply { setPadding(40, 4, 40, 20) }
        val homeCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val mainCard = makeCard()
        autoAnswerSwitch = Switch(this).apply {
            setTextColor(Color.parseColor("#FFF7ED"))
            textSize = 16f
            isChecked = prefs.getBoolean("enabled", true)
            styleSwitch(this)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean("enabled", isChecked).apply()
                updateHeroCard()
            }
        }

        val delayValue = prefs.getInt("delay_seconds", 2).coerceIn(0, 10)
        delayLabel = TextView(this).apply {
            setTextColor(Color.parseColor("#FDBA74"))
            setPadding(0, 24, 0, 8)
        }
        delaySeekBar = SeekBar(this).apply {
            max = 10
            progress = delayValue
            progressTintList = kesariThumbTint
            thumbTintList = ColorStateList.valueOf(Color.parseColor("#FB923C"))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    delayLabel.text = if (isMarathi) "कॉल उचलण्यापूर्वी वेळ: ${progress} से." else "Answer Delay: ${progress}s"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }

        voiceSwitch = Switch(this).apply {
            setTextColor(Color.parseColor("#FFF7ED"))
            textSize = 15f
            isChecked = prefs.getBoolean("voice_enabled", true)
            styleSwitch(this)
            setPadding(0, 24, 0, 10)
        }

        speakerSwitch = Switch(this).apply {
            setTextColor(Color.parseColor("#FFF7ED"))
            textSize = 15f
            isChecked = prefs.getBoolean("speaker_enabled", true)
            styleSwitch(this)
            setPadding(0, 10, 0, 10)
        }

        recordCallsSwitch = Switch(this).apply {
            setTextColor(Color.parseColor("#FFF7ED"))
            textSize = 15f
            isChecked = prefs.getBoolean("record_calls_enabled", false)
            styleSwitch(this)
            setPadding(0, 10, 0, 14)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean("record_calls_enabled", isChecked).apply()
            }
        }

        greetingInput = EditText(this).apply {
            setTextColor(Color.parseColor("#FFF7ED"))
            setHintTextColor(Color.parseColor("#9A8276"))
            setText(prefs.getString("greeting_text", "हॅलो, आजच्या संपूर्ण दिवसासाठी."))
        }

        chipLabel = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.parseColor("#FED7AA"))
            setPadding(0, 12, 0, 8)
        }
        val chipScroll = HorizontalScrollView(this).apply { isHorizontalScrollBarEnabled = false }
        val chipRow = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val quickGreetings = listOf(
            "हॅलो, आजच्या संपूर्ण दिवसासाठी.",
            "नमस्कार, कोण बोलत आहे?",
            "Hello, who is calling please?",
            "Busy right now, please send a message."
        )
        for (q in quickGreetings) {
            val chip = Button(this).apply {
                text = q
                textSize = 12f
                isAllCaps = false
                setTextColor(Color.parseColor("#FFF7ED"))
                background = makeButtonBg("#4A2C1D", 40f)
                setPadding(28, 10, 28, 10)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = 12 }
                setOnClickListener { greetingInput.setText(q) }
            }
            chipRow.addView(chip)
        }
        chipScroll.addView(chipRow)

        val btnRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 22 }
        }
        saveButton = Button(this).apply {
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = makeButtonBg("#EA580C")
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginEnd = 10 }
            setOnClickListener {
                prefs.edit()
                    .putBoolean("enabled", autoAnswerSwitch.isChecked)
                    .putInt("delay_seconds", delaySeekBar.progress)
                    .putBoolean("voice_enabled", voiceSwitch.isChecked)
                    .putBoolean("speaker_enabled", speakerSwitch.isChecked)
                    .putBoolean("record_calls_enabled", recordCallsSwitch.isChecked)
                    .putString("greeting_text", greetingInput.text.toString().trim())
                    .putBoolean("schedule_enabled", scheduleSwitch.isChecked)
                    .putInt("schedule_start_hour", scheduleStartHour)
                    .putInt("schedule_end_hour", scheduleEndHour)
                    .apply()
                updateHeroCard()
                val toastMsg = if (isMarathi) "सेटिंग्ज सेव्ह झाल्या!" else "Settings saved!"
                Toast.makeText(this@MainActivity, toastMsg, Toast.LENGTH_SHORT).show()
            }
        }
        testVoiceButton = Button(this).apply {
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = makeButtonBg("#4A5E68")
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply { marginStart = 10 }
            setOnClickListener {
                val msg = greetingInput.text.toString().trim().ifEmpty { "हॅलो, आजच्या संपूर्ण दिवसासाठी." }
                tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "test_greeting")
            }
        }
        btnRow.addView(saveButton)
        btnRow.addView(testVoiceButton)

        testCallButton = Button(this).apply {
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = makeButtonBg("#0F766E")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 14 }
            setOnClickListener { runInAppCallTest() }
        }

        testCallStatusText = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#A7F3D0"))
            setPadding(16, 14, 16, 14)
            background = makeButtonBg("#1E2926", 18f)
            visibility = View.GONE
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 12 }
        }

        mainCard.addView(autoAnswerSwitch)
        mainCard.addView(delayLabel)
        mainCard.addView(delaySeekBar)
        mainCard.addView(voiceSwitch)
        mainCard.addView(speakerSwitch)
        mainCard.addView(recordCallsSwitch)
        mainCard.addView(greetingInput)
        mainCard.addView(chipLabel)
        mainCard.addView(chipScroll)
        mainCard.addView(btnRow)
        mainCard.addView(testCallButton)
        mainCard.addView(testCallStatusText)

        val scheduleCard = makeCard()
        scheduleSwitch = Switch(this).apply {
            setTextColor(Color.parseColor("#FFF7ED"))
            textSize = 16f
            isChecked = prefs.getBoolean("schedule_enabled", false)
            styleSwitch(this)
            setOnCheckedChangeListener { _, isChecked ->
                prefs.edit().putBoolean("schedule_enabled", isChecked).apply()
            }
        }

        fun formatHour(h: Int): String = String.format(Locale.US, "%02d:00", h.coerceIn(0, 23))

        fun makeHourStepperRow(
            labelView: TextView,
            valueView: TextView,
            onMinus: () -> Unit,
            onPlus: () -> Unit
        ): LinearLayout {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { topMargin = 18 }
            }
            labelView.apply {
                textSize = 14f
                setTextColor(Color.parseColor("#FDBA74"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            val minusBtn = Button(this).apply {
                text = "-"
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = makeButtonBg("#4A2C1D", 18f)
                layoutParams = LinearLayout.LayoutParams(104, 92)
                setOnClickListener { onMinus() }
            }
            valueView.apply {
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.parseColor("#FFF7ED"))
                gravity = Gravity.CENTER
                layoutParams = LinearLayout.LayoutParams(150, LinearLayout.LayoutParams.WRAP_CONTENT)
            }
            val plusBtn = Button(this).apply {
                text = "+"
                textSize = 16f
                setTypeface(null, Typeface.BOLD)
                setTextColor(Color.WHITE)
                background = makeButtonBg("#EA580C", 18f)
                layoutParams = LinearLayout.LayoutParams(104, 92)
                setOnClickListener { onPlus() }
            }
            row.addView(labelView)
            row.addView(minusBtn)
            row.addView(valueView)
            row.addView(plusBtn)
            return row
        }

        scheduleStartLabel = TextView(this)
        scheduleStartValueText = TextView(this).apply { text = formatHour(scheduleStartHour) }
        val startRow = makeHourStepperRow(
            scheduleStartLabel,
            scheduleStartValueText,
            onMinus = {
                scheduleStartHour = (scheduleStartHour + 23) % 24
                scheduleStartValueText.text = formatHour(scheduleStartHour)
                prefs.edit().putInt("schedule_start_hour", scheduleStartHour).apply()
            },
            onPlus = {
                scheduleStartHour = (scheduleStartHour + 1) % 24
                scheduleStartValueText.text = formatHour(scheduleStartHour)
                prefs.edit().putInt("schedule_start_hour", scheduleStartHour).apply()
            }
        )

        scheduleEndLabel = TextView(this)
        scheduleEndValueText = TextView(this).apply { text = formatHour(scheduleEndHour) }
        val endRow = makeHourStepperRow(
            scheduleEndLabel,
            scheduleEndValueText,
            onMinus = {
                scheduleEndHour = (scheduleEndHour + 23) % 24
                scheduleEndValueText.text = formatHour(scheduleEndHour)
                prefs.edit().putInt("schedule_end_hour", scheduleEndHour).apply()
            },
            onPlus = {
                scheduleEndHour = (scheduleEndHour + 1) % 24
                scheduleEndValueText.text = formatHour(scheduleEndHour)
                prefs.edit().putInt("schedule_end_hour", scheduleEndHour).apply()
            }
        )

        scheduleCard.addView(scheduleSwitch)
        scheduleCard.addView(startRow)
        scheduleCard.addView(endRow)

        val permCard = makeCard()
        permTitle = TextView(this).apply {
            textSize = 15f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FFF7ED"))
            setPadding(0, 0, 0, 10)
        }
        permStatusText = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#E7D5CC"))
        }
        fixPermBtn = Button(this).apply {
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = makeButtonBg("#6E888B")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 16 }
            setOnClickListener { requestAllNeededPermissions() }
        }
        permCard.addView(permTitle)
        permCard.addView(permStatusText)
        permCard.addView(fixPermBtn)

        homeCol.addView(mainCard)
        homeCol.addView(scheduleCard)
        homeCol.addView(permCard)
        homePage.addView(homeCol)

        // --- TAB 2: BLOCKLIST ---
        blockPage = ScrollView(this).apply {
            setPadding(40, 4, 40, 20)
            visibility = View.GONE
        }
        val blockCard = makeCard()
        blockTitle = TextView(this).apply {
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FFF7ED"))
            setPadding(0, 0, 0, 12)
        }
        blockInput = EditText(this).apply {
            setTextColor(Color.parseColor("#FFF7ED"))
            setHintTextColor(Color.parseColor("#9A8276"))
        }
        addBlockBtn = Button(this).apply {
            setTextColor(Color.WHITE)
            isAllCaps = false
            background = makeButtonBg("#B91C1C")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 14 }
            setOnClickListener {
                val num = blockInput.text.toString().trim()
                if (num.isNotEmpty()) {
                    val current = (prefs.getStringSet("blocklist", emptySet()) ?: emptySet()).toMutableSet()
                    current.add(num)
                    prefs.edit().putStringSet("blocklist", current).apply()
                    blockInput.setText("")
                    refreshBlocklist()
                    val msg = if (isMarathi) "नंबर ब्लॉक केला" else "Number blocked"
                    Toast.makeText(this@MainActivity, msg, Toast.LENGTH_SHORT).show()
                }
            }
        }
        clearBlockBtn = Button(this).apply {
            setTextColor(Color.parseColor("#FED7AA"))
            isAllCaps = false
            background = makeButtonBg("#3B241A")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 10 }
            setOnClickListener {
                prefs.edit().remove("blocklist").apply()
                refreshBlocklist()
            }
        }
        blocklistText = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#E7D5CC"))
            setPadding(0, 18, 0, 0)
        }
        blockCard.addView(blockTitle)
        blockCard.addView(blockInput)
        blockCard.addView(addBlockBtn)
        blockCard.addView(clearBlockBtn)
        blockCard.addView(blocklistText)
        blockPage.addView(blockCard)

        // --- TAB 3: HISTORY ---
        historyPage = ScrollView(this).apply {
            setPadding(40, 4, 40, 20)
            visibility = View.GONE
        }
        val historyCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val historyCard = makeCard()
        historyTitle = TextView(this).apply {
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FFF7ED"))
            setPadding(0, 0, 0, 14)
        }
        historyText = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.parseColor("#E7D5CC"))
        }
        clearHistoryBtn = Button(this).apply {
            setTextColor(Color.parseColor("#FED7AA"))
            isAllCaps = false
            background = makeButtonBg("#3B241A")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 18 }
            setOnClickListener {
                prefs.edit().remove("call_history").apply()
                refreshHistory()
                updateHeroCard()
            }
        }
        historyCard.addView(historyTitle)
        historyCard.addView(historyText)
        historyCard.addView(clearHistoryBtn)

        val recordingsCard = makeCard()
        recordingsTitle = TextView(this).apply {
            textSize = 17f
            setTypeface(null, Typeface.BOLD)
            setTextColor(Color.parseColor("#FFF7ED"))
            setPadding(0, 0, 0, 14)
        }
        recordingsContainer = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        recordingsCard.addView(recordingsTitle)
        recordingsCard.addView(recordingsContainer)

        historyCol.addView(historyCard)
        historyCol.addView(recordingsCard)
        historyPage.addView(historyCol)

        contentFrame.addView(homePage)
        contentFrame.addView(blockPage)
        contentFrame.addView(historyPage)

        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(Color.parseColor("#180F0B"))
            setPadding(24, 16, 24, 24)
        }

        fun makeTab(tabIndex: Int): Button {
            return Button(this).apply {
                isAllCaps = false
                textSize = 14f
                setTextColor(Color.WHITE)
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                    marginStart = 8
                    marginEnd = 8
                }
                setOnClickListener { selectTab(tabIndex) }
            }
        }

        tabHomeBtn = makeTab(0)
        tabBlockBtn = makeTab(1)
        tabHistoryBtn = makeTab(2)

        bottomBar.addView(tabHomeBtn)
        bottomBar.addView(tabBlockBtn)
        bottomBar.addView(tabHistoryBtn)

        outerLayout.addView(topSection)
        outerLayout.addView(contentFrame)
        outerLayout.addView(bottomBar)
        setContentView(outerLayout)

        selectTab(0)
        applyLanguage()

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
            }
        }

        requestAllNeededPermissions(openBatterySettings = false)
    }

    private fun runInAppCallTest() {
        testRunnable?.let { testHandler.removeCallbacks(it) }
        testCallStatusText.visibility = View.VISIBLE

        if (!autoAnswerSwitch.isChecked) {
            testCallStatusText.text = if (isMarathi) {
                "⚠️ ऑटो-आन्सर बंद आहे — कॉल नेहमीप्रमाणे वाजेल."
            } else {
                "⚠️ Auto-Answer is OFF — call will ring normally."
            }
            return
        }

        var remaining = delaySeekBar.progress
        val step = object : Runnable {
            override fun run() {
                if (remaining > 0) {
                    testCallStatusText.text = if (isMarathi) {
                        "📞 टेस्ट कॉल (+91 98765 43210)\n⏱️ ${remaining} सेकंदात ऑटो-आन्सर होईल..."
                    } else {
                        "📞 Test Call (+91 98765 43210)\n⏱️ Auto-answering in ${remaining}s..."
                    }
                    remaining -= 1
                    testHandler.postDelayed(this, 1000L)
                } else {
                    val msg = greetingInput.text.toString().trim().ifEmpty { "हॅलो, आजच्या संपूर्ण दिवसासाठी." }
                    testCallStatusText.text = if (isMarathi) {
                        "✅ टेस्ट कॉल उचलला गेला!\n🔊 ग्रीटिंग: \"$msg\""
                    } else {
                        "✅ Test Call Auto-Answered!\n🔊 Greeting: \"$msg\""
                    }
                    if (voiceSwitch.isChecked) {
                        tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "test_call_greeting")
                    }
                }
            }
        }
        testRunnable = step
        testHandler.post(step)
    }

    private fun applyLanguage() {
        if (isMarathi) {
            subtitleText.text = "अनोळखी कॉल्ससाठी स्मार्ट सुरक्षा"
            langBtn.text = "English"
            autoAnswerSwitch.text = "अनोळखी कॉल्स ऑटो-आन्सर करा"
            delayLabel.text = "कॉल उचलण्यापूर्वी वेळ: ${delaySeekBar.progress} से."
            voiceSwitch.text = "कॉल उचलल्यावर ग्रीटिंग बोला"
            speakerSwitch.text = "ग्रीटिंगसाठी स्पीकरफोन चालू करा"
            recordCallsSwitch.text = "कॉल रेकॉर्डिंग (स्पीकर + माइक)"
            greetingInput.hint = "ग्रीटिंग मेसेज लिहा"
            chipLabel.text = "तयार ग्रीटिंग्ज:"
            saveButton.text = "सेटिंग्ज सेव्ह करा"
            testVoiceButton.text = "आवाज तपासा"
            testCallButton.text = "📞 अ‍ॅपमध्ये टेस्ट कॉल करून पहा"
            scheduleSwitch.text = "वेळेनुसार वेळापत्रक"
            scheduleStartLabel.text = "सुरू वेळ"
            scheduleEndLabel.text = "बंद वेळ"
            permTitle.text = "सेटअप चेकलिस्ट"
            fixPermBtn.text = "बाकी परवानग्या / बॅटरी सुरू करा"
            blockTitle.text = "स्पॅम / ब्लॉकलिस्ट (Auto-Reject)"
            blockInput.hint = "ब्लॉक नंबर टाका (उदा. +919876543210)"
            addBlockBtn.text = "नंबर ब्लॉक करा"
            clearBlockBtn.text = "ब्लॉकलिस्ट साफ करा"
            historyTitle.text = "अलिकडील ऑटो-हँडल्ड कॉल्स"
            clearHistoryBtn.text = "हिस्ट्री साफ करा"
            recordingsTitle.text = "कॉल रेकॉर्डिंग्ज (.m4a)"
            tabHomeBtn.text = "मुख्य"
            tabBlockBtn.text = "ब्लॉकलिस्ट"
            tabHistoryBtn.text = "हिस्ट्री"
        } else {
            subtitleText.text = "Smart Call Protection"
            langBtn.text = "मराठी"
            autoAnswerSwitch.text = "Auto-Answer Unknown Calls"
            delayLabel.text = "Answer Delay: ${delaySeekBar.progress}s"
            voiceSwitch.text = "Speak Voice Greeting"
            speakerSwitch.text = "Turn On Speakerphone for Greeting"
            recordCallsSwitch.text = "Call Recording (Speaker + Mic)"
            greetingInput.hint = "Enter voice greeting"
            chipLabel.text = "Quick Greetings:"
            saveButton.text = "Save Settings"
            testVoiceButton.text = "Test Voice"
            testCallButton.text = "📞 Test Call Inside App"
            scheduleSwitch.text = "Schedule / Quiet Hours"
            scheduleStartLabel.text = "Start Hour"
            scheduleEndLabel.text = "End Hour"
            permTitle.text = "Setup Checklist"
            fixPermBtn.text = "Grant Missing Permissions / Battery"
            blockTitle.text = "Spam / Blocklist (Auto-Reject)"
            blockInput.hint = "Enter number to block (e.g. +919876543210)"
            addBlockBtn.text = "Block Number"
            clearBlockBtn.text = "Clear Blocklist"
            historyTitle.text = "Recent Auto-Handled Calls"
            clearHistoryBtn.text = "Clear History"
            recordingsTitle.text = "Call Recordings (.m4a)"
            tabHomeBtn.text = "Home"
            tabBlockBtn.text = "Blocklist"
            tabHistoryBtn.text = "History"
        }
        updateHeroCard()
        updatePermissionChecklist()
        refreshBlocklist()
        refreshHistory()
        refreshRecordings()
    }

    private fun selectTab(index: Int) {
        currentTab = index
        homePage.visibility = if (index == 0) View.VISIBLE else View.GONE
        blockPage.visibility = if (index == 1) View.VISIBLE else View.GONE
        historyPage.visibility = if (index == 2) View.VISIBLE else View.GONE

        val activeBg = GradientDrawable().apply {
            setColor(Color.parseColor("#EA580C"))
            cornerRadius = 20f
        }
        val inactiveBg = GradientDrawable().apply {
            setColor(Color.parseColor("#2B1B14"))
            cornerRadius = 20f
        }

        tabHomeBtn.background = if (index == 0) activeBg else inactiveBg
        tabBlockBtn.background = if (index == 1) activeBg else inactiveBg
        tabHistoryBtn.background = if (index == 2) activeBg else inactiveBg

        if (index == 2) {
            refreshRecordings()
        }
    }

    override fun onResume() {
        super.onResume()
        updateHeroCard()
        updatePermissionChecklist()
        refreshBlocklist()
        refreshHistory()
        refreshRecordings()
    }

    private fun updateHeroCard() {
        val prefs = getSharedPreferences("auto_answer_prefs", Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("enabled", true)

        val dotBg = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(Color.parseColor(if (enabled) "#10B981" else "#F59E0B"))
        }
        statusDot.background = dotBg

        pulseAnimator?.cancel()
        if (enabled) {
            pulseAnimator = ObjectAnimator.ofPropertyValuesHolder(
                statusDot,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1f, 1.35f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1f, 1.35f),
                PropertyValuesHolder.ofFloat(View.ALPHA, 1f, 0.45f)
            ).apply {
                duration = 900L
                repeatCount = ValueAnimator.INFINITE
                repeatMode = ValueAnimator.REVERSE
                start()
            }
        } else {
            statusDot.scaleX = 1f
            statusDot.scaleY = 1f
            statusDot.alpha = 1f
        }

        statusHeroTitle.text = if (isMarathi) {
            if (enabled) "संरक्षण: सुरू (ACTIVE)" else "संरक्षण: थांबलेले (PAUSED)"
        } else {
            if (enabled) "Protection: ACTIVE" else "Protection: PAUSED"
        }

        val raw = prefs.getString("call_history", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        var answered = 0
        var blocked = 0
        for (i in 0 until arr.length()) {
            val action = arr.getJSONObject(i).optString("action")
            if (action.contains("Blocked")) blocked++ else answered++
        }
        statusHeroStats.text = if (isMarathi) {
            "ऑटो-आन्सर: $answered   •   ब्लॉक: $blocked"
        } else {
            "Auto-Answered: $answered   •   Blocked: $blocked"
        }
    }

    private fun updatePermissionChecklist() {
        fun hasPerm(p: String): Boolean {
            return ContextCompat.checkSelfPermission(this, p) == PackageManager.PERMISSION_GRANTED
        }
        val phoneOk = hasPerm(Manifest.permission.READ_PHONE_STATE) && hasPerm(Manifest.permission.ANSWER_PHONE_CALLS)
        val logOk = hasPerm(Manifest.permission.READ_CALL_LOG)
        val contactsOk = hasPerm(Manifest.permission.READ_CONTACTS)
        val audioOk = hasPerm(Manifest.permission.RECORD_AUDIO)
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val batteryOk = pm.isIgnoringBatteryOptimizations(packageName)

        permStatusText.text = if (isMarathi) {
            listOf(
                "${if (phoneOk) "✅" else "⚠️"} फोन आणि ऑटो-आन्सर",
                "${if (logOk) "✅" else "⚠️"} कॉल लॉग (कॉलर आयडी)",
                "${if (contactsOk) "✅" else "⚠️"} कॉन्टॅक्ट्स (सेव्ह केलेले नंबर्स)",
                "${if (audioOk) "✅" else "⚠️"} मायक्रोफोन (कॉल रेकॉर्डिंग)",
                "${if (batteryOk) "✅" else "⚠️"} बॅकग्राउंड बॅटरी परवानगी"
            ).joinToString("\n")
        } else {
            listOf(
                "${if (phoneOk) "✅" else "⚠️"} Phone & Auto-Answer",
                "${if (logOk) "✅" else "⚠️"} Call Log (Caller ID)",
                "${if (contactsOk) "✅" else "⚠️"} Contacts (Known Filter)",
                "${if (audioOk) "✅" else "⚠️"} Microphone (Call Recording)",
                "${if (batteryOk) "✅" else "⚠️"} Background Battery Run"
            ).joinToString("\n")
        }
    }

    private fun requestAllNeededPermissions(openBatterySettings: Boolean = true) {
        val permissions = arrayOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.ANSWER_PHONE_CALLS,
            Manifest.permission.READ_CONTACTS,
            Manifest.permission.RECORD_AUDIO
        )
        ActivityCompat.requestPermissions(this, permissions, 100)

        if (openBatterySettings) {
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!pm.isIgnoringBatteryOptimizations(packageName)) {
                val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }
        }
    }

    private fun refreshBlocklist() {
        val prefs = getSharedPreferences("auto_answer_prefs", Context.MODE_PRIVATE)
        val list = prefs.getStringSet("blocklist", emptySet()) ?: emptySet()
        blocklistText.text = if (list.isEmpty()) {
            if (isMarathi) "अजून कोणतेही नंबर ब्लॉक केलेले नाहीत." else "No blocked numbers yet."
        } else {
            val heading = if (isMarathi) "ब्लॉक केलेले नंबर्स:\n" else "Blocked Numbers:\n"
            heading + list.joinToString("\n") { "• $it" }
        }
    }

    private fun refreshHistory() {
        val prefs = getSharedPreferences("auto_answer_prefs", Context.MODE_PRIVATE)
        val raw = prefs.getString("call_history", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        if (arr.length() == 0) {
            historyText.text = if (isMarathi) "अजून कोणतेही कॉल्स रेकॉर्ड झालेले नाहीत." else "No auto-handled calls yet."
            return
        }
        val lines = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            lines.add("• ${obj.optString("number")} — ${obj.optString("action")} (${obj.optString("time")})")
        }
        historyText.text = lines.joinToString("\n")
    }

    private fun stopAudioPlayback() {
        try {
            mediaPlayer?.stop()
        } catch (_: Exception) {
        }
        try {
            mediaPlayer?.release()
        } catch (_: Exception) {
        }
        mediaPlayer = null
        currentlyPlayingPath = null
    }

    private fun refreshRecordings() {
        recordingsContainer.removeAllViews()
        val dir = File(filesDir, "recordings")
        val files = dir.listFiles { file ->
            file.isFile && file.name.endsWith(".m4a", ignoreCase = true)
        }?.sortedByDescending { it.lastModified() } ?: emptyList()

        if (files.isEmpty()) {
            val emptyView = TextView(this).apply {
                textSize = 14f
                setTextColor(Color.parseColor("#E7D5CC"))
                text = if (isMarathi) "अजून कोणतीही कॉल रेकॉर्डिंग नाही." else "No call recordings yet."
            }
            recordingsContainer.addView(emptyView)
            return
        }

        for (file in files) {
            val rowBg = GradientDrawable().apply {
                setColor(Color.parseColor("#3B241A"))
                cornerRadius = 18f
            }
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                background = rowBg
                setPadding(20, 16, 20, 16)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 12 }
            }

            val sizeKb = maxOf(1L, file.length() / 1024L)
            val nameView = TextView(this).apply {
                text = "${file.name}\n(${sizeKb} KB)"
                textSize = 13f
                setTextColor(Color.parseColor("#FFF7ED"))
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }

            val isThisPlaying = currentlyPlayingPath == file.absolutePath
            val playBtnBg = GradientDrawable().apply {
                setColor(Color.parseColor(if (isThisPlaying) "#D97706" else "#0F766E"))
                cornerRadius = 16f
            }
            val playBtn = Button(this).apply {
                text = if (isThisPlaying) "Stop" else "Play"
                textSize = 12f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = playBtnBg
                setPadding(22, 8, 22, 8)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { marginEnd = 10 }
                setOnClickListener {
                    if (currentlyPlayingPath == file.absolutePath) {
                        stopAudioPlayback()
                        refreshRecordings()
                    } else {
                        stopAudioPlayback()
                        try {
                            val player = MediaPlayer().apply {
                                setDataSource(file.absolutePath)
                                prepare()
                                start()
                                setOnCompletionListener {
                                    stopAudioPlayback()
                                    refreshRecordings()
                                }
                            }
                            mediaPlayer = player
                            currentlyPlayingPath = file.absolutePath
                            refreshRecordings()
                        } catch (_: Exception) {
                            stopAudioPlayback()
                            val err = if (isMarathi) "रेकॉर्डिंग प्ले करता आली नाही" else "Unable to play recording"
                            Toast.makeText(this@MainActivity, err, Toast.LENGTH_SHORT).show()
                        }
                    }
                }
            }

            val delBtnBg = GradientDrawable().apply {
                setColor(Color.parseColor("#B91C1C"))
                cornerRadius = 16f
            }
            val delBtn = Button(this).apply {
                text = "Delete"
                textSize = 12f
                isAllCaps = false
                setTextColor(Color.WHITE)
                background = delBtnBg
                setPadding(22, 8, 22, 8)
                setOnClickListener {
                    if (currentlyPlayingPath == file.absolutePath) {
                        stopAudioPlayback()
                    }
                    file.delete()
                    refreshRecordings()
                }
            }

            row.addView(nameView)
            row.addView(playBtn)
            row.addView(delBtn)
            recordingsContainer.addView(row)
        }
    }

    override fun onDestroy() {
        pulseAnimator?.cancel()
        testRunnable?.let { testHandler.removeCallbacks(it) }
        stopAudioPlayback()
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
