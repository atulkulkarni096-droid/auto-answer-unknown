package com.example.autoanswer
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.provider.ContactsContract
import android.telecom.TelecomManager
import android.telephony.PhoneStateListener
import android.telephony.TelephonyManager
import android.widget.LinearLayout
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
class MainActivity : AppCompatActivity() {
    private var autoAnswerEnabled = true
    private lateinit var statusText: TextView
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 48, 48, 48)
        }
        val toggle = Switch(this).apply {
            text = "Auto-Answer Unknown Calls"
            isChecked = true
            setOnCheckedChangeListener { _, isChecked ->
                autoAnswerEnabled = isChecked
                statusText.text = if (isChecked) "Auto-Answer ON" else "Auto-Answer OFF"
            }
        }
        statusText = TextView(this).apply {
            text = "Auto-Answer ON"
            setPadding(0, 24, 0, 0)
        }
        layout.addView(toggle)
        layout.addView(statusText)
        setContentView(layout)
        val permissions = arrayOf(
            Manifest.permission.READ_PHONE_STATE,
            Manifest.permission.ANSWER_PHONE_CALLS,
            Manifest.permission.READ_CONTACTS
        )
        ActivityCompat.requestPermissions(this, permissions, 100)
        val telephonyManager = getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
        @Suppress("DEPRECATION")
        telephonyManager.listen(object : PhoneStateListener() {
            @Deprecated("Deprecated in Java")
            override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                if (state == TelephonyManager.CALL_STATE_RINGING && autoAnswerEnabled && !phoneNumber.isNullOrBlank()) {
                    if (!isNumberInContacts(phoneNumber)) {
                        answerIncomingCall()
                    }
                }
            }
        }, PhoneStateListener.LISTEN_CALL_STATE)
    }
    private fun isNumberInContacts(phoneNumber: String): Boolean {
        val uri = Uri.withAppendedPath(ContactsContract.PhoneLookup.CONTENT_FILTER_URI, Uri.encode(phoneNumber))
        val cursor: Cursor? = contentResolver.query(uri, arrayOf(ContactsContract.PhoneLookup._ID), null, null, null)
        cursor?.use { return it.moveToFirst() }
        return false
    }
    private fun answerIncomingCall() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ANSWER_PHONE_CALLS) == PackageManager.PERMISSION_GRANTED) {
            val telecomManager = getSystemService(Context.TELECOM_SERVICE) as TelecomManager
            telecomManager.acceptRingingCall()
            statusText.text = "Auto-answered unknown call!"
        }
    }
}
