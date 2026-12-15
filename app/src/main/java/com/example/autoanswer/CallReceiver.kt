package com.example.autoanswer

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.ContactsContract
import android.speech.tts.TextToSpeech
import android.telecom.TelecomManager
import android.telephony.TelephonyManager
import androidx.core.app.ActivityCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)
        if (state != TelephonyManager.EXTRA_STATE_RINGING) return

        @Suppress("DEPRECATION")
        val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
        if (incomingNumber.isNullOrBlank()) return

        val prefs = context.getSharedPreferences("auto_answer_prefs", Context.MODE_PRIVATE)

        // 1. Check Spam / Blocklist first
        val blocklist = prefs.getStringSet("blocklist", emptySet()) ?: emptySet()
        if (isBlocked(incomingNumber, blocklist)) {
            if (ActivityCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ANSWER_PHONE_CALLS
                ) == PackageManager.PERMISSION_GRANTED
            ) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                    @Suppress("DEPRECATION")
                    telecomManager.endCall()
                    appendHistory(context, incomingNumber, "Blocked (Spam)")
                }
            }
            return
        }

        // 2. Check Auto-Answer setting and Saved Contacts
        val enabled = prefs.getBoolean("enabled", true)
        if (!enabled) return
        if (isNumberInContacts(context, incomingNumber)) return

        val delaySeconds = prefs.getInt("delay_seconds", 2).coerceIn(0, 10)
        val voiceEnabled = prefs.getBoolean("voice_enabled", true)
        val speakerEnabled = prefs.getBoolean("speaker_enabled", true)
        val greetingText = prefs.getString("greeting_text", "Hello, who is calling please?")
            ?: "Hello, who is calling please?"

        val pendingResult = goAsync()
        Handler(Looper.getMainLooper()).postDelayed({
            try {
                if (ActivityCompat.checkSelfPermission(
                        context,
                        Manifest.permission.ANSWER_PHONE_CALLS
                    ) == PackageManager.PERMISSION_GRANTED
                ) {
                    val telecomManager = context.getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                    @Suppress("DEPRECATION")
                    telecomManager.acceptRingingCall()
                    appendHistory(context, incomingNumber, "Auto-Answered")

                    if (voiceEnabled && greetingText.isNotBlank()) {
                        if (speakerEnabled) {
                            enableSpeakerphone(context)
                        }
                        speakGreeting(context.applicationContext, greetingText)
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }, delaySeconds * 1000L)
    }

    private fun normalize(num: String): String {
        return num.replace(Regex("[^0-9+]"), "")
    }

    private fun isBlocked(incoming: String, blocklist: Set<String>): Boolean {
        val normIncoming = normalize(incoming)
        if (normIncoming.isEmpty()) return false
        return blocklist.any { blocked ->
            val normBlocked = normalize(blocked)
            normBlocked.isNotEmpty() && (normIncoming == normBlocked || normIncoming.endsWith(normBlocked))
        }
    }

    private fun isNumberInContacts(context: Context, phoneNumber: String): Boolean {
        if (ActivityCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_CONTACTS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )
        val cursor: Cursor? = context.contentResolver.query(
            uri,
            arrayOf(ContactsContract.PhoneLookup._ID),
            null,
            null,
            null
        )
        cursor?.use { return it.moveToFirst() }
        return false
    }

    private fun enableSpeakerphone(context: Context) {
        try {
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = true
        } catch (_: Exception) {
        }
    }

    private fun speakGreeting(appContext: Context, message: String) {
        var tts: TextToSpeech? = null
        tts = TextToSpeech(appContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                Handler(Looper.getMainLooper()).postDelayed({
                    tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "auto_answer_greeting")
                }, 1200L)
            }
        }
    }

    private fun appendHistory(context: Context, number: String, action: String) {
        val prefs = context.getSharedPreferences("auto_answer_prefs", Context.MODE_PRIVATE)
        val raw = prefs.getString("call_history", "[]") ?: "[]"
        val arr = try { JSONArray(raw) } catch (_: Exception) { JSONArray() }
        val time = SimpleDateFormat("dd MMM, HH:mm", Locale.getDefault()).format(Date())
        val entry = JSONObject().apply {
            put("number", number)
            put("action", action)
            put("time", time)
        }
        val updated = JSONArray()
        updated.put(entry)
        for (i in 0 until minOf(arr.length(), 14)) {
            updated.put(arr.get(i))
        }
        prefs.edit().putString("call_history", updated.toString()).apply()
    }
}
