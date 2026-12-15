package com.example.autoanswer

import android.content.Intent
import android.os.Build
import android.telecom.Call
import android.telecom.CallScreeningService
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat

@RequiresApi(Build.VERSION_CODES.N)
class CallScreeningHelperService : CallScreeningService() {

    override fun onScreenCall(callDetails: Call.Details) {
        val number = callDetails.handle?.schemeSpecificPart ?: ""
        val response = CallResponse.Builder().build()
        respondToCall(callDetails, response)

        if (number.isNotBlank()) {
            val serviceIntent = Intent(this, CallAnswerService::class.java).apply {
                action = CallAnswerService.ACTION_HANDLE_CALL
                putExtra(CallAnswerService.EXTRA_NUMBER, number)
            }
            ContextCompat.startForegroundService(this, serviceIntent)
        }
    }
}
