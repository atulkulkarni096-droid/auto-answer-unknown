package com.example.autoanswer

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.ContactsContract
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.telecom.TelecomManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class CallAnswerService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var pendingRunnable: Runnable? = null

    companion object {
        const val ACTION_HANDLE_CALL = "com.example.autoanswer.HANDLE_CALL"
        const val ACTION_CANCEL_CALL = "com.example.autoanswer.CANCEL_CALL"
        const val EXTRA_NUMBER = "extra_number"
        private const val CHANNEL_ID = "auto_answer_channel"
        private const val NOTIF_ID = 101
        @Volatile
        var lastHandledTimeMs: Long = 0L
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_CANCEL_CALL) {
            pendingRunnable?.let { handler.removeCallbacks(it) }
            pendingRunnable = null
            stopSelf()
            return START_NOT_STICKY
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("AutoAnswerUnknown")
            .setContentText("Checking incoming call...")
            .setSmallIcon(R.drawable.ic_app_logo)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        startForeground(NOTIF_ID, notification)

        val incomingNumber = intent?.getStringExtra(EXTRA_NUMBER) ?: ""
        handleIncomingCall(incomingNumber)

        return START_NOT_STICKY
    }

    private fun handleIncomingCall(incomingNumber: String) {
        val now = System.currentTimeMillis()
        if (now - lastHandledTimeMs < 4000L) {
            stopSelf()
            return
        }
        lastHandledTimeMs = now

        val prefs = getSharedPreferences("auto_answer_prefs", Context.MODE_PRIVATE)
        val enabled = prefs.getBoolean("enabled", true)
        if (!enabled) {
            stopSelf()
            return
        }

        val scheduleEnabled = prefs.getBoolean("schedule_enabled", false)
        if (scheduleEnabled) {
            val startHour = prefs.getInt("schedule_start_hour", 22).coerceIn(0, 23)
            val endHour = prefs.getInt("schedule_end_hour", 7).coerceIn(0, 23)
            val currentHour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val isWithinSchedule = when {
                startHour == endHour -> true
                startHour < endHour -> currentHour in startHour until endHour
                else -> currentHour >= startHour || currentHour < endHour
            }
            if (!isWithinSchedule) {
                stopSelf()
                return
            }
        }

        val answerIfUnknownId = prefs.getBoolean("answer_hidden_id", true)
        if (incomingNumber.isBlank() && !answerIfUnknownId) {
            stopSelf()
            return
        }

        val blocklist = prefs.getStringSet("blocklist", emptySet()) ?: emptySet()
        if (incomingNumber.isNotBlank() && isBlocked(incomingNumber, blocklist)) {
            if (hasAnswerPermission() && Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val tm = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                @Suppress("DEPRECATION")
                tm.endCall()
                appendHistory(incomingNumber, "Blocked (Spam)")
            }
            stopSelf()
            return
        }

        if (incomingNumber.isNotBlank() && isNumberInContacts(incomingNumber)) {
            stopSelf()
            return
        }

        val delaySeconds = prefs.getInt("delay_seconds", 2).coerceIn(0, 10)
        val voiceEnabled = prefs.getBoolean("voice_enabled", true)
        val speakerEnabled = prefs.getBoolean("speaker_enabled", true)
        val greetingText = prefs.getString("greeting_text", "हॅलो, आजच्या संपूर्ण दिवसासाठी.")
            ?: "हॅलो, आजच्या संपूर्ण दिवसासाठी."

        pendingRunnable?.let { handler.removeCallbacks(it) }
        val task = Runnable {
            if (hasAnswerPermission()) {
                val tm = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
                @Suppress("DEPRECATION")
                tm.acceptRingingCall()
                val label = incomingNumber.ifBlank { "Private / Hidden Number" }
                appendHistory(label, "Auto-Answered")

                if (voiceEnabled && greetingText.isNotBlank()) {
                    if (speakerEnabled) {
                        enableSpeakerphone()
                    }
                    speakAndStop(greetingText)
                    return@Runnable
                }
            }
            stopSelf()
        }
        pendingRunnable = task
        handler.postDelayed(task, delaySeconds * 1000L)
    }

    private fun hasAnswerPermission(): Boolean {
        return ActivityCompat.checkSelfPermission(
            this,
            Manifest.permission.ANSWER_PHONE_CALLS
        ) == PackageManager.PERMISSION_GRANTED
    }

    private fun normalize(num: String): String = num.replace(Regex("[^0-9+]"), "")

    private fun isBlocked(incoming: String, blocklist: Set<String>): Boolean {
        val normIncoming = normalize(incoming)
        if (normIncoming.isEmpty()) return false
        return blocklist.any { blocked ->
            val normBlocked = normalize(blocked)
            normBlocked.isNotEmpty() && (normIncoming == normBlocked || normIncoming.endsWith(normBlocked))
        }
    }

    private fun isNumberInContacts(phoneNumber: String): Boolean {
        if (ActivityCompat.checkSelfPermission(
                this,
                Manifest.permission.READ_CONTACTS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return false
        }
        val uri = Uri.withAppendedPath(
            ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
            Uri.encode(phoneNumber)
        )
        val cursor: Cursor? = contentResolver.query(
            uri,
            arrayOf(ContactsContract.PhoneLookup._ID),
            null,
            null,
            null
        )
        cursor?.use { return it.moveToFirst() }
        return false
    }

    private fun enableSpeakerphone() {
        try {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            @Suppress("DEPRECATION")
            audioManager.isSpeakerphoneOn = true
        } catch (_: Exception) {
        }
    }

    private fun speakAndStop(message: String) {
        tts = TextToSpeech(applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
                tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        handler.post { stopSelf() }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        handler.post { stopSelf() }
                    }
                })
                handler.postDelayed({
                    tts?.speak(message, TextToSpeech.QUEUE_FLUSH, null, "auto_answer_greeting")
                }, 1400L)
            } else {
                stopSelf()
            }
        }
        handler.postDelayed({ stopSelf() }, 12000L)
    }

    private fun appendHistory(number: String, action: String) {
        val prefs = getSharedPreferences("auto_answer_prefs", Context.MODE_PRIVATE)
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

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Auto Answer Service",
                NotificationManager.IMPORTANCE_LOW
            )
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        pendingRunnable?.let { handler.removeCallbacks(it) }
        tts?.stop()
        tts?.shutdown()
        super.onDestroy()
    }
}
