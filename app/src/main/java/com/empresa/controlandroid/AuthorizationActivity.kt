package com.empresa.controlandroid

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.empresa.controlandroid.security.PinRepository
import com.empresa.controlandroid.security.TemporaryAuthorizationManager
import com.empresa.controlandroid.ui.theme.*

class AuthorizationActivity : ComponentActivity() {
    private var autorizacionFinalizada = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val paquete = intent.getStringExtra("paquete") ?: ""
        val nombre = intent.getStringExtra("nombre") ?: paquete
        val esConfiguracion = intent.getBooleanExtra("es_configuracion", false)
        val pinRepository = PinRepository(this)

        setContent {
            ControlEmpresarialTheme {
                PantallaAutorizacion(
                    nombreAplicacion = nombre,
                    esConfiguracion = esConfiguracion,
                    onAutorizar = { pin ->
                        val correcto = if (esConfiguracion) {
                            pinRepository.verificarAdministrador(pin)
                        } else {
                            pinRepository.verificarAccesoAplicacion(pin)
                        }
                        if (correcto && paquete.isNotBlank()) {
                            if (esConfiguracion) {
                                TemporaryAuthorizationManager.autorizarConfiguracion()
                            } else {
                                TemporaryAuthorizationManager.autorizarAplicacion(paquete)
                            }
                            finalizarAutorizacion(true, paquete)
                            true
                        } else false
                    },
                    onCancelar = { finalizarAutorizacion(false, paquete) }
                )
            }
        }
    }

    private fun finalizarAutorizacion(autorizado: Boolean, paquete: String) {
        if (autorizacionFinalizada) return
        autorizacionFinalizada = true
        val resultado = Intent("com.empresa.controlandroid.RESULTADO_AUTORIZACION").apply {
            setPackage(this@AuthorizationActivity.packageName)
            putExtra("autorizado", autorizado)
            putExtra("paquete", paquete)
        }
        sendBroadcast(resultado)
        finish()
    }

    override fun onStop() {
        super.onStop()
        if (!autorizacionFinalizada) {
            finalizarAutorizacion(false, intent.getStringExtra("paquete") ?: "")
        }
    }
}

@Composable
fun PantallaAutorizacion(
    nombreAplicacion: String,
    esConfiguracion: Boolean,
    onAutorizar: (String) -> Boolean,
    onCancelar: () -> Unit
) {
    var pin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf(false) }
    BackHandler { onCancelar() }

    Surface(modifier = Modifier.fillMaxSize(), color = FondoClaro) {
        Column(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier.fillMaxWidth().background(AzulCorporativo)
                    .padding(horizontal = 24.dp, vertical = 36.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(shape = RoundedCornerShape(14.dp), color = Color.White) {
                    LogoPlastivaloire(Modifier.fillMaxWidth().height(100.dp).padding(12.dp))
                }
                Spacer(Modifier.height(14.dp))
                Text("CONTROL EMPRESARIAL", fontWeight = FontWeight.Bold,
                    fontSize = 22.sp, color = Color.White)
                Spacer(Modifier.height(5.dp))
                Text("Protección de acceso · Plastivaloire-Puebla", fontSize = 13.sp, color = Color(0xFFCAD9E9))
            }
            Column(
                modifier = Modifier.fillMaxSize().padding(20.dp),
                verticalArrangement = Arrangement.Center
            ) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(if (esConfiguracion) "ACCESO ADMINISTRATIVO" else "APLICACIÓN RESTRINGIDA",
                            color = if (esConfiguracion) AzulCorporativo else RojoAlerta,
                            fontSize = 17.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(14.dp))
                        Text(nombreAplicacion, fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp, color = AzulProfundo)
                        Spacer(Modifier.height(10.dp))
                        Text(if (esConfiguracion) "Se requiere el PIN de administrador."
                        else "Ingresa el PIN de aplicaciones o el PIN de administrador.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF5E7083))
                        Spacer(Modifier.height(20.dp))
                        OutlinedTextField(
                            value = pin,
                            onValueChange = { valor: String ->
                                if (valor.length <= 8 && valor.all { it.isDigit() }) {
                                    pin = valor
                                    error = false
                                }
                            },
                            label = { Text("PIN de acceso") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            isError = error,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (error) {
                            Spacer(Modifier.height(8.dp))
                            Text("PIN incorrecto. Intenta nuevamente.",
                                color = MaterialTheme.colorScheme.error)
                        }
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = {
                                if (!onAutorizar(pin)) {
                                    error = true
                                    pin = ""
                                }
                            },
                            enabled = pin.length >= 4,
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("AUTORIZAR ACCESO", fontWeight = FontWeight.Bold) }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onCancelar,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("CANCELAR") }
                    }
                }
                Spacer(Modifier.height(20.dp))
                CreditosPlastivaloire(Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                Text("Dispositivo administrado · Acceso protegido",
                    modifier = Modifier.fillMaxWidth(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFF657486))
            }
        }
    }
}
