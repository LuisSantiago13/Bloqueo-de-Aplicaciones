package com.empresa.controlandroid.apps

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.accessibility.AccessibilityEvent
import androidx.core.content.ContextCompat
import com.empresa.controlandroid.AuthorizationActivity
import com.empresa.controlandroid.security.TemporaryAuthorizationManager
import com.empresa.controlandroid.storage.SettingsRepository

class AppControlService : AccessibilityService() {

    private lateinit var repository: SettingsRepository

    private val handler = Handler(Looper.getMainLooper())

    companion object {

        private const val TAG = "CONTROL_EMPRESARIAL"

        private const val PAQUETE_CONFIGURACION =
            "com.android.settings"

        private const val ACCION_RESULTADO =
            "com.empresa.controlandroid.RESULTADO_AUTORIZACION"

        private const val RETRASO_VERIFICACION_MS = 150L
        private const val RETRASO_SALIDA_MS = 450L
        private const val INTERVALO_SOLICITUD_MS = 900L
        private const val TIEMPO_MAX_PIN_MS = 60000L

        private val PAQUETES_ESENCIALES = setOf(
            "android",
            "com.android.systemui",
            "com.android.permissioncontroller",
            "com.google.android.permissioncontroller",
            "com.android.packageinstaller",
            "com.google.android.packageinstaller",
            "com.android.phone",
            "com.android.server.telecom",
            "com.google.android.dialer",
            "com.android.dialer",
            "com.google.android.inputmethod.latin",
            "com.android.inputmethod.latin",
            "com.motorola.launcher3",
            "com.google.android.apps.nexuslauncher",
            "com.android.launcher3",
            "com.motorola.motlauncher"
        )
    }

    private var autorizacionEnCurso = false
    private var paquetePendiente: String? = null
    private var inicioAutorizacion = 0L

    private var paqueteSesion: String? = null

    private var receptorRegistrado = false
    private var verificacionPendiente = false
    private var salidaPendiente = false

    private var ultimaSolicitud = 0L

    private val verificarAplicacion = Runnable {
        verificacionPendiente = false
        comprobarAplicacion()
    }

    private val verificarSalida = Runnable {
        salidaPendiente = false
        val paqueteAnterior = paqueteSesion ?: return@Runnable
        val paqueteActual = rootInActiveWindow?.packageName?.toString()
        if (paqueteActual != null &&
            paqueteActual != paqueteAnterior &&
            paqueteActual != packageName &&
            (paqueteActual !in PAQUETES_ESENCIALES || esLauncher(paqueteActual))
        ) {
            cerrarSesion()
            // La nueva aplicación también necesita su propia verificación.
            comprobarAplicacion()
        }
    }

    private val verificarTiempoPin = Runnable {
        if (autorizacionEnCurso) {
            Log.w(TAG, "SOLICITUD DE PIN EXPIRADA")
            autorizacionEnCurso = false
            paquetePendiente = null
            inicioAutorizacion = 0L
            regresarInicio()
        }
    }

    private val receptorAutorizacion =
        object : BroadcastReceiver() {

            override fun onReceive(
                context: Context,
                intent: Intent
            ) {

                if (intent.action != ACCION_RESULTADO) {
                    return
                }

                val paquete =
                    intent.getStringExtra("paquete")
                        ?: return

                if (
                    !autorizacionEnCurso ||
                    paquete != paquetePendiente
                ) {
                    return
                }

                handler.removeCallbacks(verificarTiempoPin)

                autorizacionEnCurso = false
                paquetePendiente = null
                inicioAutorizacion = 0L

                val autorizado =
                    intent.getBooleanExtra(
                        "autorizado",
                        false
                    )

                val permisoValido =
                    if (paquete == PAQUETE_CONFIGURACION) {
                        TemporaryAuthorizationManager
                            .configuracionAutorizada()
                    } else {
                        TemporaryAuthorizationManager
                            .estaAutorizada(paquete)
                    }

                if (autorizado && permisoValido) {
                    abrirAplicacionAutorizada(paquete)
                } else {
                    TemporaryAuthorizationManager
                        .revocarAutorizacion(paquete)

                    if (paquete == PAQUETE_CONFIGURACION) {
                        TemporaryAuthorizationManager
                            .revocarConfiguracion()
                    }

                    regresarInicio()
                }
            }
        }

    override fun onServiceConnected() {
        super.onServiceConnected()

        repository = SettingsRepository(this)

        TemporaryAuthorizationManager.revocarTodas()

        paqueteSesion = null
        paquetePendiente = null
        autorizacionEnCurso = false

        if (!receptorRegistrado) {
            ContextCompat.registerReceiver(
                this,
                receptorAutorizacion,
                IntentFilter(ACCION_RESULTADO),
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            receptorRegistrado = true
        }

        serviceInfo = serviceInfo.apply {
            eventTypes =
                AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED or
                        AccessibilityEvent.TYPE_WINDOWS_CHANGED

            feedbackType =
                AccessibilityServiceInfo.FEEDBACK_GENERIC

            notificationTimeout = 80L

            flags = flags or
                    AccessibilityServiceInfo
                        .FLAG_RETRIEVE_INTERACTIVE_WINDOWS
        }

        Log.i(TAG, "CONTROL DE DOS PIN INICIADO")
    }

    private fun esLauncher(paquete: String): Boolean {
        val inicio = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_HOME)
        }
        return packageManager.resolveActivity(
            inicio, PackageManager.MATCH_DEFAULT_ONLY
        )?.activityInfo?.packageName == paquete
    }

    private fun esPaqueteEsencial(
        paquete: String
    ): Boolean {

        if (paquete == packageName) return true

        if (paquete in PAQUETES_ESENCIALES) {
            return true
        }

        val intentInicio =
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
            }

        val resolved =
            packageManager.resolveActivity(
                intentInicio,
                PackageManager.MATCH_DEFAULT_ONLY
            )

        return resolved?.activityInfo?.packageName ==
                paquete
    }

    private fun esAplicacionControlable(paquete: String): Boolean {
        if (paquete.isBlank()) return false
        if (paquete == PAQUETE_CONFIGURACION) return true
        // No excluir aplicaciones preinstaladas: YouTube puede ser FLAG_SYSTEM.
        return !esPaqueteEsencial(paquete)
    }

    private fun necesitaAutorizacion(
        paquete: String
    ): Boolean {

        if (!repository.obtenerBloqueoActivo()) {
            return false
        }

        if (!esAplicacionControlable(paquete)) {
            return false
        }

        if (paquete == PAQUETE_CONFIGURACION) {
            return !TemporaryAuthorizationManager
                .configuracionAutorizada()
        }

        if (repository.estaAutorizada(paquete)) {
            return false
        }

        return !TemporaryAuthorizationManager
            .estaAutorizada(paquete)
    }

    override fun onAccessibilityEvent(
        event: AccessibilityEvent?
    ) {

        if (
            event == null ||
            !::repository.isInitialized
        ) return

        val tipo = event.eventType

        if (
            tipo != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED &&
            tipo != AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) return

        if (!repository.obtenerBloqueoActivo()) {
            cancelarVerificacion()
            cancelarVerificacionSalida()
            cerrarSesion()
            autorizacionEnCurso = false
            paquetePendiente = null
            return
        }

        val paqueteEvento =
            event.packageName?.toString()

        if (paqueteSesion != null) {
            if (paqueteEvento == paqueteSesion) {
                cancelarVerificacionSalida()
            } else {
                programarVerificacionSalida()
            }
            return
        }

        if (autorizacionEnCurso) return

        if (
            paqueteEvento != null &&
            necesitaAutorizacion(paqueteEvento)
        ) {
            programarVerificacion()
        } else if (
            tipo == AccessibilityEvent.TYPE_WINDOWS_CHANGED
        ) {
            programarVerificacion()
        } else {
            // No cancelar: el paquete del evento puede ser SystemUI mientras
            // la ventana activa sigue perteneciendo a una app restringida.
            programarVerificacion()
        }
    }

    private fun programarVerificacion() {
        if (verificacionPendiente) return

        verificacionPendiente = true

        handler.postDelayed(
            verificarAplicacion,
            RETRASO_VERIFICACION_MS
        )
    }

    private fun cancelarVerificacion() {
        handler.removeCallbacks(verificarAplicacion)
        verificacionPendiente = false
    }

    private fun programarVerificacionSalida() {
        if (paqueteSesion == null || salidaPendiente) return

        salidaPendiente = true

        handler.postDelayed(
            verificarSalida,
            RETRASO_SALIDA_MS
        )
    }

    private fun cancelarVerificacionSalida() {
        handler.removeCallbacks(verificarSalida)
        salidaPendiente = false
    }

    private fun cerrarSesion() {

        cancelarVerificacionSalida()

        val paquete = paqueteSesion

        if (paquete != null) {
            TemporaryAuthorizationManager
                .revocarAutorizacion(paquete)
        }

        if (paquete == PAQUETE_CONFIGURACION) {
            TemporaryAuthorizationManager
                .revocarConfiguracion()
        }

        paqueteSesion = null
    }

    private fun comprobarAplicacion() {

        if (!::repository.isInitialized) return

        if (autorizacionEnCurso) return

        if (paqueteSesion != null) return

        val paquete =
            rootInActiveWindow?.packageName?.toString()
                ?: return

        if (!necesitaAutorizacion(paquete)) return

        val ahora = SystemClock.elapsedRealtime()

        if (
            ahora - ultimaSolicitud <
            INTERVALO_SOLICITUD_MS
        ) return

        ultimaSolicitud = ahora

        solicitarAutorizacion(paquete)
    }

    private fun solicitarAutorizacion(
        paquete: String
    ) {

        if (autorizacionEnCurso) return

        if (!necesitaAutorizacion(paquete)) return

        autorizacionEnCurso = true
        paquetePendiente = paquete
        inicioAutorizacion =
            SystemClock.elapsedRealtime()

        handler.removeCallbacks(verificarTiempoPin)
        handler.postDelayed(
            verificarTiempoPin,
            TIEMPO_MAX_PIN_MS
        )

        val esConfiguracion =
            paquete == PAQUETE_CONFIGURACION

        val nombre =
            if (esConfiguracion) {
                "Configuración de Android"
            } else {
                obtenerNombreAplicacion(paquete)
            }

        val intent = Intent(
            this,
            AuthorizationActivity::class.java
        ).apply {

            putExtra("paquete", paquete)
            putExtra("nombre", nombre)
            putExtra("es_configuracion", esConfiguracion)

            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
        }

        try {
            startActivity(intent)
            Log.i(TAG, "PIN SOLICITADO: $paquete")
        } catch (e: Exception) {
            autorizacionEnCurso = false
            paquetePendiente = null
            handler.removeCallbacks(verificarTiempoPin)
            Log.e(TAG, "ERROR AL MOSTRAR PIN", e)
            regresarInicio()
        }
    }

    private fun obtenerNombreAplicacion(
        paquete: String
    ): String {

        return try {
            val info =
                packageManager.getApplicationInfo(
                    paquete,
                    0
                )

            packageManager
                .getApplicationLabel(info)
                .toString()
        } catch (e: Exception) {
            paquete
        }
    }

    private fun abrirAplicacionAutorizada(
        paquete: String
    ) {

        val intent =
            packageManager.getLaunchIntentForPackage(
                paquete
            )

        if (intent == null) {
            TemporaryAuthorizationManager
                .revocarAutorizacion(paquete)
            TemporaryAuthorizationManager
                .revocarConfiguracion()
            return
        }

        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            cancelarVerificacionSalida()
            paqueteSesion = paquete
            startActivity(intent)

            Log.i(TAG, "ACCESO PERMITIDO: $paquete")
        } catch (e: Exception) {
            paqueteSesion = null
            TemporaryAuthorizationManager
                .revocarAutorizacion(paquete)
            TemporaryAuthorizationManager
                .revocarConfiguracion()

            Log.e(TAG, "ERROR AL ABRIR APLICACION", e)
        }
    }

    private fun regresarInicio() {
        performGlobalAction(GLOBAL_ACTION_HOME)
    }

    override fun onInterrupt() {
        cancelarVerificacion()
        cancelarVerificacionSalida()
    }

    override fun onDestroy() {

        cancelarVerificacion()
        cancelarVerificacionSalida()
        handler.removeCallbacks(verificarTiempoPin)

        TemporaryAuthorizationManager.revocarTodas()

        paqueteSesion = null
        paquetePendiente = null
        autorizacionEnCurso = false

        if (receptorRegistrado) {
            unregisterReceiver(receptorAutorizacion)
            receptorRegistrado = false
        }

        super.onDestroy()
    }
}
