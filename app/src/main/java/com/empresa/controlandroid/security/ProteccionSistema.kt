
package com.empresa.controlandroid.security

import android.app.Activity
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log

object ProteccionSistema {

    private const val TAG = "PVL_PROTECCION"

    private fun obtenerAdministrador(
        context: Context
    ): ComponentName {
        return ComponentName(
            context,
            EmpresaDeviceAdminReceiver::class.java
        )
    }

    fun estaProtegida(context: Context): Boolean {
        return try {
            val dpm = context.getSystemService(
                Context.DEVICE_POLICY_SERVICE
            ) as DevicePolicyManager

            dpm.isAdminActive(
                obtenerAdministrador(context)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Error al consultar protección", e)
            false
        }
    }

    // Compatibilidad con referencias anteriores
    fun estaActivada(context: Context): Boolean {
        return estaProtegida(context)
    }

    fun solicitarActivacion(activity: Activity) {
        if (estaProtegida(activity)) {
            Log.i(TAG, "Protección ya activada")
            return
        }

        val intent = Intent(
            DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN
        ).apply {
            putExtra(
                DevicePolicyManager.EXTRA_DEVICE_ADMIN,
                obtenerAdministrador(activity)
            )

            putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Activar la protección administrativa de " +
                        "PVL Control Empresarial."
            )
        }

        try {
            activity.startActivity(intent)
        } catch (e: Exception) {
            Log.e(TAG, "No se pudo solicitar activación", e)
        }
    }
}
