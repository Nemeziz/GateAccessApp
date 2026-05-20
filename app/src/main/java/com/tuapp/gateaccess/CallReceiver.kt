package com.tuapp.gateaccess
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.telephony.TelephonyManager
import android.util.Log
class CallReceiver : BroadcastReceiver() {
    companion object {
        private const val TAG = "GateAccess"
        private var lastState = TelephonyManager.CALL_STATE_IDLE
    }
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val stateStr = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return
        val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER) ?: ""
        val currentState = when (stateStr) {
            TelephonyManager.EXTRA_STATE_RINGING -> TelephonyManager.CALL_STATE_RINGING
            TelephonyManager.EXTRA_STATE_OFFHOOK -> TelephonyManager.CALL_STATE_OFFHOOK
            else -> TelephonyManager.CALL_STATE_IDLE
        }
        if (currentState == TelephonyManager.CALL_STATE_RINGING && lastState == TelephonyManager.CALL_STATE_IDLE) {
            Log.d(TAG, "Llamada entrante de: $incomingNumber")
            if (CidPrefs(context).isGateNumber(incomingNumber)) {
                Log.d(TAG, "Numero de acceso detectado!")
                context.startForegroundService(Intent(context, OverlayService::class.java).apply {
                    action = OverlayService.ACTION_SHOW
                    putExtra(OverlayService.EXTRA_NUMBER, incomingNumber)
                })
            }
        }
        if (currentState == TelephonyManager.CALL_STATE_IDLE && lastState != TelephonyManager.CALL_STATE_IDLE) {
            context.startService(Intent(context, OverlayService::class.java).apply { action = OverlayService.ACTION_HIDE })
        }
        lastState = currentState
    }
}
