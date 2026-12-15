package com.example.autoanswer

import android.Manifest
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Bundle
import android.os.PowerManager
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import org.json.JSONArray
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var tts: TextToSpeech? = null
    private lateinit var historyText: TextView
    private lateinit var blocklistText: TextView
    private lateinit var batteryBtn: Button

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("auto_answer_prefs", Context.MODE_PRIVATE)

        val scroll = ScrollView(this).apply {
            setBackgroundResource(R.drawable.bg_kesari_gradient)
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(44, 56, 44, 56)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 32)
        }

        val logoView = ImageView(this).apply {
            setImageResource(R.drawable.ic_app_logo)
            layoutParams = LinearLayout.LayoutParams(112, 112).apply { marginEnd = 24 }
        }

        val titleCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val titleText = TextView(this).apply {
            text = "AutoAnswerUnknown"
            textSize = 21f
            setTextColor(Color.parseColor("#FFF7ED"))
        }
        val subtitleText = TextView(this).apply {
            text = "Smart Auto-Answer, Speaker & Blocklist"
            textSize = 13f
            setTextColor(Color.parseColor("#FED7AA"))
        }
        titleCol.addView(titleText)
        titleCol.addView(subtitleText)
        header.addView(logoView)
        header.addView(titleCol)

        fun makeCard(): LinearLayout {
            val bg = GradientDrawable().apply {
                setColor(Color.parseColor("#CC261812"))
                cornerRadius = 30f
                setStroke(2, Color.parseColor("#66FB923C"))
            }
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                background = bg
                setPadding(36, 36, 36, 36)
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = 24 }
            }
        }

        fun makeButtonBg(hex: String): GradientDrawable {
            return GradientDrawable().apply {
                setColor(Color.parseColor(hex))
                cornerRadius = 22f
            }
        }

        // Card 1: Core Auto-Answer Settings
        val settingsCard = makeCard()
        val autoAnswerSwitch = Switch(this).apply {
            text = "Auto-Answer Unknown Calls"
            setTextColor(Color.parseColor("#FFF7ED"))
            textSize = 16f
            isChecked = prefs.getBoolean("enabled", true)
        }

        val delayValue = prefs.getInt("delay_seconds", 2).coerceIn(0, 10)
        val delayLabel = TextView(this).apply {
            text = "Answer Delay: ${delayValue}s"
            setTextColor(Color.parseColor("#FDBA74"))
            setPadding(0, 24, 0, 8)
        }
        val delaySeekBar = SeekBar(this).apply {
            max = 10
            progress = delayValue
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {
                    delayLabel.text = "Answer Delay: ${progress}s"
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }

        val voiceSwitch = Switch(this).apply {
            text = "Speak Voice Greeting"
            setTextColor(Color.parseColor("#FFF7ED"))
            textSize = 15f
            isChecked = prefs.getBoolean("voice_enabled", true)
            setPadding(0, 24, 0, 12)
        }

        val speakerSwitch = Switch(this).apply {
            text = "Turn On Speakerphone for Greeting"
            setTextColor(Color.parseColor("#FFF7ED"))
            textSize = 15f
            isChecked = prefs.getBoolean("speaker_enabled", true)
            setPadding(0, 12, 0, 16)
        }

        val greetingInput = EditText(this).apply {
            hint = "Enter voice greeting"
            setTextColor(Color.parseColor("#FFF7ED"))
            setHintTextColor(Color.parseColor("#9A8276"))
            setText(prefs.getString("greeting_text", "Hello, who is calling please?"))
        }

        val saveButton = Button(this).apply {
            text = "Save Settings"
            setTextColor(Color.WHITE)
            background = makeButtonBg("#EA580C")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 20 }
            setOnClickListener {
                prefs.edit()
                    .putBoolean("enabled", autoAnswerSwitch.isChecked)
                    .putInt("delay_seconds", delaySeekBar.progress)
                    .putBoolean("voice_enabled", voiceSwitch.isChecked)
                    .putBoolean("speaker_enabled", speakerSwitch.isChecked)
                    .putString("greeting_text", greetingInput.text.toString().trim())
                    .apply()
                Toast.makeText(this@MainActivity, "Settings saved!", Toast.LENGTH_SHORT).show()
            }
        }

        val testVoiceButton = Button(this).apply {
            text = "Test Voice Greeting"
            setTextColor(Color.WHITE)
            background = makeButtonBg("#4A5E68")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 14 }
            setOnClickListener {
                val msg = greetingInput.text.toString().trim().ifEmpty { "Hello, who is calling please?" }
                tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "test_greeting")
            }
        }

        batteryBtn = Button(this).apply {
            text = "Allow Background Run (Battery)"
            setTextColor(Color.WHITE)
            background = makeButtonBg("#6E888B")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 14 }
            setOnClickListener {
                requestBatteryExemption()
            }
        }

        settingsCard.addView(autoAnswerSwitch)
        settingsCard.addView(delayLabel)
        settingsCard.addView(delaySeekBar)
        settingsCard.addView(voiceSwitch)
        settingsCard.addView(speakerSwitch)
        settingsCard.addView(greetingInput)
        settingsCard.addView(saveButton)
        settingsCard.addView(testVoiceButton)
        settingsCard.addView(batteryBtn)

        // Card 2: Spam / Blocklist
        val blockCard = makeCard()
        val blockTitle = TextView(this).apply {
            text = "Spam / Blocklist (Auto-Reject)"
            textSize = 16f
            setTextColor(Color.parseColor("#FFF7ED"))
            setPadding(0, 0, 0, 12)
        }
        val blockInput = EditText(this).apply {
            hint = "Enter number to block (e.g. +919876543210)"
            setTextColor(Color.parseColor("#FFF7ED"))
            setHintTextColor(Color.parseColor("#9A8276"))
        }
        val addBlockBtn = Button(this).apply {
            text = "Block Number"
            setTextColor(Color.WHITE)
            background = makeButtonBg("#B91C1C")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 12 }
            setOnClickListener {
                val num = blockInput.text.toString().trim()
                if (num.isNotEmpty()) {
                    val current = (prefs.getStringSet("blocklist", emptySet()) ?: emptySet()).toMutableSet()
                    current.add(num)
                    prefs.edit().putStringSet("blocklist", current).apply()
                    blockInput.setText("")
                    refreshBlocklist()
                }
            }
        }
        val clearBlockBtn = Button(this).apply {
            text = "Clear Blocklist"
            setTextColor(Color.parseColor("#FED7AA"))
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
            textSize = 13f
            setTextColor(Color.parseColor("#E7D5CC"))
            setPadding(0, 14, 0, 0)
        }
        blockCard.addView(blockTitle)
        blockCard.addView(blockInput)
        blockCard.addView(addBlockBtn)
        blockCard.addView(clearBlockBtn)
        blockCard.addView(blocklistText)

        // Card 3: Call History
        val historyCard = makeCard()
        val historyTitle = TextView(this).apply {
            text = "Recent Auto-Handled Calls"
            textSize = 16f
            setTextColor(Color.parseColor("#FFF7ED"))
            setPadding(0, 0, 0, 12)
        }
        historyText = TextView(this).apply {
            textSize = 13f
            setTextColor(Color.parseColor("#E7D5CC"))
        }
        val clearHistoryBtn = Button(this).apply {
            text = "Clear History"
            setTextColor(Color.parseColor("#FED7AA"))
            background = makeButtonBg("#3B241A")
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 14 }
            setOnClickListener {
                prefs.edit().remove("call_history").apply()
                refreshHistory()
            }
        }
        historyCard.addView(historyTitle)
        historyCard.addView(historyText)
        historyCard.addView(clearHistoryBtn)

        root.addView(header)
        root.addView(settingsCard)
        root.addView(blockCard)
        root.addView(historyCard)
        scroll.addView(root)
        setContentView(scroll)

        tts = TextToSpeech(this) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
            }
        }

        val permissions = arrayOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.READ_CALL_LOG,
            Manifest.permission.ANSWER_PHONE_CALLS,
            Manifest.permission.READ_CONTACTS
        )
        ActivityCompat.requestPermissions(this, permissions, 100)
    }

    override fun onResume() {
        super.onResume()
        refreshBlocklist()
        refreshHistory()
        updateBatteryButton()
    }

    private fun updateBatteryButton() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        val ignoring = pm.isIgnoringBatteryOptimizations(packageName)
        batteryBtn.text = if (ignoring) "Background Run: Allowed" else "Allow Background Run (Battery)"
    }

    private fun requestBatteryExemption() {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        if (!pm.isIgnoringBatteryOptimizations(packageName)) {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } else {
            Toast.makeText(this, "Background run is already allowed!", Toast.LENGTH_SHORT).show()
        }
    }

    private fun refreshBlocklist() {
        val prefs = getSharedPreferences("auto_answer_prefs", Context.MODE_PRIVATE)
        val list = prefs.getStringSet("blocklist", emptySet()) ?: emptySet()
        blocklistText.text = if (list.isEmpty()) {
            "No blocked numbers."
        } else {
            "Blocked:\n" + list.joinToString("\n") { "• $it" }
        }
    }

    private fun refreshHistory() {
        val prefs = getSharedPreferences("auto_answer_prefs", Context.MODE_PRIVATE)
        val raw = prefs.getString("call_history", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        if (arr.length() == 0) {
            historyText.text = "No auto-handled calls yet."
            return
        }
        val lines = mutableListOf<String>()
        for (i in 0 until arr.length()) {
            val obj = arr.getJSONObject(i)
            lines.add("• ${obj.optString("number")} — ${obj.optString("action")} (${obj.optString("time")})")
        }
        historyText.text = lines.joinToString("\n")
    }

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
