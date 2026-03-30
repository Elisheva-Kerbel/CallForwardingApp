package com.example.chaygan

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.telephony.TelephonyManager
import androidx.core.app.ActivityCompat
import java.io.DataOutputStream

class CallForwardingManager(private val context: Context) {

    fun executeAction(mmiCode: String, onResult: (String) -> Unit, onError: (Int) -> Unit) {
        if (executeRoot(mmiCode)) {
            Handler(Looper.getMainLooper()).postDelayed({
                executeUssd("*#21#", onResult, onError)
            }, 2000)
            return
        }

        executeUssd(mmiCode, onResult, onError)
    }

    private fun executeRoot(mmiCode: String): Boolean {
        return try {
            val p = Runtime.getRuntime().exec("su")
            val os = DataOutputStream(p.outputStream)
            val encodedCode = mmiCode.replace("#", "%23")
            os.writeBytes("am start -a android.intent.action.CALL -d tel:$encodedCode\n")
            os.writeBytes("exit\n")
            os.flush()
            p.waitFor() == 0
        } catch (e: Exception) {
            false
        }
    }

    private fun executeUssd(mmiCode: String, onResult: (String) -> Unit, onError: (Int) -> Unit) {
        val tm = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager

        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        try {
            tm.sendUssdRequest(mmiCode, object : TelephonyManager.UssdResponseCallback() {
                override fun onReceiveUssdResponse(telephonyManager: TelephonyManager, request: String, response: CharSequence) {
                    onResult(response.toString())
                }

                override fun onReceiveUssdResponseFailed(telephonyManager: TelephonyManager, request: String, failureCode: Int) {
                    onError(failureCode)
                }
            }, Handler(Looper.getMainLooper()))
        } catch (e: Exception) {
            onError(-1)
        }
    }
}