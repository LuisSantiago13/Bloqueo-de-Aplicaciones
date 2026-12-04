
package com.empresa.controlandroid.auth

class AdminAuth {

    companion object {

        // PIN maestro de prueba
        private const val PIN_ADMIN = "1234"
    }

    fun verificarPin(pinIngresado: String): Boolean {
        return pinIngresado == PIN_ADMIN
    }
}
