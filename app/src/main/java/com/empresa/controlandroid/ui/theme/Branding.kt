package com.empresa.controlandroid.ui.theme

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.empresa.controlandroid.R

@Composable
fun LogoPlastivaloire(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.plastivaloire_logo),
        contentDescription = "Logotipo Groupe Plastivaloire",
        modifier = modifier,
        contentScale = ContentScale.Fit
    )
}

@Composable
fun CreditosPlastivaloire(modifier: Modifier = Modifier, textoClaro: Boolean = false) {
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("PLASTIVALOIRE-PUEBLA", fontSize = 12.sp, fontWeight = FontWeight.Bold,
            color = if (textoClaro) Color.White else AzulCorporativo)
        Spacer(Modifier.height(4.dp))
        Text("Desarrollado por Luis Enrique Santiago Perez", fontSize = 11.sp,
            color = if (textoClaro) Color(0xFFDCEAF5) else Color(0xFF64748B))
    }
}
