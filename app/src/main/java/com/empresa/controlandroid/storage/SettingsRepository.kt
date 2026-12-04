
package com.empresa.controlandroid.storage

import android.content.Context

class SettingsRepository(context: Context) {

    private val preferences = context.getSharedPreferences(
        "control_empresarial",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_BLOQUEO_ACTIVO = "bloqueo_activo"
        private const val KEY_APPS_ALLOWED = "apps_allowed"
    }

    // Obtener aplicaciones autorizadas
    fun obtenerAplicacionesAutorizadas(): Set<String> {
        return preferences.getStringSet(
            KEY_APPS_ALLOWED,
            emptySet()
        )?.toSet() ?: emptySet()
    }

    // Guardar aplicaciones autorizadas
    fun guardarAplicacionesAutorizadas(
        paquetes: Set<String>
    ) {
        preferences.edit()
            .putStringSet(KEY_APPS_ALLOWED, paquetes.toSet())
            .apply()
    }

    // Consultar si una aplicación está autorizada
    fun estaAutorizada(paquete: String): Boolean {
        return obtenerAplicacionesAutorizadas().contains(paquete)
    }

    fun obtenerBloqueoActivo(): Boolean {
        return preferences.getBoolean(
            KEY_BLOQUEO_ACTIVO,
            false
        )
    }

    fun guardarBloqueoActivo(activo: Boolean) {
        preferences.edit()
            .putBoolean(KEY_BLOQUEO_ACTIVO, activo)
            .apply()
    }

}
