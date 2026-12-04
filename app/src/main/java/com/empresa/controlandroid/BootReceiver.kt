
package com.empresa.controlandroid

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.empresa.controlandroid.storage.SettingsRepository

class BootReceiver : BroadcastReceiver() {

    override fun onReceive(
        context: Context,
        intent: Intent
    ) {

        if (intent.action != Intent.ACTION_BOOT_COMPLETED) {
            return
        }

        Log.d(
            "CONTROL_EMPRESARIAL",
            "ARRANQUE DEL TELEFONO DETECTADO"
        )

        val repository = SettingsRepository(context)

        val bloqueoActivo =
            repository.obtenerBloqueoActivo()

        if (bloqueoActivo) {

            Log.d(
                "CONTROL_EMPRESARIAL",
                "BLOQUEO CONFIGURADO COMO ACTIVO"
            )

        } else {

            Log.d(
                "CONTROL_EMPRESARIAL",
                "BLOQUEO CONFIGURADO COMO DESACTIVADO"
            )
        }
    }
}
