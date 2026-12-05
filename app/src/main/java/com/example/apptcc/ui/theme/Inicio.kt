package com.example.apptcc.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.R

@Composable
fun KidsScreen(onEntrarClick: () -> Unit, onComecarClick: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val viewportHeight = maxHeight
        Image(painterResource(R.drawable.fundoinicio), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Canvas(Modifier.fillMaxWidth().height(320.dp).align(Alignment.BottomCenter)) {
            drawOval(AzulPricipal, topLeft = Offset(-size.width * .25f, 0f), size = Size(size.width * 1.5f, size.height * 2f))
        }
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = viewportHeight).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height((viewportHeight - 320.dp).coerceAtLeast(100.dp)))
            Text("O lugar perfeito para\naprender e se divertir", textAlign = TextAlign.Center,
                color = LudikoInkPrimary, fontFamily = Baloo2FontFamily, fontSize = 24.sp, lineHeight = 30.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(24.dp))
            Button(onClick = onEntrarClick, modifier = Modifier.width(220.dp).heightIn(min = 56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LudikoOrange, contentColor = LudikoInkPrimary),
                shape = RoundedCornerShape(LudikoRadius.Modal), elevation = ButtonDefaults.buttonElevation(LudikoElevation.Raised)) {
                Text("Entrar", fontFamily = Baloo2FontFamily, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(16.dp))
            Button(onClick = onComecarClick, modifier = Modifier.width(220.dp).heightIn(min = 56.dp),
                colors = ButtonDefaults.buttonColors(containerColor = LudikoLilacPrimary, contentColor = LudikoSurface),
                shape = RoundedCornerShape(LudikoRadius.Modal), elevation = ButtonDefaults.buttonElevation(LudikoElevation.Raised)) {
                Text("Criar conta", fontFamily = Baloo2FontFamily, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}
