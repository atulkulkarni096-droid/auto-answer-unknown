package com.example.autoanswer

import android.Manifest
import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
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

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }

        val autoAnswerSwitch = Switch(this).apply {
            text = "Auto-Answer Unknown Calls"
            isChecked = prefs.getBoolean("enabled", true)
        }

        val delayValue = prefs.getInt("delay_seconds", 2).coerceIn(0, 10)
        val delayLabel = TextView(this).apply {
            text = "Answer Delay: ${delayValue}s"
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
            isChecked = prefs.getBoolean("voice_enabled", true)
            setPadding(0, 32, 0, 12)
        }

        val greetingInput = EditText(this).apply {
            hint = "Enter voice greeting"
            setText(prefs.getString("greeting_text", "Hello, who is calling please?"))
        }

        val saveButton = Button(this).apply {
            text = "Save Settings"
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
            setOnClickListener {
                val msg = greetingInput.text.toString().trim().ifEmpty { "Hello, who is calling please?" }
                tts?.speak(msg, TextToSpeech.QUEUE_FLUSH, null, "test_greeting")
            }
        }

        val infoText = TextView(this).apply {
            text = "Works in background when Phone, Call Log, and Contacts permissions are granted."
            setPadding(0, 28, 0, 0)
        }

        layout.addView(autoAnswerSwitch)
        layout.addView(delayLabel)
        layout.addView(delaySeekBar)
        layout.addView(voiceSwitch)
        layout.addView(greetingInput)
        layout.addView(saveButton)
        layout.addView(testVoiceButton)
        layout.addView(infoText)
        setContentView(layout)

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
