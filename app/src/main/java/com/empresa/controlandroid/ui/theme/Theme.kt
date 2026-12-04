package com.empresa.controlandroid.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val AzulCorporativo = Color(0xFF142C47)
val AzulProfundo = Color(0xFF0B1D31)
val Turquesa = Color(0xFF087E91)
val VerdeSeguro = Color(0xFF14866D)
val RojoAlerta = Color(0xFFC64252)
val FondoClaro = Color(0xFFF3F6FA)

private val ColoresEmpresa = lightColorScheme(
    primary = AzulCorporativo,
    onPrimary = Color.White,
    secondary = Turquesa,
    onSecondary = Color.White,
    background = FondoClaro,
    onBackground = AzulProfundo,
    surface = Color.White,
    onSurface = AzulProfundo,
    error = RojoAlerta
)

@Composable
fun ControlEmpresarialTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ColoresEmpresa, content = content)
}