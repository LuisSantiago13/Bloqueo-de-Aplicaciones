
package com.empresa.controlandroid.security

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class PinRepository(context: Context) {

    private val prefs = context.getSharedPreferences(
        "control_empresarial_pines",
        Context.MODE_PRIVATE
    )

    companion object {
        private const val KEY_ADMIN = "pin_admin"
        private const val KEY_APPS = "pin_apps"

        private const val ITERACIONES = 120000
        private const val LONGITUD_HASH = 256
    }

    init {
        // Valores únicamente para pruebas iniciales.
        if (!prefs.contains(KEY_ADMIN)) {
            guardarPin(KEY_ADMIN, "1829")
        }

        if (!prefs.contains(KEY_APPS)) {
            guardarPin(KEY_APPS, "2684")
        }
    }

    private fun crearHash(pin: String): String {

        val salt = ByteArray(16)
        SecureRandom().nextBytes(salt)

        val spec = PBEKeySpec(
            pin.toCharArray(),
            salt,
            ITERACIONES,
            LONGITUD_HASH
        )

        val hash = try {
            SecretKeyFactory
                .getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(spec)
                .encoded
        } finally {
            spec.clearPassword()
        }

        val saltTexto = Base64.encodeToString(
            salt,
            Base64.NO_WRAP
        )

        val hashTexto = Base64.encodeToString(
            hash,
            Base64.NO_WRAP
        )

        return "$saltTexto:$hashTexto"
    }

    private fun guardarPin(
        clave: String,
        pin: String
    ) {
        prefs.edit()
            .putString(clave, crearHash(pin))
            .apply()
    }

    private fun verificar(
        clave: String,
        pin: String
    ): Boolean {

        val guardado =
            prefs.getString(clave, null)
                ?: return false

        return try {

            val partes = guardado.split(":")

            if (partes.size != 2) {
                return false
            }

            val salt = Base64.decode(
                partes[0],
                Base64.NO_WRAP
            )

            val hashOriginal = Base64.decode(
                partes[1],
                Base64.NO_WRAP
            )

            val spec = PBEKeySpec(
                pin.toCharArray(),
                salt,
                ITERACIONES,
                hashOriginal.size * 8
            )

            val hashNuevo = try {
                SecretKeyFactory
                    .getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec)
                    .encoded
            } finally {
                spec.clearPassword()
            }

            MessageDigest.isEqual(
                hashOriginal,
                hashNuevo
            )

        } catch (e: Exception) {
            false
        }
    }

    fun verificarAdministrador(pin: String): Boolean {
        return verificar(KEY_ADMIN, pin)
    }

    fun verificarAplicaciones(pin: String): Boolean {
        return verificar(KEY_APPS, pin)
    }

    fun verificarAccesoAplicacion(pin: String): Boolean {
        return verificarAdministrador(pin) ||
                verificarAplicaciones(pin)
    }

    fun cambiarPinAdministrador(
        pinActual: String,
        pinNuevo: String
    ): Boolean {

        if (!verificarAdministrador(pinActual)) {
            return false
        }

        if (!pinValido(pinNuevo)) {
            return false
        }

        guardarPin(KEY_ADMIN, pinNuevo)
        return true
    }

    fun cambiarPinAplicaciones(
        pinAdministrador: String,
        pinNuevo: String
    ): Boolean {

        if (!verificarAdministrador(pinAdministrador)) {
            return false
        }

        if (!pinValido(pinNuevo)) {
            return false
        }

        guardarPin(KEY_APPS, pinNuevo)
        return true
    }

    private fun pinValido(pin: String): Boolean {
        return pin.length in 4..8 &&
                pin.all { it.isDigit() }
    }
}
