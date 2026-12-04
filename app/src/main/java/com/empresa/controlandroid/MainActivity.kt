package com.empresa.controlandroid

import android.accessibilityservice.AccessibilityServiceInfo
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.empresa.controlandroid.security.PinRepository
import com.empresa.controlandroid.security.ProteccionSistema
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.empresa.controlandroid.storage.SettingsRepository
import com.empresa.controlandroid.ui.theme.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ControlEmpresarialTheme { PantallaControlEmpresarial() }
        }
    }
}

private data class AppInfo(val nombre: String, val paquete: String)
private enum class FiltroApp { TODAS, AUTORIZADAS, RESTRINGIDAS }

@Composable
fun PantallaControlEmpresarial() {
    val context = LocalContext.current
    val repository = remember(context) { SettingsRepository(context) }
    val pinRepository = remember(context) { PinRepository(context) }

    var esAdministrador by remember { mutableStateOf(false) }
    var mostrarLogin by remember { mutableStateOf(false) }
    var pinIngresado by remember { mutableStateOf("") }
    var errorPin by remember { mutableStateOf(false) }
    var bloqueoActivo by remember { mutableStateOf(repository.obtenerBloqueoActivo()) }
    var aplicacionesAutorizadas by remember { mutableStateOf(repository.obtenerAplicacionesAutorizadas()) }
    var aplicaciones by remember { mutableStateOf<List<AppInfo>>(emptyList()) }
    var cargandoAplicaciones by remember { mutableStateOf(true) }
    var servicioActivo by remember { mutableStateOf(verificarServicioAccesibilidad(context)) }
    var busqueda by remember { mutableStateOf("") }
    var filtro by remember { mutableStateOf(FiltroApp.TODAS) }
    var proteccionAdministrativa by remember {
        mutableStateOf<Boolean>(
            ProteccionSistema.estaProtegida(context)
        )
    }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                proteccionAdministrativa = ProteccionSistema.estaActivada(context)
                servicioActivo = verificarServicioAccesibilidad(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        cargandoAplicaciones = true
        aplicaciones = withContext(Dispatchers.IO) {
            val pm = context.packageManager
            val launcherIntent = Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_LAUNCHER)
            }
            pm.queryIntentActivities(launcherIntent, 0)
                .map { info -> AppInfo(info.loadLabel(pm).toString(), info.activityInfo.packageName) }
                .distinctBy { it.paquete }
                .sortedBy { it.nombre.lowercase() }
        }
        cargandoAplicaciones = false
    }

    val appsFiltradas = remember(aplicaciones, aplicacionesAutorizadas, busqueda, filtro) {
        aplicaciones.filter { app ->
            val coincide = app.nombre.contains(busqueda, ignoreCase = true) ||
                    app.paquete.contains(busqueda, ignoreCase = true)
            val coincideFiltro = when (filtro) {
                FiltroApp.TODAS -> true
                FiltroApp.AUTORIZADAS -> app.paquete in aplicacionesAutorizadas
                FiltroApp.RESTRINGIDAS -> app.paquete !in aplicacionesAutorizadas
            }
            coincide && coincideFiltro
        }
    }
    val totalAutorizadas = aplicaciones.count { it.paquete in aplicacionesAutorizadas }
    val totalRestringidas = aplicaciones.size - totalAutorizadas

    BackHandler(enabled = esAdministrador) { esAdministrador = false }

    Scaffold(containerColor = FondoClaro, topBar = {
        Column(
            modifier = Modifier.fillMaxWidth().background(AzulCorporativo)
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Surface(color = Color.White, shape = RoundedCornerShape(12.dp)) {
                LogoPlastivaloire(Modifier.fillMaxWidth().height(88.dp).padding(10.dp))
            }
            Spacer(Modifier.height(12.dp))
            Text("PLASTIVALOIRE-PUEBLA", color = Color(0xFFB9DDF0), fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
            Text("CONTROL EMPRESARIAL", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Spacer(Modifier.height(4.dp))
            Text("Centro de administración de dispositivos", color = Color(0xFFCFDCEB), fontSize = 13.sp)
            Spacer(Modifier.height(14.dp))
            Surface(color = if (servicioActivo) Color(0xFF234F50) else Color(0xFF693744),
                shape = RoundedCornerShape(50.dp)) {
                Text(if (servicioActivo) "●  Protección en servicio" else "●  Servicio desactivado",
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                    color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                TarjetaEmpresa {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("ACCESO ADMINISTRATIVO", fontWeight = FontWeight.Bold, color = AzulCorporativo)
                            Spacer(Modifier.height(6.dp))
                            Text(if (esAdministrador) "Sesión administrativa abierta" else "Controles protegidos por PIN",
                                style = MaterialTheme.typography.bodyMedium)
                        }
                        Surface(shape = CircleShape, color = if (esAdministrador) Color(0xFFE0F3EA) else Color(0xFFE8EDF4)) {
                            Text(if (esAdministrador) "✓" else "🔒", modifier = Modifier.padding(12.dp),
                                color = AzulCorporativo, fontWeight = FontWeight.Bold)
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Button(onClick = {
                        if (esAdministrador) esAdministrador = false
                        else { pinIngresado = ""; errorPin = false; mostrarLogin = true }
                    }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text(if (esAdministrador) "CERRAR SESIÓN" else "INGRESAR COMO ADMINISTRADOR")
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    IndicadorResumen("Instaladas", aplicaciones.size.toString(), AzulCorporativo, Modifier.weight(1f))
                    IndicadorResumen("Autorizadas", totalAutorizadas.toString(), VerdeSeguro, Modifier.weight(1f))
                    IndicadorResumen("Restringidas", totalRestringidas.toString(), RojoAlerta, Modifier.weight(1f))
                }
            }
            item {
                TarjetaEmpresa {
                    Text("SERVICIO DE ACCESIBILIDAD", color = AzulCorporativo, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    Text(if (servicioActivo) "● Activo y habilitado" else "● Desactivado: requiere revisión",
                        color = if (servicioActivo) VerdeSeguro else RojoAlerta, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.height(12.dp))
                    Button(onClick = {
                        context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                    }, enabled = esAdministrador, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text("CONFIGURAR SERVICIO")
                    }
                    OutlinedButton(onClick = {
                        servicioActivo = verificarServicioAccesibilidad(context)
                    }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Text("ACTUALIZAR ESTADO")
                    }
                }
            }
            if (esAdministrador) {
                item {
                    TarjetaEmpresa {
                        Text("PROTECCIÓN CONTRA DESINSTALACIÓN", color = AzulCorporativo, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (proteccionAdministrativa) "● Administrador del dispositivo activo"
                            else "● Administrador del dispositivo desactivado",
                            color = if (proteccionAdministrativa) VerdeSeguro else RojoAlerta,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Al activarlo, Android impedirá la desinstalación directa mientras el permiso siga activo. " +
                                    "El permiso puede retirarse desde los ajustes del sistema.",
                            style = MaterialTheme.typography.bodySmall
                        )
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                (context as? Activity)?.let { ProteccionSistema.solicitarActivacion(it) }
                            },
                            enabled = !proteccionAdministrativa,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(if (proteccionAdministrativa) "PROTECCIÓN ACTIVADA" else "ACTIVAR PROTECCIÓN")
                        }
                        OutlinedButton(
                            onClick = { proteccionAdministrativa = ProteccionSistema.estaActivada(context) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp)
                        ) { Text("ACTUALIZAR ESTADO") }
                    }
                }
                item {
                    TarjetaEmpresa {
                        Text("CONTROL DE BLOQUEO", color = AzulCorporativo, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(10.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(if (bloqueoActivo) "Bloqueo activado" else "Bloqueo desactivado",
                                    fontWeight = FontWeight.SemiBold)
                                Text("Solicitar PIN a aplicaciones restringidas",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            Switch(checked = bloqueoActivo, onCheckedChange = { nuevoEstado: Boolean ->
                                repository.guardarBloqueoActivo(nuevoEstado)
                                bloqueoActivo = nuevoEstado
                            })
                        }
                    }
                }
            }
            item {
                TarjetaEmpresa {
                    Text("GESTIÓN DE APLICACIONES", color = AzulCorporativo, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(if (esAdministrador) "Selecciona qué aplicaciones pueden abrirse sin PIN."
                    else "Inicia sesión como administrador para cambiar permisos.",
                        style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(value = busqueda, onValueChange = { busqueda = it },
                        modifier = Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Buscar aplicación") },
                        placeholder = { Text("Nombre o paquete") },
                        shape = RoundedCornerShape(12.dp))
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(selected = filtro == FiltroApp.TODAS, onClick = { filtro = FiltroApp.TODAS }, label = { Text("Todas") })
                        FilterChip(selected = filtro == FiltroApp.AUTORIZADAS, onClick = { filtro = FiltroApp.AUTORIZADAS }, label = { Text("Permitidas") })
                        FilterChip(selected = filtro == FiltroApp.RESTRINGIDAS, onClick = { filtro = FiltroApp.RESTRINGIDAS }, label = { Text("Bloqueadas") })
                    }
                    if (cargandoAplicaciones) {
                        Spacer(Modifier.height(10.dp))
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Text("${appsFiltradas.size} aplicaciones encontradas", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            items(items = appsFiltradas, key = { app: AppInfo -> app.paquete }) { app: AppInfo ->
                val autorizada = app.paquete in aplicacionesAutorizadas
                TarjetaEmpresa {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(12.dp),
                            color = if (autorizada) Color(0xFFE1F4EB) else Color(0xFFFCE7EA)) {
                            Text(if (autorizada) "✓" else "×", modifier = Modifier.padding(12.dp),
                                color = if (autorizada) VerdeSeguro else RojoAlerta,
                                fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(app.nombre, fontWeight = FontWeight.SemiBold, maxLines = 2)
                            Text(app.paquete, style = MaterialTheme.typography.bodySmall,
                                color = Color(0xFF657486), maxLines = 2)
                            Text(if (autorizada) "AUTORIZADA" else "RESTRINGIDA",
                                color = if (autorizada) VerdeSeguro else RojoAlerta,
                                fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                        Switch(checked = autorizada, enabled = esAdministrador,
                            onCheckedChange = { checked: Boolean ->
                                val nuevas = aplicacionesAutorizadas.toMutableSet()
                                if (checked) nuevas.add(app.paquete) else nuevas.remove(app.paquete)
                                repository.guardarAplicacionesAutorizadas(nuevas)
                                aplicacionesAutorizadas = nuevas
                            })
                    }
                }
            }
            item {
                CreditosPlastivaloire(Modifier.fillMaxWidth().padding(vertical = 16.dp))
            }
            if (!cargandoAplicaciones && appsFiltradas.isEmpty()) {
                item { Text("No se encontraron aplicaciones con ese filtro.", modifier = Modifier.padding(16.dp)) }
            }
        }
    }

    if (mostrarLogin) {
        AlertDialog(
            onDismissRequest = { mostrarLogin = false; pinIngresado = ""; errorPin = false },
            shape = RoundedCornerShape(24.dp),
            title = { Text("🔒 Acceso administrativo", fontWeight = FontWeight.Bold, color = AzulCorporativo) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Introduce el PIN de administrador para gestionar el dispositivo.")
                    OutlinedTextField(value = pinIngresado, onValueChange = { nuevo: String ->
                        if (nuevo.length <= 8 && nuevo.all { it.isDigit() }) {
                            pinIngresado = nuevo; errorPin = false
                        }
                    }, modifier = Modifier.fillMaxWidth(), label = { Text("PIN de administrador") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
                        singleLine = true, isError = errorPin)
                    if (errorPin) Text("PIN incorrecto", color = MaterialTheme.colorScheme.error)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (pinRepository.verificarAdministrador(pinIngresado)) {
                        esAdministrador = true; mostrarLogin = false; pinIngresado = ""; errorPin = false
                    } else { errorPin = true; pinIngresado = "" }
                }, enabled = pinIngresado.length >= 4) { Text("INGRESAR") }
            },
            dismissButton = {
                TextButton(onClick = { mostrarLogin = false; pinIngresado = ""; errorPin = false }) {
                    Text("CANCELAR")
                }
            }
        )
    }
}

@Composable
private fun TarjetaEmpresa(content: @Composable ColumnScope.() -> Unit) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)) {
        Column(modifier = Modifier.padding(16.dp), content = content)
    }
}

@Composable
private fun IndicadorResumen(titulo: String, cantidad: String, color: Color, modifier: Modifier = Modifier) {
    Card(modifier = modifier, shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White)) {
        Column(modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Text(cantidad, fontSize = 25.sp, fontWeight = FontWeight.Bold, color = color)
            Spacer(Modifier.height(4.dp))
            Text(titulo, fontSize = 11.sp, color = Color(0xFF536477))
        }
    }
}

private fun verificarServicioAccesibilidad(context: Context): Boolean {
    val manager = context.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    return manager.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK).any { servicio ->
        servicio.resolveInfo.serviceInfo.packageName == context.packageName &&
                servicio.resolveInfo.serviceInfo.name == "com.empresa.controlandroid.apps.AppControlService"
    }
}
