package com.example.autoanswer

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat

class CallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return

        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE)

        if (state == TelephonyManager.EXTRA_STATE_IDLE || state == TelephonyManager.EXTRA_STATE_OFFHOOK) {
            val cancelIntent = Intent(context, CallAnswerService::class.java).apply {
                action = CallAnswerService.ACTION_CANCEL_CALL
            }
            context.startService(cancelIntent)
            return
        }

        if (state != TelephonyManager.EXTRA_STATE_RINGING) return

        @Suppress("DEPRECATION")
        val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) ?: ""

        val serviceIntent = Intent(context, CallAnswerService::class.java).apply {
            action = CallAnswerService.ACTION_HANDLE_CALL
            putExtra(CallAnswerService.EXTRA_NUMBER, incomingNumber)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }
}
