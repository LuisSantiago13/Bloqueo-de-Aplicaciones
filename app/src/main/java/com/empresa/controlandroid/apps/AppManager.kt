
package com.empresa.controlandroid.apps

import android.content.Context
import android.content.pm.PackageManager

data class AplicacionInstalada(
    val nombre: String,
    val paquete: String
)

class AppManager(private val context: Context) {

    fun obtenerAplicaciones(): List<AplicacionInstalada> {

        val packageManager = context.packageManager

        return packageManager
            .getInstalledApplications(PackageManager.GET_META_DATA)
            .filter {
                packageManager.getLaunchIntentForPackage(it.packageName) != null
            }
            .map {
                AplicacionInstalada(
                    nombre = packageManager
                        .getApplicationLabel(it).toString(),
                    paquete = it.packageName
                )
            }
            .sortedBy { it.nombre.lowercase() }
    }
}
