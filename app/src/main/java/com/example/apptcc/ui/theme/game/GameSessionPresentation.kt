package com.example.apptcc.ui.game

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.apptcc.R
import com.example.apptcc.ui.theme.Baloo2FontFamily
import com.example.apptcc.ui.theme.BricolageGrotesqueFontFamily
import com.example.apptcc.ui.theme.ComicNeeFontFamily
import com.example.apptcc.ui.theme.GameClayButton
import com.example.apptcc.ui.theme.GameColors

@Composable
fun GameResultPanel(completed: Boolean, correct: Int, errors: Int, totalPoints: Int?, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(GameColors.LilacSurface).verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Image(painterResource(R.drawable.aluno_icon), null, Modifier.height(156.dp).width(110.dp))
        Text(if (completed) "Uma aventura concluída!" else "Cada tentativa ensina!", color = GameColors.Ink,
            fontFamily = Baloo2FontFamily, fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(if (completed) "Você fez novas descobertas. Vamos explorar mais?" else "Você pode voltar e descobrir mais no seu ritmo.",
            color = GameColors.Muted, fontFamily = ComicNeeFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp), color = Color.White) {
            Column(Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.CheckCircle, null, tint = GameColors.Green, modifier = Modifier.size(32.dp))
                    Column {
                        Text("$correct acertos", color = GameColors.Ink, fontFamily = BricolageGrotesqueFontFamily, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                        Text("$errors tentativas para aprender", color = GameColors.Muted, fontFamily = ComicNeeFontFamily, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }
                HorizontalDivider(color = GameColors.LilacSurface)
                Row(Modifier.semantics { liveRegion = LiveRegionMode.Polite }, verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Star, null, tint = GameColors.Orange, modifier = Modifier.size(32.dp))
                    Column {
                        Text(if (totalPoints != null) "$totalPoints pontos acumulados" else "Guardando sua partida…",
                            color = GameColors.Ink, fontFamily = BricolageGrotesqueFontFamily, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                        Text(if (totalPoints != null) "Conquistas salvas!" else "Sua partida pode ser reenviada quando houver conexão.",
                            color = GameColors.Muted, fontFamily = ComicNeeFontFamily, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    }
                }
            }
        }
        GameClayButton("Explorar outros jogos", onBack, showPlay = true)
    }
}

@Composable
fun GamePausePanel(onResume: () -> Unit, onBack: () -> Unit) {
    Column(Modifier.fillMaxSize().background(GameColors.LilacSurface).verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(20.dp, Alignment.CenterVertically)) {
        Image(painterResource(R.drawable.aluno_icon), null, Modifier.height(130.dp).width(90.dp))
        Text("Sua aventura pode esperar.", color = GameColors.Ink, fontFamily = Baloo2FontFamily,
            fontSize = 30.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text("Quando quiser, continuamos daqui.", color = GameColors.Muted, fontFamily = ComicNeeFontFamily, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
        GameClayButton("Continuar jogando", onResume, showPlay = true)
        TextButton(onClick = onBack, modifier = Modifier.heightIn(min = 48.dp)) {
            Text("Voltar aos jogos", color = GameColors.AdultBlue, fontFamily = BricolageGrotesqueFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
        }
    }
}
