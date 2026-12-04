
package com.empresa.controlandroid.security

object TemporaryAuthorizationManager {

    private val aplicacionesAutorizadas =
        mutableSetOf<String>()

    private var accesoConfiguracion = false

    @Synchronized
    fun autorizarAplicacion(paquete: String) {
        aplicacionesAutorizadas.add(paquete)
    }

    @Synchronized
    fun estaAutorizada(paquete: String): Boolean {
        return aplicacionesAutorizadas.contains(paquete)
    }

    @Synchronized
    fun revocarAutorizacion(paquete: String) {
        aplicacionesAutorizadas.remove(paquete)
    }

    @Synchronized
    fun autorizarConfiguracion() {
        accesoConfiguracion = true
    }

    @Synchronized
    fun configuracionAutorizada(): Boolean {
        return accesoConfiguracion
    }

    @Synchronized
    fun revocarConfiguracion() {
        accesoConfiguracion = false
    }

    @Synchronized
    fun revocarTodas() {
        aplicacionesAutorizadas.clear()
        accesoConfiguracion = false
    }

    @Synchronized
    fun obtenerTiempoRestante(paquete: String): Long {
        return 0L
    }
}
