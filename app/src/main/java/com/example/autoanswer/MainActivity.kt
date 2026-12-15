package com.example.autoanswer

import android.Manifest
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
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
import java.util.Locale

class MainActivity : AppCompatActivity() {

    private var tts: TextToSpeech? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val prefs = getSharedPreferences("auto_answer_prefs", Context.MODE_PRIVATE)

        val scroll = ScrollView(this).apply {
            setBackgroundResource(R.drawable.bg_kesari_gradient)
            isFillViewport = true
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 64, 48, 64)
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(0, 0, 0, 36)
        }

        val logoView = ImageView(this).apply {
            setImageResource(R.drawable.ic_app_logo)
            layoutParams = LinearLayout.LayoutParams(120, 120).apply {
                marginEnd = 28
            }
        }

        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }

        val titleText = TextView(this).apply {
            text = "AutoAnswerUnknown"
            textSize = 22f
            setTextColor(Color.parseColor("#FFF7ED"))
        }

        val subtitleText = TextView(this).apply {
            text = "Smart Auto-Answer for Unknown Calls"
            textSize = 13f
            setTextColor(Color.parseColor("#FED7AA"))
        }

        titleCol.addView(titleText)
        titleCol.addView(subtitleText)
        header.addView(logoView)
        header.addView(titleCol)

        val cardBg = GradientDrawable().apply {
            setColor(Color.parseColor("#CC261812"))
            cornerRadius = 32f
            setStroke(2, Color.parseColor("#66FB923C"))
        }

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = cardBg
            setPadding(40, 40, 40, 40)
        }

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
            setPadding(0, 32, 0, 8)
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
            textSize = 16f
            isChecked = prefs.getBoolean("voice_enabled", true)
            setPadding(0, 32, 0, 16)
        }

        val greetingInput = EditText(this).apply {
            hint = "Enter voice greeting"
            setTextColor(Color.parseColor("#FFF7ED"))
            setHintTextColor(Color.parseColor("#9A8276"))
            setText(prefs.getString("greeting_text", "Hello, who is calling please?"))
        }

        val primaryBtnBg = GradientDrawable().apply {
            setColor(Color.parseColor("#EA580C"))
            cornerRadius = 24f
        }

        val secondaryBtnBg = GradientDrawable().apply {
            setColor(Color.parseColor("#4A5E68"))
            cornerRadius = 24f
        }

        val saveButton = Button(this).apply {
            text = "Save Settings"
            setTextColor(Color.WHITE)
            background = primaryBtnBg
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 28 }
            setOnClickListener {
                prefs.edit()
                    .putBoolean("enabled", autoAnswerSwitch.isChecked)
                    .putInt("delay_seconds", delaySeekBar.progress)
                    .putBoolean("voice_enabled", voiceSwitch.isChecked)
                    .putString("greeting_text", greetingInput.text.toString().trim())
                    .apply()
                Toast.makeText(this@MainActivity, "Settings saved!", Toast.LENGTH_SHORT).show()
            }
        }

        val testVoiceButton = Button(this).apply {
            text = "Test Voice Greeting"
            setTextColor(Color.WHITE)
            background = secondaryBtnBg
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = 16 }
            setOnClickListener {
                val msg = greetingInput.text.toString().trim().ifEmpty { "Hello, who is calling please?" }
                tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "test_greeting")
            }
        }

        val infoText = TextView(this).apply {
            text = "Works in background when Phone, Call Log, and Contacts permissions are granted."
            textSize = 12f
            setTextColor(Color.parseColor("#D6C4BA"))
            setPadding(0, 28, 0, 0)
        }

        card.addView(autoAnswerSwitch)
        card.addView(delayLabel)
        card.addView(delaySeekBar)
        card.addView(voiceSwitch)
        card.addView(greetingInput)
        card.addView(saveButton)
        card.addView(testVoiceButton)
        card.addView(infoText)

        root.addView(header)
        root.addView(card)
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

    override fun onDestroy() {
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
