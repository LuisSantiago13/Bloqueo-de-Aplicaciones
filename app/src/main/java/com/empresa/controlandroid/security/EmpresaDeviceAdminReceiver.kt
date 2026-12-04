
package com.empresa.controlandroid.security

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import android.util.Log

class EmpresaDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        super.onEnabled(context, intent)
        Log.i("PVL_DEVICE_ADMIN", "Protección administrativa activada")
    }

    override fun onDisabled(context: Context, intent: Intent) {
        super.onDisabled(context, intent)
        Log.w("PVL_DEVICE_ADMIN", "Protección administrativa desactivada")
    }

    override fun onDisableRequested(
        context: Context,
        intent: Intent
    ): CharSequence {
        return "Al desactivar la administración de PVL Control Empresarial, " +
                "el dispositivo dejará de contar con esta protección empresarial."
    }
}
